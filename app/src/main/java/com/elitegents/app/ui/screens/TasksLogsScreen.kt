package com.elitegents.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.elitegents.app.data.local.AgentEntity
import com.elitegents.app.data.local.AutomationEntity
import com.elitegents.app.data.local.ExecutionLogEntity
import com.elitegents.app.data.local.TaskEntity
import com.elitegents.app.ui.components.PillButton
import com.elitegents.app.ui.components.StatusPill
import java.text.DateFormat
import java.util.Date

@Composable
fun TasksLogsScreen(
    agents: List<AgentEntity>,
    tasks: List<TaskEntity>,
    logs: List<ExecutionLogEntity>,
    automations: List<AutomationEntity>,
    onClearFinishedTasks: () -> Unit,
    onClearLogs: () -> Unit,
    onAddAutomation: (Long, String, String, Long) -> Unit,
    onToggleAutomation: (AutomationEntity, Boolean) -> Unit,
    onDeleteAutomation: (AutomationEntity) -> Unit
) {
    var showAutomationDialog by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(18.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Tasks, Logs & Automations", style = MaterialTheme.typography.headlineMedium)
                PillButton(
                    text = "Automate",
                    icon = Icons.Rounded.Add,
                    onClick = { showAutomationDialog = true }
                )
            }
        }

        // Scheduled Automations
        if (automations.isNotEmpty()) {
            item { Text("Scheduled Automations", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary) }
            items(automations, key = { it.id }) { auto ->
                Card(
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(auto.title, style = MaterialTheme.typography.titleMedium)
                            Text("Every ${auto.intervalMinutes} min • ${auto.instruction}", style = MaterialTheme.typography.bodySmall)
                        }
                        Switch(checked = auto.isEnabled, onCheckedChange = { onToggleAutomation(auto, it) })
                        IconButton(onClick = { onDeleteAutomation(auto) }) {
                            Icon(Icons.Rounded.Delete, contentDescription = "Delete automation")
                        }
                    }
                }
            }
        }

        // Task history
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Task History (${tasks.size})", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                if (tasks.isNotEmpty()) {
                    TextButton(onClick = onClearFinishedTasks) { Text("Clear Finished") }
                }
            }
        }
        if (tasks.isEmpty()) {
            item {
                Text("No tasks executed yet. Run any command from Dashboard or an Agent chat.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        } else {
            items(tasks, key = { it.id }) { task ->
                Card(
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text(task.agentName, style = MaterialTheme.typography.titleMedium)
                            StatusPill(task.status)
                        }
                        Text(task.instruction, style = MaterialTheme.typography.bodyLarge)
                        if (task.totalSteps > 0) {
                            LinearProgressIndicator(
                                progress = { (task.currentStepIndex.toFloat() / task.totalSteps.toFloat()).coerceIn(0f, 1f) },
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        Text(task.progressMessage, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }

        // Detailed execution logs
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Execution Logs (${logs.size})", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                if (logs.isNotEmpty()) {
                    IconButton(onClick = onClearLogs) {
                        Icon(Icons.Rounded.DeleteSweep, contentDescription = "Clear logs")
                    }
                }
            }
        }
        items(logs, key = { it.id }) { log ->
            val badgeColor = when (log.level) {
                "ERROR" -> MaterialTheme.colorScheme.error
                "WARN", "CONFIRM" -> Color(0xFFD96B00)
                "TOOL" -> Color(0xFF008A7E)
                else -> MaterialTheme.colorScheme.primary
            }
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Surface(shape = CircleShape, color = badgeColor.copy(alpha = 0.14f)) {
                            Text(
                                log.level,
                                color = badgeColor,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                        Text(
                            DateFormat.getTimeInstance().format(Date(log.timestamp)),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Text(log.title, style = MaterialTheme.typography.titleSmall)
                    Text(log.detail, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }

    if (showAutomationDialog && agents.isNotEmpty()) {
        var title by remember { mutableStateOf("") }
        var instruction by remember { mutableStateOf("Device status") }
        var interval by remember { mutableStateOf("60") }

        AlertDialog(
            onDismissRequest = { showAutomationDialog = false },
            shape = RoundedCornerShape(28.dp),
            title = { Text("New Recurring Automation") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Title") }, singleLine = true)
                    OutlinedTextField(value = instruction, onValueChange = { instruction = it }, label = { Text("Agent Instruction") }, singleLine = true)
                    OutlinedTextField(value = interval, onValueChange = { interval = it }, label = { Text("Interval (minutes, min 15)") }, singleLine = true)
                }
            },
            confirmButton = {
                Button(
                    shape = CircleShape,
                    onClick = {
                        if (title.isNotBlank() && instruction.isNotBlank()) {
                            onAddAutomation(
                                agents.first().id,
                                title,
                                instruction,
                                interval.toLongOrNull()?.coerceAtLeast(15L) ?: 60L
                            )
                            showAutomationDialog = false
                        }
                    }
                ) { Text("Schedule") }
            },
            dismissButton = {
                OutlinedButton(shape = CircleShape, onClick = { showAutomationDialog = false }) { Text("Cancel") }
            }
        )
    }
}
