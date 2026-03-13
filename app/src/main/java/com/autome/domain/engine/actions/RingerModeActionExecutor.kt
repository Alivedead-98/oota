package com.autome.domain.engine.actions

import android.content.Context
import android.media.AudioManager
import com.autome.domain.models.Action
import com.autome.domain.models.ActionType
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Executes [ActionType.CHANGE_RINGER_MODE].
 *
 * Params:
 *  "mode" – "NORMAL" | "SILENT" | "VIBRATE" (required)
 *
 * Note: On Android 6+ the app must hold DND (Do Not Disturb) override
 * permission to switch to SILENT. The app prompts for this permission
 * in the UI before allowing a SILENT action to be saved.
 */
@Singleton
class RingerModeActionExecutor @Inject constructor() : ActionExecutor {

    override val actionType = ActionType.CHANGE_RINGER_MODE

    override suspend fun execute(action: Action, context: Context): String {
        val mode = action.params["mode"]?.uppercase() ?: return "Missing 'mode' param"
        val am = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager

        val ringerMode = when (mode) {
            "NORMAL"  -> AudioManager.RINGER_MODE_NORMAL
            "SILENT"  -> AudioManager.RINGER_MODE_SILENT
            "VIBRATE" -> AudioManager.RINGER_MODE_VIBRATE
            else      -> return "Unknown ringer mode: $mode"
        }

        am.ringerMode = ringerMode
        return "Ringer mode changed to $mode"
    }
}
