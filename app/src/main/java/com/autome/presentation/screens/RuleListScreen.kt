package com.autome.presentation.screens

import android.content.Context
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.autome.domain.models.Rule
import com.autome.domain.models.RuleConflict
import com.autome.domain.models.TriggerType
import com.autome.presentation.viewmodels.RuleListUiState
import com.autome.presentation.viewmodels.RuleListViewModel
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RuleListScreen(
    onAddRule: () -> Unit,
    onEditRule: (String) -> Unit,
    onViewLogs: () -> Unit,
    onFlowBuilder: () -> Unit,
    viewModel: RuleListViewModel = hiltViewModel()
) {
    val rules              by viewModel.rules.collectAsStateWithLifecycle()
    val conflictingIds     by viewModel.conflictingRuleIds.collectAsStateWithLifecycle()
    val conflicts          by viewModel.conflicts.collectAsStateWithLifecycle()
    val uiState            by viewModel.uiState.collectAsStateWithLifecycle()
    val context            = LocalContext.current
    val scope              = rememberCoroutineScope()

    var ruleToDelete         by remember { mutableStateOf<Rule?>(null) }
    var showConflictDialog   by remember { mutableStateOf(false) }
    var menuExpanded         by remember { mutableStateOf(false) }

    // Export: create-document launcher
    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri: Uri? ->
        uri?.let {
            val json = uiState.exportJson ?: return@let
            scope.launch {
                context.contentResolver.openOutputStream(it)?.use { stream ->
                    stream.write(json.toByteArray())
                }
                viewModel.onExportConsumed()
            }
        }
    }

    // Import: open-document launcher
    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        uri?.let {
            scope.launch {
                val json = context.contentResolver.openInputStream(it)
                    ?.bufferedReader()?.readText()
                json?.let { text -> viewModel.importFromJson(text) }
            }
        }
    }

    // Trigger file-save when exportJson becomes available
    LaunchedEffect(uiState.exportJson) {
        if (uiState.exportJson != null) {
            exportLauncher.launch("autome_rules_export.json")
        }
    }

    // Snack feedback for import result
    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(uiState.importResult) {
        uiState.importResult?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.clearImportResult()
        }
    }
    LaunchedEffect(uiState.error) {
        uiState.error?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.clearError()
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = { Text("AutoME", fontWeight = FontWeight.Bold) },
                actions = {
                    // Conflict badge button
                    if (conflicts.isNotEmpty()) {
                        IconButton(onClick = { showConflictDialog = true }) {
                            BadgedBox(badge = { Badge { Text(conflicts.size.toString()) } }) {
                                Icon(Icons.Default.Warning, contentDescription = "Conflicts",
                                    tint = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                    IconButton(onClick = onViewLogs) {
                        Icon(Icons.Default.List, contentDescription = "View Logs")
                    }
                    // Overflow menu for export / import
                    Box {
                        IconButton(onClick = { menuExpanded = true }) {
                            Icon(Icons.Default.MoreVert, contentDescription = "More")
                        }
                        DropdownMenu(expanded = menuExpanded, onDismissRequest = { menuExpanded = false }) {
                            DropdownMenuItem(
                                text = { Text("New Rule (Visual)") },
                                leadingIcon = { Icon(Icons.Default.AccountTree, contentDescription = null) },
                                onClick = {
                                    menuExpanded = false
                                    onFlowBuilder()
                                }
                            )
                            HorizontalDivider()
                            DropdownMenuItem(
                                text = { Text("Export rules") },
                                leadingIcon = { Icon(Icons.Default.Upload, contentDescription = null) },
                                onClick = {
                                    menuExpanded = false
                                    viewModel.prepareExport()
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Import rules") },
                                leadingIcon = { Icon(Icons.Default.Download, contentDescription = null) },
                                onClick = {
                                    menuExpanded = false
                                    importLauncher.launch("application/json")
                                }
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer
                )
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = onAddRule,
                icon = { Icon(Icons.Default.Add, contentDescription = null) },
                text = { Text("New Rule") }
            )
        }
    ) { padding ->
        if (rules.isEmpty()) {
            EmptyState(modifier = Modifier.padding(padding))
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize().padding(padding),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(rules, key = { it.id }) { rule ->
                    RuleCard(
                        rule          = rule,
                        hasConflict   = rule.id in conflictingIds,
                        onToggle      = { viewModel.toggle(rule.id, it) },
                        onEdit        = { onEditRule(rule.id) },
                        onDelete      = { ruleToDelete = rule }
                    )
                }
            }
        }
    }

    // Delete confirmation
    ruleToDelete?.let { rule ->
        AlertDialog(
            onDismissRequest = { ruleToDelete = null },
            title = { Text("Delete Rule") },
            text  = { Text("Delete \"${rule.name}\"? This cannot be undone.") },
            confirmButton = {
                TextButton(onClick = { viewModel.delete(rule.id); ruleToDelete = null }) {
                    Text("Delete", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = { TextButton(onClick = { ruleToDelete = null }) { Text("Cancel") } }
        )
    }

    // Conflict summary dialog
    if (showConflictDialog && conflicts.isNotEmpty()) {
        ConflictSummaryDialog(conflicts = conflicts, onDismiss = { showConflictDialog = false })
    }
}

// ── Conflict Summary Dialog ────────────────────────────────────────────────────

@Composable
private fun ConflictSummaryDialog(conflicts: List<RuleConflict>, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Default.Warning, contentDescription = null, tint = MaterialTheme.colorScheme.error) },
        title = { Text("Rule Conflicts Detected") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    "The engine resolves conflicts via the priority system — the highest-priority rule wins exclusive actions.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
                )
                HorizontalDivider()
                conflicts.forEach { conflict ->
                    Card(colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.3f))) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("\"${conflict.ruleAName}\" vs \"${conflict.ruleBName}\"",
                                style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                            Text(conflict.description, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("OK") } }
    )
}

// ── Empty State ────────────────────────────────────────────────────────────────

@Composable
private fun EmptyState(modifier: Modifier = Modifier) {
    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(64.dp),
                tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.4f))
            Text("No automation rules yet", style = MaterialTheme.typography.titleMedium)
            Text("Tap + to create your first rule", style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f))
        }
    }
}

