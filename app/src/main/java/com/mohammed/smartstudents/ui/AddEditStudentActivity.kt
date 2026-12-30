package com.mohammed.smartstudents.ui

import android.net.Uri
import android.os.Bundle
import android.util.Patterns
import android.view.View
import android.widget.ArrayAdapter
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.widget.doAfterTextChanged
import com.mohammed.smartstudents.R
import com.mohammed.smartstudents.data.DatabaseHelper
import com.mohammed.smartstudents.data.PhotoStorage
import com.mohammed.smartstudents.data.SessionManager
import com.mohammed.smartstudents.data.Student
import com.mohammed.smartstudents.databinding.ActivityAddEditStudentBinding
import com.mohammed.smartstudents.ui.UiUtils.setupGreenStatusBar
import java.util.Locale

/**
 * 06 - Shared Add / Edit Student (and Edit Profile) Screen
 * Supports three modes via EXTRA_MODE:
 *  - MODE_ADD: Creates a new student record in SQLite.
 *  - MODE_EDIT: Pre-fills and updates an existing student record in SQLite.
 *  - MODE_PROFILE: Pre-fills and updates the logged-in user's profile (Student ID locked).
 */
class AddEditStudentActivity : AppCompatActivity() {

    private lateinit var binding: ActivityAddEditStudentBinding
    private lateinit var dbHelper: DatabaseHelper
    private lateinit var sessionManager: SessionManager

    private var mode: String = MODE_ADD
    private var editingStudentDbId: Long = -1L
    private var originalPhotoPath: String? = null
    private var selectedPhotoPath: String? = null
    private var newlyCreatedPhotoPath: String? = null

