package com.elitegents.app.service

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import com.elitegents.app.ElitegentsApplication
import java.util.concurrent.TimeUnit

class AgentAutomationWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val agentId = inputData.getLong(KEY_AGENT_ID, -1L)
        val instruction = inputData.getString(KEY_INSTRUCTION).orEmpty()
        if (agentId <= 0 || instruction.isBlank()) return Result.failure()

        val app = applicationContext as ElitegentsApplication
        val agent = app.repository.getAgent(agentId) ?: return Result.failure()
        app.executionEngine.executeInstruction(agent, instruction, fromBackground = true)
        return Result.success()
    }

    companion object {
        const val KEY_AGENT_ID = "agent_id"
        const val KEY_INSTRUCTION = "instruction"

        fun schedule(
            context: Context,
            automationId: Long,
            agentId: Long,
            instruction: String,
            intervalMinutes: Long
        ) {
            val safeInterval = intervalMinutes.coerceAtLeast(15L)
            val request = PeriodicWorkRequestBuilder<AgentAutomationWorker>(
                safeInterval, TimeUnit.MINUTES
            )
                .setInputData(
                    workDataOf(
                        KEY_AGENT_ID to agentId,
                        KEY_INSTRUCTION to instruction
                    )
                )
                .addTag("elitegents_automation_$automationId")
                .build()

            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                "elitegents_automation_$automationId",
                ExistingPeriodicWorkPolicy.UPDATE,
                request
            )
        }

        fun cancel(context: Context, automationId: Long) {
            WorkManager.getInstance(context)
                .cancelUniqueWork("elitegents_automation_$automationId")
        }
    }
}
