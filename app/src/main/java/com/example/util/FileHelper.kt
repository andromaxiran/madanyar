package com.example.util

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.widget.Toast
import androidx.core.content.FileProvider
import java.io.File
import java.io.FileOutputStream
import java.util.Locale
import java.util.UUID

object FileHelper {
    private fun authority(context: Context): String = "${context.packageName}.fileprovider"

    fun exportsDir(context: Context): File = File(context.cacheDir, "exports").apply { mkdirs() }
    fun mediaDir(context: Context): File = File(context.filesDir, "media").apply { mkdirs() }
    fun signaturesDir(context: Context): File = File(context.filesDir, "signatures").apply { mkdirs() }
    fun cameraDir(context: Context): File = File(context.cacheDir, "camera_photos").apply { mkdirs() }
    fun backupsDir(context: Context): File = File(context.filesDir, "backups").apply { mkdirs() }

    /** Copy picked photo Uri into internal storage so it persists offline forever */
    fun copyUriToInternalMedia(context: Context, uri: Uri, prefix: String = "img"): String? {
        return try {
            val dest = File(mediaDir(context), "${prefix}_${UUID.randomUUID().toString().take(8)}.jpg")
            context.contentResolver.openInputStream(uri)?.use { input ->
                val rawBitmap = BitmapFactory.decodeStream(input) ?: return null
                val scaled = scaleBitmap(rawBitmap, 1024)
                FileOutputStream(dest).use { out ->
                    scaled.compress(Bitmap.CompressFormat.JPEG, 75, out)
                }
                if (scaled != rawBitmap) scaled.recycle()
                rawBitmap.recycle()
            }
            dest.absolutePath
        } catch (_: Exception) {
            null
        }
    }

    fun createCameraOutputFile(context: Context): Pair<File, Uri> {
        val file = File(cameraDir(context), "cam_${System.currentTimeMillis()}.jpg")
        val uri = FileProvider.getUriForFile(context, authority(context), file)
        return file to uri
    }

    fun persistCameraFile(context: Context, tempFile: File, prefix: String = "cam"): String? {
        return try {
            if (!tempFile.exists() || tempFile.length() == 0L) return null
            val dest = File(mediaDir(context), "${prefix}_${UUID.randomUUID().toString().take(8)}.jpg")
            val raw = BitmapFactory.decodeFile(tempFile.absolutePath) ?: return null
            val scaled = scaleBitmap(raw, 1024)
            FileOutputStream(dest).use { out ->
                scaled.compress(Bitmap.CompressFormat.JPEG, 75, out)
            }
            if (scaled != raw) scaled.recycle()
            raw.recycle()
            tempFile.delete()
            dest.absolutePath
        } catch (_: Exception) {
            null
        }
    }

