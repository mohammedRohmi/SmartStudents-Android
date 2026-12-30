package com.mohammed.smartstudents.ui

import android.content.Intent
import android.os.Bundle
import android.util.Patterns
import android.widget.ArrayAdapter
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.widget.doAfterTextChanged
import com.mohammed.smartstudents.R
import com.mohammed.smartstudents.data.DatabaseHelper
import com.mohammed.smartstudents.data.User
import com.mohammed.smartstudents.databinding.ActivityRegisterBinding
import com.mohammed.smartstudents.ui.UiUtils.setupGreenStatusBar

/**
 * 03 - Register Screen
 * Validates all fields and inserts a new account into the SQLite `users` table
 * (and mirrors the student record into `students` if not already present).
 */
class RegisterActivity : AppCompatActivity() {

    private lateinit var binding: ActivityRegisterBinding
    private lateinit var dbHelper: DatabaseHelper

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityRegisterBinding.inflate(layoutInflater)
        setContentView(binding.root)
        setupGreenStatusBar(binding.main, binding.toolbar)

        dbHelper = DatabaseHelper.getInstance(this)

        binding.toolbar.setNavigationOnClickListener { finish() }

        // Populate Major dropdown
        val majors = resources.getStringArray(R.array.majors_list)
        val adapter = ArrayAdapter(this, android.R.layout.simple_dropdown_item_1line, majors)
        binding.actMajor.setAdapter(adapter)

        // Clear inline errors on typing
        binding.etFullName.doAfterTextChanged { binding.tilFullName.error = null }
        binding.etStudentId.doAfterTextChanged { binding.tilStudentId.error = null }
        binding.etEmail.doAfterTextChanged { binding.tilEmail.error = null }
        binding.actMajor.doAfterTextChanged { binding.tilMajor.error = null }
        binding.etPassword.doAfterTextChanged { binding.tilPassword.error = null }
        binding.etConfirmPassword.doAfterTextChanged { binding.tilConfirmPassword.error = null }

        binding.btnRegister.setOnClickListener { attemptRegister() }
        binding.tvLoginLink.setOnClickListener { finish() }
    }

    private fun attemptRegister() {
        val fullName = binding.etFullName.text?.toString()?.trim().orEmpty()
        val studentId = binding.etStudentId.text?.toString()?.trim().orEmpty()
        val email = binding.etEmail.text?.toString()?.trim().orEmpty()
        val major = binding.actMajor.text?.toString()?.trim().orEmpty()
        val gender = if (binding.rbFemale.isChecked) "Female" else "Male"
        val password = binding.etPassword.text?.toString().orEmpty()
        val confirmPassword = binding.etConfirmPassword.text?.toString().orEmpty()

        var isValid = true

        if (fullName.length < 3) {
            binding.tilFullName.error = getString(R.string.err_full_name)
            isValid = false
        }

        if (studentId.isEmpty() || !studentId.all { it.isDigit() }) {
            binding.tilStudentId.error = getString(R.string.err_student_id)
            isValid = false
        } else if (dbHelper.isUserStudentIdExists(studentId)) {
            binding.tilStudentId.error = getString(R.string.err_user_id_exists)
            isValid = false
        }

        if (email.isEmpty() || !Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            binding.tilEmail.error = getString(R.string.err_email)
            isValid = false
        }

        if (major.isEmpty()) {
            binding.tilMajor.error = getString(R.string.err_major)
            isValid = false
        }

        if (password.length < 6) {
            binding.tilPassword.error = getString(R.string.err_password_length)
            isValid = false
        }

        if (confirmPassword != password) {
            binding.tilConfirmPassword.error = getString(R.string.err_password_mismatch)
            isValid = false
        }

        if (!isValid) return

        val newUser = User(
            studentId = studentId,
            fullName = fullName,
            email = email,
            major = major,
            gender = gender,
            passwordHash = ""
        )

        val registered = dbHelper.registerUser(newUser, password)
        if (registered) {
            Toast.makeText(this, R.string.msg_account_created, Toast.LENGTH_LONG).show()
            val intent = Intent(this, LoginActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
                putExtra(LoginActivity.EXTRA_PREFILL_ID, studentId)
            }
            startActivity(intent)
            finish()
        } else {
            Toast.makeText(this, R.string.operation_failed, Toast.LENGTH_SHORT).show()
        }
    }
}
