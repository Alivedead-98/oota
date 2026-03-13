package com.autome.domain.engine.triggers

import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import com.autome.domain.models.Trigger
import com.autome.domain.models.TriggerType
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Handles [TriggerType.BATTERY_LEVEL] triggers.
 *
 * Expected params:
 *  "threshold"   – integer 0-100 (required)
 *  "comparison"  – "BELOW" | "ABOVE" (default "BELOW")
 *
 * The current battery level is read from the sticky BATTERY_CHANGED broadcast.
 * Event-level params injected by [TriggerBroadcastReceiver] take priority so
 * that the value is always fresh when the broadcast fires.
 */
@Singleton
class BatteryTriggerHandler @Inject constructor() : TriggerHandler {

    override val triggerType = TriggerType.BATTERY_LEVEL

    override fun isFiring(
        trigger: Trigger,
        context: Context,
        eventParams: Map<String, String>
    ): Boolean {
        val threshold = trigger.params["threshold"]?.toIntOrNull() ?: return false
        val comparison = trigger.params["comparison"] ?: "BELOW"

        val batteryLevel = eventParams["batteryLevel"]?.toIntOrNull()
            ?: getCurrentBatteryLevel(context)
            ?: return false

        return when (comparison.uppercase()) {
            "BELOW" -> batteryLevel <= threshold
            "ABOVE" -> batteryLevel >= threshold
            else    -> false
        }
    }

    private fun getCurrentBatteryLevel(context: Context): Int? {
        val intent = context.registerReceiver(
            null,
            IntentFilter(Intent.ACTION_BATTERY_CHANGED)
        ) ?: return null
        val level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
        val scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, -1)
        if (level == -1 || scale == -1) return null
        return (level * 100 / scale.toFloat()).toInt()
    }
}