    fun saveSignatureBitmap(context: Context, bitmap: Bitmap, reportKey: String): String? {
        return try {
            val clean = reportKey.replace("/", "_").replace(" ", "_")
            val file = File(signaturesDir(context), "sig_${clean}_${System.currentTimeMillis()}.png")
            FileOutputStream(file).use { out ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 95, out)
            }
            file.absolutePath
        } catch (_: Exception) {
            null
        }
    }

    fun scaleBitmap(bitmap: Bitmap, maxDim: Int): Bitmap {
        val w = bitmap.width
        val h = bitmap.height
        if (w <= maxDim && h <= maxDim) return bitmap
        val ratio = maxDim.toFloat() / maxOf(w, h).toFloat()
        return Bitmap.createScaledBitmap(bitmap, (w * ratio).toInt().coerceAtLeast(1), (h * ratio).toInt().coerceAtLeast(1), true)
    }

    fun getShareUri(context: Context, file: File): Uri =
        FileProvider.getUriForFile(context, authority(context), file)

    fun shareFile(context: Context, file: File, mimeType: String, chooserTitle: String) {
        try {
            val uri = getShareUri(context, file)
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = mimeType
                putExtra(Intent.EXTRA_STREAM, uri)
                clipData = android.content.ClipData.newRawUri(file.name, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            val chooser = Intent.createChooser(intent, chooserTitle).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(chooser)
        } catch (_: Exception) {
            Toast.makeText(context, "برنامه‌ای برای اشتراک‌گذاری یافت نشد.", Toast.LENGTH_SHORT).show()
        }
    }

    fun openFile(context: Context, file: File, mimeType: String) {
        try {
            val uri = getShareUri(context, file)
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, mimeType)
                clipData = android.content.ClipData.newRawUri(file.name, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP)
            }
            context.startActivity(Intent.createChooser(intent, "باز کردن فایل").apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            })
        } catch (_: Exception) {
            Toast.makeText(context, "برنامه‌ای برای باز کردن این نوع فایل روی گوشی یافت نشد.", Toast.LENGTH_SHORT).show()
        }
    }

    fun copyFileToUri(context: Context, file: File, destUri: Uri): Boolean {
        return try {
            context.contentResolver.openOutputStream(destUri)?.use { out ->
                file.inputStream().use { input ->
                    input.copyTo(out)
                }
            } ?: return false
            true
        } catch (_: Exception) {
            false
        }
    }

    /**
     * Saves a visible copy into Downloads/MadanYar/ on Android 10+ (zero permissions required).
     * Returns a human-readable saved path, or null if falling back to in-app storage/SAF.
     */
    fun saveCopyToDownloads(context: Context, file: File, mimeType: String): String? {
        if (android.os.Build.VERSION.SDK_INT < android.os.Build.VERSION_CODES.Q) {
            return null
        }
        return try {
            val resolver = context.contentResolver
            val values = android.content.ContentValues().apply {
                put(android.provider.MediaStore.Downloads.DISPLAY_NAME, file.name)
                put(android.provider.MediaStore.Downloads.MIME_TYPE, mimeType)
                put(android.provider.MediaStore.Downloads.RELATIVE_PATH, "${android.os.Environment.DIRECTORY_DOWNLOADS}/MadanYar")
                put(android.provider.MediaStore.Downloads.IS_PENDING, 1)
            }
            val collection = android.provider.MediaStore.Downloads.EXTERNAL_CONTENT_URI
            val uri = resolver.insert(collection, values) ?: return null
            resolver.openOutputStream(uri)?.use { out ->
                file.inputStream().use { input -> input.copyTo(out) }
            } ?: run {
                resolver.delete(uri, null, null)
                return null
            }
            values.clear()
            values.put(android.provider.MediaStore.Downloads.IS_PENDING, 0)
            resolver.update(uri, values, null, null)
            "Downloads/MadanYar/${file.name}"
        } catch (_: Exception) {
            null
        }
    }

    fun formatFileSize(bytes: Long): String {
        val kb = bytes / 1024.0
        return if (kb >= 1024.0) {
            String.format(Locale.US, "%.1f MB", kb / 1024.0)
        } else {
            String.format(Locale.US, "%.0f KB", kb.coerceAtLeast(1.0))
        }
    }

    fun openInMaps(context: Context, lat: Double, lng: Double, label: String) {
        try {
            val encodedLabel = Uri.encode(label)
            val uri = Uri.parse(String.format(Locale.US, "geo:%f,%f?q=%f,%f(%s)", lat, lng, lat, lng, encodedLabel))
            val intent = Intent(Intent.ACTION_VIEW, uri).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        } catch (_: Exception) {
            Toast.makeText(context, "اپلیکیشن نقشه روی دستگاه یافت نشد.", Toast.LENGTH_SHORT).show()
        }
    }

    fun splitPaths(serialized: String): List<String> =
        serialized.split('|').map { it.trim() }.filter { it.isNotEmpty() }

    fun joinPaths(paths: List<String>): String =
        paths.map { it.trim() }.filter { it.isNotEmpty() }.joinToString("|")
}
