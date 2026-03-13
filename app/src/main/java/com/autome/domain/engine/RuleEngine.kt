package com.autome.domain.engine

import android.content.Context
import android.util.Log
import com.autome.domain.engine.actions.ActionExecutor
import com.autome.domain.engine.conditions.ConditionEvaluator
import com.autome.domain.engine.triggers.TriggerHandler
import com.autome.domain.models.ActionType
import com.autome.domain.models.Rule
import com.autome.domain.models.RuleLog
import com.autome.domain.models.TriggerType
import com.autome.domain.repository.RuleRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

/**
 * The central automation engine.
 *
 * Priority system
 * ───────────────
 * Rules are already sorted by priority DESC from the DAO. Within a single
 * evaluation pass the engine tracks "exclusive action slots" — action types
 * that should only execute for one rule per pass (e.g. [ActionType.CHANGE_RINGER_MODE]).
 * The first (highest-priority) rule that fires claims the slot; lower-priority
 * rules that would conflict are skipped and logged.
 *
 * Performance monitoring
 * ──────────────────────
 * Every completed evaluation records wall-clock duration in [RuleLog.executionTimeMs]
 * so that the Stats tab can surface slow or frequently-firing rules.
 *
 * Extensibility
 * ─────────────
 * Add new trigger / condition / action types in [com.autome.di.EngineModule].
 * Add new exclusive action types to [EXCLUSIVE_ACTION_TYPES].
 */
@Singleton
class RuleEngine @Inject constructor(
    @ApplicationContext private val context: Context,
    private val repository: RuleRepository,
    triggerHandlers: Set<@JvmSuppressWildcards TriggerHandler>,
    conditionEvaluators: Set<@JvmSuppressWildcards ConditionEvaluator>,
    actionExecutors: Set<@JvmSuppressWildcards ActionExecutor>
) {
    private val triggerMap   = triggerHandlers.associateBy { it.triggerType }
    private val conditionMap = conditionEvaluators.associateBy { it.conditionType }
    private val actionMap    = actionExecutors.associateBy { it.actionType }

    /**
     * Action types where only one rule's action should win per evaluation pass.
     * The highest-priority rule that fires claims the slot; others are skipped.
     */
    private val EXCLUSIVE_ACTION_TYPES = setOf(ActionType.CHANGE_RINGER_MODE)

    suspend fun evaluate(
        triggerFilter: TriggerType? = null,
        eventParams: Map<String, String> = emptyMap()
    ) {
        // Rules arrive pre-sorted by priority DESC from the DAO
        val rules = repository.getEnabledRules()
        val candidates = if (triggerFilter != null) {
            rules.filter { it.trigger.type == triggerFilter }
        } else {
            rules
        }

        // Track which exclusive action slots have been claimed this cycle
        val claimedSlots = mutableSetOf<ActionType>()

        for (rule in candidates) {
            processRule(rule, eventParams, claimedSlots)
        }
    }

    private suspend fun processRule(
        rule: Rule,
        eventParams: Map<String, String>,
        claimedSlots: MutableSet<ActionType>
    ) {
        val startMs = System.currentTimeMillis()
        try {
            // 1. Evaluate trigger
            val handler = triggerMap[rule.trigger.type]
            if (handler == null) {
                log(rule, "No handler for trigger ${rule.trigger.type}", success = false, execMs = elapsed(startMs))
                return
            }
            if (!handler.isFiring(rule.trigger, context, eventParams)) return

            // 2. Evaluate all conditions (AND semantics)
            for (condition in rule.conditions) {
                val evaluator = conditionMap[condition.type]
                if (evaluator == null) {
                    log(rule, "No evaluator for condition ${condition.type}", success = false, execMs = elapsed(startMs))
                    return
                }
                if (!evaluator.evaluate(condition, context, eventParams)) {
                    log(rule, "Condition ${condition.type} not met – skipping", success = false, execMs = elapsed(startMs))
                    return
                }
            }

            // 3. Execute actions — respect exclusive slots
            val results = mutableListOf<String>()
            for (action in rule.actions) {
                val isExclusive = action.type in EXCLUSIVE_ACTION_TYPES
                if (isExclusive && action.type in claimedSlots) {
                    results += "[SKIPPED – higher-priority rule already claimed ${action.type}]"
                    continue
                }
                val executor = actionMap[action.type]
                if (executor == null) {
                    results += "No executor for action ${action.type}"
                    continue
                }
                results += executor.execute(action, context)
                if (isExclusive) claimedSlots.add(action.type)
            }

            val execMs = elapsed(startMs)
            val summary = results.joinToString("; ")
            repository.updateLastTriggered(rule.id, System.currentTimeMillis())
            log(rule, "Executed in ${execMs}ms: $summary", success = true, execMs = execMs)

        } catch (e: Exception) {
            Log.e(TAG, "Error processing rule '${rule.name}'", e)
            log(rule, "Error: ${e.message}", success = false, execMs = elapsed(startMs))
        }
    }

    private suspend fun log(rule: Rule, message: String, success: Boolean, execMs: Long) {
        repository.addLog(
            RuleLog(
                id              = UUID.randomUUID().toString(),
                ruleId          = rule.id,
                ruleName        = rule.name,
                timestamp       = System.currentTimeMillis(),
                message         = message,
                success         = success,
                executionTimeMs = execMs
            )
        )
    }

    private fun elapsed(startMs: Long) = System.currentTimeMillis() - startMs

    companion object {
        private const val TAG = "RuleEngine"
    }
}
