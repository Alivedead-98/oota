package com.autome.domain.engine

import com.autome.domain.models.ActionType
import com.autome.domain.models.Rule
import com.autome.domain.models.RuleConflict
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Detects conflicts between enabled automation rules.
 *
 * Two rules conflict when:
 *  1. Both are enabled and share the same [TriggerType] — they can fire simultaneously.
 *  2. At least one "exclusive" action type appears in both rules with incompatible
 *     parameters (e.g. CHANGE_RINGER_MODE set to different modes).
 *
 * The engine resolves conflicts at runtime via the priority system.
 * This detector surfaces them early so users can adjust rules before they fire.
 */
@Singleton
class ConflictDetector @Inject constructor() {

    /**
     * Scans [rules] for all pairwise conflicts.
     * Only enabled rules are considered — a disabled rule cannot fire.
     */
    fun detectAll(rules: List<Rule>): List<RuleConflict> {
        val enabled = rules.filter { it.isEnabled }
        val conflicts = mutableListOf<RuleConflict>()
        for (i in enabled.indices) {
            for (j in i + 1 until enabled.size) {
                checkPair(enabled[i], enabled[j])?.let { conflicts.add(it) }
            }
        }
        return conflicts
    }

    /**
     * Returns conflicts specifically involving [rule] against the rest of [allRules].
     * Used by the editor to warn before saving.
     */
    fun detectForRule(rule: Rule, allRules: List<Rule>): List<RuleConflict> {
        if (!rule.isEnabled) return emptyList()
        return allRules
            .filter { it.isEnabled && it.id != rule.id }
            .mapNotNull { checkPair(rule, it) }
    }

    private fun checkPair(a: Rule, b: Rule): RuleConflict? {
        // Conflict only possible when the same trigger can fire both
        if (a.trigger.type != b.trigger.type) return null

        // Check each exclusive action type for incompatible params
        for (actionType in EXCLUSIVE_ACTION_TYPES) {
            val aAction = a.actions.firstOrNull { it.type == actionType } ?: continue
            val bAction = b.actions.firstOrNull { it.type == actionType } ?: continue

            val aKey = conflictKey(aAction.params)
            val bKey = conflictKey(bAction.params)

            if (aKey != null && bKey != null && aKey != bKey) {
                val winner = if (a.priority >= b.priority) a else b
                return RuleConflict(
                    ruleAId   = a.id,
                    ruleAName = a.name,
                    ruleBId   = b.id,
                    ruleBName = b.name,
                    description = buildDescription(a, b, actionType, aKey, bKey, winner)
                )
            }
        }
        return null
    }

    private fun conflictKey(params: Map<String, String>): String? =
        params["mode"]  // CHANGE_RINGER_MODE param

    private fun buildDescription(
        a: Rule, b: Rule,
        actionType: ActionType,
        aValue: String, bValue: String,
        winner: Rule
    ) = "\"${a.name}\" and \"${b.name}\" both trigger on ${a.trigger.type.name.replace("_", " ")} " +
        "and set $actionType to different values ($aValue vs $bValue). " +
        "\"${winner.name}\" (priority ${winner.priority}) will win."

    companion object {
        /** Action types where only one rule per evaluation pass should succeed. */
        private val EXCLUSIVE_ACTION_TYPES = setOf(ActionType.CHANGE_RINGER_MODE)
    }
}
