package com.Abanoub.Google_Account_Manager.security

import android.content.Context
import android.net.Uri
import android.util.Base64
import java.io.File
import java.io.InputStream
import java.util.UUID

/**
 * Stores national ID photos and app icons inside app-private internal storage
 * so they remain inaccessible to external gallery apps.
 */
object SecureImageStorage {
    private const val DIR_NAME = "secure_images"

    private fun getSecureDir(context: Context): File {
        return File(context.filesDir, DIR_NAME).apply {
            if (!exists()) mkdirs()
        }
    }

    fun saveFromUri(context: Context, uri: Uri, prefix: String): String? {
        return try {
            val fileName = "${prefix}_${UUID.randomUUID()}.jpg"
            val destFile = File(getSecureDir(context), fileName)
            context.contentResolver.openInputStream(uri)?.use { input ->
                destFile.outputStream().use { output ->
                    input.copyTo(output)
                }
            } ?: return null
            destFile.absolutePath
        } catch (_: Exception) {
            null
        }
    }

    fun saveFromBase64(context: Context, base64Data: String, prefix: String): String? {
        return try {
            val bytes = Base64.decode(base64Data, Base64.DEFAULT)
            saveFromBytes(context, bytes, prefix)
        } catch (_: Exception) {
            null
        }
    }

    fun saveFromBytes(context: Context, bytes: ByteArray, prefix: String): String? {
        return try {
            val fileName = "${prefix}_${UUID.randomUUID()}.jpg"
            val destFile = File(getSecureDir(context), fileName)
            destFile.writeBytes(bytes)
            destFile.absolutePath
        } catch (_: Exception) {
            null
        }
    }

    fun saveFromStream(context: Context, input: InputStream, prefix: String): String? {
        return try {
            val fileName = "${prefix}_${UUID.randomUUID()}.jpg"
            val destFile = File(getSecureDir(context), fileName)
            destFile.outputStream().use { output ->
                input.copyTo(output)
            }
            destFile.absolutePath
        } catch (_: Exception) {
            null
        }
    }

    fun readAsBase64(path: String?): String? {
        if (path.isNullOrBlank()) return null
        val file = File(path)
        if (!file.exists()) return null
        return try {
            Base64.encodeToString(file.readBytes(), Base64.NO_WRAP)
        } catch (_: Exception) {
            null
        }
    }

    fun deleteFile(path: String?) {
        if (path.isNullOrBlank()) return
        try {
            val file = File(path)
            if (file.exists()) file.delete()
        } catch (_: Exception) {
        }
    }

    fun clearAll(context: Context) {
        try {
            getSecureDir(context).deleteRecursively()
        } catch (_: Exception) {
        }
    }

    fun exportToGallery(context: Context, imagePath: String, displayNamePrefix: String): Boolean {
        val src = File(imagePath)
        if (!src.exists()) return false
        val fileName = "${displayNamePrefix}_${System.currentTimeMillis()}.jpg"
        return try {
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.Q) {
                val values = android.content.ContentValues().apply {
                    put(android.provider.MediaStore.Images.Media.DISPLAY_NAME, fileName)
                    put(android.provider.MediaStore.Images.Media.MIME_TYPE, "image/jpeg")
                    put(
                        android.provider.MediaStore.Images.Media.RELATIVE_PATH,
                        android.os.Environment.DIRECTORY_PICTURES + "/HisabatiID"
                    )
                }
                val uri = context.contentResolver.insert(
                    android.provider.MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
                    values
                ) ?: return false
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    src.inputStream().use { input -> input.copyTo(out) }
                }
                true
            } else {
                @Suppress("DEPRECATION")
                val dir = File(
                    android.os.Environment.getExternalStoragePublicDirectory(
                        android.os.Environment.DIRECTORY_PICTURES
                    ),
                    "HisabatiID"
                ).apply { if (!exists()) mkdirs() }
                src.copyTo(File(dir, fileName), overwrite = true)
                true
            }
        } catch (_: Exception) {
            false
        }
    }
}
