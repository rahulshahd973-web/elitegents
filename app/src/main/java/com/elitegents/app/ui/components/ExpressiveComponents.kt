package com.elitegents.app.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.elitegents.app.core.model.AgentStatus
import com.elitegents.app.core.model.PendingConfirmation
import com.elitegents.app.core.model.RiskLevel

fun parseHexColor(hex: String, fallback: Color = Color(0xFF5B3DF5)): Color {
    return runCatching {
        Color(android.graphics.Color.parseColor(hex))
    }.getOrDefault(fallback)
}

fun agentIcon(key: String): ImageVector = when (key) {
    "bolt" -> Icons.Rounded.Bolt
    "notifications" -> Icons.Rounded.NotificationsActive
    "schedule" -> Icons.Rounded.Schedule
    "shield" -> Icons.Rounded.Shield
    else -> Icons.Rounded.AutoAwesome
}

@Composable
fun AgentAvatarBadge(
    iconKey: String,
    accentHex: String,
    sizeDp: Int = 46
) {
    val color = parseHexColor(accentHex)
    Box(
        modifier = Modifier
            .size(sizeDp.dp)
            .clip(RoundedCornerShape((sizeDp / 3).dp))
            .background(color.copy(alpha = 0.16f)),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = agentIcon(iconKey),
            contentDescription = null,
            tint = color,
            modifier = Modifier.size((sizeDp * 0.52f).dp)
        )
    }
}

@Composable
fun StatusPill(status: AgentStatus) {
    val targetBg = when (status) {
        AgentStatus.RUNNING, AgentStatus.PLANNING -> MaterialTheme.colorScheme.primaryContainer
        AgentStatus.AWAITING_CONFIRMATION -> Color(0xFFFFE5B8)
        AgentStatus.COMPLETED -> Color(0xFFC8F7E3)
        AgentStatus.FAILED, AgentStatus.STOPPED -> MaterialTheme.colorScheme.errorContainer
        AgentStatus.PAUSED -> MaterialTheme.colorScheme.surfaceVariant
        AgentStatus.IDLE -> MaterialTheme.colorScheme.surfaceVariant
    }
    val targetFg = when (status) {
        AgentStatus.RUNNING, AgentStatus.PLANNING -> MaterialTheme.colorScheme.onPrimaryContainer
        AgentStatus.AWAITING_CONFIRMATION -> Color(0xFF6B4100)
        AgentStatus.COMPLETED -> Color(0xFF005537)
        AgentStatus.FAILED, AgentStatus.STOPPED -> MaterialTheme.colorScheme.onErrorContainer
        AgentStatus.PAUSED, AgentStatus.IDLE -> MaterialTheme.colorScheme.onSurfaceVariant
    }
    val bg by animateColorAsState(targetBg, spring(stiffness = Spring.StiffnessMediumLow), label = "pillBg")
    Surface(
        shape = CircleShape,
        color = bg
    ) {
        Text(
            text = status.name.replace('_', ' '),
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
            color = targetFg,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}

@Composable
fun PillButton(
    text: String,
    icon: ImageVector? = null,
    containerColor: Color = MaterialTheme.colorScheme.primary,
    contentColor: Color = MaterialTheme.colorScheme.onPrimary,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Button(
        onClick = onClick,
        shape = CircleShape,
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 12.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = containerColor,
            contentColor = contentColor
        ),
        modifier = modifier
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
        }
        Text(text, style = MaterialTheme.typography.labelLarge)
    }
}

@Composable
fun ConfirmationPromptDialog(
    confirmation: PendingConfirmation,
    onApprove: () -> Unit,
    onDecline: () -> Unit
) {
    val accent = when (confirmation.riskLevel) {
        RiskLevel.CRITICAL -> MaterialTheme.colorScheme.error
        RiskLevel.HIGH -> Color(0xFFE66A00)
        else -> MaterialTheme.colorScheme.primary
    }
    AlertDialog(
        onDismissRequest = onDecline,
        shape = RoundedCornerShape(30.dp),
        icon = {
            Box(
                modifier = Modifier
                    .size(52.dp)
                    .clip(CircleShape)
                    .background(accent.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Rounded.Warning, contentDescription = null, tint = accent)
            }
        },
        title = {
            Text(
                text = "Approve ${confirmation.agentName}?",
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(confirmation.stepTitle, style = MaterialTheme.typography.titleMedium)
                Text(confirmation.reason, style = MaterialTheme.typography.bodyMedium)
                Surface(shape = CircleShape, color = accent.copy(alpha = 0.12f)) {
                    Text(
                        text = "RISK: ${confirmation.riskLevel.name} • TOOL: ${confirmation.toolName}",
                        color = accent,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onApprove,
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(containerColor = accent)
            ) {
                Text("Allow & Run")
            }
        },
        dismissButton = {
            OutlinedButton(onClick = onDecline, shape = CircleShape) {
                Text("Decline")
            }
        }
    )
}
