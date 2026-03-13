package com.autome.di

import com.autome.domain.engine.actions.*
import com.autome.domain.engine.conditions.*
import com.autome.domain.engine.triggers.*
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import dagger.multibindings.IntoSet

/**
 * Registers engine plug-ins via Hilt multi-bindings.
 *
 * Adding a new trigger / condition / action only requires:
 *  1. Implementing the respective interface.
 *  2. Adding a @Binds @IntoSet method here.
 *  No changes to [RuleEngine] are required.
 */
@Module
@InstallIn(SingletonComponent::class)
abstract class EngineModule {

    // ── Trigger Handlers ────────────────────────────────────────────────────

    @Binds @IntoSet
    abstract fun bindTimeTrigger(impl: TimeTriggerHandler): TriggerHandler

    @Binds @IntoSet
    abstract fun bindBatteryTrigger(impl: BatteryTriggerHandler): TriggerHandler

    @Binds @IntoSet
    abstract fun bindWiFiTrigger(impl: WiFiTriggerHandler): TriggerHandler

    // ── Condition Evaluators ─────────────────────────────────────────────────

    @Binds @IntoSet
    abstract fun bindTimeRangeCondition(impl: TimeRangeConditionEvaluator): ConditionEvaluator

    @Binds @IntoSet
    abstract fun bindBatteryLevelCondition(impl: BatteryLevelConditionEvaluator): ConditionEvaluator

    @Binds @IntoSet
    abstract fun bindWiFiCondition(impl: WiFiConditionEvaluator): ConditionEvaluator

    @Binds @IntoSet
    abstract fun bindDayOfWeekCondition(impl: DayOfWeekConditionEvaluator): ConditionEvaluator

    @Binds @IntoSet
    abstract fun bindWeatherCondition(impl: WeatherConditionEvaluator): ConditionEvaluator

    // ── Action Executors ─────────────────────────────────────────────────────

    @Binds @IntoSet
    abstract fun bindNotificationAction(impl: NotificationActionExecutor): ActionExecutor

    @Binds @IntoSet
    abstract fun bindLogAction(impl: LogActionExecutor): ActionExecutor

    @Binds @IntoSet
    abstract fun bindRingerModeAction(impl: RingerModeActionExecutor): ActionExecutor
}
