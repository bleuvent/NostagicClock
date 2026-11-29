package com.bleuvent.nostalgicclock

import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URLEncoder
import java.net.URL

data class CityResult(val name: String, val country: String, val latitude: Double, val longitude: Double, val timezone: String)
data class CurrentWeather(
    val temperature: Double,
    val minTemperature: Double,
    val maxTemperature: Double,
    val feelsLike: Double,
    val humidity: Int,
    val windSpeed: Double,
    val weatherCode: Int,
    val isDay: Boolean,
    val sunrise: String,
    val sunset: String,
    val city: String
)

object WeatherService {
    private fun getJson(address: String): JSONObject {
        val connection = (URL(address).openConnection() as HttpURLConnection).apply {
            connectTimeout = 10000
            readTimeout = 10000
            requestMethod = "GET"
            setRequestProperty("Accept", "application/json")
            setRequestProperty("User-Agent", "NostagicClock/0.1 Android")
        }
        return try {
            connection.inputStream.bufferedReader().use { JSONObject(it.readText()) }
        } finally {
            connection.disconnect()
        }
    }

    fun searchCity(query: String): List<CityResult> {
        val encoded = URLEncoder.encode(query, "UTF-8")
        val json = getJson("https://geocoding-api.open-meteo.com/v1/search?name=$encoded&count=8&language=es&format=json")
        val results = json.optJSONArray("results") ?: return emptyList()
        return (0 until results.length()).mapNotNull { index ->
            val item = results.optJSONObject(index) ?: return@mapNotNull null
            CityResult(
                name = item.optString("name"),
                country = item.optString("country"),
                latitude = item.optDouble("latitude"),
                longitude = item.optDouble("longitude"),
                timezone = item.optString("timezone", "auto")
            )
        }
    }

    fun currentWeather(city: CityResult): CurrentWeather {
        val json = getJson(
            "https://api.open-meteo.com/v1/forecast?latitude=${city.latitude}&longitude=${city.longitude}" +
                "&current=temperature_2m,relative_humidity_2m,apparent_temperature,is_day,weather_code,wind_speed_10m" +
                "&daily=temperature_2m_max,temperature_2m_min,sunrise,sunset&forecast_days=1&timezone=auto"
        )
        val current = json.getJSONObject("current")
        val daily = json.optJSONObject("daily")
        val sunrise = daily?.optJSONArray("sunrise")?.optString(0).orEmpty()
        val sunset = daily?.optJSONArray("sunset")?.optString(0).orEmpty()
        val min = daily?.optJSONArray("temperature_2m_min")?.optDouble(0, current.optDouble("temperature_2m"))
            ?: current.optDouble("temperature_2m")
        val max = daily?.optJSONArray("temperature_2m_max")?.optDouble(0, current.optDouble("temperature_2m"))
            ?: current.optDouble("temperature_2m")
        return CurrentWeather(
            temperature = current.optDouble("temperature_2m"),
            minTemperature = min,
            maxTemperature = max,
            feelsLike = current.optDouble("apparent_temperature"),
            humidity = current.optInt("relative_humidity_2m"),
            windSpeed = current.optDouble("wind_speed_10m"),
            weatherCode = current.optInt("weather_code"),
            isDay = current.optInt("is_day") == 1,
            sunrise = sunrise,
            sunset = sunset,
            city = city.name
        )
    }

    fun description(code: Int, isDay: Boolean): String = when (code) {
        0 -> if (isDay) "Despejado" else "Cielo despejado"
        1 -> "Mayormente despejado"
        2 -> "Parcialmente nublado"
        3 -> "Nublado"
        45, 48 -> "Niebla"
        51, 53, 55 -> "Llovizna"
        56, 57 -> "Llovizna helada"
        61, 63, 65 -> "Lluvia"
        66, 67 -> "Lluvia helada"
        71, 73, 75, 77 -> "Nieve"
        80, 81, 82 -> "Chubascos"
        85, 86 -> "Chubascos de nieve"
        95, 96, 99 -> "Tormenta eléctrica"
        else -> "Condición meteorológica"
    }
}