package com.bleuvent.nostalgicclock

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews

class NostalgicWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        updateWidgets(context, manager, ids)
    }

    companion object {
        const val ACTION_WEATHER_UPDATED = "com.bleuvent.nostalgicclock.WEATHER_UPDATED"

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
            code in 51..67 || code in 80..82 -> R.drawable.widget_weather_rain
            code in 71..77 || code in 85..86 -> R.drawable.widget_weather_snow
            code in 95..99 -> R.drawable.widget_weather_storm
            else -> R.drawable.widget_weather_cloud
        }

        private fun updateWidgets(context: Context, manager: AppWidgetManager, ids: IntArray) {
            val prefs = context.getSharedPreferences("nostalgic_clock", Context.MODE_PRIVATE)
            val city = prefs.getString("city_name", "UBICACIÓN") ?: "UBICACIÓN"
            val country = prefs.getString("city_country", "") ?: ""
            val temperature = prefs.getString("widget_temperature", "--") ?: "--"
            val condition = prefs.getString("widget_condition", "Sin datos") ?: "Sin datos"
            val code = prefs.getInt("widget_weather_code", -1)
            val isDay = prefs.getBoolean("widget_is_day", false)
            ids.forEach { id ->
                val views = RemoteViews(context.packageName, R.layout.nostalgic_widget)
                views.setTextViewText(R.id.widget_city, if (country.isBlank()) city else "$city • $country")
                views.setTextViewText(R.id.widget_weather, "$temperature°  •  $condition")
                views.setImageViewResource(R.id.widget_weather_icon, weatherIcon(code, isDay))
                val openApp = PendingIntent.getActivity(
                    context,
                    id,
                    Intent(context, MainActivity::class.java),
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
                views.setOnClickPendingIntent(R.id.widget_root, openApp)
                manager.updateAppWidget(id, views)
            }
        }
    }
}
