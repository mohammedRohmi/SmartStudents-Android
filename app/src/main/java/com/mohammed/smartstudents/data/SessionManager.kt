package com.mohammed.smartstudents.data

import android.content.Context

/**
 * Manages the currently logged-in user's session using SharedPreferences.
 */
class SessionManager(context: Context) {

    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun saveLoggedInStudentId(studentId: String) {
        prefs.edit().putString(KEY_STUDENT_ID, studentId).apply()
    }

    fun getLoggedInStudentId(): String? {
        return prefs.getString(KEY_STUDENT_ID, null)
    }

    fun isLoggedIn(): Boolean {
        return !getLoggedInStudentId().isNullOrBlank()
    }

    fun clearSession() {
        prefs.edit().clear().apply()
    }

    companion object {
        private const val PREFS_NAME = "smart_students_session"
        private const val KEY_STUDENT_ID = "logged_in_student_id"
    }
}
