package app.hiveledger.android.core.media

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.UUID
import kotlin.math.max
import kotlin.math.roundToInt

data class SavedPhotoFiles(
    val relativeFilePath: String,
    val thumbnailPath: String,
    val fileSizeBytes: Long
)

class MediaStorageManager(private val context: Context) {

    val mediaRootDir: File
        get() = File(context.filesDir, "media").apply { mkdirs() }

    val exportCacheDir: File
        get() = File(context.filesDir, "export_cache").apply { mkdirs() }

    fun resolveFile(relativePath: String): File = File(context.filesDir, relativePath)

    /**
     * Imports a photo from a content URI (Android Photo Picker) or local temp camera file,
     * resizes to max 1920px longest edge (~80% WebP/JPEG), and generates a 320px thumbnail.
     */
    suspend fun importAndCompressPhoto(
        hiveId: Long,
        sourceUri: Uri
    ): SavedPhotoFiles = withContext(Dispatchers.IO) {
        val rawBitmap = decodeScaledBitmapFromUri(sourceUri, 1920)
            ?: throw IllegalStateException("Unable to decode image.")
        val rotated = applyExifRotationFromUri(sourceUri, rawBitmap)
        saveBitmapsToHiveDir(hiveId, rotated)
    }

    suspend fun compressCapturedFile(
        hiveId: Long,
        tempFile: File
    ): SavedPhotoFiles = withContext(Dispatchers.IO) {
        try {
            val rawBitmap = decodeScaledBitmapFromFile(tempFile, 1920)
                ?: throw IllegalStateException("Unable to decode captured photo.")
            val rotated = applyExifRotationFromFile(tempFile, rawBitmap)
            saveBitmapsToHiveDir(hiveId, rotated)
        } finally {
            runCatching { tempFile.delete() }
        }
    }

    private fun saveBitmapsToHiveDir(hiveId: Long, fullBitmap: Bitmap): SavedPhotoFiles {
        val hiveDir = File(mediaRootDir, "hive_$hiveId").apply { mkdirs() }
        val uuid = UUID.randomUUID().toString()
        val ext = "jpg"
        val fullRel = "media/hive_$hiveId/full_$uuid.$ext"
        val thumbRel = "media/hive_$hiveId/thumb_$uuid.$ext"

        val fullFile = resolveFile(fullRel)
        val thumbFile = resolveFile(thumbRel)

        val resizedFull = scaleDownIfNeeded(fullBitmap, 1920)
        FileOutputStream(fullFile).use { out ->
            resizedFull.compress(Bitmap.CompressFormat.JPEG, 82, out)
        }

        val thumbBitmap = scaleDownIfNeeded(resizedFull, 320)
        FileOutputStream(thumbFile).use { out ->
            thumbBitmap.compress(Bitmap.CompressFormat.JPEG, 78, out)
        }

        if (thumbBitmap !== resizedFull) thumbBitmap.recycle()
        if (resizedFull !== fullBitmap) resizedFull.recycle()
        fullBitmap.recycle()

        return SavedPhotoFiles(
            relativeFilePath = fullRel,
            thumbnailPath = thumbRel,
            fileSizeBytes = fullFile.length() + thumbFile.length()
        )
    }

    fun deletePhotoFiles(relativeFilePath: String, thumbnailPath: String) {
        runCatching { resolveFile(relativeFilePath).delete() }
        runCatching { resolveFile(thumbnailPath).delete() }
    }

    suspend fun calculateTotalMediaBytes(): Long = withContext(Dispatchers.IO) {
        if (!mediaRootDir.exists()) return@withContext 0L
        mediaRootDir.walkTopDown().filter { it.isFile }.sumOf { it.length() }
    }

