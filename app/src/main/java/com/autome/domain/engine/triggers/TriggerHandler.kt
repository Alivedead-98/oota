package com.autome.domain.engine.triggers

import android.content.Context
import com.autome.domain.models.Trigger
import com.autome.domain.models.TriggerType

/**
 * Base interface for all trigger handlers.
 *
 * Each implementation is responsible for a single [TriggerType] and decides
 * whether the given [Trigger] is currently "firing" based on real device state.
 *
 * To add a new trigger type:
 *  1. Add a value to [TriggerType].
 *  2. Create a class that implements [TriggerHandler].
 *  3. Register it in [com.autome.di.EngineModule].
 */
interface TriggerHandler {

    /** The trigger type this handler is responsible for. */
    val triggerType: TriggerType

    /**
     * Returns `true` when the [trigger] is currently active / matching.
     * Called on a background thread inside the automation engine.
     *
     * @param trigger  The configured trigger to evaluate.
     * @param context  Android application context (for system services).
     * @param eventParams  Optional event-level params injected by a broadcast
     *                     receiver (e.g. current battery level at the moment
     *                     the BATTERY_CHANGED broadcast fired).
     */
    fun isFiring(
        trigger: Trigger,
        context: Context,
        eventParams: Map<String, String> = emptyMap()
    ): Boolean
}
