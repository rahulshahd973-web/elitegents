package com.elitegents.app.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.elitegents.app.core.model.AgentStatus

@Entity(tableName = "agents")
data class AgentEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val role: String,
    val personality: String,
    val systemPrompt: String,
    val capabilitiesCsv: String,
    val accentHex: String = "#5B3DF5",
    val iconKey: String = "spark",
    val status: AgentStatus = AgentStatus.IDLE,
    val isEnabled: Boolean = true,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "tasks")
data class TaskEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val agentId: Long,
    val agentName: String,
    val instruction: String,
    val status: AgentStatus = AgentStatus.PLANNING,
    val currentStepIndex: Int = 0,
    val totalSteps: Int = 0,
    val progressMessage: String = "Queued",
    val resultSummary: String? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "execution_logs")
data class ExecutionLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val taskId: Long,
    val agentId: Long,
    val level: String, // INFO, WARN, ERROR, TOOL, CONFIRM
    val title: String,
    val detail: String,
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "agent_memory")
data class AgentMemoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val agentId: Long,
    val memoryKey: String,
    val memoryValue: String,
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "chat_messages")
data class ChatMessageEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val agentId: Long,
    val sender: String, // USER, AGENT, SYSTEM
    val content: String,
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "automations")
data class AutomationEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val agentId: Long,
    val title: String,
    val instruction: String,
    val intervalMinutes: Long,
    val isEnabled: Boolean = true,
    val lastRunAt: Long? = null
)
