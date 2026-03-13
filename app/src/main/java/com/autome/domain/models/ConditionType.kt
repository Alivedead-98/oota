package com.autome.domain.models

/**
 * Defines all supported condition types.
 * Conditions gate action execution after a trigger fires.
 */
enum class ConditionType {
    /** True if the current time falls within a configured range. */
    TIME_IN_RANGE,

    /** True if battery level satisfies a threshold comparison. */
    BATTERY_LEVEL_CHECK,

    /** True if connected (or not connected) to a specific WiFi network. */
    WIFI_CONNECTED,

    /** True if today is one of the selected days of the week. */
    DAY_OF_WEEK,

    /**
     * True if the current weather in a given city matches the expected condition.
     * Requires an OpenWeatherMap API key stored in params.
     */
    WEATHER_CHECK
}
