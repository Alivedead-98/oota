package com.autome.presentation.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.autome.domain.models.*
import com.autome.presentation.viewmodels.RuleEditorViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RuleEditorScreen(
    ruleId: String?,
    onSaved: () -> Unit,
    onCancel: () -> Unit,
    viewModel: RuleEditorViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    // Load existing rule if editing
    LaunchedEffect(ruleId) {
        if (!ruleId.isNullOrBlank()) viewModel.loadRule(ruleId)
    }

    // Navigate away after save
    LaunchedEffect(uiState.isSaved) {
        if (uiState.isSaved) onSaved()
    }

    uiState.error?.let { error ->
        AlertDialog(
            onDismissRequest = viewModel::clearError,
            title = { Text("Error") },
            text  = { Text(error) },
            confirmButton = { TextButton(onClick = viewModel::clearError) { Text("OK") } }
        )
    }

    // Conflict warning – non-blocking, user can still save (priority resolves it)
    if (uiState.conflicts.isNotEmpty()) {
        AlertDialog(
            onDismissRequest = viewModel::dismissConflicts,
            icon = { Icon(Icons.Default.Warning, contentDescription = null,
                tint = MaterialTheme.colorScheme.error) },
            title = { Text("Conflict Detected") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("This rule conflicts with an existing rule. The engine will resolve it using priority — the highest-priority rule wins.",
                        style = MaterialTheme.typography.bodyMedium)
                    uiState.conflicts.forEach { conflict ->
                        Card(colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.4f))) {
                            Text(conflict.description, modifier = Modifier.padding(10.dp),
                                style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { viewModel.dismissConflicts(); viewModel.save() }) {
                    Text("Save Anyway")
                }
            },
            dismissButton = {
                TextButton(onClick = viewModel::dismissConflicts) { Text("Adjust Rule") }
            }
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (ruleId == null) "New Rule" else "Edit Rule") },
                navigationIcon = {
                    IconButton(onClick = onCancel) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    TextButton(onClick = viewModel::checkConflicts) {
                        Text("Check", style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.secondary)
                    }
                    TextButton(onClick = viewModel::save) {
                        Text("Save", style = MaterialTheme.typography.labelLarge)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer
                )
            )
        }
    ) { padding ->
        if (uiState.isLoading) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                // ── Basic Info ──────────────────────────────────────────────
                SectionCard(title = "Rule Details") {
                    OutlinedTextField(
                        value = uiState.name,
                        onValueChange = viewModel::updateName,
                        label = { Text("Name *") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        leadingIcon = { Icon(Icons.Default.Label, contentDescription = null) }
                    )
                    OutlinedTextField(
                        value = uiState.description,
                        onValueChange = viewModel::updateDescription,
                        label = { Text("Description (optional)") },
                        modifier = Modifier.fillMaxWidth(),
                        maxLines = 2,
                        leadingIcon = { Icon(Icons.Default.Notes, contentDescription = null) }
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Enable rule", style = MaterialTheme.typography.bodyMedium)
                        Switch(checked = uiState.isEnabled, onCheckedChange = viewModel::updateEnabled)
                    }
                    // Priority slider
                    Column {
                        val priorityLabel = when {
                            uiState.priority >= 8 -> "High"
                            uiState.priority >= 4 -> "Medium"
                            else                  -> "Low"
                        }
                        Row(modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Priority", style = MaterialTheme.typography.bodyMedium)
                            Text("${uiState.priority}/10 — $priorityLabel",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.primary)
                        }
                        Slider(
                            value = uiState.priority.toFloat(),
                            onValueChange = { viewModel.updatePriority(it.toInt()) },
                            valueRange = 1f..10f,
                            steps = 8,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Text(
                            "Higher-priority rules win when conflicts occur",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                        )
                    }
                }

                // ── Trigger ─────────────────────────────────────────────────
                SectionCard(title = "Trigger") {
                    TriggerEditor(
                        trigger = uiState.trigger,
                        onUpdate = viewModel::updateTrigger
                    )
                }

                // ── Conditions ───────────────────────────────────────────────
                SectionCard(
                    title = "Conditions",
                    subtitle = "All conditions must pass (optional)"
                ) {
                    uiState.conditions.forEachIndexed { idx, condition ->
                        ConditionRow(
                            condition = condition,
                            onUpdate = { updated ->
                                val list = uiState.conditions.toMutableList()
                                list[idx] = updated
                                viewModel.updateConditions(list)
                            },
                            onRemove = { viewModel.removeCondition(idx) }
                        )
                        if (idx < uiState.conditions.lastIndex) Divider(Modifier.padding(vertical = 4.dp))
                    }
                    OutlinedButton(
                        onClick = {
                            viewModel.addCondition(
                                Condition(ConditionType.TIME_IN_RANGE)
                            )
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null)
                        Spacer(Modifier.width(4.dp))
                        Text("Add Condition")
                    }
                }

                // ── Actions ──────────────────────────────────────────────────
                SectionCard(
                    title = "Actions *",
                    subtitle = "Executed in order when the rule fires"
                ) {
                    uiState.actions.forEachIndexed { idx, action ->
                        ActionRow(
                            action = action,
                            onUpdate = { updated ->
                                val list = uiState.actions.toMutableList()
                                list[idx] = updated
                                viewModel.updateActions(list)
                            },
                            onRemove = { viewModel.removeAction(idx) }
                        )
                        if (idx < uiState.actions.lastIndex) Divider(Modifier.padding(vertical = 4.dp))
                    }
                    OutlinedButton(
                        onClick = {
                            viewModel.addAction(Action(ActionType.SEND_NOTIFICATION))
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null)
                        Spacer(Modifier.width(4.dp))
                        Text("Add Action")
                    }
                }

                Spacer(Modifier.height(80.dp))
            }
        }
    }
}

