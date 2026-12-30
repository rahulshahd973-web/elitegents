package com.elitegents.app.engine

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.os.BatteryManager
import android.os.StatFs
import android.provider.AlarmClock
import android.provider.CalendarContract
import android.provider.ContactsContract
import android.provider.Settings
import com.elitegents.app.core.model.AgentStep
import com.elitegents.app.service.ElitegentsAccessibilityService
import com.elitegents.app.service.ElitegentsNotificationListener
import java.io.File
import java.text.DateFormat
import java.util.Date

data class ToolResult(
    val success: Boolean,
    val output: String
)

class ToolRegistry(private val context: Context) {

    private val workspaceDir: File
        get() = File(context.filesDir, "workspace").apply { mkdirs() }

    fun execute(step: AgentStep): ToolResult {
        return runCatching {
            when (step.toolName) {
                "open_app" -> openApp(step.arguments["app"].orEmpty())
                "open_settings_panel" -> openSettingsPanel(step.arguments["panel"].orEmpty())
                "change_system_setting" -> changeSetting(
                    step.arguments["setting"].orEmpty(),
                    step.arguments["value"].orEmpty()
                )
                "create_alarm" -> createAlarm(
                    step.arguments["hour"]?.toIntOrNull() ?: 7,
                    step.arguments["minute"]?.toIntOrNull() ?: 0,
                    step.arguments["label"] ?: "Elitegents Alarm"
                )
                "create_calendar_event" -> createCalendarEvent(step.arguments["title"] ?: "Elitegents Reminder")
                "read_notifications" -> readNotifications()
                "dismiss_all_notifications" -> dismissAllNotifications()
                "inspect_screen" -> inspectScreen()
                "accessibility_click" -> clickOnScreen(step.arguments["text"].orEmpty())
                "accessibility_type" -> typeOnScreen(step.arguments["text"].orEmpty())
                "global_back" -> performGlobal { it.performGlobalBack() }
                "global_home" -> performGlobal { it.performGlobalHome() }
                "list_files" -> listWorkspaceFiles()
                "create_file" -> createWorkspaceFile(
                    step.arguments["name"] ?: "note.txt",
                    step.arguments["content"].orEmpty()
                )
                "delete_file" -> deleteWorkspaceFile(step.arguments["path"].orEmpty())
                "search_contacts" -> searchContacts(step.arguments["query"].orEmpty())
                "copy_clipboard" -> copyToClipboard(step.arguments["text"].orEmpty())
                "device_status" -> deviceStatus()
                else -> ToolResult(false, "Unknown tool: ${step.toolName}")
            }
        }.getOrElse { ex ->
            ToolResult(false, "Execution error: ${ex.message ?: ex.javaClass.simpleName}")
        }
    }

    private fun openApp(query: String): ToolResult {
        if (query.isBlank()) return ToolResult(false, "No app name specified.")
        val pm = context.packageManager
        val intent = Intent(Intent.ACTION_MAIN, null).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
        }
        val apps = pm.queryIntentActivities(intent, 0)
        val match = apps.firstOrNull {
            val label = it.loadLabel(pm).toString()
            label.equals(query, ignoreCase = true) ||
                it.activityInfo.packageName.equals(query, ignoreCase = true)
        } ?: apps.firstOrNull {
            val label = it.loadLabel(pm).toString()
            label.contains(query, ignoreCase = true) ||
                it.activityInfo.packageName.contains(query, ignoreCase = true)
        } ?: return ToolResult(false, "No installed app matched '$query'.")

        val launch = pm.getLaunchIntentForPackage(match.activityInfo.packageName)
            ?.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            ?: return ToolResult(false, "Matched app has no launch intent.")

