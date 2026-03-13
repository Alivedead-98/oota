package com.autome.domain.engine.actions

import android.content.Context
import com.autome.domain.models.Action
import com.autome.domain.models.ActionType

/**
 * Base interface for all action executors.
 *
 * Each implementation handles exactly one [ActionType] and performs the
 * corresponding side effect when invoked.
 *
 * To add a new action type:
 *  1. Add a value to [ActionType].
 *  2. Create a class that implements [ActionExecutor].
 *  3. Register it in [com.autome.di.EngineModule].
 */
interface ActionExecutor {

    /** The action type this executor handles. */
    val actionType: ActionType

    /**
     * Executes the action and returns a human-readable result message.
     *
     * @throws Exception if the action fails; the engine will catch and log it.
     */
    suspend fun execute(action: Action, context: Context): String
}
