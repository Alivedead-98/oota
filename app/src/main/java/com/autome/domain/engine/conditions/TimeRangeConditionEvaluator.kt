package com.autome.domain.engine.conditions

import android.content.Context
import com.autome.domain.models.Condition
import com.autome.domain.models.ConditionType
import java.util.Calendar
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Evaluates [ConditionType.TIME_IN_RANGE].
 *
 * Params:
 *  "startHour"   – 0-23
 *  "startMinute" – 0-59
 *  "endHour"     – 0-23
 *  "endMinute"   – 0-59
 *
 * Handles ranges that cross midnight (e.g. 22:00–06:00).
 */
@Singleton
class TimeRangeConditionEvaluator @Inject constructor() : ConditionEvaluator {

    override val conditionType = ConditionType.TIME_IN_RANGE

    override fun evaluate(
        condition: Condition,
        context: Context,
        eventParams: Map<String, String>
    ): Boolean {
        val startHour   = condition.params["startHour"]?.toIntOrNull()   ?: return false
        val startMinute = condition.params["startMinute"]?.toIntOrNull() ?: return false
        val endHour     = condition.params["endHour"]?.toIntOrNull()     ?: return false
        val endMinute   = condition.params["endMinute"]?.toIntOrNull()   ?: return false

        val now = Calendar.getInstance()
        val currentMinutes = now.get(Calendar.HOUR_OF_DAY) * 60 + now.get(Calendar.MINUTE)
        val startMinutes = startHour * 60 + startMinute
        val endMinutes   = endHour * 60 + endMinute

        return if (startMinutes <= endMinutes) {
            currentMinutes in startMinutes..endMinutes
        } else {
            // Range crosses midnight
            currentMinutes >= startMinutes || currentMinutes <= endMinutes
        }
    }
}
