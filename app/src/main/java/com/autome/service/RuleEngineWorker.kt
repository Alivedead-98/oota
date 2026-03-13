package com.autome.service

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.*
import com.autome.domain.engine.RuleEngine
import com.autome.domain.models.TriggerType
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import java.util.concurrent.TimeUnit

/**
 * Periodic WorkManager worker that drives TIME-based rule evaluation.
 *
 * Scheduled to run every minute so that [TriggerType.TIME] rules can fire
 * within a one-minute resolution.  WorkManager's minimum repeat interval is
 * 15 minutes for system-managed tasks; for demo / development the worker is
 * also enqueued as a one-time task with chaining to approximate per-minute
 * firing.  In production you would use AlarmManager for exact timing.
 */
@HiltWorker
class RuleEngineWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted workerParams: WorkerParameters,
    private val ruleEngine: RuleEngine
) : CoroutineWorker(context, workerParams) {

    override suspend fun doWork(): Result {
        ruleEngine.evaluate(triggerFilter = TriggerType.TIME)
        // Re-schedule the next minute run
        scheduleNext(applicationContext)
        return Result.success()
    }

    companion object {
        const val WORK_NAME = "autome_time_trigger_worker"
        const val PERIODIC_WORK_NAME = "autome_periodic_worker"

        /** Schedule a one-time check in ~1 minute (best effort). */
        fun scheduleNext(context: Context) {
            val request = OneTimeWorkRequestBuilder<RuleEngineWorker>()
                .setInitialDelay(1, TimeUnit.MINUTES)
                .setConstraints(Constraints.NONE)
                .build()
            WorkManager.getInstance(context)
                .enqueueUniqueWork(
                    WORK_NAME,
                    ExistingWorkPolicy.REPLACE,
                    request
                )
        }

        /** Enqueue the 15-minute periodic safety-net worker. */
        fun schedulePeriodicSafetyNet(context: Context) {
            val request = PeriodicWorkRequestBuilder<RuleEngineWorker>(
                15, TimeUnit.MINUTES
            ).build()
            WorkManager.getInstance(context)
                .enqueueUniquePeriodicWork(
                    PERIODIC_WORK_NAME,
                    ExistingPeriodicWorkPolicy.KEEP,
                    request
                )
        }
    }
}
