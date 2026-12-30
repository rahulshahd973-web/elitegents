package com.elitegents.app

import android.app.Application
import com.elitegents.app.data.local.ElitegentsDatabase
import com.elitegents.app.data.preferences.SettingsDataStore
import com.elitegents.app.data.repository.ElitegentsRepository
import com.elitegents.app.engine.AgentExecutionEngine
import com.elitegents.app.engine.LocalModelManager
import com.elitegents.app.engine.OnDeviceAiEngine
import com.elitegents.app.engine.ToolRegistry
import com.elitegents.app.service.AgentForegroundService
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class ElitegentsApplication : Application() {

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    lateinit var database: ElitegentsDatabase
        private set
    lateinit var repository: ElitegentsRepository
        private set
    lateinit var settingsDataStore: SettingsDataStore
        private set
    lateinit var modelManager: LocalModelManager
        private set
    lateinit var aiEngine: OnDeviceAiEngine
        private set
    lateinit var toolRegistry: ToolRegistry
        private set
    lateinit var executionEngine: AgentExecutionEngine
        private set

    override fun onCreate() {
        super.onCreate()
        AgentForegroundService.ensureChannels(this)
        database = ElitegentsDatabase.getInstance(this)
        repository = ElitegentsRepository(database)
        settingsDataStore = SettingsDataStore(this)
        modelManager = LocalModelManager(this)
        aiEngine = OnDeviceAiEngine(this)
        toolRegistry = ToolRegistry(this)
        executionEngine = AgentExecutionEngine(
            context = this,
            repository = repository,
            settingsDataStore = settingsDataStore,
            aiEngine = aiEngine,
            toolRegistry = toolRegistry
        )

        appScope.launch {
            repository.ensureDefaultAgents()
            val prefs = settingsDataStore.preferences.first()
            if (!prefs.selectedModelPath.isNullOrBlank()) {
                aiEngine.loadModel(prefs.selectedModelPath)
            }
        }
    }
}
