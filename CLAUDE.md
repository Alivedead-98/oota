# AutoME — Project Context for Claude

## Project Overview
Android automation rules app (Kotlin, Jetpack Compose, Clean Architecture).
Users create rules with a trigger + optional conditions + one or more actions.
The engine evaluates rules in the background via WorkManager and BroadcastReceivers.

## Tech Stack
- Language: Kotlin
- UI: Jetpack Compose + Material3
- DI: Hilt
- Database: Room (v2 schema)
- Background: WorkManager + BroadcastReceiver
- Serialisation: Gson (for polymorphic trigger/condition/action params stored as JSON columns)
- Navigation: Compose NavHost
- Min SDK: 26, Target SDK: 35

## Package Structure
```
com.autome/
├── AutoMEApplication.kt         — Hilt entry point, schedules WorkManager on boot
├── MainActivity.kt              — requests POST_NOTIFICATIONS permission (Android 13+)
├── data/
│   ├── database/
│   │   ├── AppDatabase.kt       — Room DB, version 2, MIGRATION_1_2
│   │   ├── RuleDao.kt           — DAO + ExecutionStatsResult data class
│   │   └── entities/
│   │       ├── RuleEntity.kt    — has priority: Int column
│   │       └── RuleLogEntity.kt — has executionTimeMs: Long column
│   ├── mappers/
│   │   └── RuleMapper.kt        — entity ↔ domain + statsToDomain
│   └── repository/
│       └── RuleRepositoryImpl.kt
├── di/
│   ├── DatabaseModule.kt        — provides Gson, AppDatabase (with migration), RuleDao, RuleMapper
│   ├── EngineModule.kt          — @Binds @IntoSet for all trigger/condition/action handlers
│   └── RepositoryModule.kt
├── domain/
│   ├── engine/
│   │   ├── RuleEngine.kt        — priority-sorted eval, exclusive action slots, perf timing
│   │   ├── ConflictDetector.kt  — pairwise conflict detection across enabled rules
│   │   ├── triggers/            — TriggerHandler interface + Time/Battery/WiFi impls
│   │   ├── conditions/          — ConditionEvaluator interface + TimeRange/Battery/WiFi impls
│   │   └── actions/             — ActionExecutor interface + Notification/Log/RingerMode impls
│   ├── models/
│   │   ├── Rule.kt              — has priority: Int = 5
│   │   ├── Trigger.kt / TriggerType.kt
│   │   ├── Condition.kt / ConditionType.kt
│   │   ├── Action.kt / ActionType.kt
│   │   ├── RuleLog.kt           — has executionTimeMs: Long = 0
│   │   ├── RuleConflict.kt
│   │   └── ExecutionStats.kt    — aggregated perf stats (avg/min/max/successRate)
│   ├── repository/
│   │   └── RuleRepository.kt    — interface (observeRules, getAllRules, saveRules, observeExecutionStats, …)
│   └── usecases/
│       ├── GetRulesUseCase.kt
│       ├── SaveRuleUseCase.kt
│       ├── DeleteRuleUseCase.kt
│       ├── ToggleRuleUseCase.kt
│       ├── GetLogsUseCase.kt
│       ├── ExportRulesUseCase.kt   — returns pretty JSON string of all rules
│       ├── ImportRulesUseCase.kt   — parses JSON, assigns new UUIDs, bulk-saves
│       └── GetExecutionStatsUseCase.kt
├── presentation/
│   ├── navigation/AppNavigation.kt — RuleList / RuleEditor?ruleId={} / Logs
│   ├── screens/
│   │   ├── RuleListScreen.kt    — conflict badge, priority chip, export/import ⋮ menu
│   │   ├── RuleEditorScreen.kt  — priority slider, Check button, conflict warning dialog
│   │   └── LogsScreen.kt        — tabbed: "Execution Log" + "Performance" stats tab
│   ├── viewmodels/
│   │   ├── RuleListViewModel.kt — rules, conflictingRuleIds, conflicts, export/import
│   │   ├── RuleEditorViewModel.kt — priority, checkConflicts(), dismissConflicts()
│   │   └── LogsViewModel.kt     — logs + stats StateFlows
│   └── theme/                   — Color.kt, Type.kt, Theme.kt (Material3 + dynamic colour)
└── service/
    ├── RuleEngineWorker.kt      — WorkManager CoroutineWorker, chains 1-min + 15-min periodic
    └── TriggerBroadcastReceiver.kt — BATTERY_CHANGED + WIFI_STATE_CHANGED → engine.evaluate()
```

## Database Schema (v2)
### rules
| Column | Type | Notes |
|---|---|---|
| id | TEXT PK | UUID |
| name | TEXT | |
| description | TEXT | |
| isEnabled | INTEGER | boolean |
| triggerJson | TEXT | JSON-serialised Trigger |
| conditionsJson | TEXT | JSON-serialised List<Condition> |
| actionsJson | TEXT | JSON-serialised List<Action> |
| priority | INTEGER | DEFAULT 5, range 1–10 (added in v2) |
| createdAt | INTEGER | epoch ms |
| lastTriggeredAt | INTEGER | nullable epoch ms |

