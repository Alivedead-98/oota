package com.autome.domain.engine.actions

import android.content.Context
import android.util.Log
import com.autome.domain.models.Action
import com.autome.domain.models.ActionType
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Executes [ActionType.LOG_EVENT].
 *
 * Writes a tagged log entry to Android Logcat and returns the message so the
 * caller (RuleEngine) can persist it in the in-app log.
 *
 * Params:
 *  "tag"     – log tag (default "AutoME")
 *  "message" – log body (required)
 */
@Singleton
class LogActionExecutor @Inject constructor() : ActionExecutor {

    override val actionType = ActionType.LOG_EVENT

    override suspend fun execute(action: Action, context: Context): String {
        val tag     = action.params["tag"]     ?: "AutoME"
        val message = action.params["message"] ?: return "Missing 'message' param"
        Log.i(tag, message)
        return "Logged [$tag]: $message"
    }
}
