package com.autome.presentation.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.autome.domain.models.*
import com.autome.presentation.viewmodels.FlowBuilderViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FlowBuilderScreen(
    onSaved: () -> Unit,
    onCancel: () -> Unit,
    viewModel: FlowBuilderViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(state.isSaved) { if (state.isSaved) onSaved() }

    // Error dialog
    state.error?.let { err ->
        AlertDialog(
            onDismissRequest = viewModel::clearError,
            title = { Text("Error") },
            text = { Text(err) },
            confirmButton = { TextButton(onClick = viewModel::clearError) { Text("OK") } }
        )
    }

    // ── Bottom sheets ─────────────────────────────────────────────────────────

    if (state.editingTrigger) {
        TriggerEditSheet(
            trigger = state.trigger,
            onDone = viewModel::commitTrigger,
            onDismiss = viewModel::dismissTriggerEdit
        )
    }

    state.editingConditionIndex?.let { idx ->
        ConditionEditSheet(
            initial = if (idx >= 0) state.conditions[idx] else null,
            isNew = idx < 0,
            onDone = { viewModel.commitCondition(idx, it) },
            onDismiss = viewModel::dismissConditionEdit
        )
    }

    state.editingActionIndex?.let { idx ->
        ActionEditSheet(
            initial = if (idx >= 0) state.actions[idx] else null,
            isNew = idx < 0,
            onDone = { viewModel.commitAction(idx, it) },
            onDismiss = viewModel::dismissActionEdit
        )
    }

    // ── Scaffold ──────────────────────────────────────────────────────────────

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Visual Builder", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onCancel) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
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
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {

            // ── Rule name & priority ──────────────────────────────────────────

            OutlinedTextField(
                value = state.ruleName,
                onValueChange = viewModel::updateName,
                label = { Text("Rule Name *") },
                leadingIcon = { Icon(Icons.Default.Label, contentDescription = null) },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                singleLine = true
            )

            Spacer(Modifier.height(8.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("Priority", style = MaterialTheme.typography.bodySmall)
                val priorityLabel = when {
                    state.priority >= 8 -> "High"
                    state.priority >= 4 -> "Med"
                    else -> "Low"
                }
                Text(
                    "${state.priority}/10 – $priorityLabel",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            Slider(
                value = state.priority.toFloat(),
                onValueChange = { viewModel.updatePriority(it.toInt()) },
                valueRange = 1f..10f,
                steps = 8,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
            )

            Spacer(Modifier.height(8.dp))
            HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
            Spacer(Modifier.height(16.dp))

            // ── WHEN block ────────────────────────────────────────────────────

            FlowSectionLabel(text = "WHEN", color = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.height(8.dp))

            FlowBlockCard(
                label = "WHEN",
                icon = state.trigger.type.icon(),
                typeName = state.trigger.type.name.replace("_", " "),
                summary = state.trigger.flowSummary(),
                containerColor = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                onClick = viewModel::startEditTrigger
            )

            FlowConnector()

            // ── IF blocks (conditions) ────────────────────────────────────────

            state.conditions.forEachIndexed { i, cond ->
                FlowBlockCard(
                    label = "IF",
                    icon = cond.type.flowIcon(),
                    typeName = cond.type.name.replace("_", " "),
                    summary = cond.flowSummary(),
                    containerColor = MaterialTheme.colorScheme.secondaryContainer,
                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                    onClick = { viewModel.startEditCondition(i) },
                    onRemove = { viewModel.removeCondition(i) }
                )
                FlowConnector()
            }

            AddBlockButton(
                label = if (state.conditions.isEmpty()) "+ Add IF Condition" else "+ Add Another IF",
                color = MaterialTheme.colorScheme.secondary,
                onClick = viewModel::startAddCondition
            )

            FlowConnector()

            // ── DO blocks (actions) ───────────────────────────────────────────

            FlowSectionLabel(text = "THEN", color = MaterialTheme.colorScheme.tertiary)
            Spacer(Modifier.height(8.dp))

            if (state.actions.isEmpty()) {
                AddBlockButton(
                    label = "+ Add DO Action",
                    color = MaterialTheme.colorScheme.tertiary,
                    onClick = viewModel::startAddAction
                )
            } else {
                state.actions.forEachIndexed { i, action ->
                    FlowBlockCard(
                        label = "DO",
                        icon = action.type.flowIcon(),
                        typeName = action.type.name.replace("_", " "),
                        summary = action.flowSummary(),
                        containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                        contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                        onClick = { viewModel.startEditAction(i) },
                        onRemove = if (state.actions.size > 1) {
                            { viewModel.removeAction(i) }
                        } else null
                    )
                    if (i < state.actions.lastIndex) FlowConnector()
                }

                Spacer(Modifier.height(12.dp))

                AddBlockButton(
                    label = "+ Add Another DO",
                    color = MaterialTheme.colorScheme.tertiary,
                    onClick = viewModel::startAddAction
                )
            }

            Spacer(Modifier.height(80.dp))
        }
    }
}

// ── Section Label ──────────────────────────────────────────────────────────────

@Composable
private fun FlowSectionLabel(text: String, color: Color) {
    Surface(
        shape = RoundedCornerShape(50),
        color = color.copy(alpha = 0.12f),
        modifier = Modifier.padding(horizontal = 16.dp)
    ) {
        Text(
            text = text,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.ExtraBold,
            color = color
        )
    }
}

// ── Flow Block Card ────────────────────────────────────────────────────────────

@Composable
private fun FlowBlockCard(
    label: String,
    icon: ImageVector,
    typeName: String,
    summary: String,
    containerColor: Color,
    contentColor: Color,
    onClick: () -> Unit,
    onRemove: (() -> Unit)? = null
) {
    Card(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        colors = CardDefaults.cardColors(containerColor = containerColor),
        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
        shape = MaterialTheme.shapes.medium
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Badge
            Surface(
                shape = RoundedCornerShape(4.dp),
                color = contentColor.copy(alpha = 0.15f)
            ) {
                Text(
                    text = label,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = contentColor
                )
            }

            Spacer(Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        icon, contentDescription = null,
                        modifier = Modifier.size(14.dp), tint = contentColor
                    )
                    Text(
                        typeName,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = contentColor
                    )
                }
                if (summary.isNotBlank()) {
                    Text(
                        summary,
                        style = MaterialTheme.typography.bodySmall,
                        color = contentColor.copy(alpha = 0.75f),
                        maxLines = 2
                    )
                }
            }

            Icon(
                Icons.Default.Edit, contentDescription = "Tap to configure",
                modifier = Modifier.size(15.dp),
                tint = contentColor.copy(alpha = 0.5f)
            )

            if (onRemove != null) {
                Spacer(Modifier.width(4.dp))
                IconButton(
                    onClick = onRemove,
                    modifier = Modifier.size(28.dp)
                ) {
                    Icon(
                        Icons.Default.Close, contentDescription = "Remove",
                        modifier = Modifier.size(15.dp),
                        tint = contentColor.copy(alpha = 0.7f)
                    )
                }
            }
        }
    }
}

