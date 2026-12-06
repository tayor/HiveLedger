package app.hiveledger.android.ui.viewmodel

import android.app.Application
import android.content.Intent
import android.net.Uri
import androidx.core.content.FileProvider
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import app.hiveledger.android.HiveLedgerApplication
import app.hiveledger.android.core.export.ExportFilter
import app.hiveledger.android.core.export.PdfExportOptions
import app.hiveledger.android.core.gps.GpsCaptureState
import app.hiveledger.android.data.local.ApiaryEntity
import app.hiveledger.android.data.local.FeedingEntity
import app.hiveledger.android.data.local.HarvestEntity
import app.hiveledger.android.data.local.HiveEntity
import app.hiveledger.android.data.local.InspectionEntity
import app.hiveledger.android.data.local.PhotoEntity
import app.hiveledger.android.data.local.QueenEntity
import app.hiveledger.android.data.local.ScheduledTaskEntity
import app.hiveledger.android.data.local.TreatmentEntity
import app.hiveledger.android.data.local.VarroaCountEntity
import app.hiveledger.android.data.model.ColonyStatus
import app.hiveledger.android.data.model.DeadoutCause
import app.hiveledger.android.data.model.PhotoCategory
import app.hiveledger.android.data.model.UnitSystem
import app.hiveledger.android.data.preferences.UserPreferences
import app.hiveledger.android.domain.VarroaThresholds
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.io.File
import java.io.FileOutputStream

data class HiveLedgerUiState(
    val apiaries: List<ApiaryEntity> = emptyList(),
    val hives: List<HiveEntity> = emptyList(),
    val queens: List<QueenEntity> = emptyList(),
    val inspections: List<InspectionEntity> = emptyList(),
    val varroaCounts: List<VarroaCountEntity> = emptyList(),
    val treatments: List<TreatmentEntity> = emptyList(),
    val feedings: List<FeedingEntity> = emptyList(),
    val harvests: List<HarvestEntity> = emptyList(),
    val photos: List<PhotoEntity> = emptyList(),
    val tasks: List<ScheduledTaskEntity> = emptyList(),
    val preferences: UserPreferences = UserPreferences(),
    val mediaStorageBytes: Long = 0L,
    val isLoaded: Boolean = false
)

@OptIn(ExperimentalCoroutinesApi::class)
class HiveLedgerViewModel(application: Application) : AndroidViewModel(application) {

    private val app = application as HiveLedgerApplication
    private val repo get() = app.repository
    private val prefsRepo get() = app.preferencesRepository
    val mediaStorage get() = app.mediaStorage

    private val dbGeneration = MutableStateFlow(0)

    private val _mediaBytes = MutableStateFlow(0L)
    private val _gpsState = MutableStateFlow<GpsCaptureState>(GpsCaptureState.Idle)
    val gpsState: StateFlow<GpsCaptureState> = _gpsState.asStateFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val messages: SharedFlow<String> = _messages.asSharedFlow()

    private var gpsJob: Job? = null

