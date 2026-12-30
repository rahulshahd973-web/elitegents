package com.elitegents.app

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.speech.RecognizerIntent
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SmartToy
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import com.elitegents.app.data.local.AgentEntity
import com.elitegents.app.ui.components.ConfirmationPromptDialog
import com.elitegents.app.ui.screens.AgentChatScreen
import com.elitegents.app.ui.screens.AgentsScreen
import com.elitegents.app.ui.screens.DashboardScreen
import com.elitegents.app.ui.screens.OnboardingScreen
import com.elitegents.app.ui.screens.PermissionsScreen
import com.elitegents.app.ui.screens.SettingsScreen
import com.elitegents.app.ui.screens.TasksLogsScreen
import com.elitegents.app.ui.theme.ElitegentsTheme
import com.elitegents.app.ui.viewmodel.MainViewModel

private enum class NavTab(val label: String, val icon: ImageVector) {
    HOME("Home", Icons.Rounded.Dashboard),
    AGENTS("Agents", Icons.Rounded.SmartToy),
    TASKS("Activity", Icons.Rounded.History),
    ACCESS("Access", Icons.Rounded.Security),
    SETTINGS("Settings", Icons.Rounded.Settings)
}

class MainActivity : ComponentActivity() {

    private val viewModel: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            ElitegentsRoot(viewModel = viewModel)
        }
    }

    override fun onResume() {
        super.onResume()
        viewModel.refreshPermissions()
    }
}

