package app.hiveledger.android

import android.app.Application
import app.hiveledger.android.core.export.BackupManager
import app.hiveledger.android.core.export.CsvExportEngine
import app.hiveledger.android.core.export.PdfExportEngine
import app.hiveledger.android.core.gps.OfflineGpsHelper
import app.hiveledger.android.core.media.MediaStorageManager
import app.hiveledger.android.core.notifications.ReminderScheduler
import app.hiveledger.android.data.local.HiveLedgerDatabase
import app.hiveledger.android.data.preferences.UserPreferencesRepository
import app.hiveledger.android.data.repository.HiveLedgerRepository

class HiveLedgerApplication : Application() {

    val database: HiveLedgerDatabase
        get() = HiveLedgerDatabase.getInstance(this)

    lateinit var preferencesRepository: UserPreferencesRepository
        private set

    lateinit var mediaStorage: MediaStorageManager
        private set

    lateinit var gpsHelper: OfflineGpsHelper
        private set

    lateinit var reminderScheduler: ReminderScheduler
        private set

    lateinit var repository: HiveLedgerRepository
        private set

    lateinit var csvExportEngine: CsvExportEngine
        private set

    lateinit var pdfExportEngine: PdfExportEngine
        private set

    lateinit var backupManager: BackupManager
        private set

    override fun onCreate() {
        super.onCreate()
        preferencesRepository = UserPreferencesRepository(this)
        mediaStorage = MediaStorageManager(this)
        gpsHelper = OfflineGpsHelper(this)
        reminderScheduler = ReminderScheduler(this).apply { ensureChannelsCreated() }
        repository = HiveLedgerRepository(
            dbProvider = { database },
            prefs = preferencesRepository,
            alarmHook = reminderScheduler
        )
        csvExportEngine = CsvExportEngine()
        pdfExportEngine = PdfExportEngine(mediaStorage)
        backupManager = BackupManager(
            context = this,
            dbProvider = { database },
            mediaStorage = mediaStorage,
            prefs = preferencesRepository,
            reminderScheduler = reminderScheduler
        )
    }
}
