package com.autome.domain.models

/**
 * An immutable log entry produced when the engine processes a rule.
 */
data class RuleLog(
    val id: String,
    val ruleId: String,
    val ruleName: String,
    val timestamp: Long,
    val message: String,
    val success: Boolean,
    /** Wall-clock milliseconds the engine spent evaluating this rule. */
    val executionTimeMs: Long = 0
)
