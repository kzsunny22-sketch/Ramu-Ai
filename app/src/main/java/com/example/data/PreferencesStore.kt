package com.example.data

import android.content.Context
import com.example.ui.model.ResponseLanguage
import com.example.ui.model.ThemePreference
import com.example.ui.model.UiLanguage
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

private const val PREFS_NAME = "alo_ai_preferences"
private const val KEY_THEME = "theme_preference"
private const val KEY_LANGUAGE = "response_language_v2"
private const val KEY_UI_LANGUAGE = "ui_language_v2"
private const val KEY_VOICE_WAKE = "voice_wake_enabled"

class PreferencesStore(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _themePreference = MutableStateFlow(readTheme())
    val themePreference: StateFlow<ThemePreference> = _themePreference.asStateFlow()

    private val _uiLanguage = MutableStateFlow(readUiLanguage())
    val uiLanguage: StateFlow<UiLanguage> = _uiLanguage.asStateFlow()

    private val _responseLanguage = MutableStateFlow(readLanguage())
    val responseLanguage: StateFlow<ResponseLanguage> = _responseLanguage.asStateFlow()

    private val _voiceWakeEnabled = MutableStateFlow(prefs.getBoolean(KEY_VOICE_WAKE, false))
    val voiceWakeEnabled: StateFlow<Boolean> = _voiceWakeEnabled.asStateFlow()

    private fun readTheme(): ThemePreference {
        val stored = prefs.getString(KEY_THEME, ThemePreference.SYSTEM.name)
        return ThemePreference.entries.firstOrNull { it.name == stored } ?: ThemePreference.SYSTEM
    }

    private fun readUiLanguage(): UiLanguage {
        val stored = prefs.getString(KEY_UI_LANGUAGE, UiLanguage.ENGLISH.name)
        return UiLanguage.entries.firstOrNull { it.name == stored } ?: UiLanguage.ENGLISH
    }

    private fun readLanguage(): ResponseLanguage {
        val stored = prefs.getString(KEY_LANGUAGE, ResponseLanguage.AUTO.name)
        return ResponseLanguage.entries.firstOrNull { it.name == stored } ?: ResponseLanguage.AUTO
    }

    fun setThemePreference(preference: ThemePreference) {
        prefs.edit().putString(KEY_THEME, preference.name).apply()
        _themePreference.value = preference
    }

    fun setUiLanguage(language: UiLanguage) {
        prefs.edit().putString(KEY_UI_LANGUAGE, language.name).apply()
        _uiLanguage.value = language
    }

    fun setResponseLanguage(language: ResponseLanguage) {
        prefs.edit().putString(KEY_LANGUAGE, language.name).apply()
        _responseLanguage.value = language
    }

    fun setVoiceWakeEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_VOICE_WAKE, enabled).apply()
        _voiceWakeEnabled.value = enabled
    }
}
