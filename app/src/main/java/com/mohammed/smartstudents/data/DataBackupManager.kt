package com.mohammed.smartstudents.data

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Handles exporting student records (CSV / PDF) and backing up / restoring the SQLite database.
 * Uses Android's Storage Access Framework URIs so zero external storage permissions are required.
 */
object DataBackupManager {

    fun exportStudentsToCsv(context: Context, destinationUri: Uri, students: List<Student>): Boolean {
        return try {
            val outputStream = context.contentResolver.openOutputStream(destinationUri) ?: return false
            outputStream.bufferedWriter(Charsets.UTF_8).use { writer ->
                // UTF-8 BOM so Microsoft Excel displays Arabic text properly
                writer.write("\uFEFF")
                writer.write("Student ID,Full Name,Email,Phone,Major,Gender,GPA\n")
                for (s in students) {
                    val line = listOf(
                        escapeCsv(s.studentId),
                        escapeCsv(s.fullName),
                        escapeCsv(s.email),
                        escapeCsv(s.phone),
                        escapeCsv(s.major),
                        escapeCsv(s.gender),
                        String.format(Locale.US, "%.2f", s.gpa)
                    ).joinToString(",")
                    writer.write("$line\n")
                }
            }
            true
        } catch (_: Exception) {
            false
        }
    }