// ── Rule Card ─────────────────────────────────────────────────────────────────

@Composable
fun RuleCard(
    rule: Rule,
    hasConflict: Boolean = false,
    onToggle: (Boolean) -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        border = if (hasConflict)
            CardDefaults.outlinedCardBorder().let {
                androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.6f))
            } else null
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)) {
                    Icon(
                        imageVector = rule.trigger.type.icon(),
                        contentDescription = null,
                        tint = if (rule.isEnabled) MaterialTheme.colorScheme.primary
                               else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f)
                    )
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = rule.name,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = if (rule.isEnabled) MaterialTheme.colorScheme.onSurface
                                        else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                            )
                            if (hasConflict) {
                                Icon(Icons.Default.Warning, contentDescription = "Conflict",
                                    tint = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.size(14.dp))
                            }
                        }
                        if (rule.description.isNotBlank()) {
                            Text(rule.description, style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f), maxLines = 1)
                        }
                    }
                }
                Switch(checked = rule.isEnabled, onCheckedChange = onToggle)
            }

            Spacer(Modifier.height(8.dp))

            // Chips row
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                SuggestionChip(onClick = {},
                    label = { Text(rule.trigger.type.label(), style = MaterialTheme.typography.labelSmall) },
                    icon = { Icon(rule.trigger.type.icon(), contentDescription = null, modifier = Modifier.size(16.dp)) })
                if (rule.conditions.isNotEmpty()) {
                    SuggestionChip(onClick = {},
                        label = { Text("${rule.conditions.size} cond.", style = MaterialTheme.typography.labelSmall) })
                }
                SuggestionChip(onClick = {},
                    label = { Text("${rule.actions.size} action(s)", style = MaterialTheme.typography.labelSmall) })
                // Priority badge
                val (priorityColor, priorityLabel) = rule.priority.priorityStyle()
                SuggestionChip(onClick = {},
                    label = { Text("P${rule.priority} $priorityLabel", style = MaterialTheme.typography.labelSmall,
                        color = priorityColor) })
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                TextButton(onClick = onEdit) {
                    Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp)); Text("Edit")
                }
                TextButton(onClick = onDelete) {
                    Icon(Icons.Default.Delete, contentDescription = null,
                        modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.error)
                    Spacer(Modifier.width(4.dp))
                    Text("Delete", color = MaterialTheme.colorScheme.error)
                }
            }
        }
    }
}

// ── Helpers ───────────────────────────────────────────────────────────────────

@Composable
private fun Int.priorityStyle(): Pair<Color, String> = when {
    this >= 8 -> MaterialTheme.colorScheme.error    to "High"
    this >= 4 -> MaterialTheme.colorScheme.tertiary  to "Med"
    else      -> MaterialTheme.colorScheme.secondary to "Low"
}

fun TriggerType.icon() = when (this) {
    TriggerType.TIME          -> Icons.Default.Schedule
    TriggerType.BATTERY_LEVEL -> Icons.Default.BatteryAlert
    TriggerType.WIFI_STATE    -> Icons.Default.Wifi
}

fun TriggerType.label() = when (this) {
    TriggerType.TIME          -> "Time"
    TriggerType.BATTERY_LEVEL -> "Battery"
    TriggerType.WIFI_STATE    -> "WiFi"
}
