package com.autome.domain.engine.conditions

import android.content.Context
import com.autome.domain.models.Condition
import com.autome.domain.models.ConditionType
import java.util.Calendar
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Evaluates [ConditionType.DAY_OF_WEEK].
 *
 * Params:
 *  "days" – comma-separated day abbreviations, e.g. "MON,WED,FRI" or "SAT,SUN".
 *           Supported values: MON, TUE, WED, THU, FRI, SAT, SUN.
 *           Empty / missing → always true (every day).
 */
@Singleton
class DayOfWeekConditionEvaluator @Inject constructor() : ConditionEvaluator {

    override val conditionType = ConditionType.DAY_OF_WEEK

    override fun evaluate(
        condition: Condition,
        context: Context,
        eventParams: Map<String, String>
    ): Boolean {
        val days = condition.params["days"]
            ?.split(",")
            ?.map { it.trim().uppercase() }
            ?.filter { it.isNotEmpty() }
            ?: return true  // no days configured → always pass

        if (days.isEmpty()) return true

        val today = Calendar.getInstance().get(Calendar.DAY_OF_WEEK)
        val todayAbbr = today.toAbbr()

        return todayAbbr in days
    }

    private fun Int.toAbbr(): String = when (this) {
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
