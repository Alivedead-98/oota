package com.autome.domain.models

/**
 * Aggregated performance statistics for a single rule, computed from its
 * execution log entries.
 */
data class ExecutionStats(
    val ruleId: String,
    val ruleName: String,
    val totalRuns: Int,
    val successfulRuns: Int,
    val avgExecutionTimeMs: Double,
    val minExecutionTimeMs: Long,
    val maxExecutionTimeMs: Long,
    val lastRunAt: Long
) {
    val failedRuns: Int get() = totalRuns - successfulRuns
    val successRate: Float get() = if (totalRuns == 0) 0f else successfulRuns / totalRuns.toFloat()
}