    val uiState: StateFlow<HiveLedgerUiState> = dbGeneration.flatMapLatest {
        val coreFlow = combine(
            repo.apiariesFlow,
            repo.hivesFlow,
            repo.queensFlow,
            repo.inspectionsFlow,
            repo.varroaFlow
        ) { apiaries, hives, queens, inspections, varroa ->
            CoreBundle(apiaries, hives, queens, inspections, varroa)
        }
        val recordsFlow = combine(
            repo.treatmentsFlow,
            repo.feedingsFlow,
            repo.harvestsFlow,
            repo.photosFlow,
            repo.tasksFlow
        ) { treatments, feedings, harvests, photos, tasks ->
            RecordsBundle(treatments, feedings, harvests, photos, tasks)
        }
        combine(
            coreFlow,
            recordsFlow,
            prefsRepo.preferencesFlow,
            _mediaBytes
        ) { core, rec, prefs, mediaBytes ->
            HiveLedgerUiState(
                apiaries = core.apiaries,
                hives = core.hives,
                queens = core.queens,
                inspections = core.inspections,
                varroaCounts = core.varroa,
                treatments = rec.treatments,
                feedings = rec.feedings,
                harvests = rec.harvests,
                photos = rec.photos,
                tasks = rec.tasks,
                preferences = prefs,
                mediaStorageBytes = mediaBytes,
                isLoaded = true
            )
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = HiveLedgerUiState()
    )

    init {
        refreshMediaFootprint()
    }

    fun observeDraftForHive(hiveId: Long): Flow<InspectionEntity?> =
        dbGeneration.flatMapLatest { repo.observeDraftForHive(hiveId) }

    fun observePhotosForInspection(inspectionId: Long): Flow<List<PhotoEntity>> =
        dbGeneration.flatMapLatest { repo.observePhotosByInspection(inspectionId) }

    fun refreshMediaFootprint() {
        viewModelScope.launch {
            _mediaBytes.value = mediaStorage.calculateTotalMediaBytes()
        }
    }

    fun emitMessage(text: String) {
        _messages.tryEmit(text)
    }

    // --- Offline GPS Capture ---
    fun startGpsCapture() {
        gpsJob?.cancel()
        gpsJob = viewModelScope.launch {
            app.gpsHelper.captureGpsFix().collect { state ->
                _gpsState.value = state
            }
        }
    }

    fun resetGpsCapture() {
        gpsJob?.cancel()
        _gpsState.value = GpsCaptureState.Idle
    }

    // --- Apiaries ---
    fun saveApiary(apiary: ApiaryEntity) {
        viewModelScope.launch {
            repo.saveApiary(apiary)
            emitMessage(if (apiary.id == 0L) "Apiary '${apiary.name}' created" else "Apiary updated")
        }
    }

    fun toggleArchiveApiary(apiary: ApiaryEntity) {
        viewModelScope.launch {
            repo.toggleArchiveApiary(apiary)
            emitMessage(if (apiary.isArchived) "Apiary restored" else "Apiary archived")
        }
    }

    fun deleteApiary(apiary: ApiaryEntity) {
        viewModelScope.launch {
            repo.deleteApiary(apiary)
            emitMessage("Apiary deleted")
        }
    }

    // --- Hives & Queens ---
    fun saveHive(hive: HiveEntity, initialQueen: QueenEntity? = null) {
        viewModelScope.launch {
            repo.saveHive(hive, initialQueen)
            emitMessage(if (hive.id == 0L) "Hive '${hive.name}' added" else "Hive updated")
        }
    }

    fun updateHiveStatus(hive: HiveEntity, status: ColonyStatus, cause: DeadoutCause? = null) {
        viewModelScope.launch {
            repo.updateHiveStatus(hive, status, cause)
            emitMessage("Hive status set to ${status.label}")
        }
    }

    fun moveHiveToApiary(hive: HiveEntity, targetApiaryId: Long) {
        viewModelScope.launch {
            repo.moveHiveToApiary(hive, targetApiaryId)
            emitMessage("Moved '${hive.name}' to new apiary")
        }
    }

    fun deleteHive(hive: HiveEntity) {
        viewModelScope.launch {
            repo.deleteHive(hive)
            emitMessage("Hive deleted")
        }
    }

    fun saveQueen(queen: QueenEntity, replaceExisting: Boolean) {
        viewModelScope.launch {
            repo.replaceOrSaveQueen(queen, replaceExisting)
            emitMessage(if (replaceExisting) "New queen recorded" else "Queen profile updated")
        }
    }

    // --- Inspections & Auto-Drafts ---
    suspend fun getOrCreateInspectionDraft(hiveId: Long): InspectionEntity {
        return repo.getOrCreateInspectionDraft(hiveId)
    }

    fun persistDraft(draft: InspectionEntity) {
        viewModelScope.launch {
            repo.persistInspectionDraft(draft)
        }
    }

    fun discardDraft(hiveId: Long) {
        viewModelScope.launch {
            repo.discardInspectionDraft(hiveId)
            emitMessage("Draft discarded")
        }
    }

    fun finalizeInspection(
        inspection: InspectionEntity,
        deepBoxes: Int?,
        mediumBoxes: Int?,
        shallowSupers: Int?,
        hasExcluder: Boolean?,
        followUpDays: Int?,
        customFollowUpAt: Long? = null,
        onDone: () -> Unit
    ) {
        viewModelScope.launch {
            repo.finalizeInspection(
                inspection = inspection,
                updatedDeepBoxes = deepBoxes,
                updatedMediumBoxes = mediumBoxes,
                updatedShallowSupers = shallowSupers,
                updatedQueenExcluder = hasExcluder,
                followUpDays = followUpDays,
                customFollowUpAt = customFollowUpAt
            )
            emitMessage("Inspection saved offline")
            onDone()
        }
    }

    fun deleteInspection(id: Long) {
        viewModelScope.launch {
            repo.deleteInspection(id)
            emitMessage("Inspection deleted")
        }
    }

    // --- Varroa, Treatments, Feedings, Harvests ---
    fun saveVarroaCount(entry: VarroaCountEntity, onSaved: (Long) -> Unit = {}) {
        viewModelScope.launch {
            val id = repo.saveVarroaCount(entry)
            emitMessage("Varroa count logged (${entry.severityLevel.label})")
            onSaved(id)
        }
    }

    fun deleteVarroaCount(entry: VarroaCountEntity) {
        viewModelScope.launch {
            repo.deleteVarroaCount(entry)
            emitMessage("Varroa record deleted")
        }
    }

    fun saveTreatment(treatment: TreatmentEntity, scheduleRemoval: Boolean) {
        viewModelScope.launch {
            repo.saveTreatment(treatment, scheduleRemoval)
            emitMessage("Treatment '${treatment.productName}' logged")
        }
    }

    fun applyBulkTreatment(hiveIds: List<Long>, template: TreatmentEntity, scheduleRemoval: Boolean) {
        viewModelScope.launch {
            repo.applyBulkTreatment(hiveIds, template, scheduleRemoval)
            emitMessage("Treatment applied to ${hiveIds.size} hives")
        }
    }

    fun markTreatmentCompleted(treatment: TreatmentEntity) {
        viewModelScope.launch {
            repo.markTreatmentCompleted(treatment)
            emitMessage("Treatment marked removed/completed")
        }
    }

    fun deleteTreatment(treatment: TreatmentEntity) {
        viewModelScope.launch {
            repo.deleteTreatment(treatment)
            emitMessage("Treatment deleted")
        }
    }

    fun saveFeeding(feeding: FeedingEntity) {
        viewModelScope.launch {
            repo.saveFeeding(feeding)
            emitMessage("Feeding logged")
        }
    }

    fun applyBulkFeeding(hiveIds: List<Long>, template: FeedingEntity) {
        viewModelScope.launch {
            repo.applyBulkFeeding(hiveIds, template)
            emitMessage("Feeding logged for ${hiveIds.size} hives")
        }
    }

    fun deleteFeeding(feeding: FeedingEntity) {
        viewModelScope.launch {
            repo.deleteFeeding(feeding)
            emitMessage("Feeding deleted")
        }
    }

    fun saveHarvest(harvest: HarvestEntity) {
        viewModelScope.launch {
            repo.saveHarvest(harvest)
            emitMessage("Honey harvest logged")
        }
    }

    fun saveBulkSplitHarvest(
        hiveFrameWeights: Map<Long, Int>,
        totalWeightGrams: Float,
        harvestedAt: Long,
        moisturePercent: Float?,
        floralSource: String?,
        batchCode: String?,
        notes: String?
    ) {
        viewModelScope.launch {
            repo.saveBulkSplitHarvest(
                hiveFrameWeights = hiveFrameWeights,
                totalWeightGrams = totalWeightGrams,
                harvestedAt = harvestedAt,
                moisturePercent = moisturePercent,
                floralSource = floralSource,
                batchCode = batchCode,
                notes = notes
            )
            emitMessage("Split harvest logged across ${hiveFrameWeights.size} hives")
        }
    }

    fun deleteHarvest(harvest: HarvestEntity) {
        viewModelScope.launch {
            repo.deleteHarvest(harvest)
            emitMessage("Harvest record deleted")
        }
    }

    // --- Photos ---
    fun importPhotoFromUri(
        hiveId: Long,
        inspectionId: Long?,
        uri: Uri,
        category: PhotoCategory,
        caption: String? = null
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            try {
                val saved = mediaStorage.importAndCompressPhoto(hiveId, uri)
                repo.savePhoto(
                    PhotoEntity(
                        hiveId = hiveId,
                        inspectionId = inspectionId,
                        relativeFilePath = saved.relativeFilePath,
                        thumbnailPath = saved.thumbnailPath,
                        categoryTag = category,
                        caption = caption?.takeIf { it.isNotBlank() },
                        fileSizeBytes = saved.fileSizeBytes
                    )
                )
                refreshMediaFootprint()
                emitMessage("Photo saved (${saved.fileSizeBytes / 1024} KB)")
            } catch (e: Exception) {
                emitMessage("Photo import failed: ${e.localizedMessage}")
            } finally {
                _isBusy.value = false
            }
        }
    }

