package com.example.protectwidget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.util.TypedValue
import android.widget.RemoteViews

class GarageWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(context: Context, mgr: AppWidgetManager, ids: IntArray) {
        refreshAll(context)
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        when (intent.action) {
            ACTION_ACTIVATE -> activate(context)
            ACTION_REFRESH -> refreshAll(context)
        }
    }

    private fun activate(context: Context) {
        setStatusText(context, "Sending...")
        Thread {
            val settings = Settings(context)
            val msg = try {
                ProtectClient(settings).pulseGarageRelay(1000)
                "Command sent"
            } catch (e: Exception) {
                Log.e(TAG, "Relay pulse failed", e)
                "Error: ${e.message}"
            }
            Handler(Looper.getMainLooper()).post { setStatusText(context, msg) }

            // Let the door start moving, then keep checking until the sensor gives a real answer.
            Thread.sleep(10000)
            val (state, error) = checkUntilKnown(settings) { status ->
                Handler(Looper.getMainLooper()).post { setStatusText(context, status) }
            }
            Handler(Looper.getMainLooper()).post { pushState(context, state, error) }
        }.start()
    }

    private fun refreshAll(context: Context) {
        Thread {
            val settings = Settings(context)
            val (state, error) = if (settings.isConfigured) {
                checkUntilKnown(settings) { }
            } else {
                null to "Not configured"
            }
            Handler(Looper.getMainLooper()).post { pushState(context, state, error) }
        }.start()
    }

    /**
     * Re-reads the sensor until it returns OPEN or CLOSED, up to [MAX_ATTEMPTS] times.
     * Returns the door state, or null plus the last error message if every attempt failed.
     */
    private fun checkUntilKnown(
        settings: Settings,
        onRetry: (String) -> Unit
    ): Pair<DoorState?, String?> {
        var lastError = "No response"
        for (attempt in 1..MAX_ATTEMPTS) {
            try {
                val s = ProtectClient(settings).doorState()
                if (s != DoorState.UNKNOWN) return s to null
                lastError = "Sensor reported UNKNOWN"
                Log.w(TAG, "Sensor returned UNKNOWN (attempt $attempt of $MAX_ATTEMPTS)")
            } catch (e: Exception) {
                lastError = "${e.javaClass.simpleName}: ${e.message}"
                Log.w(TAG, "Sensor read failed (attempt $attempt of $MAX_ATTEMPTS): $lastError")
            }
            if (attempt < MAX_ATTEMPTS) {
                onRetry("Checking... ($attempt)")
                Thread.sleep(RETRY_DELAY_MS)
            }
        }
        return null to lastError
    }

    private fun setStatusText(context: Context, text: String) {
        val mgr = AppWidgetManager.getInstance(context)
        val ids = mgr.getAppWidgetIds(ComponentName(context, GarageWidgetProvider::class.java))
        ids.forEach { id ->
            val views = RemoteViews(context.packageName, R.layout.widget_garage)
            views.setTextViewText(R.id.widget_status, text)
            views.setTextColor(R.id.widget_status, Color.parseColor("#9AA0A6"))
            views.setTextViewTextSize(R.id.widget_status, TypedValue.COMPLEX_UNIT_SP, 15f)
            views.setOnClickPendingIntent(R.id.widget_activate, broadcast(context, ACTION_ACTIVATE))
            mgr.updateAppWidget(id, views)
        }
    }

    private fun pushState(context: Context, state: DoorState?, error: String?) {
        val mgr = AppWidgetManager.getInstance(context)
        val ids = mgr.getAppWidgetIds(ComponentName(context, GarageWidgetProvider::class.java))
        ids.forEach { render(context, mgr, it, state, error) }
    }

    private fun render(
        context: Context,
        mgr: AppWidgetManager,
        id: Int,
        state: DoorState?,
        error: String?
    ) {
        val views = RemoteViews(context.packageName, R.layout.widget_garage)

        // When the sensor check failed, show the error on the widget so it can be read on the home screen.
        val showError = state == null && error != null
        val label = when {
            state == DoorState.CLOSED -> "Closed"
            state == DoorState.OPEN -> "Open"
            showError -> "Error: ${error!!.take(60)}"
            else -> "Unknown"
        }
        val color = when {
            state == DoorState.CLOSED -> Color.parseColor("#34A853")
            state == DoorState.OPEN -> Color.parseColor("#EA4335")
            showError -> Color.parseColor("#EA4335")
            else -> Color.parseColor("#9AA0A6")
        }
        views.setTextViewText(R.id.widget_status, label)
        views.setTextColor(R.id.widget_status, color)
        views.setTextViewTextSize(
            R.id.widget_status,
            TypedValue.COMPLEX_UNIT_SP,
            if (showError) 11f else 15f
        )

        // Open door -> "Close" with a down arrow. Closed door -> "Open" with an up arrow.
        if (state == DoorState.OPEN) {
            views.setImageViewResource(R.id.widget_button_icon, R.drawable.ic_close)
            views.setTextViewText(R.id.widget_button_label, "Close")
        } else {
            views.setImageViewResource(R.id.widget_button_icon, R.drawable.ic_open)
            views.setTextViewText(R.id.widget_button_label, "Open")
        }

        views.setOnClickPendingIntent(R.id.widget_activate, broadcast(context, ACTION_ACTIVATE))
        mgr.updateAppWidget(id, views)
    }

    private fun broadcast(context: Context, action: String): PendingIntent =
        PendingIntent.getBroadcast(
            context,
            action.hashCode(),
            Intent(context, GarageWidgetProvider::class.java).setAction(action),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

    companion object {
        const val ACTION_ACTIVATE = "com.example.protectwidget.ACTIVATE"
        const val ACTION_REFRESH = "com.example.protectwidget.REFRESH"
        private const val TAG = "GarageWidget"
        private const val MAX_ATTEMPTS = 6
        private const val RETRY_DELAY_MS = 3000L
    }
}