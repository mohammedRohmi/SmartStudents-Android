package com.mohammed.smartstudents.ui

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.activity.OnBackPressedCallback
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.GravityCompat
import com.mohammed.smartstudents.R
import com.mohammed.smartstudents.data.DataBackupManager
import com.mohammed.smartstudents.data.DatabaseHelper
import com.mohammed.smartstudents.data.PhotoStorage
import com.mohammed.smartstudents.data.PreferencesManager
import com.mohammed.smartstudents.data.SessionManager
import com.mohammed.smartstudents.databinding.ActivityHomeBinding
import com.mohammed.smartstudents.ui.UiUtils.navigateToLoginClearStack
import com.mohammed.smartstudents.ui.UiUtils.setupGreenStatusBar
import com.mohammed.smartstudents.ui.UiUtils.showLogoutConfirmation
import java.util.Locale

/**
 * 04 - Home Screen (Dashboard)
 * Shows logged-in user card, live SQLite stats (Total, Avg GPA, Honor List),
 * tap-through to Analytics & Chart, full NavigationDrawer with Export/Backup/Theme/Language,
 * and 2x2 action cards.
 */
class HomeActivity : AppCompatActivity() {

    private lateinit var binding: ActivityHomeBinding
    private lateinit var dbHelper: DatabaseHelper
    private lateinit var sessionManager: SessionManager
    private lateinit var prefsManager: PreferencesManager

    private val exportCsvLauncher = registerForActivityResult(
        ActivityResultContracts.CreateDocument("text/csv")
    ) { uri: Uri? ->
        if (uri != null) {
            val students = dbHelper.getAllStudents()
            val ok = DataBackupManager.exportStudentsToCsv(this, uri, students)
            val msg = if (ok) getString(R.string.export_csv_success, students.size)
            else getString(R.string.operation_failed)
            Toast.makeText(this, msg, Toast.LENGTH_LONG).show()
        }
    }

    private val exportPdfLauncher = registerForActivityResult(
        ActivityResultContracts.CreateDocument("application/pdf")
    ) { uri: Uri? ->
        if (uri != null) {
            val students = dbHelper.getAllStudents()
            val analytics = dbHelper.getAnalytics()
            val ok = DataBackupManager.exportStudentsToPdf(this, uri, students, analytics)
            val msg = if (ok) getString(R.string.export_pdf_success, students.size)
            else getString(R.string.operation_failed)
            Toast.makeText(this, msg, Toast.LENGTH_LONG).show()
        }
    }

    private val backupDbLauncher = registerForActivityResult(
        ActivityResultContracts.CreateDocument("application/octet-stream")
    ) { uri: Uri? ->
        if (uri != null) {
            val ok = DataBackupManager.backupDatabase(this, uri)
            val msg = if (ok) getString(R.string.backup_success)
            else getString(R.string.operation_failed)
            Toast.makeText(this, msg, Toast.LENGTH_LONG).show()
        }
    }

    private val restoreDbLauncher = registerForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            AlertDialog.Builder(this)
                .setTitle(R.string.confirm_restore_title)
                .setMessage(R.string.confirm_restore_message)
                .setNegativeButton(R.string.btn_cancel, null)
                .setPositiveButton(R.string.btn_restore) { _, _ ->
                    when (DataBackupManager.restoreDatabase(this, uri)) {
                        DataBackupManager.RestoreResult.SUCCESS -> {
                            dbHelper = DatabaseHelper.getInstance(this)
                            Toast.makeText(this, R.string.restore_success, Toast.LENGTH_LONG).show()
                            refreshDashboard()
                        }
                        DataBackupManager.RestoreResult.INVALID_FILE -> {
                            Toast.makeText(this, R.string.restore_invalid_error, Toast.LENGTH_LONG).show()
                        }
                        DataBackupManager.RestoreResult.ERROR -> {
                            Toast.makeText(this, R.string.operation_failed, Toast.LENGTH_LONG).show()
                        }
                    }
                }
                .show()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityHomeBinding.inflate(layoutInflater)
        setContentView(binding.root)
        setupGreenStatusBar(binding.main, binding.toolbar)

        dbHelper = DatabaseHelper.getInstance(this)
        sessionManager = SessionManager(this)
        prefsManager = PreferencesManager(this)

