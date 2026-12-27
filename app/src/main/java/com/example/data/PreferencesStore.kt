package com.example.data

import android.content.Context
import com.example.ui.model.ResponseLanguage
import com.example.ui.model.ThemePreference
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

private const val PREFS_NAME = "alo_ai_preferences"
private const val KEY_THEME = "theme_preference"
private const val KEY_LANGUAGE = "response_language"

class PreferencesStore(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _themePreference = MutableStateFlow(readTheme())
    val themePreference: StateFlow<ThemePreference> = _themePreference.asStateFlow()

    private val _responseLanguage = MutableStateFlow(readLanguage())
    val responseLanguage: StateFlow<ResponseLanguage> = _responseLanguage.asStateFlow()

    private fun readTheme(): ThemePreference {
        val stored = prefs.getString(KEY_THEME, ThemePreference.SYSTEM.name)
        return ThemePreference.entries.firstOrNull { it.name == stored } ?: ThemePreference.SYSTEM
    }

    private fun readLanguage(): ResponseLanguage {
        val stored = prefs.getString(KEY_LANGUAGE, ResponseLanguage.BENGALI.name)
        return ResponseLanguage.entries.firstOrNull { it.name == stored } ?: ResponseLanguage.BENGALI
    }

    fun setThemePreference(preference: ThemePreference) {
        prefs.edit().putString(KEY_THEME, preference.name).apply()
        _themePreference.value = preference
    }

    fun setResponseLanguage(language: ResponseLanguage) {
        prefs.edit().putString(KEY_LANGUAGE, language.name).apply()
        _responseLanguage.value = language
    }
}
