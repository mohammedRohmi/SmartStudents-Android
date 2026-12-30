package com.mohammed.smartstudents.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.widget.ImageView
import com.mohammed.smartstudents.R
import java.io.File
import java.io.FileOutputStream
import java.util.UUID

/**
 * Copies user-selected images into app-private internal storage and safely binds them to ImageViews.
 * Storing a local file path inside SQLite ensures photos persist across app restarts.
 */
object PhotoStorage {

    private const val PHOTOS_DIR = "student_photos"
    private const val MAX_DIMENSION = 512

    fun saveImageFromUri(context: Context, uri: Uri): String? {
        return try {
            val directory = File(context.filesDir, PHOTOS_DIR).apply {
                if (!exists()) mkdirs()
            }
            val destination = File(directory, "img_${UUID.randomUUID()}.jpg")

            val inputStream = context.contentResolver.openInputStream(uri) ?: return null
            val originalBitmap = inputStream.use { BitmapFactory.decodeStream(it) } ?: return null
            val scaledBitmap = scaleDown(originalBitmap, MAX_DIMENSION)

            FileOutputStream(destination).use { out ->
                scaledBitmap.compress(Bitmap.CompressFormat.JPEG, 85, out)
            }

            if (scaledBitmap !== originalBitmap) {
                originalBitmap.recycle()
            }
            scaledBitmap.recycle()
            destination.absolutePath
        } catch (_: Exception) {
            null
        }
    }

    fun deletePhotoFile(photoPath: String?) {
        if (photoPath.isNullOrBlank()) return
        try {
            val file = File(photoPath)
            if (file.exists()) {
                file.delete()
            }
        } catch (_: Exception) {
            // Ignore cleanup errors
        }
    }

    fun bindPhoto(imageView: ImageView, photoPath: String?, defaultPaddingDp: Int) {
        if (!photoPath.isNullOrBlank()) {
            val file = File(photoPath)
            if (file.exists()) {
                val bitmap = BitmapFactory.decodeFile(file.absolutePath)
                if (bitmap != null) {
                    imageView.setPadding(0, 0, 0, 0)
                    imageView.scaleType = ImageView.ScaleType.CENTER_CROP
                    imageView.setImageBitmap(bitmap)
                    return
                }
            }
        }
        val density = imageView.resources.displayMetrics.density
        val padPx = (defaultPaddingDp * density).toInt()
        imageView.setPadding(padPx, padPx, padPx, padPx)
        imageView.scaleType = ImageView.ScaleType.CENTER_INSIDE
        imageView.setImageResource(R.drawable.ic_person_avatar)
    }

    private fun scaleDown(bitmap: Bitmap, maxDim: Int): Bitmap {
        val width = bitmap.width
        val height = bitmap.height
        if (width <= maxDim && height <= maxDim) return bitmap

        val ratio = width.toFloat() / height.toFloat()
        val newWidth: Int
        val newHeight: Int
        if (ratio >= 1f) {
            newWidth = maxDim
            newHeight = (maxDim / ratio).toInt().coerceAtLeast(1)
        } else {
            newHeight = maxDim
            newWidth = (maxDim * ratio).toInt().coerceAtLeast(1)
        }
        return Bitmap.createScaledBitmap(bitmap, newWidth, newHeight, true)
    }
}
