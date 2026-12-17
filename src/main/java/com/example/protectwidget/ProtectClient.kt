package com.example.protectwidget

import android.util.Log
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

enum class DoorState { OPEN, CLOSED, UNKNOWN }

/**
 * Talks to UniFi Protect through the Site Manager Cloud Connector.
 * Every request is logged with its method and path (never the API key),
 * so startup checks and post-activation checks can be compared in Logcat.
 */
class ProtectClient(private val settings: Settings) {

    private fun base(): String =
        "https://api.ui.com/v1/connector/consoles/" + settings.consoleId +
            "/proxy/protect/integration/v1"

    private fun request(method: String, path: String): String {
        val url = base() + path
        Log.d(TAG, "Request: $method $url")

        val conn = URL(url).openConnection() as HttpURLConnection
        conn.requestMethod = method
        conn.setRequestProperty("X-API-KEY", settings.apiKey)
        conn.setRequestProperty("Accept", "application/json")
        conn.connectTimeout = 10000
        conn.readTimeout = 10000
        try {
            val code = conn.responseCode
            Log.d(TAG, "Response: $method $path -> HTTP $code")
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val body = stream?.bufferedReader()?.use { it.readText() } ?: ""
            if (code !in 200..299) {
                throw ProtectException("HTTP $code: " + body.take(200))
            }
            return body
        } finally {
            conn.disconnect()
        }
    }

    /** Accepts either a bare JSON array or an object with a "data" array. */
    private fun items(body: String): JSONArray {
        val trimmed = body.trim()
        return if (trimmed.startsWith("[")) {
            JSONArray(trimmed)
        } else {
            JSONObject(trimmed).getJSONArray("data")
        }
    }

    /** Reads the contact sensor's isOpened flag. */
    fun doorState(): DoorState {
        val sensors = items(request("GET", "/sensors"))
        for (i in 0 until sensors.length()) {
            val s = sensors.getJSONObject(i)
            if (s.optString("name") == settings.sensorName) {
                if (!s.has("isOpened")) return DoorState.UNKNOWN
                return if (s.getBoolean("isOpened")) DoorState.OPEN else DoorState.CLOSED
            }
        }
        throw ProtectException("Sensor '" + settings.sensorName + "' not found")
    }

    /** Fires a single momentary pulse on the garage relay's first output. */
    fun pulseGarageRelay(pulseMs: Int = 1000) {
        val relays = items(request("GET", "/relays"))
        for (i in 0 until relays.length()) {
            val r = relays.getJSONObject(i)
            if (r.optString("name") == settings.relayName) {
                val outputId = r.getJSONArray("outputs").getJSONObject(0).get("id").toString()
                val path = "/relays/" + r.getString("id") + "/outputs/" + outputId + "/activate"
                val url = base() + path
                Log.d(TAG, "Request: POST $url")

                val conn = URL(url).openConnection() as HttpURLConnection
                conn.requestMethod = "POST"
                conn.doOutput = true
                conn.setRequestProperty("X-API-KEY", settings.apiKey)
                conn.setRequestProperty("Content-Type", "application/json")
                conn.connectTimeout = 10000
                conn.readTimeout = 10000
                try {
                    conn.outputStream.use { it.write("{\"pulseDuration\":$pulseMs}".toByteArray()) }
                    val code = conn.responseCode
                    Log.d(TAG, "Response: POST $path -> HTTP $code")
                    if (code !in 200..299) {
                        throw ProtectException("Activate failed: HTTP $code")
                    }
                } finally {
                    conn.disconnect()
                }
                return
            }
        }
        throw ProtectException("Relay '" + settings.relayName + "' not found")
    }

    companion object {
        private const val TAG = "GarageWidget"
    }
}

class ProtectException(message: String) : Exception(message)