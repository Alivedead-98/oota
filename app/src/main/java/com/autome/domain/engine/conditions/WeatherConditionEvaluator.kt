package com.autome.domain.engine.conditions

import android.content.Context
import android.util.Log
import com.autome.domain.models.Condition
import com.autome.domain.models.ConditionType
import com.google.gson.JsonParser
import java.net.HttpURLConnection
import java.net.URL
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Evaluates [ConditionType.WEATHER_CHECK].
 *
 * Uses the OpenWeatherMap free API (Current Weather endpoint).
 * Sign up at https://openweathermap.org/api to get a free API key.
 *
 * Params:
 *  "city"        – city name, e.g. "London" or "New York" (required)
 *  "weatherMain" – expected weather condition (case-insensitive):
 *                  Clear, Clouds, Rain, Drizzle, Thunderstorm, Snow, Mist, Fog, Haze
 *  "apiKey"      – OpenWeatherMap API key (required)
 *  "negate"      – "true" to invert → "weather is NOT X" (default "false")
 */
@Singleton
class WeatherConditionEvaluator @Inject constructor() : ConditionEvaluator {

    override val conditionType = ConditionType.WEATHER_CHECK

    override fun evaluate(
        condition: Condition,
        context: Context,
        eventParams: Map<String, String>
    ): Boolean {
        val city       = condition.params["city"]?.ifBlank { null } ?: return false
        val expected   = condition.params["weatherMain"]?.ifBlank { null } ?: return false
        val apiKey     = condition.params["apiKey"]?.ifBlank { null } ?: return false
        val negate     = condition.params["negate"]?.toBooleanStrictOrNull() ?: false

        return try {
            val currentMain = fetchWeatherMain(city, apiKey) ?: return false
            val matches = currentMain.equals(expected, ignoreCase = true)
            if (negate) !matches else matches
        } catch (e: Exception) {
            Log.w("WeatherCondition", "Weather fetch failed for city=$city: ${e.message}")
            false
        }
    }

    /**
     * Fetches the "main" weather field from OpenWeatherMap for the given city.
     * Returns null on any error (network, invalid key, unknown city).
     */
    private fun fetchWeatherMain(city: String, apiKey: String): String? {
        val encodedCity = java.net.URLEncoder.encode(city, "UTF-8")
        val urlStr = "https://api.openweathermap.org/data/2.5/weather" +
                "?q=$encodedCity&appid=$apiKey"

        val conn = URL(urlStr).openConnection() as HttpURLConnection
        conn.connectTimeout = 5_000
        conn.readTimeout    = 5_000
        conn.requestMethod  = "GET"

        return try {
            if (conn.responseCode != 200) return null
            val body = conn.inputStream.bufferedReader().readText()
            val root = JsonParser.parseString(body).asJsonObject
            val weatherArray = root.getAsJsonArray("weather")
            if (weatherArray.size() == 0) return null
            weatherArray[0].asJsonObject.get("main").asString
        } finally {
            conn.disconnect()
        }
    }
}
