package com.bleuvent.nostalgicclock

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Handler
import android.os.Looper
import android.widget.RemoteViews

class NostalgicWidgetProvider : AppWidgetProvider() {
    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == ACTION_TILT) animateTilt(context)
    }

    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        updateWidgets(context, manager, ids)
    }

    companion object {
        const val ACTION_WEATHER_UPDATED = "com.bleuvent.nostalgicclock.WEATHER_UPDATED"
        const val ACTION_TILT = "com.bleuvent.nostalgicclock.TILT_WIDGET"
        const val EXTRA_SELECT_LOCATION = "com.bleuvent.nostalgicclock.SELECT_LOCATION"

        private val animationHandler = Handler(Looper.getMainLooper())

        fun refresh(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(ComponentName(context, NostalgicWidgetProvider::class.java))
            if (ids.isNotEmpty()) updateWidgets(context, manager, ids)
        }

        /*
         * TSF's body gesture is a short 3-D flip, not a persistent tilted state.
         * RemoteViews cannot run arbitrary property animators, so use a brief
         * sequence of partial property updates only for this user-triggered effect.
         */
        private fun animateTilt(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(ComponentName(context, NostalgicWidgetProvider::class.java))
            if (ids.isEmpty()) return

            val frames = listOf(
                floatArrayOf(12f, -7f, 0.98f),
                floatArrayOf(34f, -19f, 0.91f),
                floatArrayOf(62f, -29f, 0.82f),
                floatArrayOf(42f, -18f, 0.89f),
                floatArrayOf(16f, -7f, 0.97f),
                floatArrayOf(0f, 0f, 1f)
            )
            frames.forEachIndexed { index, frame ->
                animationHandler.postDelayed({
                    val update = RemoteViews(context.packageName, R.layout.nostalgic_widget)
                    update.setFloat(R.id.widget_root, "setRotationX", frame[0])
                    update.setFloat(R.id.widget_root, "setRotationY", frame[1])
                    update.setFloat(R.id.widget_root, "setScaleX", frame[2])
                    update.setFloat(R.id.widget_root, "setScaleY", frame[2])
                    manager.partiallyUpdateAppWidget(ids, update)
                }, index * 42L)
            }
        }

        // Open-Meteo WMO codes, with the matching TSF-style illustration family.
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
            val country = prefs.getString("city_country", "") ?: ""
            val temperature = prefs.getString("widget_temperature", "--") ?: "--"
            val low = prefs.getString("widget_min_temperature", "--") ?: "--"
            val high = prefs.getString("widget_max_temperature", "--") ?: "--"
            val code = prefs.getInt("widget_weather_code", -1)
            val isDay = prefs.getBoolean("widget_is_day", false)

            ids.forEach { id ->
                val views = RemoteViews(context.packageName, R.layout.nostalgic_widget)
                views.setTextViewText(R.id.widget_city, if (country.isBlank()) city else "$city")
                views.setTextViewText(R.id.widget_temp_min, "$low°")
                views.setTextViewText(R.id.widget_temp_current, "$temperature°")
                views.setTextViewText(R.id.widget_temp_max, "$high°")
                views.setImageViewResource(R.id.widget_weather_icon, weatherIcon(code, isDay))
                views.setFloat(R.id.widget_root, "setRotationX", 0f)
                views.setFloat(R.id.widget_root, "setRotationY", 0f)
                views.setFloat(R.id.widget_root, "setScaleX", 1f)
                views.setFloat(R.id.widget_root, "setScaleY", 1f)

                val locationIntent = Intent(context, MainActivity::class.java)
                    .putExtra(EXTRA_SELECT_LOCATION, true)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
                val openLocation = PendingIntent.getActivity(
                    context, 20000 + id, locationIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
                val tiltIntent = PendingIntent.getBroadcast(
                    context, 10000 + id,
                    Intent(context, NostalgicWidgetProvider::class.java).setAction(ACTION_TILT),
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
                views.setOnClickPendingIntent(R.id.widget_weather_icon, openLocation)
                views.setOnClickPendingIntent(R.id.widget_root, tiltIntent)
                manager.updateAppWidget(id, views)
            }
        }
    }
}