package com.elitegents.app.core.security

import com.elitegents.app.core.model.RiskLevel

data class RiskAssessment(
    val riskLevel: RiskLevel,
    val requiresConfirmation: Boolean,
    val reason: String
)

object ConfirmationGate {
    private val destructiveKeywords = listOf(
        "delete", "remove", "erase", "wipe", "uninstall", "reset",
        "clear all", "format", "send", "call", "dial", "pay", "transfer"
    )

    fun assess(
        toolName: String,
        arguments: Map<String, String>,
        rawInstruction: String = "",
        strictConfirmations: Boolean = true
    ): RiskAssessment {
        val lowerInstruction = rawInstruction.lowercase()
        val hasDestructiveWord = destructiveKeywords.any { lowerInstruction.contains(it) }

        return when (toolName) {
            "delete_file" -> RiskAssessment(
                riskLevel = RiskLevel.CRITICAL,
                requiresConfirmation = true,
                reason = "Deleting '${arguments["path"] ?: "file"}' is permanent and cannot be undone."
            )
            "dismiss_all_notifications" -> RiskAssessment(
                riskLevel = RiskLevel.MEDIUM,
                requiresConfirmation = strictConfirmations,
                reason = "Dismisses all clearable notifications currently in the shade."
            )
            "send_notification_reply" -> RiskAssessment(
                riskLevel = RiskLevel.HIGH,
                requiresConfirmation = true,
                reason = "Sends an external reply message on your behalf."
            )
            "change_system_setting" -> RiskAssessment(
                riskLevel = RiskLevel.MEDIUM,
                requiresConfirmation = strictConfirmations,
                reason = "Modifies device setting '${arguments["setting"] ?: "unknown"}'."
            )
            "accessibility_click", "accessibility_type" -> {
                if (hasDestructiveWord || strictConfirmations && toolName == "accessibility_type") {
                    RiskAssessment(
                        riskLevel = if (hasDestructiveWord) RiskLevel.HIGH else RiskLevel.MEDIUM,
                        requiresConfirmation = hasDestructiveWord,
                        reason = if (hasDestructiveWord) {
                            "Automated UI interaction appears to trigger a sensitive or irreversible action."
                        } else {
                            "Types text into the currently active application."
                        }
                    )
                } else {
                    RiskAssessment(RiskLevel.LOW, false, "Standard UI action.")
                }
            }
            "create_calendar_event", "create_alarm", "create_reminder" -> RiskAssessment(
                riskLevel = RiskLevel.LOW,
                requiresConfirmation = false,
                reason = "Local schedule entry creation."
            )
            "open_app", "list_files", "read_file", "search_contacts",
            "read_notifications", "inspect_screen", "copy_clipboard",
            "open_settings_panel", "create_file", "device_status" -> RiskAssessment(
                riskLevel = RiskLevel.LOW,
                requiresConfirmation = false,
                reason = "Safe authorized local operation."
            )
            else -> RiskAssessment(
                riskLevel = RiskLevel.MEDIUM,
                requiresConfirmation = strictConfirmations,
                reason = "Unrecognized or complex tool '$toolName' requires review."
            )
        }
    }
}