// ── Flow Connector (arrow down) ────────────────────────────────────────────────

@Composable
private fun FlowConnector() {
    val arrowColor = MaterialTheme.colorScheme.outlineVariant
    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(40.dp)
    ) {
        val cx = size.width / 2f
        val arrowSize = 7.dp.toPx()
        val tipY = size.height - 6.dp.toPx()
        drawLine(
            color = arrowColor,
            start = Offset(cx, 0f),
            end = Offset(cx, tipY - arrowSize),
            strokeWidth = 2.dp.toPx()
        )
        drawPath(
            path = Path().apply {
                moveTo(cx, tipY)
                lineTo(cx - arrowSize, tipY - arrowSize)
                lineTo(cx + arrowSize, tipY - arrowSize)
                close()
            },
            color = arrowColor
        )
    }
}

// ── Add Block Button ───────────────────────────────────────────────────────────

@Composable
private fun AddBlockButton(label: String, color: Color, onClick: () -> Unit) {
    OutlinedButton(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        colors = ButtonDefaults.outlinedButtonColors(contentColor = color),
        border = BorderStroke(1.dp, color.copy(alpha = 0.5f))
    ) {
        Text(label, style = MaterialTheme.typography.labelMedium)
    }
}

// ── Trigger Edit Sheet ─────────────────────────────────────────────────────────

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TriggerEditSheet(
    trigger: Trigger,
    onDone: (Trigger) -> Unit,
    onDismiss: () -> Unit
) {
    var draft by remember(trigger) { mutableStateOf(trigger) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                "Configure Trigger",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )

            Text(
                "Trigger type",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TriggerType.entries.forEach { type ->
                    FilterChip(
                        selected = draft.type == type,
                        onClick = { draft = Trigger(type) },
                        label = {
                            Text(
                                type.name.replace("_", " "),
                                style = MaterialTheme.typography.labelSmall
                            )
                        },
                        leadingIcon = {
                            Icon(
                                type.icon(), contentDescription = null,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    )
                }
            }

            HorizontalDivider()

            when (draft.type) {
                TriggerType.TIME          -> TimeTriggerParams(draft) { draft = it }
                TriggerType.BATTERY_LEVEL -> BatteryTriggerParams(draft) { draft = it }
                TriggerType.WIFI_STATE    -> WiFiTriggerParams(draft) { draft = it }
            }

            Button(
                onClick = { onDone(draft) },
                modifier = Modifier.fillMaxWidth()
            ) { Text("Done") }

            Spacer(Modifier.height(24.dp))
        }
    }
}

