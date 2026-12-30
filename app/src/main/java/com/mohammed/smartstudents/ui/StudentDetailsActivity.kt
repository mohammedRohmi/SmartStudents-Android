package com.mohammed.smartstudents.ui

import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import com.mohammed.smartstudents.R
import com.mohammed.smartstudents.data.DatabaseHelper
import com.mohammed.smartstudents.data.PhotoStorage
import com.mohammed.smartstudents.data.SessionManager
import com.mohammed.smartstudents.data.Student
import com.mohammed.smartstudents.databinding.ActivityStudentDetailsBinding
import com.mohammed.smartstudents.ui.UiUtils.setupGreenStatusBar
import java.util.Locale

/**
 * 07 - Student Details Screen
 * Shows complete student info with quick Contact (Email, Call, WhatsApp/SMS),
 * Share student card, Edit, and Delete actions.
 */
class StudentDetailsActivity : AppCompatActivity() {

    private lateinit var binding: ActivityStudentDetailsBinding
    private lateinit var dbHelper: DatabaseHelper
    private lateinit var sessionManager: SessionManager

    private var studentDbId: Long = -1L
    private var currentStudent: Student? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityStudentDetailsBinding.inflate(layoutInflater)
        setContentView(binding.root)
        setupGreenStatusBar(binding.main, binding.toolbar)

        dbHelper = DatabaseHelper.getInstance(this)
        sessionManager = SessionManager(this)
        studentDbId = intent.getLongExtra(EXTRA_STUDENT_DB_ID, -1L)

        binding.toolbar.setNavigationOnClickListener { finish() }

        binding.actionEmail.setOnClickListener { currentStudent?.let { openEmailApp(it.email) } }
        binding.rowEmail.setOnClickListener { currentStudent?.let { openEmailApp(it.email) } }

        binding.actionCall.setOnClickListener { currentStudent?.let { dialPhone(it.phone) } }
        binding.rowPhone.setOnClickListener { currentStudent?.let { dialPhone(it.phone) } }

        binding.actionWhatsapp.setOnClickListener { currentStudent?.let { openWhatsAppOrSms(it.phone) } }
        binding.actionShare.setOnClickListener { currentStudent?.let { shareStudentCard(it) } }

        binding.btnEditStudent.setOnClickListener {
            val intent = Intent(this, AddEditStudentActivity::class.java).apply {
                putExtra(AddEditStudentActivity.EXTRA_MODE, AddEditStudentActivity.MODE_EDIT)
                putExtra(AddEditStudentActivity.EXTRA_STUDENT_DB_ID, studentDbId)
            }
            startActivity(intent)
        }

        binding.btnDeleteStudent.setOnClickListener {
            currentStudent?.let { confirmDelete(it) }
        }
    }

    override fun onResume() {
        super.onResume()
        loadStudent()
    }

    private fun loadStudent() {
        val student = dbHelper.getStudentByDbId(studentDbId)
        if (student == null) {
            Toast.makeText(this, R.string.operation_failed, Toast.LENGTH_SHORT).show()
            finish()
            return
        }
        currentStudent = student
        binding.tvStudentName.text = student.fullName
        binding.tvStudentId.text = student.studentId
        binding.tvEmail.text = student.email
        binding.tvPhone.text = student.phone.ifBlank { getString(R.string.not_provided) }
        binding.tvMajor.text = student.major
        binding.tvGender.text = student.gender
        binding.tvGpa.text = String.format(Locale.US, "%.2f", student.gpa)
        PhotoStorage.bindPhoto(binding.ivStudentPhoto, student.photoPath, defaultPaddingDp = 16)
    }

    private fun openEmailApp(email: String) {
        val intent = Intent(Intent.ACTION_SENDTO).apply {
            data = Uri.parse("mailto:$email")
            putExtra(Intent.EXTRA_SUBJECT, getString(R.string.app_name))
        }
        try {
            startActivity(intent)
        } catch (_: ActivityNotFoundException) {
            Toast.makeText(this, R.string.no_email_app_error, Toast.LENGTH_SHORT).show()
        }
    }

    private fun dialPhone(phone: String) {
        if (phone.isBlank()) {
            Toast.makeText(this, R.string.no_phone_error, Toast.LENGTH_SHORT).show()
            return
        }
        val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:$phone"))
        try {
            startActivity(intent)
        } catch (_: ActivityNotFoundException) {
            Toast.makeText(this, R.string.operation_failed, Toast.LENGTH_SHORT).show()
        }
    }

    private fun openWhatsAppOrSms(phone: String) {
        if (phone.isBlank()) {
            Toast.makeText(this, R.string.no_phone_error, Toast.LENGTH_SHORT).show()
            return
        }
        val digitsOnly = phone.filter { it.isDigit() }
        // Normalize local Palestinian mobile number (059/056 -> 97059/97056) for WhatsApp
        val waNumber = when {
            digitsOnly.startsWith("0") && digitsOnly.length == 10 -> "970${digitsOnly.drop(1)}"
            else -> digitsOnly
        }
        try {
            val waIntent = Intent(Intent.ACTION_VIEW, Uri.parse("https://wa.me/$waNumber"))
            startActivity(waIntent)
        } catch (_: ActivityNotFoundException) {
            try {
                val smsIntent = Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:$phone"))
                startActivity(smsIntent)
            } catch (_: ActivityNotFoundException) {
                Toast.makeText(this, R.string.operation_failed, Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun shareStudentCard(student: Student) {
        val text = buildString {
            appendLine("SmartStudents — Islamic University of Gaza")
            appendLine("--------------------------------")
            appendLine("Name: ${student.fullName}")
            appendLine("Student ID: ${student.studentId}")
            appendLine("Email: ${student.email}")
            if (student.phone.isNotBlank()) appendLine("Phone: ${student.phone}")
            appendLine("Major: ${student.major}")
            appendLine("Gender: ${student.gender}")
            appendLine("GPA: ${String.format(Locale.US, "%.2f", student.gpa)}")
        }
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, text)
        }
        startActivity(Intent.createChooser(shareIntent, getString(R.string.share_student_title)))
    }

    private fun confirmDelete(student: Student) {
        AlertDialog.Builder(this)
            .setTitle(R.string.confirm_delete_title)
            .setMessage(getString(R.string.confirm_delete_message, student.fullName))
            .setNegativeButton(R.string.btn_cancel, null)
            .setPositiveButton(R.string.btn_delete) { _, _ ->
                if (dbHelper.deleteStudent(student.id)) {
                    if (student.studentId != sessionManager.getLoggedInStudentId()) {
                        PhotoStorage.deletePhotoFile(student.photoPath)
                    }
                    Toast.makeText(
                        this,
                        getString(R.string.student_deleted_undo, student.fullName),
                        Toast.LENGTH_SHORT
                    ).show()
                    finish()
                } else {
                    Toast.makeText(this, R.string.operation_failed, Toast.LENGTH_SHORT).show()
                }
            }
            .show()
    }

    companion object {
        const val EXTRA_STUDENT_DB_ID = "extra_student_db_id"
    }
}
