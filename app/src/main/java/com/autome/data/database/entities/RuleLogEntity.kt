package com.autome.data.database.entities

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Room entity that stores engine execution log entries.
 */
@Entity(tableName = "rule_logs")
data class RuleLogEntity(
    @PrimaryKey val id: String,
    val ruleId: String,
    val ruleName: String,
    val timestamp: Long,
    val message: String,
    val success: Boolean,
    val executionTimeMs: Long = 0
)