// ── Condition Edit Sheet ───────────────────────────────────────────────────────

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ConditionEditSheet(
    initial: Condition?,
    isNew: Boolean,
    onDone: (Condition) -> Unit,
    onDismiss: () -> Unit
) {
    var draft by remember { mutableStateOf(initial ?: Condition(ConditionType.TIME_IN_RANGE)) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                if (isNew) "Add Condition" else "Edit Condition",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )

            Text(
                "Condition type",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.secondary
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ConditionType.entries.forEach { type ->
                    FilterChip(
                        selected = draft.type == type,
                        onClick = { draft = Condition(type) },
                        label = {
                            Text(
                                type.name.replace("_", " "),
                                style = MaterialTheme.typography.labelSmall
                            )
                        },
                        leadingIcon = {
                            Icon(
                                type.flowIcon(), contentDescription = null,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    )
                }
            }

            HorizontalDivider()

            when (draft.type) {
                ConditionType.TIME_IN_RANGE       -> TimeRangeConditionParams(draft) { draft = it }
                ConditionType.BATTERY_LEVEL_CHECK -> BatteryConditionParams(draft) { draft = it }
                ConditionType.WIFI_CONNECTED      -> WiFiConditionParams(draft) { draft = it }
                ConditionType.DAY_OF_WEEK         -> DayOfWeekConditionParams(draft) { draft = it }
                ConditionType.WEATHER_CHECK       -> WeatherConditionParams(draft) { draft = it }
            }

            Button(
                onClick = { onDone(draft) },
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.secondary
                )
            ) { Text(if (isNew) "Add Condition" else "Done") }

            Spacer(Modifier.height(24.dp))
        }
    }
}

// ── Action Edit Sheet ──────────────────────────────────────────────────────────

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ActionEditSheet(
    initial: Action?,
    isNew: Boolean,
    onDone: (Action) -> Unit,
    onDismiss: () -> Unit
) {
    var draft by remember { mutableStateOf(initial ?: Action(ActionType.SEND_NOTIFICATION)) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                if (isNew) "Add Action" else "Edit Action",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )

            Text(
                "Action type",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.tertiary
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ActionType.entries.forEach { type ->
                    FilterChip(
                        selected = draft.type == type,
                        onClick = { draft = Action(type) },
                        label = {
                            Text(
                                type.name.replace("_", " "),
                                style = MaterialTheme.typography.labelSmall
                            )
                        },
                        leadingIcon = {
                            Icon(
                                type.flowIcon(), contentDescription = null,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    )
                }
            }

            HorizontalDivider()

            when (draft.type) {
                ActionType.SEND_NOTIFICATION -> NotificationActionParams(draft) { draft = it }
                ActionType.LOG_EVENT         -> LogActionParams(draft) { draft = it }
                ActionType.CHANGE_RINGER_MODE -> RingerActionParams(draft) { draft = it }
            }

            Button(
                onClick = { onDone(draft) },
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.tertiary
                )
            ) { Text(if (isNew) "Add Action" else "Done") }

            Spacer(Modifier.height(24.dp))
        }
    }
}

