package app.hiveledger.android.core.export

import android.content.Context
import app.hiveledger.android.core.media.MediaStorageManager
import app.hiveledger.android.core.notifications.ReminderScheduler
import app.hiveledger.android.data.local.HiveLedgerDatabase
import app.hiveledger.android.data.preferences.UserPreferencesRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.InputStream
import java.io.OutputStream
import java.security.MessageDigest
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

data class BackupResult(
    val dbBytes: Long,
    val mediaFilesCount: Int,
    val totalArchiveDescription: String
)

class BackupManager(
    private val context: Context,
    private val dbProvider: () -> HiveLedgerDatabase,
    private val mediaStorage: MediaStorageManager,
    private val prefs: UserPreferencesRepository,
    private val reminderScheduler: ReminderScheduler
) {

    /**
     * Creates a complete `.hiveledger.zip` archive containing:
     * - manifest.json (schema version, timestamp, DB SHA-256 checksum)
     * - database/hiveledger.db (after WAL checkpoint)
     * - media/... (all local compressed inspection photos & thumbnails)
     */
    suspend fun exportBackup(outputStream: OutputStream): BackupResult = withContext(Dispatchers.IO) {
        val db = dbProvider()
        db.checkpointWal()

        val dbFile = context.getDatabasePath(HiveLedgerDatabase.DB_NAME)
        val dbBytes = if (dbFile.exists()) dbFile.readBytes() else ByteArray(0)
        val dbSha256 = sha256Hex(dbBytes)

        val mediaFiles = if (mediaStorage.mediaRootDir.exists()) {
            mediaStorage.mediaRootDir.walkTopDown().filter { it.isFile }.toList()
        } else {
            emptyList()
        }

        val manifest = JSONObject().apply {
            put("format", "hiveledger_backup")
            put("schemaVersion", HiveLedgerDatabase.SCHEMA_VERSION)
            put("exportedAt", System.currentTimeMillis())
            put("dbSha256", dbSha256)
            put("mediaCount", mediaFiles.size)
        }

        ZipOutputStream(outputStream).use { zos ->
            zos.putNextEntry(ZipEntry("manifest.json"))
            zos.write(manifest.toString(2).toByteArray(Charsets.UTF_8))
            zos.closeEntry()

            if (dbFile.exists()) {
                zos.putNextEntry(ZipEntry("database/${HiveLedgerDatabase.DB_NAME}"))
                zos.write(dbBytes)
                zos.closeEntry()
            }

            val rootPath = context.filesDir.canonicalPath
            for (file in mediaFiles) {
                val rel = file.canonicalPath.removePrefix(rootPath).trimStart(File.separatorChar)
                zos.putNextEntry(ZipEntry(rel.replace(File.separatorChar, '/')))
                FileInputStream(file).use { fis -> fis.copyTo(zos) }
                zos.closeEntry()
            }
        }

        prefs.markBackupCompleted()
        BackupResult(
            dbBytes = dbBytes.size.toLong(),
            mediaFilesCount = mediaFiles.size,
            totalArchiveDescription = "Backed up database + ${mediaFiles.size} photo files."
        )
    }

    /**
     * Validates manifest, schema version, and SHA-256 checksum, then atomically restores
     * the Room database and `/media/` directory and re-registers all pending local alarms.
     */
    suspend fun restoreBackup(inputStream: InputStream): Result<String> = withContext(Dispatchers.IO) {
        val stagingDir = File(context.cacheDir, "restore_staging_${System.currentTimeMillis()}").apply { mkdirs() }
        try {
            var manifestJson: JSONObject? = null
            var stagedDbFile: File? = null
            val stagedMediaRoot = File(stagingDir, "media")
            var restoredMediaCount = 0

            ZipInputStream(inputStream).use { zis ->
                var entry = zis.nextEntry
                while (entry != null) {
                    val name = entry.name
                    // Guard against Zip Slip path traversal
                    if (!entry.isDirectory && !name.contains("..")) {
                        when {
                            name == "manifest.json" -> {
                                val bytes = zis.readBytes()
                                manifestJson = JSONObject(String(bytes, Charsets.UTF_8))
                            }
                            name == "database/${HiveLedgerDatabase.DB_NAME}" -> {
                                val outFile = File(stagingDir, HiveLedgerDatabase.DB_NAME)
                                FileOutputStream(outFile).use { fos -> zis.copyTo(fos) }
                                stagedDbFile = outFile
                            }
                            name.startsWith("media/") && !name.contains('\\') -> {
                                val outFile = File(stagingDir, name)
                                val canonicalStage = stagingDir.canonicalPath + File.separator
                                if (!outFile.canonicalPath.startsWith(canonicalStage)) {
                                    throw SecurityException("Unsafe archive path: $name")
                                }
                                outFile.parentFile?.mkdirs()
                                FileOutputStream(outFile).use { fos -> zis.copyTo(fos) }
                                restoredMediaCount++
                            }
                        }
                    }
                    zis.closeEntry()
                    entry = zis.nextEntry
                }
            }

            val manifest = manifestJson ?: return@withContext Result.failure(
                IllegalArgumentException("Invalid backup archive: missing manifest.json")
            )
            if (manifest.optString("format") != "hiveledger_backup") {
                return@withContext Result.failure(IllegalArgumentException("Unsupported archive format."))
            }
            val schemaVersion = manifest.optInt("schemaVersion", -1)
            if (schemaVersion <= 0 || schemaVersion > HiveLedgerDatabase.SCHEMA_VERSION) {
                return@withContext Result.failure(
                    IllegalArgumentException("Backup schema v$schemaVersion is newer than this app version.")
                )
            }
            val dbToRestore = stagedDbFile ?: return@withContext Result.failure(
                IllegalArgumentException("Backup archive is missing database file.")
            )
            val expectedHash = manifest.optString("dbSha256", "")
            val actualHash = sha256Hex(dbToRestore.readBytes())
            if (expectedHash.isNotBlank() && !expectedHash.equals(actualHash, ignoreCase = true)) {
                return@withContext Result.failure(
                    IllegalStateException("Backup checksum verification failed. File may be corrupted.")
                )
            }

            // Close active Room instance and remove old WAL/SHM files
            HiveLedgerDatabase.closeAndClearInstance()

            val targetDb = context.getDatabasePath(HiveLedgerDatabase.DB_NAME)
            targetDb.parentFile?.mkdirs()
            File(targetDb.path + "-wal").delete()
            File(targetDb.path + "-shm").delete()
            dbToRestore.copyTo(targetDb, overwrite = true)

            // Replace local media directory
            if (mediaStorage.mediaRootDir.exists()) {
                mediaStorage.mediaRootDir.deleteRecursively()
            }
            mediaStorage.mediaRootDir.mkdirs()
            if (stagedMediaRoot.exists()) {
                stagedMediaRoot.copyRecursively(mediaStorage.mediaRootDir, overwrite = true)
            }

            // Reopen database and reschedule all upcoming alarms
            val freshDb = HiveLedgerDatabase.getInstance(context)
            val pendingTasks = freshDb.scheduledTaskDao().getPendingOnce()
            reminderScheduler.rescheduleAll(pendingTasks)
            prefs.markBackupCompleted()

            Result.success("Restored database and $restoredMediaCount media files (${pendingTasks.size} alarms rescheduled).")
        } catch (e: Exception) {
            Result.failure(e)
        } finally {
            stagingDir.deleteRecursively()
        }
    }

    private fun sha256Hex(bytes: ByteArray): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(bytes)
        return digest.joinToString("") { "%02x".format(it) }
    }
}