    /**
     * Saves a copy of an internal HiveLedger photo to the device's Pictures/HiveLedger gallery
     * using zero-permission MediaStore insertion on Android 10+.
     */
    suspend fun saveCopyToDeviceGallery(relativeFilePath: String, displayName: String): Boolean =
        withContext(Dispatchers.IO) {
            val source = resolveFile(relativeFilePath)
            if (!source.exists()) return@withContext false
            val resolver = context.contentResolver
            val values = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, "$displayName.jpg")
                put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg")
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/HiveLedger")
                    put(MediaStore.Images.Media.IS_PENDING, 1)
                }
            }
            val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                ?: return@withContext false
            try {
                resolver.openOutputStream(uri)?.use { out ->
                    source.inputStream().use { input -> input.copyTo(out) }
                }
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    values.clear()
                    values.put(MediaStore.Images.Media.IS_PENDING, 0)
                    resolver.update(uri, values, null, null)
                }
                true
            } catch (_: Exception) {
                runCatching { resolver.delete(uri, null, null) }
                false
            }
        }

    fun createTempCaptureFile(): File {
        val dir = File(context.cacheDir, "camera_tmp").apply { mkdirs() }
        return File(dir, "capture_${System.currentTimeMillis()}.jpg")
    }

    private fun decodeScaledBitmapFromUri(uri: Uri, maxEdge: Int): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use {
            BitmapFactory.decodeStream(it, null, bounds)
        }
        val sample = computeInSampleSize(bounds.outWidth, bounds.outHeight, maxEdge)
        val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sample }
        return context.contentResolver.openInputStream(uri)?.use {
            BitmapFactory.decodeStream(it, null, decodeOpts)
        }
    }

    private fun decodeScaledBitmapFromFile(file: File, maxEdge: Int): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(file.absolutePath, bounds)
        val sample = computeInSampleSize(bounds.outWidth, bounds.outHeight, maxEdge)
        val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sample }
        return BitmapFactory.decodeFile(file.absolutePath, decodeOpts)
    }

    private fun computeInSampleSize(width: Int, height: Int, maxEdge: Int): Int {
        var inSampleSize = 1
        val longest = max(width, height)
        while (longest / inSampleSize > maxEdge * 2) {
            inSampleSize *= 2
        }
        return inSampleSize
    }

    private fun scaleDownIfNeeded(bitmap: Bitmap, maxEdge: Int): Bitmap {
        val longest = max(bitmap.width, bitmap.height)
        if (longest <= maxEdge) return bitmap
        val ratio = maxEdge.toFloat() / longest.toFloat()
        val newW = (bitmap.width * ratio).roundToInt().coerceAtLeast(1)
        val newH = (bitmap.height * ratio).roundToInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(bitmap, newW, newH, true)
    }

    private fun applyExifRotationFromUri(uri: Uri, bitmap: Bitmap): Bitmap {
        val orientation = runCatching {
            context.contentResolver.openInputStream(uri)?.use { stream ->
                ExifInterface(stream).getAttributeInt(
                    ExifInterface.TAG_ORIENTATION,
                    ExifInterface.ORIENTATION_NORMAL
                )
            } ?: ExifInterface.ORIENTATION_NORMAL
        }.getOrDefault(ExifInterface.ORIENTATION_NORMAL)
        return rotateBitmap(bitmap, orientation)
    }

    private fun applyExifRotationFromFile(file: File, bitmap: Bitmap): Bitmap {
        val orientation = runCatching {
            ExifInterface(file.absolutePath).getAttributeInt(
                ExifInterface.TAG_ORIENTATION,
                ExifInterface.ORIENTATION_NORMAL
            )
        }.getOrDefault(ExifInterface.ORIENTATION_NORMAL)
        return rotateBitmap(bitmap, orientation)
    }

    private fun rotateBitmap(bitmap: Bitmap, orientation: Int): Bitmap {
        val degrees = when (orientation) {
            ExifInterface.ORIENTATION_ROTATE_90 -> 90f
            ExifInterface.ORIENTATION_ROTATE_180 -> 180f
            ExifInterface.ORIENTATION_ROTATE_270 -> 270f
            else -> return bitmap
        }
        val matrix = Matrix().apply { postRotate(degrees) }
        val rotated = Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
        if (rotated !== bitmap) bitmap.recycle()
        return rotated
    }
}
