package com.elitegents.app.service

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.elitegents.app.ElitegentsApplication
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class BootCompletedReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED) return
        val app = context.applicationContext as ElitegentsApplication
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                app.repository.getEnabledAutomations().forEach { automation ->
                    AgentAutomationWorker.schedule(
                        context = context,
                        automationId = automation.id,
                        agentId = automation.agentId,
                        instruction = automation.instruction,
                        intervalMinutes = automation.intervalMinutes
                    )
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}