    fun saveCapturedCameraFile(
        hiveId: Long,
        inspectionId: Long?,
        tempFile: File,
        category: PhotoCategory,
        caption: String? = null,
        onDone: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            try {
                val saved = mediaStorage.compressCapturedFile(hiveId, tempFile)
                repo.savePhoto(
                    PhotoEntity(
                        hiveId = hiveId,
                        inspectionId = inspectionId,
                        relativeFilePath = saved.relativeFilePath,
                        thumbnailPath = saved.thumbnailPath,
                        categoryTag = category,
                        caption = caption?.takeIf { it.isNotBlank() },
                        fileSizeBytes = saved.fileSizeBytes
                    )
                )
                refreshMediaFootprint()
                emitMessage("Photo captured (${saved.fileSizeBytes / 1024} KB)")
                onDone()
            } catch (e: Exception) {
                emitMessage("Failed to save photo: ${e.localizedMessage}")
            } finally {
                _isBusy.value = false
            }
        }
    }

    fun updatePhotoMetadata(photo: PhotoEntity, category: PhotoCategory, caption: String?) {
        viewModelScope.launch {
            repo.updatePhoto(photo.copy(categoryTag = category, caption = caption?.takeIf { it.isNotBlank() }))
            emitMessage("Photo updated")
        }
    }

    fun deletePhoto(photo: PhotoEntity) {
        viewModelScope.launch {
            mediaStorage.deletePhotoFiles(photo.relativeFilePath, photo.thumbnailPath)
            repo.deletePhoto(photo)
            refreshMediaFootprint()
            emitMessage("Photo deleted")
        }
    }

    fun savePhotoToDeviceGallery(photo: PhotoEntity) {
        viewModelScope.launch {
            val ok = mediaStorage.saveCopyToDeviceGallery(
                photo.relativeFilePath,
                "HiveLedger_${photo.hiveId}_${photo.capturedAt}"
            )
            emitMessage(if (ok) "Saved copy to Pictures/HiveLedger" else "Could not save copy to gallery")
        }
    }

    // --- Scheduled Tasks ---
    fun saveTask(task: ScheduledTaskEntity) {
        viewModelScope.launch {
            repo.saveTask(task)
            emitMessage("Reminder scheduled")
        }
    }

    fun toggleTaskCompleted(task: ScheduledTaskEntity) {
        viewModelScope.launch {
            repo.toggleTaskCompleted(task)
        }
    }

    fun snoozeTaskOneDay(task: ScheduledTaskEntity) {
        viewModelScope.launch {
            repo.snoozeTaskOneDay(task)
            emitMessage("Snoozed 1 day")
        }
    }

    fun deleteTask(task: ScheduledTaskEntity) {
        viewModelScope.launch {
            repo.deleteTask(task)
            emitMessage("Task deleted")
        }
    }

    // --- Preferences ---
    fun setUnitSystem(unitSystem: UnitSystem) = viewModelScope.launch { prefsRepo.setUnitSystem(unitSystem) }
    fun setVarroaThresholds(thresholds: VarroaThresholds) = viewModelScope.launch {
        prefsRepo.setVarroaThresholds(thresholds)
        emitMessage("Varroa thresholds saved")
    }
    fun setSeasonStartMonth(month: Int) = viewModelScope.launch { prefsRepo.setSeasonStartMonth(month) }
    fun setDarkMode(enabled: Boolean) = viewModelScope.launch { prefsRepo.setDarkMode(enabled) }
    fun setGloveMode(enabled: Boolean) = viewModelScope.launch { prefsRepo.setGloveMode(enabled) }
    fun setKeepScreenAwake(enabled: Boolean) = viewModelScope.launch { prefsRepo.setKeepScreenAwake(enabled) }

    // --- Exports & Backup (SAF + Share Sheet) ---
    fun exportPdfToUri(uri: Uri, options: PdfExportOptions) {
        viewModelScope.launch {
            _isBusy.value = true
            try {
                val snapshot = repo.loadFullSnapshot()
                app.contentResolver.openOutputStream(uri)?.use { out ->
                    app.pdfExportEngine.generatePdf(snapshot, options, out)
                } ?: throw IllegalStateException("Unable to open destination file.")
                emitMessage("PDF report saved successfully")
            } catch (e: Exception) {
                emitMessage("PDF export failed: ${e.localizedMessage}")
            } finally {
                _isBusy.value = false
            }
        }
    }

    fun generateAndSharePdf(options: PdfExportOptions, onShareIntentReady: (Intent) -> Unit) {
        viewModelScope.launch {
            _isBusy.value = true
            try {
                val snapshot = repo.loadFullSnapshot()
                val file = File(mediaStorage.exportCacheDir, "HiveLedger_${options.reportType.name.lowercase()}_${System.currentTimeMillis()}.pdf")
                FileOutputStream(file).use { out ->
                    app.pdfExportEngine.generatePdf(snapshot, options, out)
                }
                val contentUri = FileProvider.getUriForFile(app, "${app.packageName}.fileprovider", file)
                val shareIntent = Intent(Intent.ACTION_SEND).apply {
                    type = "application/pdf"
                    putExtra(Intent.EXTRA_STREAM, contentUri)
                    putExtra(Intent.EXTRA_SUBJECT, "HiveLedger — ${options.reportType.title}")
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                onShareIntentReady(shareIntent)
            } catch (e: Exception) {
                emitMessage("PDF share failed: ${e.localizedMessage}")
            } finally {
                _isBusy.value = false
            }
        }
    }

    fun exportCsvSummaryToUri(uri: Uri, filter: ExportFilter) {
        viewModelScope.launch {
            _isBusy.value = true
            try {
                val snapshot = repo.loadFullSnapshot()
                app.contentResolver.openOutputStream(uri)?.use { out ->
                    app.csvExportEngine.writeCombinedSummaryCsv(snapshot, filter, out)
                } ?: throw IllegalStateException("Unable to open destination file.")
                emitMessage("Combined CSV saved")
            } catch (e: Exception) {
                emitMessage("CSV export failed: ${e.localizedMessage}")
            } finally {
                _isBusy.value = false
            }
        }
    }

    fun exportRelationalCsvZipToUri(uri: Uri, filter: ExportFilter) {
        viewModelScope.launch {
            _isBusy.value = true
            try {
                val snapshot = repo.loadFullSnapshot()
                app.contentResolver.openOutputStream(uri)?.use { out ->
                    app.csvExportEngine.writeRelationalCsvZipBundle(snapshot, filter, out)
                } ?: throw IllegalStateException("Unable to open destination file.")
                emitMessage("Relational CSV ZIP bundle saved")
            } catch (e: Exception) {
                emitMessage("CSV bundle export failed: ${e.localizedMessage}")
            } finally {
                _isBusy.value = false
            }
        }
    }

    fun exportFullBackupToUri(uri: Uri) {
        viewModelScope.launch {
            _isBusy.value = true
            try {
                val result = app.contentResolver.openOutputStream(uri)?.use { out ->
                    app.backupManager.exportBackup(out)
                } ?: throw IllegalStateException("Unable to write backup archive.")
                emitMessage(result.totalArchiveDescription)
            } catch (e: Exception) {
                emitMessage("Backup failed: ${e.localizedMessage}")
            } finally {
                _isBusy.value = false
            }
        }
    }

    fun restoreFullBackupFromUri(uri: Uri) {
        viewModelScope.launch {
            _isBusy.value = true
            try {
                val res = app.contentResolver.openInputStream(uri)?.use { input ->
                    app.backupManager.restoreBackup(input)
                } ?: Result.failure(IllegalStateException("Unable to read archive."))
                res.onSuccess { msg ->
                    dbGeneration.value += 1
                    refreshMediaFootprint()
                    emitMessage(msg)
                }.onFailure { err ->
                    emitMessage("Restore failed: ${err.localizedMessage}")
                }
            } catch (e: Exception) {
                emitMessage("Restore failed: ${e.localizedMessage}")
            } finally {
                _isBusy.value = false
            }
        }
    }

    private data class CoreBundle(
        val apiaries: List<ApiaryEntity>,
        val hives: List<HiveEntity>,
        val queens: List<QueenEntity>,
        val inspections: List<InspectionEntity>,
        val varroa: List<VarroaCountEntity>
    )

    private data class RecordsBundle(
        val treatments: List<TreatmentEntity>,
        val feedings: List<FeedingEntity>,
        val harvests: List<HarvestEntity>,
        val photos: List<PhotoEntity>,
        val tasks: List<ScheduledTaskEntity>
    )
}
