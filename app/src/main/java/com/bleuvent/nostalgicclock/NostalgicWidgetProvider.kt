package com.bleuvent.nostalgicclock

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews

class NostalgicWidgetProvider : AppWidgetProvider() {
    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == ACTION_TILT) {
            val prefs = context.getSharedPreferences("nostalgic_clock", Context.MODE_PRIVATE)
            val tilted = !prefs.getBoolean("widget_tilted", false)
            prefs.edit().putBoolean("widget_tilted", tilted).apply()
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(ComponentName(context, NostalgicWidgetProvider::class.java))
            ids.forEach { id ->
                val views = RemoteViews(context.packageName, R.layout.nostalgic_widget)
                views.setFloat(R.id.widget_root, "setRotationY", if (tilted) 9f else 0f)
                views.setFloat(R.id.widget_root, "setRotationX", if (tilted) -3f else 0f)
                manager.updateAppWidget(id, views)
            }
        }
    }

    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        updateWidgets(context, manager, ids)
    }

    companion object {
        const val ACTION_WEATHER_UPDATED = "com.bleuvent.nostalgicclock.WEATHER_UPDATED"
        const val ACTION_TILT = "com.bleuvent.nostalgicclock.TILT_WIDGET"

        fun refresh(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val component = ComponentName(context, NostalgicWidgetProvider::class.java)
            val ids = manager.getAppWidgetIds(component)
            if (ids.isNotEmpty()) updateWidgets(context, manager, ids)
        }

        private fun weatherIcon(code: Int, isDay: Boolean): Int = when {
            code == 0 && isDay -> R.drawable.widget_weather_sun
            code == 0 && !isDay -> R.drawable.widget_weather_moon
            code in 1..2 && isDay -> R.drawable.widget_weather_sun
            code in 1..2 && !isDay -> R.drawable.widget_weather_moon
            code == 3 || code == 45 || code == 48 -> if (isDay) R.drawable.widget_weather_cloud else R.drawable.widget_weather_moon
            code in 51..67 || code in 80..82 -> if (isDay) R.drawable.widget_weather_sun2 else R.drawable.widget_weather_rain
            code in 71..77 || code in 85..86 -> if (isDay) R.drawable.widget_weather_sun9 else R.drawable.widget_weather_snow
            code in 95..99 -> if (isDay) R.drawable.widget_weather_sun5 else R.drawable.widget_weather_storm
            else -> if (isDay) R.drawable.widget_weather_cloud else R.drawable.widget_weather_moon
        }

        private fun updateWidgets(context: Context, manager: AppWidgetManager, ids: IntArray) {
            val prefs = context.getSharedPreferences("nostalgic_clock", Context.MODE_PRIVATE)
            val city = prefs.getString("city_name", "UBICACIÓN") ?: "UBICACIÓN"
            val country = prefs.getString("city_country", "") ?: ""
            val temperature = prefs.getString("widget_temperature", "--") ?: "--"
            val condition = prefs.getString("widget_condition", "Sin datos") ?: "Sin datos"
            val code = prefs.getInt("widget_weather_code", -1)
            val isDay = prefs.getBoolean("widget_is_day", false)
            val tilted = prefs.getBoolean("widget_tilted", false)
            ids.forEach { id ->
                val views = RemoteViews(context.packageName, R.layout.nostalgic_widget)
                views.setTextViewText(R.id.widget_city, if (country.isBlank()) city else "$city • $country")
                views.setTextViewText(R.id.widget_weather, "$temperature°  •  $condition")
                views.setImageViewResource(R.id.widget_weather_icon, weatherIcon(code, isDay))
                views.setFloat(R.id.widget_root, "setRotationY", if (tilted) 9f else 0f)
                views.setFloat(R.id.widget_root, "setRotationX", if (tilted) -3f else 0f)
                val openApp = PendingIntent.getActivity(context, id, Intent(context, MainActivity::class.java),
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
                val tiltIntent = PendingIntent.getBroadcast(context, 10000 + id,
                    Intent(context, NostalgicWidgetProvider::class.java).setAction(ACTION_TILT),
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
                views.setOnClickPendingIntent(R.id.widget_weather_icon, openApp)
                views.setOnClickPendingIntent(R.id.widget_root, tiltIntent)
                manager.updateAppWidget(id, views)
            }
        }
    }
}
