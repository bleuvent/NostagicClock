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

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == ACTION_WEATHER_UPDATED) refresh(context)
    }

    companion object {
        const val ACTION_WEATHER_UPDATED = "com.bleuvent.nostalgicclock.WEATHER_UPDATED"
        const val EXTRA_SELECT_LOCATION = "com.bleuvent.nostalgicclock.SELECT_LOCATION"

        fun refresh(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(ComponentName(context, NostalgicWidgetProvider::class.java))
            if (ids.isNotEmpty()) updateWidgets(context, manager, ids)
        }

        private fun weatherIcon(code: Int, isDay: Boolean): Int = when {
            code == 0 -> if (isDay) R.drawable.widget_weather_sun else R.drawable.widget_weather_moon
            code == 1 || code == 2 -> if (isDay) R.drawable.widget_weather_sun else R.drawable.widget_weather_cloud
            code == 3 || code == 45 || code == 48 -> R.drawable.widget_weather_cloud
            code in 51..67 || code in 80..82 -> R.drawable.widget_weather_rain
            code in 71..77 || code in 85..86 -> R.drawable.widget_weather_snow
            code in 95..99 -> R.drawable.widget_weather_storm
            else -> if (isDay) R.drawable.widget_weather_cloud else R.drawable.widget_weather_moon
        }

        private fun updateWidgets(context: Context, manager: AppWidgetManager, ids: IntArray) {
            val prefs = context.getSharedPreferences("nostalgic_clock", Context.MODE_PRIVATE)
            val city = prefs.getString("city_name", "UBICACIÓN") ?: "UBICACIÓN"
            val temperature = prefs.getString("widget_temperature", "--") ?: "--"
            val low = prefs.getString("widget_min_temperature", "--") ?: "--"
            val high = prefs.getString("widget_max_temperature", "--") ?: "--"
            val code = prefs.getInt("widget_weather_code", -1)
            val isDay = prefs.getBoolean("widget_is_day", false)

            ids.forEach { id ->
                val views = RemoteViews(context.packageName, R.layout.nostalgic_widget)
                views.setTextViewText(R.id.widget_city, city)
                views.setTextViewText(R.id.widget_temp_min, "$low°")
                views.setTextViewText(R.id.widget_temp_current, "$temperature°")
                views.setTextViewText(R.id.widget_temp_max, "$high°")
                views.setImageViewResource(R.id.widget_weather_icon, weatherIcon(code, isDay))

                val locationIntent = Intent(context, MainActivity::class.java)
                    .putExtra(EXTRA_SELECT_LOCATION, true)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
                val openLocation = PendingIntent.getActivity(
                    context, 20000 + id, locationIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
                val openAppIntent = Intent(context, MainActivity::class.java)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
                val openApp = PendingIntent.getActivity(
                    context, 30000 + id, openAppIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
                views.setOnClickPendingIntent(R.id.widget_weather_icon, openLocation)
                views.setOnClickPendingIntent(R.id.widget_root, openApp)
                manager.updateAppWidget(id, views)
            }
        }
    }
}