        val appLabel = match.loadLabel(pm).toString()
        context.startActivity(launch)
        return ToolResult(true, "Launched $appLabel (${match.activityInfo.packageName}).")
    }

    private fun openSettingsPanel(panel: String): ToolResult {
        val action = when (panel) {
            "wifi" -> Settings.ACTION_WIFI_SETTINGS
            "bluetooth" -> Settings.ACTION_BLUETOOTH_SETTINGS
            "display" -> Settings.ACTION_DISPLAY_SETTINGS
            "battery" -> Settings.ACTION_BATTERY_SAVER_SETTINGS
            "sound" -> Settings.ACTION_SOUND_SETTINGS
            else -> Settings.ACTION_SETTINGS
        }
        context.startActivity(Intent(action).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        return ToolResult(true, "Opened $panel settings.")
    }

    private fun changeSetting(setting: String, value: String): ToolResult {
        if (!Settings.System.canWrite(context)) {
            return ToolResult(false, "Modify System Settings permission is not granted yet.")
        }
        return when (setting) {
            "brightness" -> {
                val pct = value.toIntOrNull()?.coerceIn(5, 100) ?: 60
                val raw = ((pct / 100f) * 255f).toInt().coerceIn(10, 255)
                Settings.System.putInt(context.contentResolver, Settings.System.SCREEN_BRIGHTNESS, raw)
                ToolResult(true, "Screen brightness set to $pct% ($raw/255).")
            }
            else -> ToolResult(false, "Unsupported setting '$setting'.")
        }
    }

    private fun createAlarm(hour: Int, minute: Int, label: String): ToolResult {
        val intent = Intent(AlarmClock.ACTION_SET_ALARM).apply {
            putExtra(AlarmClock.EXTRA_HOUR, hour.coerceIn(0, 23))
            putExtra(AlarmClock.EXTRA_MINUTES, minute.coerceIn(0, 59))
            putExtra(AlarmClock.EXTRA_MESSAGE, label)
            putExtra(AlarmClock.EXTRA_SKIP_UI, true)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
        return ToolResult(true, "Requested alarm for %02d:%02d (%s).".format(hour, minute, label))
    }

    private fun createCalendarEvent(title: String): ToolResult {
        val start = System.currentTimeMillis() + 60 * 60 * 1000L
        val intent = Intent(Intent.ACTION_INSERT).apply {
            data = CalendarContract.Events.CONTENT_URI
            putExtra(CalendarContract.Events.TITLE, title)
            putExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME, start)
            putExtra(CalendarContract.EXTRA_EVENT_END_TIME, start + 30 * 60 * 1000L)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
        return ToolResult(true, "Opened calendar editor for '$title'.")
    }

    private fun readNotifications(): ToolResult {
        val service = ElitegentsNotificationListener.instance.value
            ?: return ToolResult(false, "Notification Listener service is not enabled.")
        val items = service.refreshActive()
        if (items.isEmpty()) return ToolResult(true, "No active notifications right now.")
        val summary = items.take(8).joinToString("\n") {
            "• [${it.appName}] ${it.title}: ${it.text}".trim()
        }
        return ToolResult(true, "Found ${items.size} notifications:\n$summary")
    }

    private fun dismissAllNotifications(): ToolResult {
        val service = ElitegentsNotificationListener.instance.value
            ?: return ToolResult(false, "Notification Listener service is not enabled.")
        return if (service.dismissAllClearable()) {
            ToolResult(true, "Dismissed all clearable notifications.")
        } else {
            ToolResult(false, "System declined to clear notifications.")
        }
    }

    private fun inspectScreen(): ToolResult {
        val service = ElitegentsAccessibilityService.instance.value
            ?: return ToolResult(false, "Accessibility Service is not enabled.")
        val nodes = service.inspectCurrentScreen(maxNodes = 25)
        if (nodes.isEmpty()) return ToolResult(true, "No readable nodes on the active screen.")
        val summary = nodes.joinToString("\n") {
            val label = it.text.ifBlank { it.contentDescription }.ifBlank { "(${it.className})" }
            val tag = buildString {
                if (it.clickable) append(" [clickable]")
                if (it.editable) append(" [editable]")
            }
            "• $label$tag"
        }
        return ToolResult(true, "Screen elements (${nodes.size}):\n$summary")
    }

    private fun clickOnScreen(target: String): ToolResult {
        val service = ElitegentsAccessibilityService.instance.value
            ?: return ToolResult(false, "Accessibility Service is not enabled.")
        return if (service.clickByText(target)) {
            ToolResult(true, "Tapped '$target'.")
        } else {
            ToolResult(false, "Could not find a clickable element matching '$target'.")
        }
    }

    private fun typeOnScreen(text: String): ToolResult {
        val service = ElitegentsAccessibilityService.instance.value
            ?: return ToolResult(false, "Accessibility Service is not enabled.")
        return if (service.typeIntoFocusedOrEditable(text)) {
            ToolResult(true, "Entered text into the active input field.")
        } else {
            ToolResult(false, "No editable field found on screen.")
        }
    }

    private fun performGlobal(block: (ElitegentsAccessibilityService) -> Boolean): ToolResult {
        val service = ElitegentsAccessibilityService.instance.value
            ?: return ToolResult(false, "Accessibility Service is not enabled.")
        return if (block(service)) ToolResult(true, "Global navigation action executed.")
        else ToolResult(false, "Global action failed.")
    }

    private fun listWorkspaceFiles(): ToolResult {
        val files = workspaceDir.listFiles().orEmpty().sortedByDescending { it.lastModified() }
        if (files.isEmpty()) return ToolResult(true, "Workspace is currently empty.")
        val text = files.joinToString("\n") { "• ${it.name} (${it.length()} bytes)" }
        return ToolResult(true, "Workspace files (${files.size}):\n$text")
    }

    private fun createWorkspaceFile(name: String, content: String): ToolResult {
        val safeName = name.replace(Regex("[^a-zA-Z0-9._-]"), "_")
        val file = File(workspaceDir, safeName)
        file.writeText(content)
        return ToolResult(true, "Saved ${file.name} (${file.length()} bytes).")
    }

    private fun deleteWorkspaceFile(path: String): ToolResult {
        val file = File(workspaceDir, File(path).name)
        if (!file.exists()) return ToolResult(false, "File '${file.name}' not found in workspace.")
        return if (file.delete()) ToolResult(true, "Deleted '${file.name}'.")
        else ToolResult(false, "Could not delete '${file.name}'.")
    }

    private fun searchContacts(query: String): ToolResult {
        val results = mutableListOf<String>()
        val cursor = context.contentResolver.query(
            ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
            arrayOf(
                ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
                ContactsContract.CommonDataKinds.Phone.NUMBER
            ),
            "${ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME} LIKE ?",
            arrayOf("%$query%"),
            "${ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME} ASC"
        )
        cursor?.use {
            while (it.moveToNext() && results.size < 8) {
                results.add("• ${it.getString(0)}: ${it.getString(1)}")
            }
        }
        return if (results.isEmpty()) {
            ToolResult(true, "No contacts matched '$query'.")
        } else {
            ToolResult(true, "Matched contacts:\n${results.joinToString("\n")}")
        }
    }

    private fun copyToClipboard(text: String): ToolResult {
        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        cm.setPrimaryClip(ClipData.newPlainText("Elitegents", text))
        return ToolResult(true, "Copied ${text.length} characters to clipboard.")
    }

    private fun deviceStatus(): ToolResult {
        val bm = context.getSystemService(Context.BATTERY_SERVICE) as BatteryManager
        val battery = bm.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)
        val stat = StatFs(context.filesDir.absolutePath)
        val freeGb = stat.availableBytes / (1024.0 * 1024.0 * 1024.0)
        val now = DateFormat.getDateTimeInstance().format(Date())
        val accessibility = if (ElitegentsAccessibilityService.instance.value != null) "Connected" else "Off"
        val notifications = if (ElitegentsNotificationListener.instance.value != null) "Connected" else "Off"
        return ToolResult(
            true,
            "Time: $now\nBattery: $battery%\nFree storage: %.2f GB\nAccessibility: $accessibility\nNotification Listener: $notifications".format(freeGb)
        )
    }
}
