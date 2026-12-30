package com.elitegents.app.data.preferences

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.elitegents.app.core.model.FontStyleOption
import com.elitegents.app.core.model.ThemeModeOption
import com.elitegents.app.core.model.ThemePalette
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "elitegents_settings")

data class UserPreferences(
    val onboardingCompleted: Boolean = false,
    val themePalette: ThemePalette = ThemePalette.VIOLET_PULSE,
    val fontStyle: FontStyleOption = FontStyleOption.EXPRESSIVE_SANS,
    val themeMode: ThemeModeOption = ThemeModeOption.SYSTEM,
    val strictConfirmations: Boolean = true,
    val floatingOverlayEnabled: Boolean = false,
    val selectedModelPath: String? = null,
    val selectedModelName: String = "Built-in Offline Planner"
)

class SettingsDataStore(private val context: Context) {

    private object Keys {
        val ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
        val THEME_PALETTE = stringPreferencesKey("theme_palette")
        val FONT_STYLE = stringPreferencesKey("font_style")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val STRICT_CONFIRMATIONS = booleanPreferencesKey("strict_confirmations")
        val FLOATING_OVERLAY_ENABLED = booleanPreferencesKey("floating_overlay_enabled")
        val SELECTED_MODEL_PATH = stringPreferencesKey("selected_model_path")
        val SELECTED_MODEL_NAME = stringPreferencesKey("selected_model_name")
    }

    val preferences: Flow<UserPreferences> = context.dataStore.data.map { prefs ->
        UserPreferences(
            onboardingCompleted = prefs[Keys.ONBOARDING_COMPLETED] ?: false,
            themePalette = prefs[Keys.THEME_PALETTE]?.let {
                runCatching { ThemePalette.valueOf(it) }.getOrNull()
            } ?: ThemePalette.VIOLET_PULSE,
            fontStyle = prefs[Keys.FONT_STYLE]?.let {
                runCatching { FontStyleOption.valueOf(it) }.getOrNull()
            } ?: FontStyleOption.EXPRESSIVE_SANS,
            themeMode = prefs[Keys.THEME_MODE]?.let {
                runCatching { ThemeModeOption.valueOf(it) }.getOrNull()
            } ?: ThemeModeOption.SYSTEM,
            strictConfirmations = prefs[Keys.STRICT_CONFIRMATIONS] ?: true,
            floatingOverlayEnabled = prefs[Keys.FLOATING_OVERLAY_ENABLED] ?: false,
            selectedModelPath = prefs[Keys.SELECTED_MODEL_PATH],
            selectedModelName = prefs[Keys.SELECTED_MODEL_NAME] ?: "Built-in Offline Planner"
        )
    }

    suspend fun setOnboardingCompleted(completed: Boolean) {
        context.dataStore.edit { it[Keys.ONBOARDING_COMPLETED] = completed }
    }

    suspend fun setThemePalette(palette: ThemePalette) {
        context.dataStore.edit { it[Keys.THEME_PALETTE] = palette.name }
    }

    suspend fun setFontStyle(option: FontStyleOption) {
        context.dataStore.edit { it[Keys.FONT_STYLE] = option.name }
    }

    suspend fun setThemeMode(mode: ThemeModeOption) {
        context.dataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setStrictConfirmations(enabled: Boolean) {
        context.dataStore.edit { it[Keys.STRICT_CONFIRMATIONS] = enabled }
    }

    suspend fun setFloatingOverlayEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.FLOATING_OVERLAY_ENABLED] = enabled }
    }

    suspend fun setSelectedModel(path: String?, name: String) {
        context.dataStore.edit {
            if (path == null) {
                it.remove(Keys.SELECTED_MODEL_PATH)
            } else {
                it[Keys.SELECTED_MODEL_PATH] = path
            }
            it[Keys.SELECTED_MODEL_NAME] = name
        }
    }
}