// ── Sub-components ────────────────────────────────────────────────────────────

@Composable
private fun SectionCard(
    title: String,
    subtitle: String? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(title, style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.primary)
            if (subtitle != null) {
                Text(subtitle, style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f))
            }
            content()
        }
    }
}

// ── Trigger Editor ────────────────────────────────────────────────────────────

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TriggerEditor(trigger: Trigger, onUpdate: (Trigger) -> Unit) {
    var typeExpanded by remember { mutableStateOf(false) }

    ExposedDropdownMenuBox(
        expanded = typeExpanded,
        onExpandedChange = { typeExpanded = it }
    ) {
        OutlinedTextField(
            value = trigger.type.name.replace("_", " "),
            onValueChange = {},
            readOnly = true,
            label = { Text("Trigger Type") },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(typeExpanded) },
            modifier = Modifier.menuAnchor().fillMaxWidth()
        )
        ExposedDropdownMenu(expanded = typeExpanded, onDismissRequest = { typeExpanded = false }) {
            TriggerType.entries.forEach { type ->
                DropdownMenuItem(
                    text = { Text(type.name.replace("_", " ")) },
                    onClick = {
                        onUpdate(Trigger(type))
                        typeExpanded = false
                    }
                )
            }
        }
    }

    // Type-specific params
    when (trigger.type) {
        TriggerType.TIME -> TimeTriggerParams(trigger, onUpdate)
        TriggerType.BATTERY_LEVEL -> BatteryTriggerParams(trigger, onUpdate)
        TriggerType.WIFI_STATE -> WiFiTriggerParams(trigger, onUpdate)
    }
}

