package com.autome.domain.models

/**
 * A trigger defines *when* a rule should be considered for execution.
 *
 * @param type      The kind of trigger.
 * @param params    Freeform key-value parameters interpreted by the
 *                  corresponding [TriggerHandler].
 *
 * Common param keys:
 *  TIME          -> "hour" (0-23), "minute" (0-59), "repeatDays" ("MON,WED,FRI" or "DAILY")
 *  BATTERY_LEVEL -> "threshold" (0-100), "comparison" ("BELOW" | "ABOVE")
 *  WIFI_STATE    -> "ssid" (network name), "event" ("CONNECTED" | "DISCONNECTED")
 */
data class Trigger(
    val type: TriggerType,
    val params: Map<String, String> = emptyMap()
)
