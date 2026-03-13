package com.autome.data.database

import androidx.room.*
import com.autome.data.database.entities.RuleEntity
import com.autome.data.database.entities.RuleLogEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface RuleDao {

    // ── Rules ────────────────────────────────────────────────────────────────

    /** All rules ordered by priority (highest first), then newest first. */
    @Query("SELECT * FROM rules ORDER BY priority DESC, createdAt DESC")
    fun observeAllRules(): Flow<List<RuleEntity>>

    @Query("SELECT * FROM rules WHERE isEnabled = 1 ORDER BY priority DESC")
    suspend fun getEnabledRules(): List<RuleEntity>

    @Query("SELECT * FROM rules ORDER BY priority DESC, createdAt DESC")
    suspend fun getAllRules(): List<RuleEntity>

    @Query("SELECT * FROM rules WHERE id = :id")
    suspend fun getRuleById(id: String): RuleEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertRule(rule: RuleEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertRules(rules: List<RuleEntity>)

    @Query("DELETE FROM rules WHERE id = :id")
    suspend fun deleteRuleById(id: String)

    @Query("UPDATE rules SET isEnabled = :enabled WHERE id = :id")
    suspend fun setEnabled(id: String, enabled: Boolean)

    @Query("UPDATE rules SET lastTriggeredAt = :timestamp WHERE id = :id")
    suspend fun updateLastTriggered(id: String, timestamp: Long)

    // ── Logs ─────────────────────────────────────────────────────────────────

    @Query("SELECT * FROM rule_logs ORDER BY timestamp DESC LIMIT 200")
    fun observeRecentLogs(): Flow<List<RuleLogEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLog(log: RuleLogEntity)

    @Query("DELETE FROM rule_logs WHERE timestamp < :before")
    suspend fun purgeLogs(before: Long)

    // ── Performance Stats ─────────────────────────────────────────────────────

    @Query("""
        SELECT
            ruleId,
            ruleName,
            COUNT(*) AS totalRuns,
            SUM(CASE WHEN success = 1 THEN 1 ELSE 0 END) AS successfulRuns,
            AVG(CAST(executionTimeMs AS REAL)) AS avgExecutionTimeMs,
            MIN(executionTimeMs) AS minExecutionTimeMs,
            MAX(executionTimeMs) AS maxExecutionTimeMs,
            MAX(timestamp) AS lastRunAt
        FROM rule_logs
        WHERE executionTimeMs > 0
        GROUP BY ruleId
        ORDER BY totalRuns DESC
    """)
    fun observeExecutionStats(): Flow<List<ExecutionStatsResult>>
}

/** Flat aggregate result from the performance stats query. */
data class ExecutionStatsResult(
    val ruleId: String,
    val ruleName: String,
    val totalRuns: Int,
    val successfulRuns: Int,
    val avgExecutionTimeMs: Double,
    val minExecutionTimeMs: Long,
    val maxExecutionTimeMs: Long,
    val lastRunAt: Long
)
