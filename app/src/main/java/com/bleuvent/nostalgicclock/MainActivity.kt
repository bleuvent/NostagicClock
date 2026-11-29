package com.bleuvent.nostalgicclock

import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.view.inputmethod.InputMethodManager
import android.content.Context
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.TextView
import java.util.concurrent.Executors

class MainActivity : Activity() {
    private val executor = Executors.newSingleThreadExecutor()
    private lateinit var status: TextView
    private lateinit var cityInput: EditText
    private lateinit var progress: ProgressBar
    private lateinit var weatherDetails: TextView
    private val preferences by lazy { getSharedPreferences("nostalgic_clock", MODE_PRIVATE) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(24, 28, 24, 28)
            setBackgroundColor(0xFF090B10.toInt())
        }
        val clock = ClockFaceView(this).apply {
            layoutParams = LinearLayout.LayoutParams(280, 280).apply {
                gravity = Gravity.CENTER_HORIZONTAL
            }
        }
        val title = TextView(this).apply {
            text = "NOSTALGIC CLOCK"
            textSize = 20f
            letterSpacing = 0.18f
            gravity = Gravity.CENTER
            setTextColor(0xFFE7D7BD.toInt())
            setPadding(0, 20, 0, 6)
        }
        status = TextView(this).apply {
            text = "Reloj meteorológico inspirado en TSF"
            textSize = 13f
            gravity = Gravity.CENTER
            setTextColor(0xFFB9AD9A.toInt())
        }
        cityInput = EditText(this).apply {
            hint = "Buscar ciudad (ej. Santiago)"
            setSingleLine(true)
            setTextColor(0xFFE8DCC8.toInt())
            setHintTextColor(0xFF77716A.toInt())
            setPadding(14, 8, 14, 8)
        }
        val searchButton = Button(this).apply {
            text = "BUSCAR CIUDAD Y CLIMA"
            setOnClickListener { searchWeather(cityInput.text.toString().trim()) }
        }
        progress = ProgressBar(this).apply { visibility = View.GONE }
        weatherDetails = TextView(this).apply {
            text = "Elige una ciudad para consultar el tiempo actual."
            textSize = 14f
            gravity = Gravity.CENTER
            setTextColor(0xFFE1C18B.toInt())
            setPadding(0, 12, 0, 0)
        }
        root.addView(clock)
        root.addView(title)
        root.addView(status)
        root.addView(cityInput, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT
        ).apply { topMargin = 22 })
        root.addView(searchButton)
        root.addView(progress)
        root.addView(weatherDetails)
        setContentView(root)

        val savedName = preferences.getString("city_name", null)
        val savedCountry = preferences.getString("city_country", "")
        val savedLat = preferences.getString("city_lat", null)?.toDoubleOrNull()
        val savedLon = preferences.getString("city_lon", null)?.toDoubleOrNull()
        if (savedName != null && savedLat != null && savedLon != null) {
            cityInput.setText(savedName)
            val savedCity = CityResult(savedName, savedCountry ?: "", savedLat, savedLon, "auto")
            loadWeather(savedCity)
        }

        if (intent.getBooleanExtra(NostalgicWidgetProvider.EXTRA_SELECT_LOCATION, false)) {
            cityInput.requestFocus()
            cityInput.post {
                (getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager)
                    .showSoftInput(cityInput, InputMethodManager.SHOW_IMPLICIT)
            }
            status.text = "Busca y selecciona una ubicación"
        }
    }

    private fun searchWeather(query: String) {
        if (query.isBlank()) {
            status.text = "Escribe el nombre de una ciudad."
            return
        }
        progress.visibility = View.VISIBLE
        status.text = "Buscando ciudades…"
        executor.execute {
            try {
                val matches = WeatherService.searchCity(query)
                runOnUiThread {
                    progress.visibility = View.GONE
                    if (matches.isEmpty()) {
                        status.text = "No encontramos esa ciudad."
                    } else {
                        val labels = matches.map { "${it.name}, ${it.country}" }.toTypedArray()
                        AlertDialog.Builder(this)
                            .setTitle("Selecciona una ubicación")
                            .setItems(labels) { _, which -> loadWeather(matches[which]) }
                            .setNegativeButton("Cancelar", null)
                            .show()
                    }
                }
            } catch (error: Exception) {
                runOnUiThread {
                    progress.visibility = View.GONE
                    status.text = error.message ?: "No fue posible buscar la ciudad."
                }
            }
        }
    }

    private fun loadWeather(city: CityResult) {
        preferences.edit()
            .putString("city_name", city.name)
            .putString("city_country", city.country)
            .putString("city_lat", city.latitude.toString())
            .putString("city_lon", city.longitude.toString())
            .apply()
        cityInput.setText(city.name)
        progress.visibility = View.VISIBLE
        status.text = "Actualizando condiciones…"
        executor.execute {
            try {
                val weather = WeatherService.currentWeather(city)
                runOnUiThread {
                    progress.visibility = View.GONE
                    status.text = "${city.name}, ${city.country}"
                    weatherDetails.text = weatherSummary(weather)
                    preferences.edit()
                        .putString("cached_summary", weatherSummary(weather))
                        .putString("cached_at", System.currentTimeMillis().toString())
                        .putString("widget_temperature", weather.temperature.toInt().toString())
                        .putString("widget_min_temperature", weather.minTemperature.toInt().toString())
                        .putString("widget_max_temperature", weather.maxTemperature.toInt().toString())
                        .putString("widget_condition", WeatherService.description(weather.weatherCode, weather.isDay))
                        .putString("widget_symbol", weatherSymbol(weather.weatherCode, weather.isDay))
                        .putInt("widget_weather_code", weather.weatherCode)
                        .putBoolean("widget_is_day", weather.isDay)
                        .apply()
                    NostalgicWidgetProvider.refresh(this@MainActivity)
                }
            } catch (error: Exception) {
                runOnUiThread {
                    progress.visibility = View.GONE
                    status.text = "Sin conexión: mostrando último dato disponible."
                    weatherDetails.text = preferences.getString(
                        "cached_summary", "No hay datos meteorológicos guardados todavía."
                    )
                }
            }
        }
    }

    private fun weatherSymbol(code: Int, isDay: Boolean): String = when (code) {
        0 -> if (isDay) "☀" else "☾"
        1, 2 -> if (isDay) "🌤" else "☁"
        3, 45, 48 -> "☁"
        in 51..67, in 80..82 -> "🌧"
        in 71..77, in 85..86 -> "❄"
        in 95..99 -> "⚡"
        else -> if (isDay) "☀" else "☾"
    }

    private fun weatherSummary(weather: CurrentWeather): String {
        val condition = WeatherService.description(weather.weatherCode, weather.isDay)
        val skySymbol = if (weather.isDay) "☀" else "☾"
        val moon = MoonPhase.current()
        val sunrise = weather.sunrise.substringAfter('T', weather.sunrise).take(5)
        val sunset = weather.sunset.substringAfter('T', weather.sunset).take(5)
        return "$skySymbol  ${weather.temperature.toInt()}°  •  $condition\n" +
            "Sensación ${weather.feelsLike.toInt()}°   |   Humedad ${weather.humidity}%\n" +
            "Viento ${weather.windSpeed.toInt()} km/h\n" +
            "Amanecer $sunrise   •   Atardecer $sunset\n" +
            "☾ ${moon.name}  •  ${moon.illuminationPercent}% iluminada"
    }

    override fun onDestroy() {
        executor.shutdown()
        super.onDestroy()
    }
}