### rule_logs
| Column | Type | Notes |
|---|---|---|
| id | TEXT PK | UUID |
| ruleId | TEXT | |
| ruleName | TEXT | |
| timestamp | INTEGER | epoch ms |
| message | TEXT | |
| success | INTEGER | boolean |
| executionTimeMs | INTEGER | DEFAULT 0 (added in v2) |

Migration: `AppDatabase.MIGRATION_1_2` (ALTER TABLE for both tables, registered in DatabaseModule).

## Trigger Types
| Enum | Params |
|---|---|
| TIME | hour (0-23), minute (0-59), repeatDays ("DAILY" or "MON,WED,FRI") |
| BATTERY_LEVEL | threshold (0-100), comparison ("BELOW"\|"ABOVE") |
| WIFI_STATE | ssid (network name or "*"), event ("CONNECTED"\|"DISCONNECTED") |

## Condition Types
| Enum | Params |
|---|---|
| TIME_IN_RANGE | startHour, startMinute, endHour, endMinute |
| BATTERY_LEVEL_CHECK | threshold (0-100), comparison ("BELOW"\|"ABOVE") |
| WIFI_CONNECTED | ssid, mustBeConnected ("true"\|"false") |

## Action Types
| Enum | Params | Exclusive? |
|---|---|---|
| SEND_NOTIFICATION | title, message | No |
| LOG_EVENT | tag, message | No |
| CHANGE_RINGER_MODE | mode ("NORMAL"\|"SILENT"\|"VIBRATE") | **Yes** (only highest-priority rule wins per evaluation pass) |

## Priority System
- Range 1–10 (default 5). Higher = more important.
- Rules fetched from DB already sorted by `priority DESC`.
- `RuleEngine` tracks `claimedSlots: MutableSet<ActionType>` per evaluation pass.
- First rule to fire and reach an exclusive action claims the slot; subsequent rules skip it and log `[SKIPPED – higher-priority rule already claimed …]`.

## Conflict Detection
- `ConflictDetector.detectAll(rules)` → pairwise scan of enabled rules.
- Conflict: same TriggerType + CHANGE_RINGER_MODE with different mode values.
- Exposed as reactive `StateFlow<List<RuleConflict>>` in `RuleListViewModel`.
- UI: warning badge in TopAppBar, red border on conflicting rule cards, summary dialog.
- Editor: "Check" button calls `checkConflicts()` → shows dialog before save.

## Export / Import
- Export: `ExportRulesUseCase` returns pretty JSON; screen uses `CreateDocument` launcher to save file.
- Import: screen uses `GetContent` launcher; reads file → passes JSON string to `RuleListViewModel.importFromJson()` → `ImportRulesUseCase` parses and assigns new UUIDs before saving.

## Performance Monitoring
- `RuleEngine` records wall-clock `executionTimeMs` in every `RuleLog` entry.
- `RuleDao.observeExecutionStats()` runs an aggregate SQL query (AVG/MIN/MAX/COUNT grouped by ruleId).
- `LogsScreen` has two tabs: "Execution Log" (timestamped entries) and "Performance" (per-rule stats cards with success-rate progress bar and timing grid).

## Extensibility — How to Add New Types
### New Trigger
1. Add value to `TriggerType`.
2. Implement `TriggerHandler` (`@Singleton`, `@Inject constructor`).
3. Add `@Binds @IntoSet` binding in `EngineModule`.
4. Add params UI in `TriggerEditor` in `RuleEditorScreen`.

### New Condition
1. Add value to `ConditionType`.
2. Implement `ConditionEvaluator`.
3. Bind in `EngineModule`.
4. Add params UI in `ConditionRow`.

### New Action
1. Add value to `ActionType`.
2. Implement `ActionExecutor`.
3. Bind in `EngineModule`.
4. If action is exclusive (device-wide state), add its type to `EXCLUSIVE_ACTION_TYPES` in `RuleEngine` and `ConflictDetector`.
5. Add params UI in `ActionRow`.

## Known Issues / TODO for Next Session
- [ ] No unit tests yet — priority: ConflictDetector, RuleEngine, condition evaluators
- [ ] TIME trigger uses WorkManager which has ~15-min minimum for periodic; for exact timing consider AlarmManager with exact alarms (needs SCHEDULE_EXACT_ALARM permission already in manifest)
- [ ] WiFi SSID reading is deprecated on API 29+ without location permission — consider adding ACCESS_FINE_LOCATION or updating WiFi handler to use NetworkCallback
- [ ] Import does not deduplicate — importing the same file twice creates duplicate rules (by design: new UUIDs assigned)
- [ ] No rule re-ordering UI (drag-to-reorder) — priority is set via slider only
- [ ] LogsScreen "Execution Log" tab shows all 200 most-recent logs — could add per-rule filtering
- [ ] No dark mode colour tokens for error/tertiary — inherits Material3 defaults

## Permissions in AndroidManifest
```
POST_NOTIFICATIONS, FOREGROUND_SERVICE, RECEIVE_BOOT_COMPLETED,
ACCESS_NETWORK_STATE, ACCESS_WIFI_STATE, CHANGE_AUDIO_SETTINGS,
BATTERY_STATS, SCHEDULE_EXACT_ALARM
```
Runtime request for POST_NOTIFICATIONS done in MainActivity (Android 13+).