        binding.toolbar.setNavigationOnClickListener {
            binding.drawerLayout.openDrawer(GravityCompat.START)
        }

        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                if (binding.drawerLayout.isDrawerOpen(GravityCompat.START)) {
                    binding.drawerLayout.closeDrawer(GravityCompat.START)
                } else {
                    isEnabled = false
                    onBackPressedDispatcher.onBackPressed()
                }
            }
        })

        binding.navigationView.setNavigationItemSelectedListener { item ->
            binding.drawerLayout.closeDrawer(GravityCompat.START)
            when (item.itemId) {
                R.id.nav_home -> true
                R.id.nav_students -> {
                    startActivity(Intent(this, StudentsListActivity::class.java))
                    true
                }
                R.id.nav_add_student -> {
                    openAddStudent()
                    true
                }
                R.id.nav_analytics -> {
                    startActivity(Intent(this, AnalyticsActivity::class.java))
                    true
                }
                R.id.nav_profile -> {
                    startActivity(Intent(this, ProfileActivity::class.java))
                    true
                }
                R.id.nav_export_csv -> {
                    exportCsvLauncher.launch("smart_students_report.csv")
                    true
                }
                R.id.nav_export_pdf -> {
                    exportPdfLauncher.launch("smart_students_report.pdf")
                    true
                }
                R.id.nav_backup_db -> {
                    backupDbLauncher.launch("smart_students_backup.db")
                    true
                }
                R.id.nav_restore_db -> {
                    restoreDbLauncher.launch(arrayOf("*/*"))
                    true
                }
                R.id.nav_toggle_theme -> {
                    prefsManager.setDarkMode(!prefsManager.isDarkMode())
                    true
                }
                R.id.nav_toggle_lang -> {
                    prefsManager.toggleLanguage()
                    true
                }
                R.id.nav_logout -> {
                    showLogoutConfirmation(this, sessionManager)
                    true
                }
                else -> false
            }
        }

        binding.cardWelcome.setOnClickListener {
            startActivity(Intent(this, ProfileActivity::class.java))
        }
        binding.cardTotalStudents.setOnClickListener {
            startActivity(Intent(this, AnalyticsActivity::class.java))
        }
        binding.btnViewStudents.setOnClickListener {
            startActivity(Intent(this, StudentsListActivity::class.java))
        }
        binding.btnAddStudent.setOnClickListener {
            openAddStudent()
        }
        binding.btnMyProfile.setOnClickListener {
            startActivity(Intent(this, ProfileActivity::class.java))
        }
        binding.btnLogout.setOnClickListener {
            showLogoutConfirmation(this, sessionManager)
        }
    }

    override fun onResume() {
        super.onResume()
        refreshDashboard()
    }

    private fun refreshDashboard() {
        val loggedInId = sessionManager.getLoggedInStudentId()
        if (loggedInId.isNullOrBlank()) {
            navigateToLoginClearStack(this)
            return
        }

        val user = dbHelper.getUserByStudentId(loggedInId)
        if (user == null) {
            sessionManager.clearSession()
            navigateToLoginClearStack(this)
            return
        }

        binding.tvWelcomeName.text = getString(R.string.welcome_format, user.fullName)
        binding.tvWelcomeId.text = getString(R.string.student_id_format, user.studentId)
        PhotoStorage.bindPhoto(binding.ivUserAvatar, user.photoPath, defaultPaddingDp = 10)

        val header = binding.navigationView.getHeaderView(0)
        header.findViewById<TextView>(R.id.tvDrawerName).text = user.fullName
        header.findViewById<TextView>(R.id.tvDrawerId).text =
            getString(R.string.student_id_format, user.studentId)
        val drawerAvatar = header.findViewById<ImageView>(R.id.ivDrawerAvatar)
        PhotoStorage.bindPhoto(drawerAvatar, user.photoPath, defaultPaddingDp = 10)

        // Live SQLite stats
        val stats = dbHelper.getAnalytics()
        binding.tvTotalStudentsCount.text = stats.totalCount.toString()
        binding.tvHomeAvgGpa.text = String.format(Locale.US, "%.2f", stats.averageGpa)
        binding.tvHomeHonorCount.text = stats.honorCount.toString()
    }

    private fun openAddStudent() {
        val intent = Intent(this, AddEditStudentActivity::class.java).apply {
            putExtra(AddEditStudentActivity.EXTRA_MODE, AddEditStudentActivity.MODE_ADD)
        }
        startActivity(intent)
    }
}
