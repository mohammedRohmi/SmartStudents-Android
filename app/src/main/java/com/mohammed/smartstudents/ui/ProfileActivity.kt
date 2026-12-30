package com.mohammed.smartstudents.ui

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.widget.doAfterTextChanged
import com.mohammed.smartstudents.R
import com.mohammed.smartstudents.data.DatabaseHelper
import com.mohammed.smartstudents.data.PhotoStorage
import com.mohammed.smartstudents.data.PreferencesManager
import com.mohammed.smartstudents.data.SessionManager
import com.mohammed.smartstudents.databinding.ActivityProfileBinding
import com.mohammed.smartstudents.databinding.DialogChangePasswordBinding
import com.mohammed.smartstudents.ui.UiUtils.navigateToLoginClearStack
import com.mohammed.smartstudents.ui.UiUtils.setupGreenStatusBar
import com.mohammed.smartstudents.ui.UiUtils.showLogoutConfirmation

/**
 * 08 - My Profile Screen
 * Displays logged-in user details, Edit Profile, Change Password dialog,
 * Dark Mode toggle, Language toggle (EN / AR), and Logout.
 */
class ProfileActivity : AppCompatActivity() {

    private lateinit var binding: ActivityProfileBinding
    private lateinit var dbHelper: DatabaseHelper
    private lateinit var sessionManager: SessionManager
    private lateinit var prefsManager: PreferencesManager

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityProfileBinding.inflate(layoutInflater)
        setContentView(binding.root)
        setupGreenStatusBar(binding.main, binding.toolbar)

        dbHelper = DatabaseHelper.getInstance(this)
        sessionManager = SessionManager(this)
        prefsManager = PreferencesManager(this)

        binding.toolbar.setNavigationOnClickListener { finish() }

        // Dark mode switch
        binding.switchDarkMode.isChecked = prefsManager.isDarkMode()
        binding.switchDarkMode.setOnCheckedChangeListener { _, isChecked ->
            if (isChecked != prefsManager.isDarkMode()) {
                prefsManager.setDarkMode(isChecked)
            }
        }

        // Language selector
        updateLanguageLabel()
        binding.rowLanguage.setOnClickListener { showLanguageDialog() }

        binding.btnEditProfile.setOnClickListener {
            val intent = Intent(this, AddEditStudentActivity::class.java).apply {
                putExtra(AddEditStudentActivity.EXTRA_MODE, AddEditStudentActivity.MODE_PROFILE)
            }
            startActivity(intent)
        }

        binding.btnChangePassword.setOnClickListener { showChangePasswordDialog() }

        binding.btnLogout.setOnClickListener {
            showLogoutConfirmation(this, sessionManager)
        }
    }

    override fun onResume() {
        super.onResume()
        loadProfile()
        updateLanguageLabel()
    }

    private fun updateLanguageLabel() {
        val isArabic = prefsManager.getLanguage() == PreferencesManager.LANG_AR
        binding.tvCurrentLanguage.text = getString(
            if (isArabic) R.string.lang_arabic else R.string.lang_english
        )
    }

    private fun showLanguageDialog() {
        val options = arrayOf(getString(R.string.lang_english), getString(R.string.lang_arabic))
        val checked = if (prefsManager.getLanguage() == PreferencesManager.LANG_AR) 1 else 0

        AlertDialog.Builder(this)
            .setTitle(R.string.label_language)
            .setSingleChoiceItems(options, checked) { dialog, which ->
                val targetLang = if (which == 1) PreferencesManager.LANG_AR else PreferencesManager.LANG_EN
                dialog.dismiss()
                if (targetLang != prefsManager.getLanguage()) {
                    prefsManager.setLanguage(targetLang)
                }
            }
            .setNegativeButton(R.string.btn_cancel, null)
            .show()
    }

    private fun showChangePasswordDialog() {
        val dialogBinding = DialogChangePasswordBinding.inflate(LayoutInflater.from(this))
        val dialog = AlertDialog.Builder(this)
            .setTitle(R.string.change_password_title)
            .setView(dialogBinding.root)
            .setNegativeButton(R.string.btn_cancel, null)
            .setPositiveButton(R.string.btn_save, null)
            .create()

        dialogBinding.etCurrentPassword.doAfterTextChanged { dialogBinding.tilCurrentPassword.error = null }
        dialogBinding.etNewPassword.doAfterTextChanged { dialogBinding.tilNewPassword.error = null }
        dialogBinding.etConfirmNewPassword.doAfterTextChanged { dialogBinding.tilConfirmNewPassword.error = null }

        dialog.setOnShowListener {
            val saveButton = dialog.getButton(AlertDialog.BUTTON_POSITIVE)
            saveButton.setOnClickListener {
                val currentPwd = dialogBinding.etCurrentPassword.text?.toString().orEmpty()
                val newPwd = dialogBinding.etNewPassword.text?.toString().orEmpty()
                val confirmPwd = dialogBinding.etConfirmNewPassword.text?.toString().orEmpty()

                var valid = true
                if (currentPwd.isEmpty()) {
                    dialogBinding.tilCurrentPassword.error = getString(R.string.err_password_required)
                    valid = false
                }
                if (newPwd.length < 6) {
                    dialogBinding.tilNewPassword.error = getString(R.string.err_password_length)
                    valid = false
                }
                if (confirmPwd != newPwd) {
                    dialogBinding.tilConfirmNewPassword.error = getString(R.string.err_password_mismatch)
                    valid = false
                }
                if (!valid) return@setOnClickListener

                val studentId = sessionManager.getLoggedInStudentId().orEmpty()
                if (dbHelper.changeUserPassword(studentId, currentPwd, newPwd)) {
                    Toast.makeText(this, R.string.password_updated_success, Toast.LENGTH_SHORT).show()
                    dialog.dismiss()
                } else {
                    dialogBinding.tilCurrentPassword.error = getString(R.string.current_password_incorrect)
                }
            }
        }

        dialog.show()
    }

    private fun loadProfile() {
        val loggedInId = sessionManager.getLoggedInStudentId()
        val user = loggedInId?.let { dbHelper.getUserByStudentId(it) }
        if (user == null) {
            sessionManager.clearSession()
            navigateToLoginClearStack(this)
            return
        }

        binding.tvProfileName.text = user.fullName
        binding.tvProfileId.text = getString(R.string.student_id_format, user.studentId)
        binding.tvEmail.text = user.email
        binding.tvMajor.text = user.major
        binding.tvGender.text = user.gender
        PhotoStorage.bindPhoto(binding.ivProfilePhoto, user.photoPath, defaultPaddingDp = 16)
    }
}
