package com.example.protectwidget

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.os.PowerManager
import android.provider.Settings as SystemSettings
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity

class SettingsActivity : AppCompatActivity() {

    private lateinit var settings: Settings
    private lateinit var apiKey: EditText
    private lateinit var consoleId: EditText
    private lateinit var relayName: EditText
    private lateinit var sensorName: EditText
    private lateinit var batteryStatus: TextView
    private lateinit var backButton: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_settings)
        settings = Settings(this)

        apiKey = findViewById(R.id.input_api_key)
        consoleId = findViewById(R.id.input_console_id)
        relayName = findViewById(R.id.input_relay_name)
        sensorName = findViewById(R.id.input_sensor_name)
        batteryStatus = findViewById(R.id.battery_status)
        backButton = findViewById(R.id.btn_back)

        apiKey.setText(settings.apiKey)
        consoleId.setText(settings.consoleId)
        relayName.setText(settings.relayName)
        sensorName.setText(settings.sensorName)

        // Back is only offered once setup is complete, so first launch must be saved.
        backButton.visibility = if (settings.isConfigured) View.VISIBLE else View.GONE
        backButton.setOnClickListener { finish() }

        findViewById<Button>(R.id.btn_save).setOnClickListener { save() }
        findViewById<Button>(R.id.btn_battery).setOnClickListener { requestUnrestricted() }
    }

    override fun onResume() {
        super.onResume()
        updateBatteryStatus()

        // Ask once on first launch. After that, use the button on this screen.
        if (!isUnrestricted() && !prefs().getBoolean(KEY_BATTERY_ASKED, false)) {
            prefs().edit().putBoolean(KEY_BATTERY_ASKED, true).apply()
            AlertDialog.Builder(this)
                .setTitle("Allow background activity")
                .setMessage(
                    "The widget needs to run in the background to check the garage door after you tap ACTIVATE. " +
                        "On the next screen, choose Allow or Unrestricted for Garage Door."
                )
                .setPositiveButton("Continue") { _, _ -> requestUnrestricted() }
                .setNegativeButton("Not now", null)
                .show()
        }
    }

    private fun save() {
        if (apiKey.text.toString().isBlank() || consoleId.text.toString().isBlank()) {
            Toast.makeText(this, "API key and console ID are required", Toast.LENGTH_LONG).show()
            return
        }
        settings.apiKey = apiKey.text.toString()
        settings.consoleId = consoleId.text.toString()
        settings.relayName = relayName.text.toString()
        settings.sensorName = sensorName.text.toString()

        // Return to the main screen, reusing it if it's already open.
        startActivity(
            Intent(this, MainActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        )
        finish()
    }

    private fun isUnrestricted(): Boolean {
        val pm = getSystemService(POWER_SERVICE) as PowerManager
        return pm.isIgnoringBatteryOptimizations(packageName)
    }

    private fun updateBatteryStatus() {
        batteryStatus.text = if (isUnrestricted()) {
            "Battery: Unrestricted"
        } else {
            "Battery: Optimized (background checks may fail)"
        }
    }

    private fun requestUnrestricted() {
        val intent = Intent(SystemSettings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS)
            .setData(Uri.parse("package:$packageName"))
        try {
            startActivity(intent)
        } catch (e: Exception) {
            startActivity(Intent(SystemSettings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS))
        }
    }

    private fun prefs() = getSharedPreferences("app_prefs", MODE_PRIVATE)

    companion object {
        private const val KEY_BATTERY_ASKED = "battery_asked"
    }
}