package com.mohammed.smartstudents.ui

import android.net.Uri
import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import com.mohammed.smartstudents.R
import com.mohammed.smartstudents.data.DataBackupManager
import com.mohammed.smartstudents.data.DatabaseHelper
import com.mohammed.smartstudents.databinding.ActivityAnalyticsBinding
import com.mohammed.smartstudents.ui.UiUtils.setupGreenStatusBar
import java.util.Locale

/**
 * 09 - Statistics & Analytics Screen
 * Displays live KPI metrics, a custom Canvas bar chart of students per major,
 * and quick buttons for CSV/PDF export and SQLite Backup/Restore.
 */
class AnalyticsActivity : AppCompatActivity() {

    private lateinit var binding: ActivityAnalyticsBinding
    private lateinit var dbHelper: DatabaseHelper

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
                            loadAnalytics()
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
        binding = ActivityAnalyticsBinding.inflate(layoutInflater)
        setContentView(binding.root)
        setupGreenStatusBar(binding.main, binding.toolbar)

        dbHelper = DatabaseHelper.getInstance(this)
        binding.toolbar.setNavigationOnClickListener { finish() }

        binding.btnExportCsv.setOnClickListener {
            exportCsvLauncher.launch("smart_students_report.csv")
        }
        binding.btnExportPdf.setOnClickListener {
            exportPdfLauncher.launch("smart_students_report.pdf")
        }
        binding.btnBackupDb.setOnClickListener {
            backupDbLauncher.launch("smart_students_backup.db")
        }
        binding.btnRestoreDb.setOnClickListener {
            restoreDbLauncher.launch(arrayOf("*/*"))
        }
    }

    override fun onResume() {
        super.onResume()
        loadAnalytics()
    }

    private fun loadAnalytics() {
        val stats = dbHelper.getAnalytics()
        binding.tvAnalyticsTotal.text = stats.totalCount.toString()
        binding.tvAnalyticsAvgGpa.text = String.format(Locale.US, "%.2f", stats.averageGpa)
        binding.tvAnalyticsHighestGpa.text = String.format(Locale.US, "%.2f", stats.highestGpa)
        binding.tvAnalyticsHonorCount.text = stats.honorCount.toString()

        if (stats.topStudentName != null) {
            binding.tvAnalyticsTopStudent.visibility = View.VISIBLE
            binding.tvAnalyticsTopStudent.text =
                getString(R.string.analytics_top_student_format, stats.topStudentName)
        } else {
            binding.tvAnalyticsTopStudent.visibility = View.GONE
        }

        if (stats.majorCounts.isEmpty()) {
            binding.majorChart.visibility = View.GONE
            binding.tvChartEmpty.visibility = View.VISIBLE
        } else {
            binding.majorChart.visibility = View.VISIBLE
            binding.tvChartEmpty.visibility = View.GONE
            binding.majorChart.setData(stats.majorCounts, stats.totalCount)
        }
    }
}
