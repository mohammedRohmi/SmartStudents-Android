package com.mohammed.smartstudents.ui

import android.content.Intent
import android.os.Bundle
import android.view.inputmethod.EditorInfo
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.widget.doAfterTextChanged
import com.mohammed.smartstudents.data.DatabaseHelper
import com.mohammed.smartstudents.data.SessionManager
import com.mohammed.smartstudents.databinding.ActivityLoginBinding
import com.mohammed.smartstudents.ui.UiUtils.setupGreenStatusBar

/**
 * 02 - Login Screen
 * Validates registered credentials against the SQLite `users` table.
 * Demo account seeded automatically: Student ID = 120221501 | Password = 12345678
 */
class LoginActivity : AppCompatActivity() {

    private lateinit var binding: ActivityLoginBinding
    private lateinit var dbHelper: DatabaseHelper
    private lateinit var sessionManager: SessionManager

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityLoginBinding.inflate(layoutInflater)
        setContentView(binding.root)
        setupGreenStatusBar(binding.main)

        dbHelper = DatabaseHelper.getInstance(this)
        sessionManager = SessionManager(this)

        // Pre-fill Student ID when returning from RegisterScreen
        intent.getStringExtra(EXTRA_PREFILL_ID)?.let { id ->
            binding.etStudentId.setText(id)
            binding.etPassword.requestFocus()
        }

        binding.etStudentId.doAfterTextChanged { binding.tilStudentId.error = null }
        binding.etPassword.doAfterTextChanged { binding.tilPassword.error = null }

        binding.etPassword.setOnEditorActionListener { _, actionId, _ ->
            if (actionId == EditorInfo.IME_ACTION_DONE) {
                attemptLogin()
                true
            } else {
                false
            }
        }

        binding.btnLogin.setOnClickListener { attemptLogin() }

        binding.tvRegisterLink.setOnClickListener {
            startActivity(Intent(this, RegisterActivity::class.java))
        }
    }

    private fun attemptLogin() {
        val studentId = binding.etStudentId.text?.toString()?.trim().orEmpty()
        val password = binding.etPassword.text?.toString().orEmpty()

        var isValid = true
        if (studentId.isEmpty()) {
            binding.tilStudentId.error = getString(com.mohammed.smartstudents.R.string.err_id_required)
            isValid = false
        }
        if (password.isEmpty()) {
            binding.tilPassword.error = getString(com.mohammed.smartstudents.R.string.err_password_required)
            isValid = false
        }
        if (!isValid) return

        val user = dbHelper.authenticateUser(studentId, password)
        if (user != null) {
            sessionManager.saveLoggedInStudentId(user.studentId)
            Toast.makeText(
                this,
                getString(com.mohammed.smartstudents.R.string.msg_welcome_user, user.fullName),
                Toast.LENGTH_SHORT
            ).show()
            val intent = Intent(this, HomeActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            }
            startActivity(intent)
        } else {
            binding.tilPassword.error = getString(com.mohammed.smartstudents.R.string.err_invalid_login)
            Toast.makeText(
                this,
                com.mohammed.smartstudents.R.string.msg_login_failed,
                Toast.LENGTH_LONG
            ).show()
        }
    }

    companion object {
        const val EXTRA_PREFILL_ID = "extra_prefill_id"
    }
}
