package com.autome.domain.models

/**
 * Defines all supported trigger types.
 * Add new entries here to extend the trigger system.
 */
enum class TriggerType {
    /** Fires at a specific time of day or on a recurring schedule. */
    TIME,

    /** Fires when battery level crosses a configured threshold. */
    BATTERY_LEVEL,

    /** Fires when WiFi connects/disconnects from a specific network. */
    WIFI_STATE
}