// ── Summary helpers ────────────────────────────────────────────────────────────

private fun Trigger.flowSummary(): String = when (type) {
    TriggerType.TIME -> {
        val h = params["hour"]?.toIntOrNull() ?: 0
        val m = params["minute"]?.toIntOrNull() ?: 0
        val days = params["repeatDays"] ?: "DAILY"
        "At %02d:%02d (%s)".format(h, m, days)
    }
    TriggerType.BATTERY_LEVEL -> {
        val t = params["threshold"] ?: "?"
        val c = params["comparison"] ?: "BELOW"
        "Battery $c $t%"
    }
    TriggerType.WIFI_STATE -> {
        val ssid = params["ssid"]?.ifBlank { "*" } ?: "*"
        val event = params["event"] ?: "CONNECTED"
        "WiFi \"$ssid\" $event"
    }
}

private fun Condition.flowSummary(): String = when (type) {
    ConditionType.TIME_IN_RANGE -> {
        val sh = params["startHour"] ?: "?"
        val sm = params["startMinute"] ?: "00"
        val eh = params["endHour"] ?: "?"
        val em = params["endMinute"] ?: "00"
        "%s:%s – %s:%s".format(sh, sm, eh, em)
    }
    ConditionType.BATTERY_LEVEL_CHECK -> {
        val t = params["threshold"] ?: "?"
        val c = params["comparison"] ?: "BELOW"
        "Battery $c $t%"
    }
    ConditionType.WIFI_CONNECTED -> {
        val ssid = params["ssid"]?.ifBlank { "*" } ?: "*"
        val must = (params["mustBeConnected"] ?: "true").toBoolean()
        if (must) "Connected to \"$ssid\"" else "Not connected to \"$ssid\""
    }
    ConditionType.DAY_OF_WEEK -> {
        val days = params["days"]?.ifBlank { null } ?: "Every day"
        days
    }
    ConditionType.WEATHER_CHECK -> {
        val city = params["city"]?.ifBlank { null } ?: "?"
        val weather = params["weatherMain"] ?: "?"
        val negate = params["negate"]?.toBooleanStrictOrNull() ?: false
        val verb = if (negate) "not $weather" else weather
        "$city: $verb"
    }
}

private fun Action.flowSummary(): String = when (type) {
    ActionType.SEND_NOTIFICATION -> {
        val title = params["title"]?.ifBlank { null } ?: "(no title)"
        "Notify: $title"
    }
    ActionType.LOG_EVENT -> {
        val tag = params["tag"]?.ifBlank { null } ?: "LOG"
        val msg = params["message"]?.ifBlank { null } ?: "(no message)"
        "[$tag] $msg"
    }
    ActionType.CHANGE_RINGER_MODE -> "Ringer: ${params["mode"] ?: "SILENT"}"
}

// ── Icon helpers ───────────────────────────────────────────────────────────────

private fun ConditionType.flowIcon(): ImageVector = when (this) {
    ConditionType.TIME_IN_RANGE       -> Icons.Default.Schedule
    ConditionType.BATTERY_LEVEL_CHECK -> Icons.Default.BatteryAlert
    ConditionType.WIFI_CONNECTED      -> Icons.Default.Wifi
    ConditionType.DAY_OF_WEEK         -> Icons.Default.CalendarMonth
    ConditionType.WEATHER_CHECK       -> Icons.Default.Cloud
}

private fun ActionType.flowIcon(): ImageVector = when (this) {
    ActionType.SEND_NOTIFICATION  -> Icons.Default.Notifications
    ActionType.LOG_EVENT          -> Icons.Default.Notes
    ActionType.CHANGE_RINGER_MODE -> Icons.Default.VolumeOff
}
