package com.autome.domain.models

/**
 * Defines all supported action types.
 * Actions are modular and can be reused across multiple rules.
 */
enum class ActionType {
    /** Send a local push notification with a configurable title and message. */
    SEND_NOTIFICATION,

    /** Write a timestamped entry to the in-app event log. */
    LOG_EVENT,

    /** Change device ringer mode (Normal / Silent / Vibrate). */
    CHANGE_RINGER_MODE
}
