package com.autome.presentation.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.autome.domain.models.ExecutionStats
import com.autome.domain.models.RuleLog
import com.autome.presentation.viewmodels.LogsViewModel
import java.text.SimpleDateFormat
import java.util.*
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LogsScreen(
    onBack: () -> Unit,
    viewModel: LogsViewModel = hiltViewModel()
) {
    val logs  by viewModel.logs.collectAsStateWithLifecycle()
    val stats by viewModel.stats.collectAsStateWithLifecycle()
    var selectedTab by remember { mutableIntStateOf(0) }
    val tabs = listOf("Execution Log", "Performance")

    Scaffold(
        topBar = {
            Column {
                TopAppBar(
                    title = { Text("Logs & Performance") },
                    navigationIcon = {
                        IconButton(onClick = onBack) {
                            Icon(Icons.Default.ArrowBack, contentDescription = "Back")
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer
                    )
                )
                TabRow(selectedTabIndex = selectedTab) {
                    tabs.forEachIndexed { index, title ->
                        Tab(
                            selected = selectedTab == index,
                            onClick = { selectedTab = index },
                            text = { Text(title) },
                            icon = {
                                Icon(
                                    if (index == 0) Icons.Default.EventNote else Icons.Default.Speed,
                                    contentDescription = null
                                )
                            }
                        )
                    }
                }
            }
        }
    ) { padding ->
        when (selectedTab) {
            0 -> LogTab(logs = logs, modifier = Modifier.padding(padding))
            1 -> StatsTab(stats = stats, modifier = Modifier.padding(padding))
        }
    }
}

// ── Execution Log Tab ─────────────────────────────────────────────────────────

@Composable
private fun LogTab(logs: List<RuleLog>, modifier: Modifier = Modifier) {
    if (logs.isEmpty()) {
        EmptyState(
            icon = Icons.Default.EventNote,
            title = "No logs yet",
            subtitle = "Engine activity will appear here",
            modifier = modifier
        )
    } else {
        LazyColumn(
            modifier = modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(logs, key = { it.id }) { log -> LogEntryCard(log) }
        }
    }
}

@Composable
private fun LogEntryCard(log: RuleLog) {
    val dateFormat = SimpleDateFormat("MMM dd, HH:mm:ss", Locale.getDefault())
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = if (log.success)
                MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f)
            else
                MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.4f)
        )
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.Top
        ) {
            Icon(
                imageVector = if (log.success) Icons.Default.CheckCircle else Icons.Default.Error,
                contentDescription = null,
                tint = if (log.success) MaterialTheme.colorScheme.secondary
                       else MaterialTheme.colorScheme.error,
                modifier = Modifier.size(20.dp).padding(top = 2.dp)
            )
            Column(verticalArrangement = Arrangement.spacedBy(2.dp), modifier = Modifier.weight(1f)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(log.ruleName, style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary)
                    Text(
                        dateFormat.format(Date(log.timestamp)),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                    )
                }
                Text(log.message, style = MaterialTheme.typography.bodySmall)
                if (log.executionTimeMs > 0) {
                    Text(
                        "Executed in ${log.executionTimeMs}ms",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.tertiary
                    )
                }
            }
        }
    }
}

// ── Performance Stats Tab ─────────────────────────────────────────────────────

@Composable
private fun StatsTab(stats: List<ExecutionStats>, modifier: Modifier = Modifier) {
    if (stats.isEmpty()) {
        EmptyState(
            icon = Icons.Default.Speed,
            title = "No performance data yet",
            subtitle = "Stats appear after rules have been evaluated",
            modifier = modifier
        )
    } else {
        LazyColumn(
            modifier = modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(stats, key = { it.ruleId }) { s -> StatsCard(s) }
        }
    }
}

@Composable
private fun StatsCard(stats: ExecutionStats) {
    val dateFormat = SimpleDateFormat("MMM dd, HH:mm", Locale.getDefault())
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically) {
                Text(stats.ruleName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                Text(
                    "Last: ${dateFormat.format(Date(stats.lastRunAt))}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                )
            }

            // Success rate progress bar
            val successPct = (stats.successRate * 100).roundToInt()
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Success rate", style = MaterialTheme.typography.bodySmall)
                    Text(
                        "$successPct%  (${stats.successfulRuns}/${stats.totalRuns})",
                        style = MaterialTheme.typography.bodySmall,
                        color = if (successPct >= 80) MaterialTheme.colorScheme.secondary
                                else MaterialTheme.colorScheme.error
                    )
                }
                LinearProgressIndicator(
                    progress = { stats.successRate },
                    modifier = Modifier.fillMaxWidth(),
                    color = if (successPct >= 80) MaterialTheme.colorScheme.secondary
                            else MaterialTheme.colorScheme.error
                )
            }

            // Execution timing grid
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceAround) {
                TimingStat("Avg", "${stats.avgExecutionTimeMs.roundToInt()}ms")
                TimingStat("Min", "${stats.minExecutionTimeMs}ms")
                TimingStat("Max", "${stats.maxExecutionTimeMs}ms")
                TimingStat("Runs", stats.totalRuns.toString())
            }
        }
    }
}

@Composable
private fun TimingStat(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
        Text(label, style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f))
    }
}

@Composable
private fun EmptyState(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier
) {
    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(64.dp),
                tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.4f))
            Text(title, style = MaterialTheme.typography.titleMedium)
            Text(subtitle, style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f))
        }
    }
}
