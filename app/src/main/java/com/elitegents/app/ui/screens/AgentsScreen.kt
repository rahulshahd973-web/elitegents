package com.elitegents.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Chat
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.elitegents.app.core.model.AgentCapability
import com.elitegents.app.core.model.AgentStatus
import com.elitegents.app.data.local.AgentEntity
import com.elitegents.app.ui.components.AgentAvatarBadge
import com.elitegents.app.ui.components.PillButton
import com.elitegents.app.ui.components.StatusPill

@Composable
fun AgentsScreen(
    agents: List<AgentEntity>,
    onCreateAgent: (AgentEntity) -> Unit,
    onDeleteAgent: (AgentEntity) -> Unit,
    onPauseAgent: (Long) -> Unit,
    onResumeAgent: (Long) -> Unit,
    onStopAgent: (Long) -> Unit,
    onOpenChat: (AgentEntity) -> Unit
) {
    var showCreateDialog by remember { mutableStateOf(false) }

    Scaffold(
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showCreateDialog = true },
                shape = CircleShape,
                containerColor = MaterialTheme.colorScheme.primary
            ) {
                Icon(Icons.Rounded.Add, contentDescription = "Create Agent")
            }
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Text("AI Agents", style = MaterialTheme.typography.headlineMedium)
                Text(
                    "Customize names, personalities, instructions, and Android capabilities.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            items(agents, key = { it.id }) { agent ->
                Card(
                    shape = RoundedCornerShape(28.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            AgentAvatarBadge(agent.iconKey, agent.accentHex, sizeDp = 50)
                            Column(modifier = Modifier.weight(1f)) {
                                Text(agent.name, style = MaterialTheme.typography.titleLarge)
                                Text(agent.role, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            StatusPill(agent.status)
                        }
                        Text(
                            "Personality: ${agent.personality}",
                            style = MaterialTheme.typography.bodyMedium
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            agent.capabilitiesCsv.split(",").filter { it.isNotBlank() }.take(3).forEach { cap ->
                                Surface(shape = CircleShape, color = MaterialTheme.colorScheme.surfaceVariant) {
                                    Text(
                                        cap.replace('_', ' '),
                                        style = MaterialTheme.typography.labelSmall,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            PillButton(
                                text = "Command",
                                icon = Icons.Rounded.Chat,
                                modifier = Modifier.weight(1f),
                                onClick = { onOpenChat(agent) }
                            )
                            if (agent.status == AgentStatus.PAUSED) {
                                IconButton(onClick = { onResumeAgent(agent.id) }) {
                                    Icon(Icons.Rounded.PlayArrow, contentDescription = "Resume")
                                }
                            } else {
                                IconButton(onClick = { onPauseAgent(agent.id) }) {
                                    Icon(Icons.Rounded.Pause, contentDescription = "Pause")
                                }
                            }
                            IconButton(onClick = { onStopAgent(agent.id) }) {
                                Icon(Icons.Rounded.Stop, contentDescription = "Stop")
                            }
                            IconButton(onClick = { onDeleteAgent(agent) }) {
                                Icon(Icons.Rounded.Delete, contentDescription = "Delete")
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCreateDialog) {
        CreateAgentDialog(
            onDismiss = { showCreateDialog = false },
            onSave = {
                onCreateAgent(it)
                showCreateDialog = false
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CreateAgentDialog(
    onDismiss: () -> Unit,
    onSave: (AgentEntity) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var role by remember { mutableStateOf("") }
    var personality by remember { mutableStateOf("Direct, helpful, safety-aware") }
    var prompt by remember { mutableStateOf("Plan concise steps, execute real Android tools, and confirm before irreversible changes.") }
    var selectedCaps by remember {
        mutableStateOf(setOf(AgentCapability.APP_CONTROL, AgentCapability.NOTIFICATIONS, AgentCapability.FILES))
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(30.dp),
        title = { Text("Create Custom Agent") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Agent Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = role,
                    onValueChange = { role = it },
                    label = { Text("Role / Specialty") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = personality,
                    onValueChange = { personality = it },
                    label = { Text("Personality") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = prompt,
                    onValueChange = { prompt = it },
                    label = { Text("Instructions") },
                    modifier = Modifier.fillMaxWidth(),
                    maxLines = 3
                )
                Spacer(Modifier.height(2.dp))
                Text("Capabilities", style = MaterialTheme.typography.labelLarge)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    AgentCapability.entries.take(6).forEach { cap ->
                        val selected = selectedCaps.contains(cap)
                        FilterChip(
                            selected = selected,
                            onClick = {
                                selectedCaps = if (selected) selectedCaps - cap else selectedCaps + cap
                            },
                            label = { Text(cap.label) }
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (name.isNotBlank()) {
                        onSave(
                            AgentEntity(
                                name = name.trim(),
                                role = role.trim().ifBlank { "Personal AI Operator" },
                                personality = personality.trim(),
                                systemPrompt = prompt.trim(),
                                capabilitiesCsv = selectedCaps.joinToString(",") { it.name },
                                accentHex = listOf("#5B3DF5", "#00B8A9", "#FF5C5C", "#FFB020").random(),
                                iconKey = listOf("spark", "bolt", "shield", "schedule").random()
                            )
                        )
                    }
                },
                shape = CircleShape
            ) {
                Text("Create")
            }
        },
        dismissButton = {
            OutlinedButton(onClick = onDismiss, shape = CircleShape) {
                Text("Cancel")
            }
        }
    )
}