    private val imagePickerLauncher = registerForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) {
            val savedPath = PhotoStorage.saveImageFromUri(this, uri)
            if (savedPath != null) {
                if (newlyCreatedPhotoPath != null && newlyCreatedPhotoPath != savedPath) {
                    PhotoStorage.deletePhotoFile(newlyCreatedPhotoPath)
                }
                newlyCreatedPhotoPath = savedPath
                selectedPhotoPath = savedPath
                PhotoStorage.bindPhoto(binding.ivPhotoPreview, savedPath, defaultPaddingDp = 10)
            } else {
                Toast.makeText(this, R.string.operation_failed, Toast.LENGTH_SHORT).show()
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityAddEditStudentBinding.inflate(layoutInflater)
        setContentView(binding.root)
        setupGreenStatusBar(binding.main, binding.toolbar)

        dbHelper = DatabaseHelper.getInstance(this)
        sessionManager = SessionManager(this)

        mode = intent.getStringExtra(EXTRA_MODE) ?: MODE_ADD
        editingStudentDbId = intent.getLongExtra(EXTRA_STUDENT_DB_ID, -1L)

        setupDropdown()
        clearErrorsOnTyping()
        configureForMode()

        binding.toolbar.setNavigationOnClickListener { discardAndFinish() }
        binding.btnCancel.setOnClickListener { discardAndFinish() }
        binding.btnChooseImage.setOnClickListener { imagePickerLauncher.launch("image/*") }
        binding.btnSave.setOnClickListener { attemptSave() }
    }

    private fun setupDropdown() {
        val majors = resources.getStringArray(R.array.majors_list)
        val adapter = ArrayAdapter(this, android.R.layout.simple_dropdown_item_1line, majors)
        binding.actMajor.setAdapter(adapter)
    }

    private fun clearErrorsOnTyping() {
        binding.etFullName.doAfterTextChanged { binding.tilFullName.error = null }
        binding.etStudentId.doAfterTextChanged { binding.tilStudentId.error = null }
        binding.etEmail.doAfterTextChanged { binding.tilEmail.error = null }
        binding.actMajor.doAfterTextChanged { binding.tilMajor.error = null }
        binding.etGpa.doAfterTextChanged { binding.tilGpa.error = null }
    }

    private fun configureForMode() {
        when (mode) {
            MODE_EDIT -> {
                binding.toolbar.title = getString(R.string.edit_student_title)
                val student = dbHelper.getStudentByDbId(editingStudentDbId)
                if (student == null) {
                    Toast.makeText(this, R.string.operation_failed, Toast.LENGTH_SHORT).show()
                    finish()
                    return
                }
                binding.etFullName.setText(student.fullName)
                binding.etStudentId.setText(student.studentId)
                binding.etEmail.setText(student.email)
                binding.etPhone.setText(student.phone)
                binding.actMajor.setText(student.major, false)
                if (student.gender.equals("Female", ignoreCase = true)) {
                    binding.rbFemale.isChecked = true
                } else {
                    binding.rbMale.isChecked = true
                }
                binding.etGpa.setText(String.format(Locale.US, "%.2f", student.gpa))
                originalPhotoPath = student.photoPath
                selectedPhotoPath = student.photoPath
                PhotoStorage.bindPhoto(binding.ivPhotoPreview, student.photoPath, defaultPaddingDp = 10)
            }

            MODE_PROFILE -> {
                binding.toolbar.title = getString(R.string.edit_profile_title)
                val studentId = sessionManager.getLoggedInStudentId()
                val user = studentId?.let { dbHelper.getUserByStudentId(it) }
                if (user == null) {
                    Toast.makeText(this, R.string.operation_failed, Toast.LENGTH_SHORT).show()
                    finish()
                    return
                }
                binding.etFullName.setText(user.fullName)
                binding.etStudentId.setText(user.studentId)
                binding.etStudentId.isEnabled = false
                binding.etStudentId.isFocusable = false
                binding.tilStudentId.helperText = getString(R.string.student_id_locked_helper)
                binding.etEmail.setText(user.email)
                binding.actMajor.setText(user.major, false)
                if (user.gender.equals("Female", ignoreCase = true)) {
                    binding.rbFemale.isChecked = true
                } else {
                    binding.rbMale.isChecked = true
                }
                binding.tilPhone.visibility = View.GONE
                binding.tilGpa.visibility = View.GONE
                originalPhotoPath = user.photoPath
                selectedPhotoPath = user.photoPath
                PhotoStorage.bindPhoto(binding.ivPhotoPreview, user.photoPath, defaultPaddingDp = 10)
            }

            else -> {
                binding.toolbar.title = getString(R.string.add_student_title)
            }
        }
    }

    private fun attemptSave() {
        val fullName = binding.etFullName.text?.toString()?.trim().orEmpty()
        val studentId = binding.etStudentId.text?.toString()?.trim().orEmpty()
        val email = binding.etEmail.text?.toString()?.trim().orEmpty()
        val phone = binding.etPhone.text?.toString()?.trim().orEmpty()
        val major = binding.actMajor.text?.toString()?.trim().orEmpty()
        val gender = if (binding.rbFemale.isChecked) "Female" else "Male"

        var isValid = true

        if (fullName.length < 3) {
            binding.tilFullName.error = getString(R.string.err_full_name)
            isValid = false
        }

        if (mode != MODE_PROFILE) {
            if (studentId.isEmpty() || !studentId.all { it.isDigit() }) {
                binding.tilStudentId.error = getString(R.string.err_student_id)
                isValid = false
            } else {
                val excludeId = if (mode == MODE_EDIT) editingStudentDbId else null
                if (dbHelper.isStudentIdExists(studentId, excludeId)) {
                    binding.tilStudentId.error = getString(R.string.err_student_id_exists)
                    isValid = false
                }
            }
        }

        if (email.isEmpty() || !Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            binding.tilEmail.error = getString(R.string.err_email)
            isValid = false
        }

        if (major.isEmpty()) {
            binding.tilMajor.error = getString(R.string.err_major)
            isValid = false
        }

        var gpaValue = 0.0
        if (mode != MODE_PROFILE) {
            val gpaText = binding.etGpa.text?.toString()?.trim().orEmpty()
            val parsedGpa = gpaText.toDoubleOrNull()
            if (gpaText.isEmpty() || parsedGpa == null || parsedGpa < 0.0 || parsedGpa > 4.0) {
                binding.tilGpa.error = getString(R.string.err_gpa_range)
                isValid = false
            } else {
                gpaValue = parsedGpa
            }
        }

        if (!isValid) return

        when (mode) {
            MODE_ADD -> {
                val newStudent = Student(
                    studentId = studentId,
                    fullName = fullName,
                    email = email,
                    phone = phone,
                    major = major,
                    gender = gender,
                    gpa = gpaValue,
                    photoPath = selectedPhotoPath
                )
                val insertedId = dbHelper.insertStudent(newStudent)
                if (insertedId > 0) {
                    newlyCreatedPhotoPath = null
                    Toast.makeText(this, R.string.msg_student_added, Toast.LENGTH_SHORT).show()
                    finish()
                } else {
                    Toast.makeText(this, R.string.operation_failed, Toast.LENGTH_SHORT).show()
                }
            }

            MODE_EDIT -> {
                val updatedStudent = Student(
                    id = editingStudentDbId,
                    studentId = studentId,
                    fullName = fullName,
                    email = email,
                    phone = phone,
                    major = major,
                    gender = gender,
                    gpa = gpaValue,
                    photoPath = selectedPhotoPath
                )
                if (dbHelper.updateStudent(updatedStudent)) {
                    cleanupReplacedPhoto(studentId)
                    newlyCreatedPhotoPath = null
                    Toast.makeText(this, R.string.msg_student_updated, Toast.LENGTH_SHORT).show()
                    finish()
                } else {
                    Toast.makeText(this, R.string.operation_failed, Toast.LENGTH_SHORT).show()
                }
            }

            MODE_PROFILE -> {
                val loggedInId = sessionManager.getLoggedInStudentId().orEmpty()
                if (dbHelper.updateUserProfile(loggedInId, fullName, email, major, gender, selectedPhotoPath)) {
                    if (originalPhotoPath != null && originalPhotoPath != selectedPhotoPath) {
                        PhotoStorage.deletePhotoFile(originalPhotoPath)
                    }
                    newlyCreatedPhotoPath = null
                    Toast.makeText(this, R.string.msg_profile_updated, Toast.LENGTH_SHORT).show()
                    finish()
                } else {
                    Toast.makeText(this, R.string.operation_failed, Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    private fun cleanupReplacedPhoto(studentId: String) {
        val loggedInId = sessionManager.getLoggedInStudentId()
        if (originalPhotoPath != null && originalPhotoPath != selectedPhotoPath && studentId != loggedInId) {
            PhotoStorage.deletePhotoFile(originalPhotoPath)
        }
    }

    private fun discardAndFinish() {
        if (newlyCreatedPhotoPath != null) {
            PhotoStorage.deletePhotoFile(newlyCreatedPhotoPath)
            newlyCreatedPhotoPath = null
        }
        finish()
    }

    override fun onDestroy() {
        if (isFinishing && newlyCreatedPhotoPath != null) {
            PhotoStorage.deletePhotoFile(newlyCreatedPhotoPath)
        }
        super.onDestroy()
    }

    companion object {
        const val EXTRA_MODE = "extra_mode"
        const val EXTRA_STUDENT_DB_ID = "extra_student_db_id"
        const val MODE_ADD = "mode_add"
        const val MODE_EDIT = "mode_edit"
        const val MODE_PROFILE = "mode_profile"
    }
}
