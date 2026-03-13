package com.autome.domain.engine.conditions

import android.content.Context
import com.autome.domain.models.Condition
import com.autome.domain.models.ConditionType

/**
 * Base interface for runtime condition evaluators.
 *
 * To add a new condition type:
 *  1. Add a value to [ConditionType].
 *  2. Create a class that implements [ConditionEvaluator].
 *  3. Register it in [com.autome.di.EngineModule].
 */
interface ConditionEvaluator {

    /** The condition type this evaluator handles. */
    val conditionType: ConditionType

    /**
     * Evaluates the condition against the current device state.
     *
     * @return `true` if the condition is satisfied; `false` otherwise.
     */
    fun evaluate(
        condition: Condition,
        context: Context,
        eventParams: Map<String, String> = emptyMap()
    ): Boolean
}
