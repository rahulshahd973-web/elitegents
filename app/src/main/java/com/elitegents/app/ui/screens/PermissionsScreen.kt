package com.elitegents.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.elitegents.app.core.permissions.PermissionCategory
import com.elitegents.app.core.permissions.PermissionItem
import com.elitegents.app.core.permissions.PermissionRegistry
import com.elitegents.app.core.permissions.PermissionState
import com.elitegents.app.ui.components.PillButton

@Composable
fun PermissionsScreen(
    permissions: List<PermissionItem>,
    onRequestRuntime: (List<String>) -> Unit,
    onRefresh: () -> Unit
) {
    val context = LocalContext.current
    val grouped = permissions.groupBy { it.category }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(18.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("Permission Dashboard", style = MaterialTheme.typography.headlineMedium)
                    val granted = permissions.count { it.state == PermissionState.GRANTED }
                    val denied = permissions.count { it.state == PermissionState.DENIED }
                    val unavailable = permissions.count { it.state == PermissionState.UNAVAILABLE }
                    Text(
                        "$granted granted • $denied denied • $unavailable unavailable",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(onClick = onRefresh) {
                    Icon(Icons.Rounded.Refresh, contentDescription = "Refresh permissions")
                }
            }
        }

        PermissionCategory.entries.forEach { category ->
            val itemsForCategory = grouped[category].orEmpty()
            if (itemsForCategory.isNotEmpty()) {
                item {
                    Text(
                        category.label,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                items(itemsForCategory, key = { it.id }) { item ->
                    PermissionCard(
                        item = item,
                        onGrant = {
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

@Composable
private fun PermissionCard(item: PermissionItem, onGrant: () -> Unit) {
    val (icon, tint, label) = when (item.state) {
        PermissionState.GRANTED -> Triple(Icons.Rounded.CheckCircle, Color(0xFF009B6B), "GRANTED")
        PermissionState.DENIED -> Triple(Icons.Rounded.Warning, Color(0xFFD96B00), "DENIED")
        PermissionState.UNAVAILABLE -> Triple(Icons.Rounded.Block, MaterialTheme.colorScheme.outline, "UNAVAILABLE")
    }

    Card(
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(icon, contentDescription = null, tint = tint)
                    Text(item.title, style = MaterialTheme.typography.titleMedium)
                }
                Surface(shape = CircleShape, color = tint.copy(alpha = 0.14f)) {
                    Text(
                        label,
                        color = tint,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }
            Text(item.description, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            if (item.state == PermissionState.DENIED) {
                Text("Steps: ${item.manualSteps}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                PillButton(
                    text = if (item.isSpecialAccess) "Open Settings" else "Request Permission",
                    icon = if (item.isSpecialAccess) Icons.Rounded.OpenInNew else null,
                    onClick = onGrant
                )
            }
        }
    }
}
