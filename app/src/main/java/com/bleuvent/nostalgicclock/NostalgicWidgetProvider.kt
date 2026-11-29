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
import kotlin.math.abs

class NostalgicWidgetProvider : AppWidgetProvider() {
    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == ACTION_TILT) {
            animateTilt(
                context,
                intent.getFloatExtra(EXTRA_TILT_X, 0f).coerceIn(-1f, 1f),
                intent.getFloatExtra(EXTRA_TILT_Y, 0f).coerceIn(-1f, 1f)
            )
        }
    }

    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        updateWidgets(context, manager, ids)
    }

    companion object {
        const val ACTION_WEATHER_UPDATED = "com.bleuvent.nostalgicclock.WEATHER_UPDATED"
        const val ACTION_TILT = "com.bleuvent.nostalgicclock.TILT_WIDGET"
        const val EXTRA_SELECT_LOCATION = "com.bleuvent.nostalgicclock.SELECT_LOCATION"
        private const val EXTRA_TILT_X = "tilt_x"
        private const val EXTRA_TILT_Y = "tilt_y"

        private val animationHandler = Handler(Looper.getMainLooper())

        fun refresh(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(ComponentName(context, NostalgicWidgetProvider::class.java))
            if (ids.isNotEmpty()) updateWidgets(context, manager, ids)
        }

        /*
         * AppWidget/RemoteViews cannot stream raw touch coordinates. The transparent
         * edge hit-zones pass a coarse direction, then this short Camera-distance
         * perspective sequence reproduces the original directional flip.
         */
        private fun animateTilt(context: Context, touchX: Float, touchY: Float) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(ComponentName(context, NostalgicWidgetProvider::class.java))
            if (ids.isEmpty()) return

            val dx = touchX
            val dy = touchY
            val peakX = -dy * 68f
            val peakY = dx * 68f
            val frames = listOf(
                0.18f to 0.96f,
                0.42f to 0.90f,
                0.72f to 0.82f,
                1.00f to 0.74f,
                0.88f to 0.79f,
                0.56f to 0.87f,
                0.24f to 0.95f,
                0.0f to 1.0f
            )
            frames.forEachIndexed { index, (factor, scale) ->
                animationHandler.postDelayed({
                    val update = RemoteViews(context.packageName, R.layout.nostalgic_widget)
                    update.setFloat(R.id.widget_root, "setCameraDistance", 9000f)
                    update.setFloat(R.id.widget_root, "setRotationX", peakX * factor)
                    update.setFloat(R.id.widget_root, "setRotationY", peakY * factor)
                    update.setFloat(R.id.widget_root, "setScaleX", scale)
                    update.setFloat(R.id.widget_root, "setScaleY", scale)
                    manager.partiallyUpdateAppWidget(ids, update)
                }, index * 48L)
            }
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
                views.setFloat(R.id.widget_root, "setRotationX", 0f)
                views.setFloat(R.id.widget_root, "setRotationY", 0f)
                views.setFloat(R.id.widget_root, "setScaleX", 1f)
                views.setFloat(R.id.widget_root, "setScaleY", 1f)
                views.setFloat(R.id.widget_root, "setCameraDistance", 9000f)

                val locationIntent = Intent(context, MainActivity::class.java)
                    .putExtra(EXTRA_SELECT_LOCATION, true)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
                val openLocation = PendingIntent.getActivity(
                    context, 20000 + id, locationIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
                views.setOnClickPendingIntent(R.id.widget_weather_icon, openLocation)

                fun tiltPending(requestCode: Int, x: Float, y: Float): PendingIntent {
                    val action = Intent(context, NostalgicWidgetProvider::class.java)
                        .setAction(ACTION_TILT)
                        .putExtra(EXTRA_TILT_X, x)
                        .putExtra(EXTRA_TILT_Y, y)
                    return PendingIntent.getBroadcast(
                        context, requestCode + id, action,
                        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                    )
                }
                views.setOnClickPendingIntent(R.id.widget_root, tiltPending(10000, 0f, 0f))
                views.setOnClickPendingIntent(R.id.tilt_top, tiltPending(10100, -1f, 0f))
                views.setOnClickPendingIntent(R.id.tilt_bottom, tiltPending(10200, 1f, 0f))
                views.setOnClickPendingIntent(R.id.tilt_left, tiltPending(10300, 0f, -1f))
                views.setOnClickPendingIntent(R.id.tilt_right, tiltPending(10400, 0f, 1f))
                views.setOnClickPendingIntent(R.id.tilt_top_left, tiltPending(10500, -0.7f, -0.7f))
                views.setOnClickPendingIntent(R.id.tilt_top_right, tiltPending(10600, -0.7f, 0.7f))
                views.setOnClickPendingIntent(R.id.tilt_bottom_left, tiltPending(10700, 0.7f, -0.7f))
                views.setOnClickPendingIntent(R.id.tilt_bottom_right, tiltPending(10800, 0.7f, 0.7f))
                manager.updateAppWidget(id, views)
            }
        }
    }
}