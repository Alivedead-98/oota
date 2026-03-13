package com.autome.domain.models

/**
 * Represents a detected conflict between two enabled rules.
 *
 * A conflict exists when both rules share the same [TriggerType] and have
 * at least one exclusive action (e.g. CHANGE_RINGER_MODE) with incompatible
 * parameters — meaning only one rule's action can meaningfully take effect.
 */
data class RuleConflict(
    val ruleAId: String,
    val ruleAName: String,
    val ruleBId: String,
    val ruleBName: String,
    /** Human-readable explanation of the conflict and how priority resolves it. */
    val description: String
)
