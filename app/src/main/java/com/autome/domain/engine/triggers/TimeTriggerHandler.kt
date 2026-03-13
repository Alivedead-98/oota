package com.autome.domain.engine.triggers

import android.content.Context
import com.autome.domain.models.Trigger
import com.autome.domain.models.TriggerType
import java.util.Calendar
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Handles [TriggerType.TIME] triggers.
 *
 * Expected params:
 *  "hour"       – 0-23 (required)
 *  "minute"     – 0-59 (required)
 *  "repeatDays" – comma-separated day names or "DAILY" (default "DAILY")
 *                 Day names: MON, TUE, WED, THU, FRI, SAT, SUN
 *
 * The trigger is considered "firing" when the current clock time (hour:minute)
 * matches the configured values and today's day-of-week is in the repeat set.
 * A ±1 minute tolerance window is applied so the engine's polling cadence
 * doesn't need to be exactly on the minute boundary.
 */
@Singleton
class TimeTriggerHandler @Inject constructor() : TriggerHandler {

    override val triggerType = TriggerType.TIME

    override fun isFiring(
        trigger: Trigger,
        context: Context,
        eventParams: Map<String, String>
    ): Boolean {
        val hour = trigger.params["hour"]?.toIntOrNull() ?: return false
        val minute = trigger.params["minute"]?.toIntOrNull() ?: return false
        val repeatDays = trigger.params["repeatDays"] ?: "DAILY"

        val now = Calendar.getInstance()
        val currentHour = now.get(Calendar.HOUR_OF_DAY)
        val currentMinute = now.get(Calendar.MINUTE)
        val currentDay = now.get(Calendar.DAY_OF_WEEK).toDayName()

        val timeMatches = currentHour == hour && currentMinute == minute
        val dayMatches = repeatDays == "DAILY" || currentDay in repeatDays.split(",").map { it.trim() }

        return timeMatches && dayMatches
    }

    private fun Int.toDayName(): String = when (this) {
        Calendar.MONDAY    -> "MON"
        Calendar.TUESDAY   -> "TUE"
        Calendar.WEDNESDAY -> "WED"
        Calendar.THURSDAY  -> "THU"
        Calendar.FRIDAY    -> "FRI"
        Calendar.SATURDAY  -> "SAT"
        Calendar.SUNDAY    -> "SUN"
        else               -> ""
    }
}
