package com.autome.domain.engine.conditions

import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import com.autome.domain.models.Condition
import com.autome.domain.models.ConditionType
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Evaluates [ConditionType.BATTERY_LEVEL_CHECK].
 *
 * Params:
 *  "threshold"  – 0-100
 *  "comparison" – "BELOW" | "ABOVE" (default "BELOW")
 */
@Singleton
class BatteryLevelConditionEvaluator @Inject constructor() : ConditionEvaluator {

    override val conditionType = ConditionType.BATTERY_LEVEL_CHECK

    override fun evaluate(
        condition: Condition,
        context: Context,
        eventParams: Map<String, String>
    ): Boolean {
        val threshold = condition.params["threshold"]?.toIntOrNull() ?: return false
        val comparison = condition.params["comparison"] ?: "BELOW"

        val level = eventParams["batteryLevel"]?.toIntOrNull()
            ?: getBatteryLevel(context)
            ?: return false

        return when (comparison.uppercase()) {
            "BELOW" -> level <= threshold
            "ABOVE" -> level >= threshold
            else    -> false
        }
    }

    private fun getBatteryLevel(context: Context): Int? {
        val intent = context.registerReceiver(
            null, IntentFilter(Intent.ACTION_BATTERY_CHANGED)
        ) ?: return null
        val level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
        val scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, -1)
        if (level == -1 || scale == -1) return null
        return (level * 100 / scale.toFloat()).toInt()
    }
}
