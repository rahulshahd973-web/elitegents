package com.elitegents.app.core.permissions

import android.Manifest
import android.accessibilityservice.AccessibilityServiceInfo
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.os.PowerManager
import android.provider.Settings
import android.view.accessibility.AccessibilityManager
import androidx.core.content.ContextCompat
import com.elitegents.app.service.ElitegentsAccessibilityService
import com.elitegents.app.service.ElitegentsNotificationListener

enum class PermissionState {
    GRANTED,
    DENIED,
    UNAVAILABLE
}

enum class PermissionCategory(val label: String) {
    SPECIAL_ACCESS("Special System Access"),
    RUNTIME("Core Runtime Access"),
    BACKGROUND("Background & Execution")
}

data class PermissionItem(
    val id: String,
    val title: String,
    val description: String,
    val category: PermissionCategory,
    val state: PermissionState,
    val isSpecialAccess: Boolean,
    val runtimePermissions: List<String> = emptyList(),
    val manualSteps: String
)

object PermissionRegistry {

    fun inspectAll(context: Context): List<PermissionItem> {
        return listOf(
            PermissionItem(
                id = "accessibility",
                title = "Accessibility Service",
                description = "Inspect app UI trees, tap controls, scroll, and automate multi-step app workflows.",
                category = PermissionCategory.SPECIAL_ACCESS,
                state = if (isAccessibilityEnabled(context)) PermissionState.GRANTED else PermissionState.DENIED,
                isSpecialAccess = true,
                manualSteps = "Open Accessibility settings → Downloaded apps → Elitegents Agent Control → Turn On."
            ),
            PermissionItem(
                id = "notification_listener",
                title = "Notification Listener",
                description = "Read, summarize, dismiss, and reply to notifications on your behalf.",
                category = PermissionCategory.SPECIAL_ACCESS,
                state = if (isNotificationListenerEnabled(context)) PermissionState.GRANTED else PermissionState.DENIED,
                isSpecialAccess = true,
                manualSteps = "Open Notification access → Select Elitegents Notification Assistant → Allow."
            ),
            PermissionItem(
                id = "overlay",
                title = "Display Over Other Apps",
                description = "Show the floating pop-up agent interface while you use any other app.",
                category = PermissionCategory.SPECIAL_ACCESS,
                state = if (Settings.canDrawOverlays(context)) PermissionState.GRANTED else PermissionState.DENIED,
                isSpecialAccess = true,
                manualSteps = "Open Overlay settings → Enable 'Allow display over other apps' for Elitegents."
            ),
            PermissionItem(
                id = "all_files",
                title = "All Files & Storage",
                description = "Read, organize, create, and manage authorized files across device storage.",
                category = PermissionCategory.SPECIAL_ACCESS,
                state = storageState(context),
                isSpecialAccess = Build.VERSION.SDK_INT >= Build.VERSION_CODES.R,
                runtimePermissions = if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) {
                    listOf(Manifest.permission.READ_EXTERNAL_STORAGE, Manifest.permission.WRITE_EXTERNAL_STORAGE)
                } else emptyList(),
                manualSteps = "Open All files access → Locate Elitegents → Toggle Allow access to manage all files."
            ),
            PermissionItem(
                id = "write_settings",
                title = "Modify System Settings",
                description = "Adjust supported device settings like screen brightness directly.",
                category = PermissionCategory.SPECIAL_ACCESS,
                state = if (Settings.System.canWrite(context)) PermissionState.GRANTED else PermissionState.DENIED,
                isSpecialAccess = true,
                manualSteps = "Open Modify system settings → Locate Elitegents → Allow."
            ),
            PermissionItem(
                id = "battery_opt",
                title = "Battery Optimization Exemption",
                description = "Keep autonomous background agents reliable without aggressive OS kills.",
                category = PermissionCategory.BACKGROUND,
                state = if (isIgnoringBatteryOptimizations(context)) PermissionState.GRANTED else PermissionState.DENIED,
                isSpecialAccess = true,
                manualSteps = "Confirm 'Allow' on the prompt or open Battery settings → Elitegents → Unrestricted."
            ),
            PermissionItem(
                id = "notifications_post",
                title = "Post Notifications",
                description = "Display persistent agent progress notifications and confirmation prompts.",
                category = PermissionCategory.BACKGROUND,
                state = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    runtimeState(context, listOf(Manifest.permission.POST_NOTIFICATIONS))
                } else {
                    PermissionState.GRANTED
                },
                isSpecialAccess = false,
                runtimePermissions = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    listOf(Manifest.permission.POST_NOTIFICATIONS)
                } else emptyList(),
                manualSteps = "Enable Notifications inside App Info → Notifications → Allow."
            ),
            PermissionItem(
                id = "microphone",
                title = "Microphone & Voice",
                description = "Capture hands-free voice commands for offline agent control.",
                category = PermissionCategory.RUNTIME,
                state = runtimeState(context, listOf(Manifest.permission.RECORD_AUDIO)),
                isSpecialAccess = false,
                runtimePermissions = listOf(Manifest.permission.RECORD_AUDIO),
                manualSteps = "Open App Info → Permissions → Microphone → Allow while using the app."
            ),
            PermissionItem(
                id = "camera",
                title = "Camera",
                description = "Allow agents to launch visual capture tasks when explicitly requested.",
                category = PermissionCategory.RUNTIME,
                state = if (context.packageManager.hasSystemFeature(PackageManager.FEATURE_CAMERA_ANY)) {
                    runtimeState(context, listOf(Manifest.permission.CAMERA))
                } else PermissionState.UNAVAILABLE,
                isSpecialAccess = false,
                runtimePermissions = listOf(Manifest.permission.CAMERA),
                manualSteps = "Open App Info → Permissions → Camera → Allow while using the app."
            ),
            PermissionItem(
                id = "contacts",
                title = "Contacts",
                description = "Look up phone numbers, emails, and contact details for agent tasks.",
                category = PermissionCategory.RUNTIME,
                state = runtimeState(context, listOf(Manifest.permission.READ_CONTACTS, Manifest.permission.WRITE_CONTACTS)),
                isSpecialAccess = false,
                runtimePermissions = listOf(Manifest.permission.READ_CONTACTS, Manifest.permission.WRITE_CONTACTS),
                manualSteps = "Open App Info → Permissions → Contacts → Allow."
            ),
            PermissionItem(
                id = "calendar",
                title = "Calendar",
                description = "Read schedules and create events or reminders directly on your calendar.",
                category = PermissionCategory.RUNTIME,
                state = runtimeState(context, listOf(Manifest.permission.READ_CALENDAR, Manifest.permission.WRITE_CALENDAR)),
                isSpecialAccess = false,
                runtimePermissions = listOf(Manifest.permission.READ_CALENDAR, Manifest.permission.WRITE_CALENDAR),
                manualSteps = "Open App Info → Permissions → Calendar → Allow."
            ),
            PermissionItem(
                id = "media",
                title = "Photos, Video & Audio",
                description = "Access media libraries for local file organization and lookups.",
                category = PermissionCategory.RUNTIME,
                state = mediaState(context),
                isSpecialAccess = false,
                runtimePermissions = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    listOf(
                        Manifest.permission.READ_MEDIA_IMAGES,
                        Manifest.permission.READ_MEDIA_VIDEO,
                        Manifest.permission.READ_MEDIA_AUDIO
                    )
                } else {
                    listOf(Manifest.permission.READ_EXTERNAL_STORAGE)
                },
                manualSteps = "Open App Info → Permissions → Photos and videos / Music and audio → Allow."
            )
        )
    }

    fun openSettingsFor(context: Context, id: String) {
        val packageUri = Uri.parse("package:${context.packageName}")
        val intent = when (id) {
            "accessibility" -> Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)
            "notification_listener" -> Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)
            "overlay" -> Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, packageUri)
            "all_files" -> if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION, packageUri)
            } else {
                Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, packageUri)
            }
            "write_settings" -> Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS, packageUri)
            "battery_opt" -> Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, packageUri)
            else -> Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, packageUri)
        }.apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }

        runCatching {
            context.startActivity(intent)
        }.onFailure {
            val fallback = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, packageUri)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(fallback)
        }
    }

    private fun runtimeState(context: Context, perms: List<String>): PermissionState {
        if (perms.isEmpty()) return PermissionState.GRANTED
        return if (perms.all {
                ContextCompat.checkSelfPermission(context, it) == PackageManager.PERMISSION_GRANTED
            }
        ) PermissionState.GRANTED else PermissionState.DENIED
    }

    private fun storageState(context: Context): PermissionState {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            if (Environment.isExternalStorageManager()) PermissionState.GRANTED else PermissionState.DENIED
        } else {
            runtimeState(
                context,
                listOf(Manifest.permission.READ_EXTERNAL_STORAGE, Manifest.permission.WRITE_EXTERNAL_STORAGE)
            )
        }
    }

    private fun mediaState(context: Context): PermissionState {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            runtimeState(
                context,
                listOf(
                    Manifest.permission.READ_MEDIA_IMAGES,
                    Manifest.permission.READ_MEDIA_VIDEO,
                    Manifest.permission.READ_MEDIA_AUDIO
                )
            )
        } else {
            runtimeState(context, listOf(Manifest.permission.READ_EXTERNAL_STORAGE))
        }
    }

    private fun isIgnoringBatteryOptimizations(context: Context): Boolean {
        val pm = context.getSystemService(Context.POWER_SERVICE) as PowerManager
        return pm.isIgnoringBatteryOptimizations(context.packageName)
    }

    fun isAccessibilityEnabled(context: Context): Boolean {
        val am = context.getSystemService(Context.ACCESSIBILITY_SERVICE) as AccessibilityManager
        val enabledServices = am.getEnabledAccessibilityServiceList(AccessibilityServiceInfo.FEEDBACK_ALL_MASK)
        val expected = ComponentName(context, ElitegentsAccessibilityService::class.java)
        return enabledServices.any {
            it.resolveInfo.serviceInfo.packageName == expected.packageName &&
                it.resolveInfo.serviceInfo.name == expected.className
        }
    }

    fun isNotificationListenerEnabled(context: Context): Boolean {
        val flat = Settings.Secure.getString(context.contentResolver, "enabled_notification_listeners") ?: return false
        val expected = ComponentName(context, ElitegentsNotificationListener::class.java).flattenToString()
        return flat.split(":").any { it.equals(expected, ignoreCase = true) }
    }
}
