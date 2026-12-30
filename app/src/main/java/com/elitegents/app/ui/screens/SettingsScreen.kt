package com.elitegents.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.FileOpen
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.elitegents.app.core.model.FontStyleOption
import com.elitegents.app.core.model.ThemeModeOption
import com.elitegents.app.core.model.ThemePalette
import com.elitegents.app.data.preferences.UserPreferences
import com.elitegents.app.engine.LocalModelInfo
import com.elitegents.app.ui.components.PillButton

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    prefs: UserPreferences,
    installedModels: List<LocalModelInfo>,
    onSelectPalette: (ThemePalette) -> Unit,
    onSelectFont: (FontStyleOption) -> Unit,
    onSelectThemeMode: (ThemeModeOption) -> Unit,
    onToggleStrictConfirmations: (Boolean) -> Unit,
    onToggleOverlay: (Boolean) -> Unit,
    onImportModelClick: () -> Unit,
    onSelectModel: (String?, String) -> Unit,
    onDeleteModel: (LocalModelInfo) -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(18.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Text(
                text = "Preferences & AI Models",
                style = MaterialTheme.typography.headlineMedium
            )
        }

        item {
            ModelEngineCard(
                prefs = prefs,
                installedModels = installedModels,
                onImportModelClick = onImportModelClick,
                onSelectModel = onSelectModel,
                onDeleteModel = onDeleteModel
            )
        }

        item {
            SafetyControlsCard(
                strictConfirmations = prefs.strictConfirmations,
                overlayEnabled = prefs.floatingOverlayEnabled,
                onToggleStrictConfirmations = onToggleStrictConfirmations,
                onToggleOverlay = onToggleOverlay
            )
        }

        item {
            AppearanceCard(
                prefs = prefs,
                onSelectPalette = onSelectPalette,
                onSelectFont = onSelectFont,
                onSelectThemeMode = onSelectThemeMode
            )
        }
    }
}

@Composable
private fun ModelEngineCard(
    prefs: UserPreferences,
    installedModels: List<LocalModelInfo>,
    onImportModelClick: () -> Unit,
    onSelectModel: (String?, String) -> Unit,
    onDeleteModel: (LocalModelInfo) -> Unit
) {
    Card(
        shape = RoundedCornerShape(28.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text("Local AI Runtime", style = MaterialTheme.typography.titleLarge)
            Text(
                "Load a local MediaPipe (.task / .bin) or .gguf model stored on this device. When no external weights are chosen, Elitegents routes commands through its offline local planner.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            PillButton(
                text = "Import Model File",
                icon = Icons.Rounded.FileOpen,
                onClick = onImportModelClick
            )
            ModelRadioRow(
                selected = prefs.selectedModelPath == null,
                title = "Built-in Offline Planner",
                subtitle = "Runs immediately without external weights",
                onSelect = { onSelectModel(null, "Built-in Offline Planner") }
            )
            installedModels.forEach { model ->
                ModelRadioRow(
                    selected = prefs.selectedModelPath == model.absolutePath,
                    title = model.name,
                    subtitle = "${model.format} · ${model.sizeLabel}",
                    onSelect = { onSelectModel(model.absolutePath, model.name) },
                    onDelete = { onDeleteModel(model) }
                )
            }
        }
    }
}

@Composable
private fun ModelRadioRow(
    selected: Boolean,
    title: String,
    subtitle: String,
    onSelect: () -> Unit,
    onDelete: (() -> Unit)? = null
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        RadioButton(selected = selected, onClick = onSelect)
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall)
            Text(subtitle, style = MaterialTheme.typography.bodySmall)
        }
        if (onDelete != null) {
            IconButton(onClick = onDelete) {
                Icon(Icons.Rounded.Delete, contentDescription = "Remove model")
            }
        }
    }
}

@Composable
private fun SafetyControlsCard(
    strictConfirmations: Boolean,
    overlayEnabled: Boolean,
    onToggleStrictConfirmations: (Boolean) -> Unit,
    onToggleOverlay: (Boolean) -> Unit
) {
    Card(
        shape = RoundedCornerShape(28.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text("Execution Controls", style = MaterialTheme.typography.titleLarge)
            ToggleSettingRow(
                title = "Confirm Risky Actions",
                subtitle = "Prompt before destructive or external operations",
                checked = strictConfirmations,
                onCheckedChange = onToggleStrictConfirmations
            )
            ToggleSettingRow(
                title = "Floating Agent Bubble",
                subtitle = "Display quick-command overlay over other apps",
                checked = overlayEnabled,
                onCheckedChange = onToggleOverlay
            )
        }
    }
}

@Composable
private fun ToggleSettingRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            Text(subtitle, style = MaterialTheme.typography.bodySmall)
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AppearanceCard(
    prefs: UserPreferences,
    onSelectPalette: (ThemePalette) -> Unit,
    onSelectFont: (FontStyleOption) -> Unit,
    onSelectThemeMode: (ThemeModeOption) -> Unit
) {
    Card(
        shape = RoundedCornerShape(28.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text("Look & Typography", style = MaterialTheme.typography.titleLarge)
            Text("Palette", style = MaterialTheme.typography.labelLarge)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ThemePalette.entries.forEach { palette ->
                    FilterChip(
                        selected = prefs.themePalette == palette,
                        onClick = { onSelectPalette(palette) },
                        label = { Text(palette.label) }
                    )
                }
            }
            Text("Font Style", style = MaterialTheme.typography.labelLarge)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FontStyleOption.entries.forEach { font ->
                    FilterChip(
                        selected = prefs.fontStyle == font,
                        onClick = { onSelectFont(font) },
                        label = { Text(font.label) }
                    )
                }
            }
            Text("Theme Mode", style = MaterialTheme.typography.labelLarge)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ThemeModeOption.entries.forEach { mode ->
                    FilterChip(
                        selected = prefs.themeMode == mode,
                        onClick = { onSelectThemeMode(mode) },
                        label = { Text(mode.label) }
                    )
                }
            }
        }
    }
}
