package com.elitegents.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.elitegents.app.core.permissions.PermissionItem
import com.elitegents.app.core.permissions.PermissionRegistry
import com.elitegents.app.core.permissions.PermissionState
import com.elitegents.app.ui.components.PillButton

@Composable
fun OnboardingScreen(
    permissions: List<PermissionItem>,
    onRequestRuntime: (List<String>) -> Unit,
    onRefresh: () -> Unit,
    onFinish: () -> Unit
) {
    val context = LocalContext.current
    val grantedCount = permissions.count { it.state == PermissionState.GRANTED }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp, vertical = 24.dp)
    ) {
        Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.primaryContainer
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                Text("Offline-First AI Operating Assistant", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onPrimaryContainer)
            }
        }

        Spacer(Modifier.height(14.dp))
        Text("Welcome to Elitegents", style = MaterialTheme.typography.displaySmall)
        Spacer(Modifier.height(6.dp))
        Text(
            "Authorize device capabilities below so your autonomous agents can control apps, notifications, files, and schedules locally. You stay in full control with Emergency Stop All and confirmation prompts.",
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Spacer(Modifier.height(14.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                "$grantedCount of ${permissions.size} permissions active",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary
            )
            TextButton(onClick = onRefresh) {
                Text("Refresh Status")
            }
        }

        LazyColumn(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(permissions, key = { it.id }) { item ->
                Card(
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = if (item.state == PermissionState.GRANTED) Icons.Rounded.CheckCircle else Icons.Rounded.Shield,
                            contentDescription = null,
                            tint = if (item.state == PermissionState.GRANTED) Color(0xFF009B6B) else MaterialTheme.colorScheme.primary
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(item.title, style = MaterialTheme.typography.titleMedium)
                            Text(item.description, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            if (item.state != PermissionState.GRANTED) {
                                Spacer(Modifier.height(4.dp))
                                Text(item.manualSteps, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                            }
                        }
                        if (item.state != PermissionState.GRANTED && item.state != PermissionState.UNAVAILABLE) {
                            PillButton(
                                text = "Grant",
                                icon = if (item.isSpecialAccess) Icons.Rounded.OpenInNew else null,
                                onClick = {
                                    if (!item.isSpecialAccess && item.runtimePermissions.isNotEmpty()) {
                                        onRequestRuntime(item.runtimePermissions)
                                    } else {
                                        PermissionRegistry.openSettingsFor(context, item.id)
                                    }
                                }
                            )
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(14.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            val allRuntime = permissions
                .filter { !it.isSpecialAccess && it.state == PermissionState.DENIED }
                .flatMap { it.runtimePermissions }
            if (allRuntime.isNotEmpty()) {
                PillButton(
                    text = "Grant Core",
                    containerColor = MaterialTheme.colorScheme.secondary,
                    contentColor = MaterialTheme.colorScheme.onSecondary,
                    modifier = Modifier.weight(1f),
                    onClick = { onRequestRuntime(allRuntime) }
                )
            }
            PillButton(
                text = "Launch Elitegents",
                modifier = Modifier.weight(1f),
                onClick = onFinish
            )
        }
    }
}
