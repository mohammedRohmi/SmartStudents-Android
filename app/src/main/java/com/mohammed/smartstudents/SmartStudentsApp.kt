package com.mohammed.smartstudents

import android.app.Application
import com.mohammed.smartstudents.data.PreferencesManager


class SmartStudentsApp : Application() {
    override fun onCreate() {
        super.onCreate()
        val prefs = PreferencesManager(this)
        prefs.applySavedTheme()
        prefs.applySavedLanguage()
    }
}
