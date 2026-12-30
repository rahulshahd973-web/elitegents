package com.elitegents.app.core.model

enum class AgentStatus {
    IDLE,
    PLANNING,
    RUNNING,
    AWAITING_CONFIRMATION,
    PAUSED,
    STOPPED,
    COMPLETED,
    FAILED
}

enum class AgentCapability(val label: String) {
    APP_CONTROL("App Control"),
    ACCESSIBILITY("UI Automation"),
    NOTIFICATIONS("Notifications"),
    FILES("Files & Media"),
    ALARMS_REMINDERS("Alarms & Reminders"),
    CALENDAR("Calendar"),
    CONTACTS("Contacts"),
    SETTINGS("Device Settings"),
    VOICE("Voice Commands"),
    CLIPBOARD("Clipboard"),
    CAMERA("Camera")
}

enum class RiskLevel {
    LOW,
    MEDIUM,
    HIGH,
    CRITICAL
}

enum class ThemePalette(val label: String) {
    DYNAMIC("Dynamic System"),
    VIOLET_PULSE("Violet Pulse"),
    CYBER_TEAL("Cyber Teal"),
    CORAL_NOVA("Coral Nova"),
    AMBER_SPARK("Amber Spark")
}

enum class FontStyleOption(val label: String) {
    EXPRESSIVE_SANS("Expressive Sans"),
    MODERN_ROUNDED("Editorial Serif"),
    TECHNICAL_MONO("Technical Mono")
}

enum class ThemeModeOption(val label: String) {
    SYSTEM("System"),
    LIGHT("Light"),
    DARK("Dark")
}

data class AgentStep(
    val id: String,
    val index: Int,
    val title: String,
    val toolName: String,
    val arguments: Map<String, String> = emptyMap(),
    val riskLevel: RiskLevel = RiskLevel.LOW,
    val requiresConfirmation: Boolean = false,
    val status: StepStatus = StepStatus.PENDING,
    val resultSummary: String? = null
)

enum class StepStatus {
    PENDING,
    RUNNING,
    AWAITING_CONFIRMATION,
    SUCCEEDED,
    FAILED,
    SKIPPED
}

data class CapturedNotification(
    val key: String,
    val packageName: String,
    val appName: String,
    val title: String,
    val text: String,
    val postTime: Long
)

data class PendingConfirmation(
    val taskId: Long,
    val agentId: Long,
    val agentName: String,
    val stepTitle: String,
    val toolName: String,
    val reason: String,
    val riskLevel: RiskLevel
)
