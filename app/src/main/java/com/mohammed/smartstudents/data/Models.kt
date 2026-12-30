package com.mohammed.smartstudents.data

/**
 * Represents a registered user account stored in the SQLite `users` table.
 */
data class User(
    val id: Long = 0,
    val studentId: String,
    val fullName: String,
    val email: String,
    val major: String,
    val gender: String,
    val passwordHash: String,
    val photoPath: String? = null,
    val createdAt: Long = System.currentTimeMillis()
)

/**
 * Represents a student record stored in the SQLite `students` table.
 */
data class Student(
    val id: Long = 0,
    val studentId: String,
    val fullName: String,
    val email: String,
    val phone: String = "",
    val major: String,
    val gender: String,
    val gpa: Double,
    val photoPath: String? = null,
    val createdAt: Long = System.currentTimeMillis()
)

/**
 * Aggregated analytics computed live from SQLite.
 */
data class StudentAnalytics(
    val totalCount: Int,
    val averageGpa: Double,
    val honorCount: Int,
    val highestGpa: Double,
    val topStudentName: String?,
    val majorCounts: List<Pair<String, Int>>
)

/**
 * Sort options supported directly via SQL ORDER BY.
 */
enum class StudentSortOption(val orderBySql: String) {
    DEFAULT("created_at ASC"),
    NAME_ASC("full_name COLLATE NOCASE ASC"),
    NAME_DESC("full_name COLLATE NOCASE DESC"),
    GPA_DESC("gpa DESC, full_name COLLATE NOCASE ASC"),
    GPA_ASC("gpa ASC, full_name COLLATE NOCASE ASC"),
    ID_ASC("student_id ASC")
}
