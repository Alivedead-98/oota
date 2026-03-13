package com.autome.data.mappers

import com.autome.data.database.ExecutionStatsResult
import com.autome.data.database.entities.RuleEntity
import com.autome.data.database.entities.RuleLogEntity
import com.autome.domain.models.*
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken

/**
 * Maps between Room entities and domain models.
 * Gson is used for JSON ↔ object conversion of polymorphic sub-fields.
 */
class RuleMapper(private val gson: Gson) {

    fun toDomain(entity: RuleEntity): Rule = Rule(
        id = entity.id,
        name = entity.name,
        description = entity.description,
        isEnabled = entity.isEnabled,
        trigger = gson.fromJson(entity.triggerJson, Trigger::class.java),
        conditions = gson.fromJson(
            entity.conditionsJson,
            object : TypeToken<List<Condition>>() {}.type
        ),
        actions = gson.fromJson(
            entity.actionsJson,
            object : TypeToken<List<Action>>() {}.type
        ),
        priority = entity.priority,
        createdAt = entity.createdAt,
        lastTriggeredAt = entity.lastTriggeredAt
    )

    fun toEntity(rule: Rule): RuleEntity = RuleEntity(
        id = rule.id,
        name = rule.name,
        description = rule.description,
        isEnabled = rule.isEnabled,
        triggerJson = gson.toJson(rule.trigger),
        conditionsJson = gson.toJson(rule.conditions),
        actionsJson = gson.toJson(rule.actions),
        priority = rule.priority,
        createdAt = rule.createdAt,
        lastTriggeredAt = rule.lastTriggeredAt
    )

    fun logToDomain(entity: RuleLogEntity): RuleLog = RuleLog(
        id = entity.id,
        ruleId = entity.ruleId,
        ruleName = entity.ruleName,
        timestamp = entity.timestamp,
        message = entity.message,
        success = entity.success,
        executionTimeMs = entity.executionTimeMs
    )

    fun logToEntity(log: RuleLog): RuleLogEntity = RuleLogEntity(
        id = log.id,
        ruleId = log.ruleId,
        ruleName = log.ruleName,
        timestamp = log.timestamp,
        message = log.message,
        success = log.success,
        executionTimeMs = log.executionTimeMs
    )

    fun statsToDomain(result: ExecutionStatsResult): ExecutionStats = ExecutionStats(
        ruleId = result.ruleId,
        ruleName = result.ruleName,
        totalRuns = result.totalRuns,
        successfulRuns = result.successfulRuns,
        avgExecutionTimeMs = result.avgExecutionTimeMs,
        minExecutionTimeMs = result.minExecutionTimeMs,
        maxExecutionTimeMs = result.maxExecutionTimeMs,
        lastRunAt = result.lastRunAt
    )
}
