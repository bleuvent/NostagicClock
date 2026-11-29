package com.bleuvent.nostalgicclock

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews

class NostalgicWidgetProvider : AppWidgetProvider() {
    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == ACTION_WEATHER_UPDATED) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(
                android.content.ComponentName(context, NostalgicWidgetProvider::class.java)
            )
            onUpdate(context, manager, ids)
        }
    }

    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        val prefs = context.getSharedPreferences("nostalgic_clock", Context.MODE_PRIVATE)
        val city = prefs.getString("city_name", "UBICACIÓN") ?: "UBICACIÓN"
        val country = prefs.getString("city_country", "") ?: ""
        val temperature = prefs.getString("widget_temperature", "--") ?: "--"
        val condition = prefs.getString("widget_condition", "Sin datos") ?: "Sin datos"
        val symbol = prefs.getString("widget_symbol", "☾") ?: "☾"
        ids.forEach { id ->
            val views = RemoteViews(context.packageName, R.layout.nostalgic_widget)
            views.setTextViewText(R.id.widget_city, if (country.isBlank()) city else "$city • $country")
            views.setTextViewText(R.id.widget_weather, "$symbol  $temperature°  •  $condition")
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

    companion object {
        const val ACTION_WEATHER_UPDATED = "com.bleuvent.nostalgicclock.WEATHER_UPDATED"
    }
}
