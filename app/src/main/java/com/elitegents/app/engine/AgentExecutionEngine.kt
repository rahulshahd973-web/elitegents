package com.elitegents.app.engine

import android.content.Context
import com.elitegents.app.core.model.AgentStatus
import com.elitegents.app.core.model.AgentStep
import com.elitegents.app.core.model.PendingConfirmation
import com.elitegents.app.data.local.AgentEntity
import com.elitegents.app.data.preferences.SettingsDataStore
import com.elitegents.app.data.repository.ElitegentsRepository
import com.elitegents.app.service.AgentForegroundService
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.util.concurrent.ConcurrentHashMap

class AgentExecutionEngine(
    private val context: Context,
    private val repository: ElitegentsRepository,
    private val settingsDataStore: SettingsDataStore,
    val aiEngine: OnDeviceAiEngine,
    private val toolRegistry: ToolRegistry
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val activeJobs = ConcurrentHashMap<Long, Job>()
    private val pausedAgents = ConcurrentHashMap.newKeySet<Long>()
    private val confirmationWaiters = ConcurrentHashMap<Long, CompletableDeferred<Boolean>>()

    private val _pendingConfirmation = MutableStateFlow<PendingConfirmation?>(null)
    val pendingConfirmation: StateFlow<PendingConfirmation?> = _pendingConfirmation.asStateFlow()

    private val _activeStepFeed = MutableStateFlow<Map<Long, List<AgentStep>>>(emptyMap())
    val activeStepFeed: StateFlow<Map<Long, List<AgentStep>>> = _activeStepFeed.asStateFlow()

    fun submitCommand(agent: AgentEntity, instruction: String) {
        scope.launch {
            executeInstruction(agent, instruction, fromBackground = false)
        }
    }

    fun submitQuickCommand(instruction: String) {
        scope.launch {
            val agents = repository.observeAgents().first()
            val target = agents.firstOrNull { it.isEnabled } ?: return@launch
            executeInstruction(target, instruction, fromBackground = true)
        }
    }

    suspend fun executeInstruction(
        agent: AgentEntity,
        instruction: String,
        fromBackground: Boolean
    ) {
        val prefs = settingsDataStore.preferences.first()
        val taskId = repository.createTask(agent, instruction)
        if (!fromBackground) {
            repository.addMessage(agent.id, "USER", instruction)
        }
        repository.setAgentStatus(agent.id, AgentStatus.PLANNING)
        repository.log(taskId, agent.id, "INFO", "Task Started", instruction)

        val job = scope.launch {
            try {
                AgentForegroundService.updateStatus(
                    context = context,
                    title = "${agent.name} planning…",
                    content = instruction,
                    progress = 5
                )

                val steps = TaskPlanner.plan(instruction, prefs.strictConfirmations).toMutableList()
                publishSteps(taskId, steps)
                val task = repository.getTask(taskId)
                if (task != null) {
                    repository.updateTask(
                        task.copy(
                            status = AgentStatus.RUNNING,
                            totalSteps = steps.size,
                            progressMessage = "Planned ${steps.size} step(s)"
                        )
                    )
                }

                val outputs = mutableListOf<String>()
                var allSucceeded = true

                for (i in steps.indices) {
                    waitIfPaused(agent.id, taskId)
                    if (!activeJobs.containsKey(agent.id)) {
                        repository.updateTaskState(taskId, AgentStatus.STOPPED, "Stopped by user")
                        return@launch
                    }

                    val step = steps[i]
                    if (step.requiresConfirmation) {
                        repository.setAgentStatus(agent.id, AgentStatus.AWAITING_CONFIRMATION)
                        repository.updateTaskState(
                            taskId,
                            AgentStatus.AWAITING_CONFIRMATION,
                            "Awaiting approval: ${step.title}"
                        )
                        repository.log(
                            taskId,
                            agent.id,
                            "CONFIRM",
                            "Confirmation Required",
                            "${step.title} (${step.riskLevel})"
                        )
                        val approved = awaitUserConfirmation(taskId, agent, step)
                        if (!approved) {
                            outputs.add("Skipped '${step.title}' (declined by user).")
                            repository.log(taskId, agent.id, "WARN", "Step Declined", step.title)
                            allSucceeded = false
                            continue
                        }
                    }

                    repository.setAgentStatus(agent.id, AgentStatus.RUNNING)
                    val pct = (((i + 1).toFloat() / steps.size.coerceAtLeast(1)) * 90f).toInt()
                    AgentForegroundService.updateStatus(
                        context = context,
                        title = "${agent.name} (${i + 1}/${steps.size})",
                        content = step.title,
                        progress = pct
                    )
                    repository.updateTaskState(taskId, AgentStatus.RUNNING, step.title)

                    val result = toolRegistry.execute(step)
                    // Basic verification & single retry for transient failures on safe steps
                    val finalResult = if (!result.success && !step.requiresConfirmation && step.toolName == "inspect_screen") {
                        delay(300)
                        toolRegistry.execute(step)
                    } else {
                        result
                    }

                    repository.log(
                        taskId,
                        agent.id,
                        if (finalResult.success) "TOOL" else "ERROR",
                        step.title,
                        finalResult.output
                    )
                    outputs.add(finalResult.output)
                    if (!finalResult.success) allSucceeded = false
                }

                val memoryText = repository.getAgentMemory(agent.id)
                    .joinToString("\n") { "${it.memoryKey}: ${it.memoryValue}" }

                val finalReply = if (aiEngine.isExternalModelLoaded) {
                    val toolSummary = outputs.joinToString("\n")
                    aiEngine.generateResponse(
                        systemPrompt = agent.systemPrompt,
                        memoryContext = memoryText,
                        userPrompt = "Instruction: $instruction\nReal tool execution output:\n$toolSummary\nSummarize concisely for the user."
                    )
                } else {
                    outputs.joinToString("\n\n").ifBlank { "Task completed." }
                }

                val finalStatus = if (allSucceeded) AgentStatus.COMPLETED else AgentStatus.FAILED
                repository.getTask(taskId)?.let {
                    repository.updateTask(
                        it.copy(
                            status = finalStatus,
                            currentStepIndex = steps.size,
                            progressMessage = if (allSucceeded) "Completed" else "Finished with warnings",
                            resultSummary = finalReply,
                            updatedAt = System.currentTimeMillis()
                        )
                    )
                }
                repository.setAgentStatus(agent.id, AgentStatus.IDLE)
                repository.addMessage(agent.id, "AGENT", finalReply)
                repository.log(taskId, agent.id, "INFO", "Task ${finalStatus.name}", finalReply)
            } catch (ex: Exception) {
                repository.setAgentStatus(agent.id, AgentStatus.FAILED)
                repository.updateTaskState(taskId, AgentStatus.FAILED, ex.message ?: "Execution failed")
                repository.log(taskId, agent.id, "ERROR", "Task Failed", ex.stackTraceToString().take(500))
            } finally {
                activeJobs.remove(agent.id)
                pausedAgents.remove(agent.id)
                if (activeJobs.isEmpty()) {
                    AgentForegroundService.stop(context)
                }
            }
        }

        activeJobs[agent.id] = job
    }

    private suspend fun awaitUserConfirmation(
        taskId: Long,
        agent: AgentEntity,
        step: AgentStep
    ): Boolean {
        val waiter = CompletableDeferred<Boolean>()
        confirmationWaiters[taskId] = waiter
        _pendingConfirmation.value = PendingConfirmation(
            taskId = taskId,
            agentId = agent.id,
            agentName = agent.name,
            stepTitle = step.title,
            toolName = step.toolName,
            reason = "Confirm before ${agent.name} executes '${step.title}'.",
            riskLevel = step.riskLevel
        )
        return try {
            waiter.await()
        } finally {
            confirmationWaiters.remove(taskId)
            if (_pendingConfirmation.value?.taskId == taskId) {
                _pendingConfirmation.value = null
            }
        }
    }

    fun resolveConfirmation(taskId: Long, approved: Boolean) {
        confirmationWaiters[taskId]?.complete(approved)
    }

    fun pauseAgent(agentId: Long) {
        pausedAgents.add(agentId)
        scope.launch {
            repository.setAgentStatus(agentId, AgentStatus.PAUSED)
            repository.log(-1L, agentId, "INFO", "Agent Paused", "Execution paused by user.")
        }
    }

    fun resumeAgent(agentId: Long) {
        pausedAgents.remove(agentId)
        scope.launch {
            repository.setAgentStatus(
                agentId,
                if (activeJobs.containsKey(agentId)) AgentStatus.RUNNING else AgentStatus.IDLE
            )
            repository.log(-1L, agentId, "INFO", "Agent Resumed", "Execution resumed by user.")
        }
    }

    fun stopAgent(agentId: Long) {
        pausedAgents.remove(agentId)
        activeJobs.remove(agentId)?.cancel()
        confirmationWaiters.values.forEach { it.complete(false) }
        scope.launch {
            repository.setAgentStatus(agentId, AgentStatus.STOPPED)
            repository.log(-1L, agentId, "WARN", "Agent Stopped", "Stopped by user.")
        }
    }

    fun emergencyStopAll() {
        pausedAgents.clear()
        activeJobs.values.forEach { it.cancel() }
        activeJobs.clear()
        confirmationWaiters.values.forEach { it.complete(false) }
        confirmationWaiters.clear()
        _pendingConfirmation.value = null
        scope.launch {
            repository.emergencyStopAll()
        }
        AgentForegroundService.stop(context)
    }

    private suspend fun waitIfPaused(agentId: Long, taskId: Long) {
        while (pausedAgents.contains(agentId)) {
            repository.updateTaskState(taskId, AgentStatus.PAUSED, "Paused by user")
            delay(250)
        }
    }

    private fun publishSteps(taskId: Long, steps: List<AgentStep>) {
        _activeStepFeed.value = _activeStepFeed.value + (taskId to steps)
    }
}
