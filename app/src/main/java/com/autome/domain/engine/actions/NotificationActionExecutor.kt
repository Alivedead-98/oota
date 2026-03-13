package com.autome.domain.engine.actions

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import androidx.core.app.NotificationCompat
import com.autome.domain.models.Action
import com.autome.domain.models.ActionType
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Executes [ActionType.SEND_NOTIFICATION].
 *
 * Params:
 *  "title"   – notification title (default "AutoME")
 *  "message" – notification body (required)
 */
@Singleton
class NotificationActionExecutor @Inject constructor() : ActionExecutor {

    override val actionType = ActionType.SEND_NOTIFICATION

    override suspend fun execute(action: Action, context: Context): String {
        val title   = action.params["title"]   ?: "AutoME"
        val message = action.params["message"] ?: return "Missing 'message' param"

        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        // Ensure channel exists
        if (nm.getNotificationChannel(CHANNEL_ID) == null) {
            nm.createNotificationChannel(
                NotificationChannel(
                    CHANNEL_ID,
                    "AutoME Automation",
                    NotificationManager.IMPORTANCE_DEFAULT
                )
            )
        }

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle(title)
            .setContentText(message)
            .setAutoCancel(true)
            .build()

        nm.notify(System.currentTimeMillis().toInt(), notification)
        return "Notification sent: \"$title\" – $message"
    }

    companion object {
        const val CHANNEL_ID = "autome_notifications"
    }
}
