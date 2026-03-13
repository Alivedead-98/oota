package com.autome.domain.repository

import com.autome.domain.models.ExecutionStats
import com.autome.domain.models.Rule
import com.autome.domain.models.RuleLog
import kotlinx.coroutines.flow.Flow

/**
 * Contract for rule persistence.  The data layer implements this;
 * the domain / presentation layers depend only on this interface.
 */
interface RuleRepository {

    /** Reactive stream of all rules, by priority (desc) then newest first. */
    fun observeRules(): Flow<List<Rule>>

    /** Returns only rules that are currently enabled, highest priority first. */
    suspend fun getEnabledRules(): List<Rule>

    /** Returns all rules (for export). */
    suspend fun getAllRules(): List<Rule>

    /** Returns a single rule by its ID, or null if not found. */
    suspend fun getRuleById(id: String): Rule?

    /** Creates a new rule or replaces an existing one with the same ID. */
    suspend fun saveRule(rule: Rule)

    /** Saves multiple rules (used for import). */
    suspend fun saveRules(rules: List<Rule>)

    /** Permanently removes a rule. */
    suspend fun deleteRule(id: String)

    /** Flips the enabled flag without touching any other field. */
    suspend fun setRuleEnabled(id: String, enabled: Boolean)

    /** Records that the rule was triggered at [timestamp]. */
    suspend fun updateLastTriggered(id: String, timestamp: Long)

    // ── Logging ──────────────────────────────────────────────────────────────

    fun observeLogs(): Flow<List<RuleLog>>

    suspend fun addLog(log: RuleLog)

    // ── Performance Stats ─────────────────────────────────────────────────────

    fun observeExecutionStats(): Flow<List<ExecutionStats>>
}
