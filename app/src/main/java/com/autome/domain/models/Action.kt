package com.autome.domain.models

/**
 * An action is a concrete operation that executes when a rule's trigger fires
 * and all conditions pass.
 *
 * @param type      The kind of action.
 * @param params    Freeform key-value parameters interpreted by the
 *                  corresponding [ActionExecutor].
 *
 * Common param keys:
 *  SEND_NOTIFICATION  -> "title", "message"
 *  LOG_EVENT          -> "tag", "message"
 *  CHANGE_RINGER_MODE -> "mode" ("NORMAL" | "SILENT" | "VIBRATE")
 */
data class Action(
    val type: ActionType,
    val params: Map<String, String> = emptyMap()
)