    fun exportStudentsToPdf(
        context: Context,
        destinationUri: Uri,
        students: List<Student>,
        analytics: StudentAnalytics
    ): Boolean {
        val pdfDocument = PdfDocument()
        return try {
            val pageWidth = 595 // A4 width in pt
            val pageHeight = 842 // A4 height in pt
            val margin = 28f
            val rowHeight = 24f

            val headerBgPaint = Paint().apply {
                color = Color.parseColor("#006B3C")
                style = Paint.Style.FILL
            }
            val altRowPaint = Paint().apply {
                color = Color.parseColor("#F2F7F4")
                style = Paint.Style.FILL
            }
            val tableHeaderPaint = Paint().apply {
                color = Color.parseColor("#E3EFE8")
                style = Paint.Style.FILL
            }
            val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                textSize = 18f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            val subtitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#D8EFE3")
                textSize = 10f
            }
            val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#1B2420")
                textSize = 8.5f
            }
            val boldPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#00522E")
                textSize = 8.5f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#6E7873")
                textSize = 8f
            }

            val dateText = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US).format(Date())
            val colX = floatArrayOf(margin + 6f, 102f, 224f, 360f, 466f, 524f)

            var pageNumber = 1
            var pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create()
            var page = pdfDocument.startPage(pageInfo)
            var canvas = page.canvas

            fun drawPageHeader(firstPage: Boolean): Float {
                canvas.drawRect(0f, 0f, pageWidth.toFloat(), 74f, headerBgPaint)
                canvas.drawText("SmartStudents — Student Report", margin, 34f, titlePaint)
                canvas.drawText("Islamic University of Gaza  |  Generated: $dateText", margin, 54f, subtitlePaint)

                var y = 94f
                if (firstPage) {
                    val summary = "Total Students: ${analytics.totalCount}    |    " +
                        "Average GPA: ${String.format(Locale.US, "%.2f", analytics.averageGpa)}    |    " +
                        "Honor List (≥3.50): ${analytics.honorCount}    |    " +
                        "Highest GPA: ${String.format(Locale.US, "%.2f", analytics.highestGpa)}"
                    canvas.drawText(summary, margin, y, boldPaint)
                    y += 18f
                }

                // Table header
                canvas.drawRect(margin, y, pageWidth - margin, y + rowHeight, tableHeaderPaint)
                val headerY = y + 15f
                canvas.drawText("ID", colX[0], headerY, boldPaint)
                canvas.drawText("Full Name", colX[1], headerY, boldPaint)
                canvas.drawText("Email", colX[2], headerY, boldPaint)
                canvas.drawText("Major", colX[3], headerY, boldPaint)
                canvas.drawText("Gender", colX[4], headerY, boldPaint)
                canvas.drawText("GPA", colX[5], headerY, boldPaint)
                return y + rowHeight
            }

            var currentY = drawPageHeader(firstPage = true)

            students.forEachIndexed { index, student ->
                if (currentY + rowHeight > pageHeight - 40f) {
                    canvas.drawText("Page $pageNumber", pageWidth - 65f, pageHeight - 18f, footerPaint)
                    pdfDocument.finishPage(page)

                    pageNumber++
                    pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create()
                    page = pdfDocument.startPage(pageInfo)
                    canvas = page.canvas
                    currentY = drawPageHeader(firstPage = false)
                }

                if (index % 2 == 1) {
                    canvas.drawRect(margin, currentY, pageWidth - margin, currentY + rowHeight, altRowPaint)
                }

                val textY = currentY + 15f
                canvas.drawText(student.studentId.take(12), colX[0], textY, bodyPaint)
                canvas.drawText(student.fullName.take(22), colX[1], textY, bodyPaint)
                canvas.drawText(student.email.take(26), colX[2], textY, bodyPaint)
                canvas.drawText(student.major.take(20), colX[3], textY, bodyPaint)
                canvas.drawText(student.gender.take(8), colX[4], textY, bodyPaint)
                canvas.drawText(String.format(Locale.US, "%.2f", student.gpa), colX[5], textY, bodyPaint)
                currentY += rowHeight
            }

            canvas.drawText("Page $pageNumber", pageWidth - 65f, pageHeight - 18f, footerPaint)
            pdfDocument.finishPage(page)

            val outputStream = context.contentResolver.openOutputStream(destinationUri) ?: return false
            outputStream.use { pdfDocument.writeTo(it) }
            true
        } catch (_: Exception) {
            false
        } finally {
            pdfDocument.close()
        }
    }

    fun backupDatabase(context: Context, destinationUri: Uri): Boolean {
        return try {
            DatabaseHelper.getInstance(context).checkpointDatabase()
            val dbFile = context.getDatabasePath(DatabaseHelper.DATABASE_NAME)
            if (!dbFile.exists()) return false

            val outputStream = context.contentResolver.openOutputStream(destinationUri) ?: return false
            FileInputStream(dbFile).use { input ->
                outputStream.use { output ->
                    input.copyTo(output)
                }
            }
            true
        } catch (_: Exception) {
            false
        }
    }

    enum class RestoreResult { SUCCESS, INVALID_FILE, ERROR }

    fun restoreDatabase(context: Context, sourceUri: Uri): RestoreResult {
        val tempFile = File(context.cacheDir, "restore_temp.db")
        return try {
            val inputStream = context.contentResolver.openInputStream(sourceUri)
                ?: return RestoreResult.ERROR
            FileOutputStream(tempFile).use { out ->
                inputStream.use { input ->
                    input.copyTo(out)
                }
            }

            if (!isValidSmartStudentsBackup(tempFile)) {
                return RestoreResult.INVALID_FILE
            }

            DatabaseHelper.resetInstance()

            val dbFile = context.getDatabasePath(DatabaseHelper.DATABASE_NAME)
            dbFile.parentFile?.let { if (!it.exists()) it.mkdirs() }

            // Delete WAL / SHM sidecar files to prevent corruption on reopen
            File("${dbFile.absolutePath}-wal").delete()
            File("${dbFile.absolutePath}-shm").delete()
            File("${dbFile.absolutePath}-journal").delete()

            FileInputStream(tempFile).use { input ->
                FileOutputStream(dbFile).use { output ->
                    input.copyTo(output)
                }
            }

            // Re-open and run onUpgrade if restoring an older backup version (e.g., v2 -> v3)
            DatabaseHelper.getInstance(context).readableDatabase
            RestoreResult.SUCCESS
        } catch (_: Exception) {
            RestoreResult.ERROR
        } finally {
            tempFile.delete()
        }
    }

    private fun isValidSmartStudentsBackup(file: File): Boolean {
        if (!file.exists() || file.length() < 4096) return false
        var db: SQLiteDatabase? = null
        return try {
            db = SQLiteDatabase.openDatabase(
                file.absolutePath,
                null,
                SQLiteDatabase.OPEN_READONLY
            )
            val tables = mutableSetOf<String>()
            db.rawQuery("SELECT name FROM sqlite_master WHERE type='table'", null).use { c ->
                while (c.moveToNext()) tables.add(c.getString(0))
            }
            tables.contains("users") && tables.contains("students")
        } catch (_: Exception) {
            false
        } finally {
            db?.close()
        }
    }

    private fun escapeCsv(value: String): String {
        val escaped = value.replace("\"", "\"\"")
        return "\"$escaped\""
    }
}
