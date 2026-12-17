package com.example.protectwidget

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.view.View
import android.widget.FrameLayout
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity

class MainActivity : AppCompatActivity() {

    private lateinit var settings: Settings
    private lateinit var statusDot: View
    private lateinit var statusText: TextView
    private lateinit var errorText: TextView
    private lateinit var actionButton: FrameLayout
    private lateinit var actionIcon: ImageView
    private lateinit var actionLabel: TextView
    private var busy = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        settings = Settings(this)

        // First launch: go straight to setup until the app is configured.
        if (!settings.isConfigured) {
            startActivity(Intent(this, SettingsActivity::class.java))
            finish()
            return
        }

        setContentView(R.layout.activity_main)
        statusDot = findViewById(R.id.status_dot)
        statusText = findViewById(R.id.status_text)
        errorText = findViewById(R.id.error_text)
        actionButton = findViewById(R.id.action_button)
        actionIcon = findViewById(R.id.action_icon)
        actionLabel = findViewById(R.id.action_label)

        findViewById<ImageButton>(R.id.btn_settings).setOnClickListener {
            startActivity(Intent(this, SettingsActivity::class.java))
        }
        actionButton.setOnClickListener { onActionTapped() }
    }

    override fun onResume() {
        super.onResume()
        // Guard: onCreate may have redirected to setup and finished this screen.
        if (::actionButton.isInitialized && settings.isConfigured) {
            refreshStatus()
        }
    }

    private fun refreshStatus() {
        if (busy) return
        setBusy(true, "Checking...")
        Thread {
            val (state, error) = pollDoor {}
            runOnUiThread {
                setBusy(false)
                render(state, error)
            }
        }.start()
    }

    private fun onActionTapped() {
        if (busy) return
        setBusy(true, "Sending...")
        Thread {
            try {
                ProtectClient(settings).pulseGarageRelay(1000)
            } catch (e: Exception) {
                runOnUiThread {
                    setBusy(false)
                    render(null, "Command failed: " + e.message)
                }
                return@Thread
            }

            // Give the door time to move, then read the sensor.
            Thread.sleep(10000)
            val (state, error) = pollDoor { msg ->
                runOnUiThread { statusText.text = msg }
            }
            runOnUiThread {
                setBusy(false)
                render(state, error)
            }
        }.start()
    }

    /** Re-reads the sensor until it returns OPEN or CLOSED, up to six attempts. */
    private fun pollDoor(onRetry: (String) -> Unit): Pair<DoorState?, String?> {
        var lastError: String? = "No response"
        for (attempt in 1..MAX_ATTEMPTS) {
            try {
                val s = ProtectClient(settings).doorState()
                if (s != DoorState.UNKNOWN) return Pair(s, null)
                lastError = "Sensor reported UNKNOWN"
            } catch (e: Exception) {
                lastError = e.javaClass.simpleName + ": " + e.message
            }
            if (attempt < MAX_ATTEMPTS) {
                onRetry("Checking... ($attempt)")
                Thread.sleep(RETRY_DELAY_MS)
            }
        }
        return Pair(null, lastError)
    }

    private fun setBusy(isBusy: Boolean, message: String? = null) {
        busy = isBusy
        actionButton.isEnabled = !isBusy
        actionButton.alpha = if (isBusy) 0.5f else 1f
        if (message != null) statusText.text = message
    }

    private fun render(state: DoorState?, error: String?) {
        val (label, color) = when (state) {
            DoorState.OPEN -> Pair("Open", Color.parseColor("#EA4335"))
            DoorState.CLOSED -> Pair("Closed", Color.parseColor("#34A853"))
            else -> Pair("Unknown", Color.parseColor("#9AA0A6"))
        }
        statusText.text = label
        statusDot.background.mutate().setTint(color)

        errorText.text = error ?: ""
        errorText.visibility = if (error != null) View.VISIBLE else View.GONE

        // Open door -> "Close" with a down arrow. Closed door -> "Open" with an up arrow.
        if (state == DoorState.OPEN) {
            actionIcon.setImageResource(R.drawable.ic_close)
            actionLabel.text = "Close Garage Door"
        } else {
            actionIcon.setImageResource(R.drawable.ic_open)
            actionLabel.text = "Open Garage Door"
        }
    }

    companion object {
        private const val MAX_ATTEMPTS = 6
        private const val RETRY_DELAY_MS = 3000L
    }
}