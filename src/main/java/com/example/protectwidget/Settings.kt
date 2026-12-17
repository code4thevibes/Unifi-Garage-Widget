package com.example.protectwidget

import android.content.Context
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey

/** Credentials live in encrypted storage on the device. Never hard-code the API key. */
class Settings(context: Context) {
    private val prefs = EncryptedSharedPreferences.create(
        context,
        "garage_secure_prefs",
        MasterKey.Builder(context).setKeyScheme(MasterKey.KeyScheme.AES256_GCM).build(),
        EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
        EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
    )

    var apiKey: String
        get() = prefs.getString("api_key", "") ?: ""
        set(v) = prefs.edit().putString("api_key", v.trim()).apply()

    var consoleId: String
        get() = prefs.getString("console_id", "") ?: ""
        set(v) = prefs.edit().putString("console_id", v.trim()).apply()

    var relayName: String
        get() = prefs.getString("relay_name", "Garage Door") ?: "Garage Door"
        set(v) = prefs.edit().putString("relay_name", v.trim()).apply()

    var sensorName: String
        get() = prefs.getString("sensor_name", "Garage Door Sensor") ?: "Garage Door Sensor"
        set(v) = prefs.edit().putString("sensor_name", v.trim()).apply()

    val isConfigured: Boolean get() = apiKey.isNotEmpty() && consoleId.isNotEmpty()
}
