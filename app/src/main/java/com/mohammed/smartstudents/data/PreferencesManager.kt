package com.mohammed.smartstudents.data

import android.content.Context
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat

/**
 * Manages user UI preferences (Dark Mode and Language EN / AR) using SharedPreferences.
 */
class PreferencesManager(context: Context) {

    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun isDarkMode(): Boolean = prefs.getBoolean(KEY_DARK_MODE, false)

    fun setDarkMode(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_DARK_MODE, enabled).apply()
        AppCompatDelegate.setDefaultNightMode(
            if (enabled) AppCompatDelegate.MODE_NIGHT_YES else AppCompatDelegate.MODE_NIGHT_NO
        )
    }

    fun applySavedTheme() {
        AppCompatDelegate.setDefaultNightMode(
            if (isDarkMode()) AppCompatDelegate.MODE_NIGHT_YES else AppCompatDelegate.MODE_NIGHT_NO
        )
    }

    fun getLanguage(): String = prefs.getString(KEY_LANGUAGE, LANG_EN) ?: LANG_EN

    fun setLanguage(langCode: String) {
        prefs.edit().putString(KEY_LANGUAGE, langCode).apply()
        AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags(langCode))
    }

    fun toggleLanguage() {
        val next = if (getLanguage() == LANG_AR) LANG_EN else LANG_AR
        setLanguage(next)
    }

    fun applySavedLanguage() {
        val saved = getLanguage()
        val current = AppCompatDelegate.getApplicationLocales()
        if (current.isEmpty) {
            AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags(saved))
        }
    }

    companion object {
        private const val PREFS_NAME = "smart_students_prefs"
        private const val KEY_DARK_MODE = "dark_mode_enabled"
        private const val KEY_LANGUAGE = "app_language"
        const val LANG_EN = "en"
        const val LANG_AR = "ar"
    }
}
