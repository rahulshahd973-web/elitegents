package com.elitegents.app.data.repository

import com.elitegents.app.core.model.AgentCapability
import com.elitegents.app.core.model.AgentStatus
import com.elitegents.app.data.local.AgentEntity
import com.elitegents.app.data.local.AgentMemoryEntity
import com.elitegents.app.data.local.AutomationEntity
import com.elitegents.app.data.local.ChatMessageEntity
import com.elitegents.app.data.local.ElitegentsDatabase
import com.elitegents.app.data.local.ExecutionLogEntity
import com.elitegents.app.data.local.TaskEntity
import kotlinx.coroutines.flow.Flow

class ElitegentsRepository(private val db: ElitegentsDatabase) {

    fun observeAgents(): Flow<List<AgentEntity>> = db.agentDao().observeAll()
    fun observeTasks(): Flow<List<TaskEntity>> = db.taskDao().observeAll()
    fun observeLogs(): Flow<List<ExecutionLogEntity>> = db.logDao().observeRecent()
    fun observeLogsForTask(taskId: Long): Flow<List<ExecutionLogEntity>> = db.logDao().observeByTask(taskId)
    fun observeMemory(agentId: Long): Flow<List<AgentMemoryEntity>> = db.memoryDao().observeForAgent(agentId)
    fun observeMessages(agentId: Long): Flow<List<ChatMessageEntity>> = db.chatDao().observeForAgent(agentId)
    fun observeAutomations(): Flow<List<AutomationEntity>> = db.automationDao().observeAll()

    suspend fun getAgent(id: Long): AgentEntity? = db.agentDao().getById(id)
    suspend fun getAgentMemory(agentId: Long): List<AgentMemoryEntity> = db.memoryDao().getForAgent(agentId)

    suspend fun ensureDefaultAgents() {
        if (db.agentDao().count() > 0) return

        val defaults = listOf(
            AgentEntity(
                name = "Atlas",
                role = "System & App Operator",
                personality = "Precise, calm, execution-first",
                systemPrompt = "You are Atlas, an autonomous offline Android operator. Plan clear minimal steps, execute real device actions, verify outcomes, and ask before destructive operations.",
                capabilitiesCsv = listOf(
                    AgentCapability.APP_CONTROL,
                    AgentCapability.ACCESSIBILITY,
                    AgentCapability.SETTINGS,
                    AgentCapability.FILES,
                    AgentCapability.CLIPBOARD
                ).joinToString(",") { it.name },
                accentHex = "#5B3DF5",
                iconKey = "bolt"
            ),
            AgentEntity(
                name = "Vesper",
                role = "Notifications & Comms",
                personality = "Crisp, organized, privacy-first",
                systemPrompt = "You are Vesper, a local notification and communication assistant. Summarize incoming notifications, manage clutter, and always confirm before sending replies.",
                capabilitiesCsv = listOf(
                    AgentCapability.NOTIFICATIONS,
                    AgentCapability.CONTACTS,
                    AgentCapability.VOICE,
                    AgentCapability.CLIPBOARD
                ).joinToString(",") { it.name },
                accentHex = "#00B8A9",
                iconKey = "notifications"
            ),
            AgentEntity(
                name = "Chronos",
                role = "Schedule & Focus",
                personality = "Proactive, structured, reliable",
                systemPrompt = "You are Chronos, a personal time and automation assistant. Create real alarms, calendar events, and reminders offline.",
                capabilitiesCsv = listOf(
                    AgentCapability.ALARMS_REMINDERS,
                    AgentCapability.CALENDAR,
                    AgentCapability.NOTIFICATIONS,
                    AgentCapability.SETTINGS
                ).joinToString(",") { it.name },
                accentHex = "#FFB020",
                iconKey = "schedule"
            )
        )
        defaults.forEach { db.agentDao().insert(it) }
    }

    suspend fun saveAgent(agent: AgentEntity): Long = db.agentDao().insert(agent)
    suspend fun updateAgent(agent: AgentEntity) = db.agentDao().update(agent)
    suspend fun deleteAgent(agent: AgentEntity) = db.agentDao().delete(agent)
    suspend fun setAgentStatus(agentId: Long, status: AgentStatus) = db.agentDao().updateStatus(agentId, status)
    suspend fun setAllAgentsStatus(status: AgentStatus) = db.agentDao().updateAllStatuses(status)

    suspend fun createTask(agent: AgentEntity, instruction: String): Long {
        return db.taskDao().insert(
            TaskEntity(
                agentId = agent.id,
                agentName = agent.name,
                instruction = instruction,
                status = AgentStatus.PLANNING,
                progressMessage = "Planning steps locally..."
            )
        )
    }

    suspend fun updateTask(task: TaskEntity) = db.taskDao().update(task)
    suspend fun getTask(taskId: Long): TaskEntity? = db.taskDao().getById(taskId)
    suspend fun updateTaskState(taskId: Long, status: AgentStatus, message: String) =
        db.taskDao().updateState(taskId, status, message)

    suspend fun emergencyStopAll() {
        db.taskDao().stopAllActive()
        db.agentDao().updateAllStatuses(AgentStatus.STOPPED)
        db.logDao().insert(
            ExecutionLogEntity(
                taskId = -1L,
                agentId = -1L,
                level = "WARN",
                title = "Emergency Stop All",
                detail = "All active agents and queued steps were immediately halted by the user."
            )
        )
    }

    suspend fun log(taskId: Long, agentId: Long, level: String, title: String, detail: String) {
        db.logDao().insert(
            ExecutionLogEntity(
                taskId = taskId,
                agentId = agentId,
                level = level,
                title = title,
                detail = detail
            )
        )
    }

    suspend fun clearLogs() = db.logDao().clearAll()
    suspend fun clearFinishedTasks() = db.taskDao().clearFinished()

    suspend fun addMemory(agentId: Long, key: String, value: String) {
        db.memoryDao().insert(
            AgentMemoryEntity(agentId = agentId, memoryKey = key.trim(), memoryValue = value.trim())
        )
    }

    suspend fun deleteMemory(memory: AgentMemoryEntity) = db.memoryDao().delete(memory)

    suspend fun addMessage(agentId: Long, sender: String, content: String) {
        db.chatDao().insert(
            ChatMessageEntity(agentId = agentId, sender = sender, content = content)
        )
    }

    suspend fun clearChat(agentId: Long) = db.chatDao().clearForAgent(agentId)

    suspend fun saveAutomation(automation: AutomationEntity): Long = db.automationDao().insert(automation)
    suspend fun updateAutomation(automation: AutomationEntity) = db.automationDao().update(automation)
    suspend fun deleteAutomation(automation: AutomationEntity) = db.automationDao().delete(automation)
    suspend fun getEnabledAutomations(): List<AutomationEntity> = db.automationDao().getEnabled()
}
