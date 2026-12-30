package com.elitegents.app.ui.viewmodel

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.elitegents.app.ElitegentsApplication
import com.elitegents.app.core.model.FontStyleOption
import com.elitegents.app.core.model.PendingConfirmation
import com.elitegents.app.core.model.ThemeModeOption
import com.elitegents.app.core.model.ThemePalette
import com.elitegents.app.core.permissions.PermissionItem
import com.elitegents.app.core.permissions.PermissionRegistry
import com.elitegents.app.data.local.AgentEntity
import com.elitegents.app.data.local.AgentMemoryEntity
import com.elitegents.app.data.local.AutomationEntity
import com.elitegents.app.data.local.ChatMessageEntity
import com.elitegents.app.data.local.ExecutionLogEntity
import com.elitegents.app.data.local.TaskEntity
import com.elitegents.app.data.preferences.UserPreferences
import com.elitegents.app.engine.LocalModelInfo
import com.elitegents.app.service.AgentAutomationWorker
import com.elitegents.app.service.FloatingOverlayService
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val app = application as ElitegentsApplication
    private val repo = app.repository
    private val settings = app.settingsDataStore
    private val engine = app.executionEngine

    val preferences: StateFlow<UserPreferences> = settings.preferences
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), UserPreferences())

    val agents: StateFlow<List<AgentEntity>> = repo.observeAgents()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val tasks: StateFlow<List<TaskEntity>> = repo.observeTasks()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val logs: StateFlow<List<ExecutionLogEntity>> = repo.observeLogs()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val automations: StateFlow<List<AutomationEntity>> = repo.observeAutomations()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val pendingConfirmation: StateFlow<PendingConfirmation?> = engine.pendingConfirmation

    private val _permissions = MutableStateFlow<List<PermissionItem>>(emptyList())
    val permissions: StateFlow<List<PermissionItem>> = _permissions.asStateFlow()

    private val _installedModels = MutableStateFlow<List<LocalModelInfo>>(emptyList())
    val installedModels: StateFlow<List<LocalModelInfo>> = _installedModels.asStateFlow()

    private val _statusBanner = MutableStateFlow<String?>(null)
    val statusBanner: StateFlow<String?> = _statusBanner.asStateFlow()

    init {
        refreshPermissions()
        refreshModels()
    }

    fun refreshPermissions() {
        _permissions.value = PermissionRegistry.inspectAll(app)
    }

    fun refreshModels() {
        _installedModels.value = app.modelManager.listInstalledModels()
    }

    fun clearBanner() {
        _statusBanner.value = null
    }

    fun completeOnboarding() = viewModelScope.launch {
        settings.setOnboardingCompleted(true)
    }

    fun messagesForAgent(agentId: Long): Flow<List<ChatMessageEntity>> = repo.observeMessages(agentId)
    fun memoryForAgent(agentId: Long): Flow<List<AgentMemoryEntity>> = repo.observeMemory(agentId)

    fun runCommand(agent: AgentEntity, instruction: String) {
        if (instruction.isBlank()) return
        engine.submitCommand(agent, instruction.trim())
    }

    fun runQuickCommand(instruction: String) {
        if (instruction.isBlank()) return
        engine.submitQuickCommand(instruction.trim())
    }

    fun pauseAgent(agentId: Long) = engine.pauseAgent(agentId)
    fun resumeAgent(agentId: Long) = engine.resumeAgent(agentId)
    fun stopAgent(agentId: Long) = engine.stopAgent(agentId)
    fun emergencyStopAll() {
        engine.emergencyStopAll()
        _statusBanner.value = "Emergency Stop All executed."
    }

    fun resolveConfirmation(taskId: Long, approved: Boolean) {
        engine.resolveConfirmation(taskId, approved)
    }

    fun saveAgent(agent: AgentEntity) = viewModelScope.launch {
        repo.saveAgent(agent)
    }

    fun deleteAgent(agent: AgentEntity) = viewModelScope.launch {
        repo.deleteAgent(agent)
    }

    fun addMemory(agentId: Long, key: String, value: String) = viewModelScope.launch {
        if (key.isNotBlank() && value.isNotBlank()) {
            repo.addMemory(agentId, key, value)
        }
    }

    fun deleteMemory(memory: AgentMemoryEntity) = viewModelScope.launch {
        repo.deleteMemory(memory)
    }

    fun clearChat(agentId: Long) = viewModelScope.launch {
        repo.clearChat(agentId)
    }

    fun clearLogs() = viewModelScope.launch {
        repo.clearLogs()
    }

    fun clearFinishedTasks() = viewModelScope.launch {
        repo.clearFinishedTasks()
    }

    fun addAutomation(agentId: Long, title: String, instruction: String, intervalMinutes: Long) = viewModelScope.launch {
        val id = repo.saveAutomation(
            AutomationEntity(
                agentId = agentId,
                title = title.trim(),
                instruction = instruction.trim(),
                intervalMinutes = intervalMinutes.coerceAtLeast(15L),
                isEnabled = true
            )
        )
        AgentAutomationWorker.schedule(app, id, agentId, instruction.trim(), intervalMinutes)
        _statusBanner.value = "Scheduled '$title' every ${intervalMinutes.coerceAtLeast(15L)} min."
    }

    fun toggleAutomation(automation: AutomationEntity, enabled: Boolean) = viewModelScope.launch {
        repo.updateAutomation(automation.copy(isEnabled = enabled))
        if (enabled) {
            AgentAutomationWorker.schedule(
                app,
                automation.id,
                automation.agentId,
                automation.instruction,
                automation.intervalMinutes
            )
        } else {
            AgentAutomationWorker.cancel(app, automation.id)
        }
    }

    fun deleteAutomation(automation: AutomationEntity) = viewModelScope.launch {
        AgentAutomationWorker.cancel(app, automation.id)
        repo.deleteAutomation(automation)
    }

    fun setThemePalette(palette: ThemePalette) = viewModelScope.launch {
        settings.setThemePalette(palette)
    }

    fun setFontStyle(option: FontStyleOption) = viewModelScope.launch {
        settings.setFontStyle(option)
    }

    fun setThemeMode(mode: ThemeModeOption) = viewModelScope.launch {
        settings.setThemeMode(mode)
    }

    fun setStrictConfirmations(enabled: Boolean) = viewModelScope.launch {
        settings.setStrictConfirmations(enabled)
    }

    fun setFloatingOverlayEnabled(enabled: Boolean) = viewModelScope.launch {
        settings.setFloatingOverlayEnabled(enabled)
        if (enabled) {
            FloatingOverlayService.start(app)
        } else {
            FloatingOverlayService.stop(app)
        }
    }

    fun importLocalModel(uri: Uri) = viewModelScope.launch {
        val result = app.modelManager.importModelFromUri(uri)
        result.onSuccess { info ->
            refreshModels()
            selectLocalModel(info.absolutePath, info.name)
        }.onFailure { err ->
            _statusBanner.value = err.message ?: "Model import failed."
        }
    }

    fun selectLocalModel(path: String?, name: String) = viewModelScope.launch {
        val loadResult = app.aiEngine.loadModel(path)
        settings.setSelectedModel(path, name)
        _statusBanner.value = loadResult.fold(
            onSuccess = { "Active on-device engine: $it" },
            onFailure = { it.message ?: "Failed to initialize model." }
        )
    }

    fun deleteLocalModel(model: LocalModelInfo) = viewModelScope.launch {
        val prefs = preferences.value
        if (prefs.selectedModelPath == model.absolutePath) {
            app.aiEngine.unloadModel()
            settings.setSelectedModel(null, "Built-in Offline Planner")
        }
        app.modelManager.deleteModel(model.absolutePath)
        refreshModels()
    }
}