@Composable
internal fun TimeTriggerParams(trigger: Trigger, onUpdate: (Trigger) -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(
            value = trigger.params["hour"] ?: "",
            onValueChange = { onUpdate(trigger.copy(params = trigger.params + ("hour" to it))) },
            label = { Text("Hour (0-23)") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            modifier = Modifier.weight(1f)
        )
        OutlinedTextField(
            value = trigger.params["minute"] ?: "",
            onValueChange = { onUpdate(trigger.copy(params = trigger.params + ("minute" to it))) },
            label = { Text("Minute (0-59)") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            modifier = Modifier.weight(1f)
        )
    }
    OutlinedTextField(
        value = trigger.params["repeatDays"] ?: "DAILY",
        onValueChange = { onUpdate(trigger.copy(params = trigger.params + ("repeatDays" to it))) },
        label = { Text("Repeat (DAILY or MON,WED,FRI)") },
        modifier = Modifier.fillMaxWidth()
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun BatteryTriggerParams(trigger: Trigger, onUpdate: (Trigger) -> Unit) {
    var compExpanded by remember { mutableStateOf(false) }
    OutlinedTextField(
        value = trigger.params["threshold"] ?: "",
        onValueChange = { onUpdate(trigger.copy(params = trigger.params + ("threshold" to it))) },
        label = { Text("Battery Threshold (%)") },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        modifier = Modifier.fillMaxWidth()
    )
    ExposedDropdownMenuBox(expanded = compExpanded, onExpandedChange = { compExpanded = it }) {
        OutlinedTextField(
            value = trigger.params["comparison"] ?: "BELOW",
            onValueChange = {},
            readOnly = true,
            label = { Text("Comparison") },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(compExpanded) },
            modifier = Modifier.menuAnchor().fillMaxWidth()
        )
        ExposedDropdownMenu(expanded = compExpanded, onDismissRequest = { compExpanded = false }) {
            listOf("BELOW", "ABOVE").forEach { opt ->
                DropdownMenuItem(
                    text = { Text(opt) },
                    onClick = {
                        onUpdate(trigger.copy(params = trigger.params + ("comparison" to opt)))
                        compExpanded = false
                    }
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun WiFiTriggerParams(trigger: Trigger, onUpdate: (Trigger) -> Unit) {
    var eventExpanded by remember { mutableStateOf(false) }
    OutlinedTextField(
        value = trigger.params["ssid"] ?: "",
        onValueChange = { onUpdate(trigger.copy(params = trigger.params + ("ssid" to it))) },
        label = { Text("Network SSID (* for any)") },
        modifier = Modifier.fillMaxWidth()
    )
    ExposedDropdownMenuBox(expanded = eventExpanded, onExpandedChange = { eventExpanded = it }) {
        OutlinedTextField(
            value = trigger.params["event"] ?: "CONNECTED",
            onValueChange = {},
            readOnly = true,
            label = { Text("Event") },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(eventExpanded) },
            modifier = Modifier.menuAnchor().fillMaxWidth()
        )
        ExposedDropdownMenu(expanded = eventExpanded, onDismissRequest = { eventExpanded = false }) {
            listOf("CONNECTED", "DISCONNECTED").forEach { opt ->
                DropdownMenuItem(
                    text = { Text(opt) },
                    onClick = {
                        onUpdate(trigger.copy(params = trigger.params + ("event" to opt)))
                        eventExpanded = false
                    }
                )
            }
        }
    }
}

// ── Condition Row ─────────────────────────────────────────────────────────────

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ConditionRow(
    condition: Condition,
    onUpdate: (Condition) -> Unit,
    onRemove: () -> Unit
) {
    var typeExpanded by remember { mutableStateOf(false) }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            ExposedDropdownMenuBox(
                expanded = typeExpanded,
                onExpandedChange = { typeExpanded = it },
                modifier = Modifier.weight(1f)
            ) {
                OutlinedTextField(
                    value = condition.type.name.replace("_", " "),
                    onValueChange = {},
                    readOnly = true,
                    label = { Text("Condition Type") },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(typeExpanded) },
                    modifier = Modifier.menuAnchor().fillMaxWidth()
                )
                ExposedDropdownMenu(expanded = typeExpanded, onDismissRequest = { typeExpanded = false }) {
                    ConditionType.entries.forEach { type ->
                        DropdownMenuItem(
                            text = { Text(type.name.replace("_", " ")) },
                            onClick = {
                                onUpdate(Condition(type))
                                typeExpanded = false
                            }
                        )
                    }
                }
            }
            IconButton(onClick = onRemove) {
                Icon(Icons.Default.Remove, contentDescription = "Remove", tint = MaterialTheme.colorScheme.error)
            }
        }
        // Type-specific condition params
        when (condition.type) {
            ConditionType.TIME_IN_RANGE       -> TimeRangeConditionParams(condition, onUpdate)
            ConditionType.BATTERY_LEVEL_CHECK -> BatteryConditionParams(condition, onUpdate)
            ConditionType.WIFI_CONNECTED      -> WiFiConditionParams(condition, onUpdate)
            ConditionType.DAY_OF_WEEK         -> DayOfWeekConditionParams(condition, onUpdate)
            ConditionType.WEATHER_CHECK       -> WeatherConditionParams(condition, onUpdate)
        }
    }
}

@Composable
internal fun TimeRangeConditionParams(condition: Condition, onUpdate: (Condition) -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(
            value = condition.params["startHour"] ?: "",
            onValueChange = { onUpdate(condition.copy(params = condition.params + ("startHour" to it))) },
            label = { Text("Start H") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            modifier = Modifier.weight(1f)
        )
        OutlinedTextField(
            value = condition.params["startMinute"] ?: "",
            onValueChange = { onUpdate(condition.copy(params = condition.params + ("startMinute" to it))) },
            label = { Text("Start M") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            modifier = Modifier.weight(1f)
        )
        OutlinedTextField(
            value = condition.params["endHour"] ?: "",
            onValueChange = { onUpdate(condition.copy(params = condition.params + ("endHour" to it))) },
            label = { Text("End H") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            modifier = Modifier.weight(1f)
        )
        OutlinedTextField(
            value = condition.params["endMinute"] ?: "",
            onValueChange = { onUpdate(condition.copy(params = condition.params + ("endMinute" to it))) },
            label = { Text("End M") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            modifier = Modifier.weight(1f)
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun BatteryConditionParams(condition: Condition, onUpdate: (Condition) -> Unit) {
    var compExpanded by remember { mutableStateOf(false) }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(
            value = condition.params["threshold"] ?: "",
            onValueChange = { onUpdate(condition.copy(params = condition.params + ("threshold" to it))) },
            label = { Text("Threshold (%)") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            modifier = Modifier.weight(1f)
        )
        ExposedDropdownMenuBox(expanded = compExpanded, onExpandedChange = { compExpanded = it }, modifier = Modifier.weight(1f)) {
            OutlinedTextField(
                value = condition.params["comparison"] ?: "BELOW",
                onValueChange = {},
                readOnly = true,
                label = { Text("Comparison") },
                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(compExpanded) },
                modifier = Modifier.menuAnchor().fillMaxWidth()
            )
            ExposedDropdownMenu(expanded = compExpanded, onDismissRequest = { compExpanded = false }) {
                listOf("BELOW", "ABOVE").forEach { opt ->
                    DropdownMenuItem(text = { Text(opt) }, onClick = {
                        onUpdate(condition.copy(params = condition.params + ("comparison" to opt)))
                        compExpanded = false
                    })
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun WiFiConditionParams(condition: Condition, onUpdate: (Condition) -> Unit) {
    var mustExpanded by remember { mutableStateOf(false) }
    OutlinedTextField(
        value = condition.params["ssid"] ?: "",
        onValueChange = { onUpdate(condition.copy(params = condition.params + ("ssid" to it))) },
        label = { Text("Network SSID (* for any)") },
        modifier = Modifier.fillMaxWidth()
    )
    ExposedDropdownMenuBox(expanded = mustExpanded, onExpandedChange = { mustExpanded = it }) {
        OutlinedTextField(
            value = if ((condition.params["mustBeConnected"] ?: "true").toBoolean()) "Must be connected" else "Must be disconnected",
            onValueChange = {},
            readOnly = true,
            label = { Text("Requirement") },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(mustExpanded) },
            modifier = Modifier.menuAnchor().fillMaxWidth()
        )
        ExposedDropdownMenu(expanded = mustExpanded, onDismissRequest = { mustExpanded = false }) {
            listOf("true" to "Must be connected", "false" to "Must be disconnected").forEach { (v, label) ->
                DropdownMenuItem(text = { Text(label) }, onClick = {
                    onUpdate(condition.copy(params = condition.params + ("mustBeConnected" to v)))
                    mustExpanded = false
                })
            }
        }
    }
}

// ── Action Row ────────────────────────────────────────────────────────────────

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ActionRow(
    action: Action,
    onUpdate: (Action) -> Unit,
    onRemove: () -> Unit
) {
    var typeExpanded by remember { mutableStateOf(false) }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ExposedDropdownMenuBox(
                expanded = typeExpanded,
                onExpandedChange = { typeExpanded = it },
                modifier = Modifier.weight(1f)
            ) {
                OutlinedTextField(
                    value = action.type.name.replace("_", " "),
                    onValueChange = {},
                    readOnly = true,
                    label = { Text("Action Type") },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(typeExpanded) },
                    modifier = Modifier.menuAnchor().fillMaxWidth()
                )
                ExposedDropdownMenu(expanded = typeExpanded, onDismissRequest = { typeExpanded = false }) {
                    ActionType.entries.forEach { type ->
                        DropdownMenuItem(
                            text = { Text(type.name.replace("_", " ")) },
                            onClick = {
                                onUpdate(Action(type))
                                typeExpanded = false
                            }
                        )
                    }
                }
            }
            IconButton(onClick = onRemove) {
                Icon(Icons.Default.Remove, contentDescription = "Remove", tint = MaterialTheme.colorScheme.error)
            }
        }
        when (action.type) {
            ActionType.SEND_NOTIFICATION -> NotificationActionParams(action, onUpdate)
            ActionType.LOG_EVENT         -> LogActionParams(action, onUpdate)
            ActionType.CHANGE_RINGER_MODE -> RingerActionParams(action, onUpdate)
        }
    }
}

@Composable
internal fun NotificationActionParams(action: Action, onUpdate: (Action) -> Unit) {
    OutlinedTextField(
        value = action.params["title"] ?: "",
        onValueChange = { onUpdate(action.copy(params = action.params + ("title" to it))) },
        label = { Text("Title") },
        modifier = Modifier.fillMaxWidth()
    )
    OutlinedTextField(
        value = action.params["message"] ?: "",
        onValueChange = { onUpdate(action.copy(params = action.params + ("message" to it))) },
        label = { Text("Message *") },
        modifier = Modifier.fillMaxWidth()
    )
}

@Composable
internal fun LogActionParams(action: Action, onUpdate: (Action) -> Unit) {
    OutlinedTextField(
        value = action.params["tag"] ?: "",
        onValueChange = { onUpdate(action.copy(params = action.params + ("tag" to it))) },
        label = { Text("Tag (optional)") },
        modifier = Modifier.fillMaxWidth()
    )
    OutlinedTextField(
        value = action.params["message"] ?: "",
        onValueChange = { onUpdate(action.copy(params = action.params + ("message" to it))) },
        label = { Text("Log Message *") },
        modifier = Modifier.fillMaxWidth()
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun RingerActionParams(action: Action, onUpdate: (Action) -> Unit) {
    var modeExpanded by remember { mutableStateOf(false) }
    ExposedDropdownMenuBox(expanded = modeExpanded, onExpandedChange = { modeExpanded = it }) {
        OutlinedTextField(
            value = action.params["mode"] ?: "SILENT",
            onValueChange = {},
            readOnly = true,
            label = { Text("Ringer Mode") },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(modeExpanded) },
            modifier = Modifier.menuAnchor().fillMaxWidth()
        )
        ExposedDropdownMenu(expanded = modeExpanded, onDismissRequest = { modeExpanded = false }) {
            listOf("NORMAL", "SILENT", "VIBRATE").forEach { opt ->
                DropdownMenuItem(text = { Text(opt) }, onClick = {
                    onUpdate(action.copy(params = action.params + ("mode" to opt)))
                    modeExpanded = false
                })
            }
        }
    }
}

// ── Day of Week Params ────────────────────────────────────────────────────────

@Composable
internal fun DayOfWeekConditionParams(condition: Condition, onUpdate: (Condition) -> Unit) {
    val selected = condition.params["days"]
        ?.split(",")?.map { it.trim().uppercase() }?.toSet()
        ?: emptySet()

    val days = listOf("MON", "TUE", "WED", "THU", "FRI", "SAT", "SUN")

    Text(
        "Days (none = every day)",
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
    )
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        days.forEach { day ->
            val isSelected = day in selected
            FilterChip(
                selected = isSelected,
                onClick = {
                    val newSet = if (isSelected) selected - day else selected + day
                    val newDays = newSet.sortedBy { days.indexOf(it) }.joinToString(",")
                    onUpdate(condition.copy(params = condition.params + ("days" to newDays)))
                },
                label = {
                    Text(
                        day.take(2),
                        style = MaterialTheme.typography.labelSmall
                    )
                },
                modifier = Modifier.weight(1f)
            )
        }
    }
}

// ── Weather Check Params ──────────────────────────────────────────────────────

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun WeatherConditionParams(condition: Condition, onUpdate: (Condition) -> Unit) {
    var weatherExpanded by remember { mutableStateOf(false) }
    val weatherOptions = listOf("Clear", "Clouds", "Rain", "Drizzle", "Thunderstorm", "Snow", "Mist", "Fog", "Haze")

    OutlinedTextField(
        value = condition.params["city"] ?: "",
        onValueChange = { onUpdate(condition.copy(params = condition.params + ("city" to it))) },
        label = { Text("City (e.g. London)") },
        modifier = Modifier.fillMaxWidth()
    )
    ExposedDropdownMenuBox(expanded = weatherExpanded, onExpandedChange = { weatherExpanded = it }) {
        OutlinedTextField(
            value = condition.params["weatherMain"] ?: "Rain",
            onValueChange = {},
            readOnly = true,
            label = { Text("Weather condition") },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(weatherExpanded) },
            modifier = Modifier.menuAnchor().fillMaxWidth()
        )
        ExposedDropdownMenu(expanded = weatherExpanded, onDismissRequest = { weatherExpanded = false }) {
            weatherOptions.forEach { opt ->
                DropdownMenuItem(text = { Text(opt) }, onClick = {
                    onUpdate(condition.copy(params = condition.params + ("weatherMain" to opt)))
                    weatherExpanded = false
                })
            }
        }
    }
    OutlinedTextField(
        value = condition.params["apiKey"] ?: "",
        onValueChange = { onUpdate(condition.copy(params = condition.params + ("apiKey" to it))) },
        label = { Text("OpenWeatherMap API key") },
        modifier = Modifier.fillMaxWidth()
    )
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text("Invert (\"weather is NOT X\")", style = MaterialTheme.typography.bodySmall)
        Switch(
            checked = condition.params["negate"]?.toBooleanStrictOrNull() ?: false,
            onCheckedChange = {
                onUpdate(condition.copy(params = condition.params + ("negate" to it.toString())))
            }
        )
    }
}
