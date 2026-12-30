package com.mohammed.smartstudents.data

import android.content.ContentValues
import android.content.Context
import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

/**
 * Full SQLite Database Helper for SmartStudents.
 * Manages two tables:
 *  - `users`: Registered user accounts for Login, My Profile & Password Change.
 *  - `students`: All student records for CRUD, Search, Filter, Sort, Analytics & Export.
 */
class DatabaseHelper private constructor(context: Context) :
    SQLiteOpenHelper(context.applicationContext, DATABASE_NAME, null, DATABASE_VERSION) {

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(CREATE_USERS_TABLE)
        db.execSQL(CREATE_STUDENTS_TABLE)
        seedInitialData(db)
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        if (oldVersion < 4) {
            db.execSQL("DROP TABLE IF EXISTS $TABLE_USERS")
            db.execSQL("DROP TABLE IF EXISTS $TABLE_STUDENTS")
            onCreate(db)
        }
    }

    /**
     * Inserts 1 demo registered account and 5 sample students so the app works immediately.
     * Demo Login -> Student ID: 120221501 | Password: 12345678
     */
    private fun seedInitialData(db: SQLiteDatabase) {
        val now = System.currentTimeMillis()

        val demoUserValues = ContentValues().apply {
            put(COL_STUDENT_ID, "120221501")
            put(COL_FULL_NAME, "Mohammed Rohmi")
            put(COL_EMAIL, "mohammed.rohmi@students.iugaza.edu")
            put(COL_MAJOR, "Mobile Computing")
            put(COL_GENDER, "Male")
            put(COL_PASSWORD_HASH, PasswordUtils.hashPassword("12345678"))
            putNull(COL_PHOTO_PATH)
            put(COL_CREATED_AT, now)
        }
        db.insert(TABLE_USERS, null, demoUserValues)

        val sampleStudents = listOf(
            Student(studentId = "120221501", fullName = "Mohammed Rohmi", email = "mohammed.rohmi@students.iugaza.edu", phone = "0599123401", major = "Mobile Computing", gender = "Male", gpa = 3.75, createdAt = now - 5000),
            Student(studentId = "20261235", fullName = "Sara Ali", email = "sara.ali@students.iugaza.edu", phone = "0599123402", major = "Software Development", gender = "Female", gpa = 3.82, createdAt = now - 4000),
            Student(studentId = "20261236", fullName = "Omar Khaled", email = "omar.khaled@students.iugaza.edu", phone = "0599123403", major = "Networks", gender = "Male", gpa = 3.40, createdAt = now - 3000),
            Student(studentId = "20261237", fullName = "Lina Nasser", email = "lina.nasser@students.iugaza.edu", phone = "0599123404", major = "Multimedia", gender = "Female", gpa = 3.68, createdAt = now - 2000),
            Student(studentId = "20261238", fullName = "Youssef Hassan", email = "youssef.hassan@students.iugaza.edu", phone = "0599123405", major = "Computer Science", gender = "Male", gpa = 3.55, createdAt = now - 1000)
        )

        for (student in sampleStudents) {
            val values = ContentValues().apply {
                put(COL_STUDENT_ID, student.studentId)
                put(COL_FULL_NAME, student.fullName)
                put(COL_EMAIL, student.email)
                put(COL_PHONE, student.phone)
                put(COL_MAJOR, student.major)
                put(COL_GENDER, student.gender)
                put(COL_GPA, student.gpa)
                putNull(COL_PHOTO_PATH)
                put(COL_CREATED_AT, student.createdAt)
            }
            db.insert(TABLE_STUDENTS, null, values)
        }
    }

    // -------------------------------------------------------------------------
    // USERS (Authentication, Profile & Password Change)
    // -------------------------------------------------------------------------

    fun isUserStudentIdExists(studentId: String): Boolean {
        readableDatabase.rawQuery(
            "SELECT 1 FROM $TABLE_USERS WHERE $COL_STUDENT_ID = ? LIMIT 1",
            arrayOf(studentId.trim())
        ).use { cursor ->
            return cursor.moveToFirst()
        }
    }

    fun registerUser(user: User, plainPassword: String): Boolean {
        val db = writableDatabase
        db.beginTransaction()
        return try {
            val userValues = ContentValues().apply {
                put(COL_STUDENT_ID, user.studentId.trim())
                put(COL_FULL_NAME, user.fullName.trim())
                put(COL_EMAIL, user.email.trim())
                put(COL_MAJOR, user.major.trim())
                put(COL_GENDER, user.gender.trim())
                put(COL_PASSWORD_HASH, PasswordUtils.hashPassword(plainPassword))
                put(COL_PHOTO_PATH, user.photoPath)
                put(COL_CREATED_AT, System.currentTimeMillis())
            }
            val userRowId = db.insert(TABLE_USERS, null, userValues)
            if (userRowId == -1L) return false

            if (!isStudentIdExistsInternal(db, user.studentId.trim(), excludeDbId = null)) {
                val studentValues = ContentValues().apply {
                    put(COL_STUDENT_ID, user.studentId.trim())
                    put(COL_FULL_NAME, user.fullName.trim())
                    put(COL_EMAIL, user.email.trim())
                    put(COL_PHONE, "")
                    put(COL_MAJOR, user.major.trim())
                    put(COL_GENDER, user.gender.trim())
                    put(COL_GPA, 0.0)
                    put(COL_PHOTO_PATH, user.photoPath)
                    put(COL_CREATED_AT, System.currentTimeMillis())
                }
                db.insert(TABLE_STUDENTS, null, studentValues)
            }

            db.setTransactionSuccessful()
            true
        } finally {
            db.endTransaction()
        }
    }

    fun authenticateUser(studentId: String, plainPassword: String): User? {
        val user = getUserByStudentId(studentId.trim()) ?: return null
        return if (PasswordUtils.verifyPassword(plainPassword, user.passwordHash)) user else null
    }

    fun changeUserPassword(studentId: String, currentPassword: String, newPassword: String): Boolean {
        val user = authenticateUser(studentId, currentPassword) ?: return false
        val values = ContentValues().apply {
            put(COL_PASSWORD_HASH, PasswordUtils.hashPassword(newPassword))
        }
        val rows = writableDatabase.update(
            TABLE_USERS,
            values,
            "$COL_ID = ?",
            arrayOf(user.id.toString())
        )
        return rows > 0
    }

    fun getUserByStudentId(studentId: String): User? {
        readableDatabase.query(
            TABLE_USERS,
            null,
            "$COL_STUDENT_ID = ?",
            arrayOf(studentId.trim()),
            null,
            null,
            null,
            "1"
        ).use { cursor ->
            return if (cursor.moveToFirst()) cursor.toUser() else null
        }
    }

    fun updateUserProfile(
        studentId: String,
        fullName: String,
        email: String,
        major: String,
        gender: String,
        photoPath: String?
    ): Boolean {
        val db = writableDatabase
        db.beginTransaction()
        return try {
            val values = ContentValues().apply {
                put(COL_FULL_NAME, fullName.trim())
                put(COL_EMAIL, email.trim())
                put(COL_MAJOR, major.trim())
                put(COL_GENDER, gender.trim())
                put(COL_PHOTO_PATH, photoPath)
            }
            val updatedRows = db.update(
                TABLE_USERS,
                values,
                "$COL_STUDENT_ID = ?",
                arrayOf(studentId.trim())
            )
            db.update(
                TABLE_STUDENTS,
                values,
                "$COL_STUDENT_ID = ?",
                arrayOf(studentId.trim())
            )
            db.setTransactionSuccessful()
            updatedRows > 0
        } finally {
            db.endTransaction()
        }
    }

    // -------------------------------------------------------------------------
    // STUDENTS (CRUD, Search, Filter, Sort, Undo Restore, Analytics)
    // -------------------------------------------------------------------------

    fun getTotalStudentsCount(): Int {
        readableDatabase.rawQuery("SELECT COUNT(*) FROM $TABLE_STUDENTS", null).use { cursor ->
            return if (cursor.moveToFirst()) cursor.getInt(0) else 0
        }
    }

    fun getAnalytics(): StudentAnalytics {
        val db = readableDatabase
        var total = 0
        var avgGpa = 0.0
        var honorCount = 0
        var highestGpa = 0.0

        db.rawQuery(
            """
            SELECT COUNT(*),
                   COALESCE(AVG($COL_GPA), 0.0),
                   COALESCE(SUM(CASE WHEN $COL_GPA >= $HONOR_GPA_THRESHOLD THEN 1 ELSE 0 END), 0),
                   COALESCE(MAX($COL_GPA), 0.0)
            FROM $TABLE_STUDENTS
            """.trimIndent(),
            null
        ).use { cursor ->
            if (cursor.moveToFirst()) {
                total = cursor.getInt(0)
                avgGpa = cursor.getDouble(1)
                honorCount = cursor.getInt(2)
                highestGpa = cursor.getDouble(3)
            }
        }

        var topStudentName: String? = null
        if (total > 0) {
            db.rawQuery(
                "SELECT $COL_FULL_NAME FROM $TABLE_STUDENTS ORDER BY $COL_GPA DESC, $COL_FULL_NAME ASC LIMIT 1",
                null
            ).use { cursor ->
                if (cursor.moveToFirst()) {
                    topStudentName = cursor.getString(0)
                }
            }
        }

        val majorCounts = mutableListOf<Pair<String, Int>>()
        db.rawQuery(
            """
            SELECT $COL_MAJOR, COUNT(*) AS cnt
            FROM $TABLE_STUDENTS
            GROUP BY $COL_MAJOR
            ORDER BY cnt DESC, $COL_MAJOR ASC
            """.trimIndent(),
            null
        ).use { cursor ->
            while (cursor.moveToNext()) {
                majorCounts.add(cursor.getString(0) to cursor.getInt(1))
            }
        }

        return StudentAnalytics(
            totalCount = total,
            averageGpa = avgGpa,
            honorCount = honorCount,
            highestGpa = highestGpa,
            topStudentName = topStudentName,
            majorCounts = majorCounts
        )
    }

    fun isStudentIdExists(studentId: String, excludeDbId: Long? = null): Boolean {
        return isStudentIdExistsInternal(readableDatabase, studentId.trim(), excludeDbId)
    }

    private fun isStudentIdExistsInternal(
        db: SQLiteDatabase,
        studentId: String,
        excludeDbId: Long?
    ): Boolean {
        val query: String
        val args: Array<String>
        if (excludeDbId != null && excludeDbId > 0) {
            query = "SELECT 1 FROM $TABLE_STUDENTS WHERE $COL_STUDENT_ID = ? AND $COL_ID != ? LIMIT 1"
            args = arrayOf(studentId, excludeDbId.toString())
        } else {
            query = "SELECT 1 FROM $TABLE_STUDENTS WHERE $COL_STUDENT_ID = ? LIMIT 1"
            args = arrayOf(studentId)
        }
        db.rawQuery(query, args).use { cursor ->
            return cursor.moveToFirst()
        }
    }

    fun insertStudent(student: Student): Long {
        val values = ContentValues().apply {
            put(COL_STUDENT_ID, student.studentId.trim())
            put(COL_FULL_NAME, student.fullName.trim())
            put(COL_EMAIL, student.email.trim())
            put(COL_PHONE, student.phone.trim())
            put(COL_MAJOR, student.major.trim())
            put(COL_GENDER, student.gender.trim())
            put(COL_GPA, student.gpa)
            put(COL_PHOTO_PATH, student.photoPath)
            put(COL_CREATED_AT, System.currentTimeMillis())
        }
        return writableDatabase.insert(TABLE_STUDENTS, null, values)
    }

    /**
     * Re-inserts a previously deleted student with original id & timestamp (used by Undo).
     */
    fun restoreStudent(student: Student): Long {
        val values = ContentValues().apply {
            if (student.id > 0) put(COL_ID, student.id)
            put(COL_STUDENT_ID, student.studentId.trim())
            put(COL_FULL_NAME, student.fullName.trim())
            put(COL_EMAIL, student.email.trim())
            put(COL_PHONE, student.phone.trim())
            put(COL_MAJOR, student.major.trim())
            put(COL_GENDER, student.gender.trim())
            put(COL_GPA, student.gpa)
            put(COL_PHOTO_PATH, student.photoPath)
            put(COL_CREATED_AT, student.createdAt)
        }
        return writableDatabase.insertWithOnConflict(
            TABLE_STUDENTS,
            null,
            values,
            SQLiteDatabase.CONFLICT_REPLACE
        )
    }

    fun updateStudent(student: Student): Boolean {
        val db = writableDatabase
        db.beginTransaction()
        return try {
            val values = ContentValues().apply {
                put(COL_STUDENT_ID, student.studentId.trim())
                put(COL_FULL_NAME, student.fullName.trim())
                put(COL_EMAIL, student.email.trim())
                put(COL_PHONE, student.phone.trim())
                put(COL_MAJOR, student.major.trim())
                put(COL_GENDER, student.gender.trim())
                put(COL_GPA, student.gpa)
                put(COL_PHOTO_PATH, student.photoPath)
            }
            val rows = db.update(
                TABLE_STUDENTS,
                values,
                "$COL_ID = ?",
                arrayOf(student.id.toString())
            )
            val userValues = ContentValues().apply {
                put(COL_FULL_NAME, student.fullName.trim())
                put(COL_EMAIL, student.email.trim())
                put(COL_MAJOR, student.major.trim())
                put(COL_GENDER, student.gender.trim())
                put(COL_PHOTO_PATH, student.photoPath)
            }
            db.update(
                TABLE_USERS,
                userValues,
                "$COL_STUDENT_ID = ?",
                arrayOf(student.studentId.trim())
            )
            db.setTransactionSuccessful()
            rows > 0
        } finally {
            db.endTransaction()
        }
    }

    fun deleteStudent(dbId: Long): Boolean {
        return writableDatabase.delete(
            TABLE_STUDENTS,
            "$COL_ID = ?",
            arrayOf(dbId.toString())
        ) > 0
    }

    fun getStudentByDbId(dbId: Long): Student? {
        readableDatabase.query(
            TABLE_STUDENTS,
            null,
            "$COL_ID = ?",
            arrayOf(dbId.toString()),
            null,
            null,
            null,
            "1"
        ).use { cursor ->
            return if (cursor.moveToFirst()) cursor.toStudent() else null
        }
    }

    fun getAllStudents(): List<Student> {
        return queryStudents("", null, StudentSortOption.DEFAULT)
    }

    fun queryStudents(
        searchQuery: String,
        majorFilter: String?,
        sortOption: StudentSortOption
    ): List<Student> {
        val list = mutableListOf<Student>()
        val conditions = mutableListOf<String>()
        val args = mutableListOf<String>()

        val trimmed = searchQuery.trim()
        if (trimmed.isNotEmpty()) {
            val pattern = "%$trimmed%"
            conditions.add("($COL_FULL_NAME LIKE ? OR $COL_STUDENT_ID LIKE ? OR $COL_MAJOR LIKE ?)")
            args.add(pattern)
            args.add(pattern)
            args.add(pattern)
        }

        if (!majorFilter.isNullOrBlank()) {
            conditions.add("$COL_MAJOR = ?")
            args.add(majorFilter.trim())
        }

        val whereClause = if (conditions.isEmpty()) null else conditions.joinToString(" AND ")
        val whereArgs = if (args.isEmpty()) null else args.toTypedArray()

        readableDatabase.query(
            TABLE_STUDENTS,
            null,
            whereClause,
            whereArgs,
            null,
            null,
            sortOption.orderBySql
        ).use { cursor ->
            while (cursor.moveToNext()) {
                list.add(cursor.toStudent())
            }
        }
        return list
    }

    fun checkpointDatabase() {
        try {
            writableDatabase.rawQuery("PRAGMA wal_checkpoint(FULL)", null).use { cursor ->
                cursor.moveToFirst()
            }
        } catch (_: Exception) {
            // Non-WAL mode or closed DB can safely ignore
        }
    }

    // -------------------------------------------------------------------------
    // Cursor Mappers
    // -------------------------------------------------------------------------

    private fun Cursor.toUser(): User = User(
        id = getLong(getColumnIndexOrThrow(COL_ID)),
        studentId = getString(getColumnIndexOrThrow(COL_STUDENT_ID)),
        fullName = getString(getColumnIndexOrThrow(COL_FULL_NAME)),
        email = getString(getColumnIndexOrThrow(COL_EMAIL)),
        major = getString(getColumnIndexOrThrow(COL_MAJOR)),
        gender = getString(getColumnIndexOrThrow(COL_GENDER)),
        passwordHash = getString(getColumnIndexOrThrow(COL_PASSWORD_HASH)),
        photoPath = getStringOrNullSafe(COL_PHOTO_PATH),
        createdAt = getLong(getColumnIndexOrThrow(COL_CREATED_AT))
    )

    private fun Cursor.toStudent(): Student = Student(
        id = getLong(getColumnIndexOrThrow(COL_ID)),
        studentId = getString(getColumnIndexOrThrow(COL_STUDENT_ID)),
        fullName = getString(getColumnIndexOrThrow(COL_FULL_NAME)),
        email = getString(getColumnIndexOrThrow(COL_EMAIL)),
        phone = getStringOrNullSafe(COL_PHONE).orEmpty(),
        major = getString(getColumnIndexOrThrow(COL_MAJOR)),
        gender = getString(getColumnIndexOrThrow(COL_GENDER)),
        gpa = getDouble(getColumnIndexOrThrow(COL_GPA)),
        photoPath = getStringOrNullSafe(COL_PHOTO_PATH),
        createdAt = getLong(getColumnIndexOrThrow(COL_CREATED_AT))
    )

    private fun Cursor.getStringOrNullSafe(columnName: String): String? {
        val index = getColumnIndexOrThrow(columnName)
        return if (isNull(index)) null else getString(index)
    }

    companion object {
        const val DATABASE_NAME = "smart_students.db"
        private const val DATABASE_VERSION = 4
        const val HONOR_GPA_THRESHOLD = 3.5

        private const val TABLE_USERS = "users"
        private const val TABLE_STUDENTS = "students"

        private const val COL_ID = "id"
        private const val COL_STUDENT_ID = "student_id"
        private const val COL_FULL_NAME = "full_name"
        private const val COL_EMAIL = "email"
        private const val COL_PHONE = "phone"
        private const val COL_MAJOR = "major"
        private const val COL_GENDER = "gender"
        private const val COL_GPA = "gpa"
        private const val COL_PASSWORD_HASH = "password_hash"
        private const val COL_PHOTO_PATH = "photo_path"
        private const val COL_CREATED_AT = "created_at"

        private const val CREATE_USERS_TABLE = """
            CREATE TABLE $TABLE_USERS (
                $COL_ID INTEGER PRIMARY KEY AUTOINCREMENT,
                $COL_STUDENT_ID TEXT UNIQUE NOT NULL,
                $COL_FULL_NAME TEXT NOT NULL,
                $COL_EMAIL TEXT NOT NULL,
                $COL_MAJOR TEXT NOT NULL,
                $COL_GENDER TEXT NOT NULL,
                $COL_PASSWORD_HASH TEXT NOT NULL,
                $COL_PHOTO_PATH TEXT,
                $COL_CREATED_AT INTEGER NOT NULL
            )
        """

        private const val CREATE_STUDENTS_TABLE = """
            CREATE TABLE $TABLE_STUDENTS (
                $COL_ID INTEGER PRIMARY KEY AUTOINCREMENT,
                $COL_STUDENT_ID TEXT UNIQUE NOT NULL,
                $COL_FULL_NAME TEXT NOT NULL,
                $COL_EMAIL TEXT NOT NULL,
                $COL_PHONE TEXT NOT NULL DEFAULT '',
                $COL_MAJOR TEXT NOT NULL,
                $COL_GENDER TEXT NOT NULL,
                $COL_GPA REAL NOT NULL,
                $COL_PHOTO_PATH TEXT,
                $COL_CREATED_AT INTEGER NOT NULL
            )
        """

        @Volatile
        private var instance: DatabaseHelper? = null

        fun getInstance(context: Context): DatabaseHelper {
            return instance ?: synchronized(this) {
                instance ?: DatabaseHelper(context).also { instance = it }
            }
        }

        fun resetInstance() {
            synchronized(this) {
                instance?.close()
                instance = null
            }
        }
    }
}
