package com.autome.domain.models

/**
 * A condition is an optional runtime guard that must evaluate to `true`
 * before any of the rule's actions are executed.
 *
 * @param type      The kind of condition.
 * @param params    Freeform key-value parameters interpreted by the
 *                  corresponding [ConditionEvaluator].
 *
 * Common param keys:
 *  TIME_IN_RANGE        -> "startHour", "startMinute", "endHour", "endMinute"
 *  BATTERY_LEVEL_CHECK  -> "threshold" (0-100), "comparison" ("BELOW" | "ABOVE")
 *  WIFI_CONNECTED       -> "ssid" (network name), "mustBeConnected" ("true" | "false")
 */
data class Condition(
    val type: ConditionType,
    val params: Map<String, String> = emptyMap()
)