@Composable
private fun ElitegentsRoot(viewModel: MainViewModel) {
    val prefs by viewModel.preferences.collectAsState()
    val agents by viewModel.agents.collectAsState()
    val tasks by viewModel.tasks.collectAsState()
    val logs by viewModel.logs.collectAsState()
    val automations by viewModel.automations.collectAsState()
    val permissions by viewModel.permissions.collectAsState()
    val installedModels by viewModel.installedModels.collectAsState()
    val pendingConfirmation by viewModel.pendingConfirmation.collectAsState()
    val statusBanner by viewModel.statusBanner.collectAsState()

    var currentTab by remember { mutableStateOf(NavTab.HOME) }
    var activeChatAgent by remember { mutableStateOf<AgentEntity?>(null) }
    var pendingVoiceAgent by remember { mutableStateOf<AgentEntity?>(null) }
    val snackbarHostState = remember { SnackbarHostState() }

    val runtimePermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) {
        viewModel.refreshPermissions()
    }

    val modelPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            viewModel.importLocalModel(uri)
        }
    }

    val voiceLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val spoken = result.data
                ?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
                ?.firstOrNull()
            if (!spoken.isNullOrBlank()) {
                val target = pendingVoiceAgent
                if (target != null) {
                    viewModel.runCommand(target, spoken)
                } else {
                    viewModel.runQuickCommand(spoken)
                }
            }
        }
        pendingVoiceAgent = null
    }

    fun launchVoice(agent: AgentEntity? = null) {
        pendingVoiceAgent = agent
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_PROMPT, "Speak a command for Elitegents")
        }
        runCatching { voiceLauncher.launch(intent) }
    }

    LaunchedEffect(statusBanner) {
        statusBanner?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.clearBanner()
        }
    }

    ElitegentsTheme(
        palette = prefs.themePalette,
        fontStyle = prefs.fontStyle,
        themeMode = prefs.themeMode
    ) {
        pendingConfirmation?.let { confirm ->
            ConfirmationPromptDialog(
                confirmation = confirm,
                onApprove = { viewModel.resolveConfirmation(confirm.taskId, true) },
                onDecline = { viewModel.resolveConfirmation(confirm.taskId, false) }
            )
        }

        if (!prefs.onboardingCompleted) {
            Scaffold(snackbarHost = { SnackbarHost(snackbarHostState) }) { padding ->
                Box(modifier = Modifier.fillMaxSize().padding(padding)) {
                    OnboardingScreen(
                        permissions = permissions,
                        onRequestRuntime = { runtimePermLauncher.launch(it.toTypedArray()) },
                        onRefresh = viewModel::refreshPermissions,
                        onFinish = viewModel::completeOnboarding
                    )
                }
            }
            return@ElitegentsTheme
        }

        val chatAgent = activeChatAgent
        if (chatAgent != null) {
            val messages by viewModel.messagesForAgent(chatAgent.id).collectAsState(initial = emptyList())
            val memories by viewModel.memoryForAgent(chatAgent.id).collectAsState(initial = emptyList())
            val liveAgent = agents.firstOrNull { it.id == chatAgent.id } ?: chatAgent

            Scaffold(snackbarHost = { SnackbarHost(snackbarHostState) }) { padding ->
                Box(modifier = Modifier.fillMaxSize().padding(padding)) {
                    AgentChatScreen(
                        agent = liveAgent,
                        messages = messages,
                        memories = memories,
                        onBack = { activeChatAgent = null },
                        onSend = { viewModel.runCommand(liveAgent, it) },
                        onVoice = { launchVoice(liveAgent) },
                        onPause = { viewModel.pauseAgent(liveAgent.id) },
                        onResume = { viewModel.resumeAgent(liveAgent.id) },
                        onStop = { viewModel.stopAgent(liveAgent.id) },
                        onClearChat = { viewModel.clearChat(liveAgent.id) },
                        onAddMemory = { k, v -> viewModel.addMemory(liveAgent.id, k, v) }
                    )
                }
            }
            return@ElitegentsTheme
        }

        Scaffold(
            snackbarHost = { SnackbarHost(snackbarHostState) },
            bottomBar = {
                NavigationBar {
                    NavTab.entries.forEach { tab ->
                        NavigationBarItem(
                            selected = currentTab == tab,
                            onClick = { currentTab = tab },
                            icon = { Icon(tab.icon, contentDescription = tab.label) },
                            label = { Text(tab.label) }
                        )
                    }
                }
            }
        ) { padding ->
            Box(modifier = Modifier.fillMaxSize().padding(padding)) {
                when (currentTab) {
                    NavTab.HOME -> DashboardScreen(
                        prefs = prefs,
                        agents = agents,
                        tasks = tasks,
                        permissions = permissions,
                        onQuickCommand = viewModel::runQuickCommand,
                        onVoiceCommand = { launchVoice(null) },
                        onEmergencyStop = viewModel::emergencyStopAll,
                        onToggleOverlay = viewModel::setFloatingOverlayEnabled,
                        onOpenAgent = { activeChatAgent = it },
                        onOpenPermissions = { currentTab = NavTab.ACCESS }
                    )
                    NavTab.AGENTS -> AgentsScreen(
                        agents = agents,
                        onCreateAgent = viewModel::saveAgent,
                        onDeleteAgent = viewModel::deleteAgent,
                        onPauseAgent = viewModel::pauseAgent,
                        onResumeAgent = viewModel::resumeAgent,
                        onStopAgent = viewModel::stopAgent,
                        onOpenChat = { activeChatAgent = it }
                    )
                    NavTab.TASKS -> TasksLogsScreen(
                        agents = agents,
                        tasks = tasks,
                        logs = logs,
                        automations = automations,
                        onClearFinishedTasks = viewModel::clearFinishedTasks,
                        onClearLogs = viewModel::clearLogs,
                        onAddAutomation = viewModel::addAutomation,
                        onToggleAutomation = viewModel::toggleAutomation,
                        onDeleteAutomation = viewModel::deleteAutomation
                    )
                    NavTab.ACCESS -> PermissionsScreen(
                        permissions = permissions,
                        onRequestRuntime = { runtimePermLauncher.launch(it.toTypedArray()) },
                        onRefresh = viewModel::refreshPermissions
                    )
                    NavTab.SETTINGS -> SettingsScreen(
                        prefs = prefs,
                        installedModels = installedModels,
                        onSelectPalette = viewModel::setThemePalette,
                        onSelectFont = viewModel::setFontStyle,
                        onSelectThemeMode = viewModel::setThemeMode,
                        onToggleStrictConfirmations = viewModel::setStrictConfirmations,
                        onToggleOverlay = viewModel::setFloatingOverlayEnabled,
                        onImportModelClick = { modelPickerLauncher.launch(arrayOf("*/*")) },
                        onSelectModel = viewModel::selectLocalModel,
                        onDeleteModel = viewModel::deleteLocalModel
                    )
                }
            }
        }
    }
}
