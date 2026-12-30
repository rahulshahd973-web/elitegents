package com.elitegents.app.engine

import com.elitegents.app.core.model.AgentStep
import com.elitegents.app.core.security.ConfirmationGate
import java.util.UUID

object TaskPlanner {

    fun plan(instruction: String, strictConfirmations: Boolean = true): List<AgentStep> {
        val raw = instruction.trim()
        val lower = raw.lowercase()
        val steps = mutableListOf<AgentStep>()

        fun addStep(title: String, toolName: String, args: Map<String, String> = emptyMap()) {
            val assessment = ConfirmationGate.assess(
                toolName = toolName,
                arguments = args,
                rawInstruction = raw,
                strictConfirmations = strictConfirmations
            )
            steps.add(
                AgentStep(
                    id = UUID.randomUUID().toString(),
                    index = steps.size,
                    title = title,
                    toolName = toolName,
                    arguments = args,
                    riskLevel = assessment.riskLevel,
                    requiresConfirmation = assessment.requiresConfirmation
                )
            )
        }

        // Support chained commands separated by " and then ", " then ", or ";"
        val clauses = raw.split(Regex("\\s+(?:and then|then)\\s+|;\\s*", RegexOption.IGNORE_CASE))
            .map { it.trim() }
            .filter { it.isNotEmpty() }

        if (clauses.size > 1) {
            clauses.forEach { clause ->
                steps.addAll(planSingleClause(clause, strictConfirmations, startIndex = steps.size))
            }
            return steps
        }

        when {
            lower.startsWith("open settings") || lower.contains("wifi setting") ||
                lower.contains("bluetooth setting") || lower.contains("display setting") -> {
                val panel = when {
                    lower.contains("wifi") || lower.contains("wi-fi") -> "wifi"
                    lower.contains("bluetooth") -> "bluetooth"
                    lower.contains("display") || lower.contains("brightness") -> "display"
                    lower.contains("battery") -> "battery"
                    lower.contains("sound") || lower.contains("volume") -> "sound"
                    else -> "main"
                }
                addStep("Open $panel settings", "open_settings_panel", mapOf("panel" to panel))
            }

            lower.startsWith("open ") || lower.startsWith("launch ") -> {
                val target = raw.replaceFirst(Regex("^(open|launch)\\s+", RegexOption.IGNORE_CASE), "").trim()
                addStep("Open app '$target'", "open_app", mapOf("app" to target))
            }

            lower.contains("brightness") -> {
                val match = Regex("(\\d{1,3})").find(lower)
                val level = match?.groupValues?.get(1)?.toIntOrNull()?.coerceIn(5, 100)?.toString() ?: "60"
                addStep(
                    "Set screen brightness to $level%",
                    "change_system_setting",
                    mapOf("setting" to "brightness", "value" to level)
                )
            }

            lower.contains("alarm") || lower.startsWith("wake me") -> {
                val timeMatch = Regex("(\\d{1,2}):(\\d{2})").find(lower)
                val hour = timeMatch?.groupValues?.get(1) ?: "7"
                val minute = timeMatch?.groupValues?.get(2) ?: "0"
                val label = raw.substringAfter("for ", "").ifBlank { "Elitegents Alarm" }
                addStep(
                    "Create alarm for $hour:${minute.padStart(2, '0')}",
                    "create_alarm",
                    mapOf("hour" to hour, "minute" to minute, "label" to label)
                )
            }

            lower.contains("remind") || lower.contains("calendar") || lower.contains("event") -> {
                val title = raw.replaceFirst(
                    Regex("^(remind me to|create (a )?(reminder|event|calendar event)( for| to)?)\\s*", RegexOption.IGNORE_CASE),
                    ""
                ).trim().ifBlank { "Elitegents Reminder" }
                addStep(
                    "Create calendar reminder: $title",
                    "create_calendar_event",
                    mapOf("title" to title)
                )
            }

            lower.contains("dismiss all notification") || lower.contains("clear all notification") -> {
                addStep("Dismiss all clearable notifications", "dismiss_all_notifications")
            }

            lower.contains("notification") -> {
                addStep("Read active notifications", "read_notifications")
            }

            lower.contains("inspect screen") || lower.contains("read screen") || lower.contains("what is on") -> {
                addStep("Inspect active screen elements", "inspect_screen")
            }

            lower.startsWith("click ") || lower.startsWith("tap ") -> {
                val target = raw.replaceFirst(Regex("^(click|tap)\\s+", RegexOption.IGNORE_CASE), "").trim()
                addStep("Tap '$target' on screen", "accessibility_click", mapOf("text" to target))
            }

            lower.startsWith("type ") -> {
                val text = raw.replaceFirst(Regex("^type\\s+", RegexOption.IGNORE_CASE), "").trim()
                addStep("Type text into active field", "accessibility_type", mapOf("text" to text))
            }

            lower.contains("delete file") || lower.contains("remove file") -> {
                val path = raw.replaceFirst(Regex("^(delete|remove)\\s+file\\s+", RegexOption.IGNORE_CASE), "").trim()
                addStep("Delete file '$path'", "delete_file", mapOf("path" to path))
            }

            lower.contains("create file") || lower.contains("write note") || lower.contains("save note") -> {
                val content = raw.substringAfter(":", "").ifBlank { raw }
                val fileName = if (lower.contains("note")) "note_${System.currentTimeMillis()}.txt" else "agent_output_${System.currentTimeMillis()}.txt"
                addStep(
                    "Save file '$fileName' in workspace",
                    "create_file",
                    mapOf("name" to fileName, "content" to content.trim())
                )
            }

            lower.contains("list file") || lower.contains("show file") || lower.contains("files") -> {
                addStep("List agent workspace files", "list_files")
            }

            lower.contains("contact") || lower.startsWith("find ") || lower.startsWith("who is ") -> {
                val query = raw.replaceFirst(
                    Regex("^(search contact|find contact|find|who is)\\s+", RegexOption.IGNORE_CASE),
                    ""
                ).trim()
                addStep("Search contacts for '$query'", "search_contacts", mapOf("query" to query))
            }

            lower.startsWith("copy ") -> {
                val text = raw.replaceFirst(Regex("^copy\\s+", RegexOption.IGNORE_CASE), "").trim()
                addStep("Copy text to clipboard", "copy_clipboard", mapOf("text" to text))
            }

            lower.contains("back") && lower.length <= 16 -> {
                addStep("Press global Back", "global_back")
            }

            lower.contains("home") && lower.length <= 16 -> {
                addStep("Press global Home", "global_home")
            }

            else -> {
                addStep("Inspect device status", "device_status")
            }
        }

        return steps
    }

    private fun planSingleClause(
        clause: String,
        strictConfirmations: Boolean,
        startIndex: Int
    ): List<AgentStep> {
        return plan(clause, strictConfirmations).mapIndexed { offset, step ->
            step.copy(index = startIndex + offset)
        }
    }
}
