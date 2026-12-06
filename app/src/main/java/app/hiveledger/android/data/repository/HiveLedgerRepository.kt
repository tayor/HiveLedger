package app.hiveledger.android.data.repository

import androidx.room.withTransaction
import app.hiveledger.android.data.local.ApiaryEntity
import app.hiveledger.android.data.local.FeedingEntity
import app.hiveledger.android.data.local.HarvestEntity
import app.hiveledger.android.data.local.HiveEntity
import app.hiveledger.android.data.local.HiveLedgerDatabase
import app.hiveledger.android.data.local.InspectionEntity
import app.hiveledger.android.data.local.PhotoEntity
import app.hiveledger.android.data.local.QueenEntity
import app.hiveledger.android.data.local.ScheduledTaskEntity
import app.hiveledger.android.data.local.TreatmentEntity
import app.hiveledger.android.data.local.VarroaCountEntity
import app.hiveledger.android.data.model.ColonyStatus
import app.hiveledger.android.data.model.DeadoutCause
import app.hiveledger.android.data.model.TaskType
import app.hiveledger.android.data.model.TreatmentStatus
import app.hiveledger.android.data.preferences.UserPreferencesRepository
import kotlinx.coroutines.flow.Flow
import java.util.UUID

interface TaskAlarmHook {
    fun scheduleTaskAlarm(task: ScheduledTaskEntity)
    fun cancelTaskAlarm(notificationId: Int)
}

data class DatabaseSnapshot(
    val apiaries: List<ApiaryEntity>,
    val hives: List<HiveEntity>,
    val queens: List<QueenEntity>,
    val inspections: List<InspectionEntity>,
    val varroaCounts: List<VarroaCountEntity>,
    val treatments: List<TreatmentEntity>,
    val feedings: List<FeedingEntity>,
    val harvests: List<HarvestEntity>,
    val photos: List<PhotoEntity>,
    val tasks: List<ScheduledTaskEntity>
)

class HiveLedgerRepository(
    private val dbProvider: () -> HiveLedgerDatabase,
    private val prefs: UserPreferencesRepository,
    private val alarmHook: TaskAlarmHook
) {
    private val db: HiveLedgerDatabase get() = dbProvider()

    val apiariesFlow: Flow<List<ApiaryEntity>> get() = db.apiaryDao().observeAll()
    val hivesFlow: Flow<List<HiveEntity>> get() = db.hiveDao().observeAll()
    val queensFlow: Flow<List<QueenEntity>> get() = db.queenDao().observeAll()
    val inspectionsFlow: Flow<List<InspectionEntity>> get() = db.inspectionDao().observeAllCompleted()
    val varroaFlow: Flow<List<VarroaCountEntity>> get() = db.varroaDao().observeAll()
    val treatmentsFlow: Flow<List<TreatmentEntity>> get() = db.treatmentDao().observeAll()
    val feedingsFlow: Flow<List<FeedingEntity>> get() = db.feedingDao().observeAll()
    val harvestsFlow: Flow<List<HarvestEntity>> get() = db.harvestDao().observeAll()
    val photosFlow: Flow<List<PhotoEntity>> get() = db.photoDao().observeAll()
    val tasksFlow: Flow<List<ScheduledTaskEntity>> get() = db.scheduledTaskDao().observeAll()

    fun observeApiary(id: Long): Flow<ApiaryEntity?> = db.apiaryDao().observeById(id)
    fun observeHivesByApiary(apiaryId: Long): Flow<List<HiveEntity>> = db.hiveDao().observeByApiary(apiaryId)
    fun observeHive(id: Long): Flow<HiveEntity?> = db.hiveDao().observeById(id)
    fun observeQueensByHive(hiveId: Long): Flow<List<QueenEntity>> = db.queenDao().observeByHive(hiveId)
    fun observeDraftForHive(hiveId: Long): Flow<InspectionEntity?> = db.inspectionDao().observeDraftForHive(hiveId)
    fun observeInspectionsByHive(hiveId: Long): Flow<List<InspectionEntity>> = db.inspectionDao().observeCompletedByHive(hiveId)
    fun observeVarroaByHive(hiveId: Long): Flow<List<VarroaCountEntity>> = db.varroaDao().observeByHive(hiveId)
    fun observeTreatmentsByHive(hiveId: Long): Flow<List<TreatmentEntity>> = db.treatmentDao().observeByHive(hiveId)
    fun observeFeedingsByHive(hiveId: Long): Flow<List<FeedingEntity>> = db.feedingDao().observeByHive(hiveId)
    fun observeHarvestsByHive(hiveId: Long): Flow<List<HarvestEntity>> = db.harvestDao().observeByHive(hiveId)
    fun observePhotosByHive(hiveId: Long): Flow<List<PhotoEntity>> = db.photoDao().observeByHive(hiveId)
    fun observePhotosByInspection(inspectionId: Long): Flow<List<PhotoEntity>> = db.photoDao().observeByInspection(inspectionId)
    fun observeTasksByHive(hiveId: Long): Flow<List<ScheduledTaskEntity>> = db.scheduledTaskDao().observeByHive(hiveId)

    suspend fun saveApiary(apiary: ApiaryEntity): Long {
        val now = System.currentTimeMillis()
        val id = if (apiary.id == 0L) {
            db.apiaryDao().insert(apiary.copy(createdAt = now, updatedAt = now))
        } else {
            db.apiaryDao().update(apiary.copy(updatedAt = now))
            apiary.id
        }
        prefs.markDataMutated(now)
        return id
    }

    suspend fun toggleArchiveApiary(apiary: ApiaryEntity) {
        saveApiary(apiary.copy(isArchived = !apiary.isArchived))
    }

    suspend fun deleteApiary(apiary: ApiaryEntity) {
        db.apiaryDao().delete(apiary)
        prefs.markDataMutated()
    }

    suspend fun saveHive(hive: HiveEntity, initialQueen: QueenEntity? = null): Long {
        val now = System.currentTimeMillis()
        val id = db.withTransaction {
            val hiveId = if (hive.id == 0L) {
                db.hiveDao().insert(hive.copy(createdAt = now, updatedAt = now))
            } else {
                db.hiveDao().update(hive.copy(updatedAt = now))
                hive.id
            }
            if (initialQueen != null && hive.id == 0L) {
                db.queenDao().insert(initialQueen.copy(hiveId = hiveId, isCurrent = true))
            }
            hiveId
        }
        prefs.markDataMutated(now)
        return id
    }

    suspend fun updateHiveStatus(hive: HiveEntity, status: ColonyStatus, deadoutCause: DeadoutCause? = null) {
        saveHive(
            hive.copy(
                status = status,
                deadoutCause = if (status == ColonyStatus.DEADOUT) deadoutCause else hive.deadoutCause
            )
        )
    }

    suspend fun moveHiveToApiary(hive: HiveEntity, targetApiaryId: Long) {
        saveHive(hive.copy(apiaryId = targetApiaryId))
    }

    suspend fun deleteHive(hive: HiveEntity) {
        db.hiveDao().delete(hive)
        prefs.markDataMutated()
    }

    suspend fun replaceOrSaveQueen(queen: QueenEntity, replaceExisting: Boolean): Long {
        val now = System.currentTimeMillis()
        val id = db.withTransaction {
            if (replaceExisting && queen.id == 0L) {
                db.queenDao().retireCurrentQueens(queen.hiveId, now)
            }
            if (queen.id == 0L) {
                db.queenDao().insert(queen.copy(isCurrent = true))
            } else {
                db.queenDao().update(queen)
                queen.id
            }
        }
        prefs.markDataMutated(now)
        return id
    }

    suspend fun getOrCreateInspectionDraft(hiveId: Long): InspectionEntity {
        val existing = db.inspectionDao().getDraftForHiveOnce(hiveId)
        if (existing != null) return existing
        val now = System.currentTimeMillis()
        val draft = InspectionEntity(
            hiveId = hiveId,
            inspectedAt = now,
            isDraft = true,
            createdAt = now,
            updatedAt = now
        )
        val id = db.inspectionDao().insert(draft)
        return draft.copy(id = id)
    }

    suspend fun getInspectionById(id: Long): InspectionEntity? = db.inspectionDao().getByIdOnce(id)

    suspend fun persistInspectionDraft(draft: InspectionEntity): Long {
        val now = System.currentTimeMillis()
        val updated = draft.copy(isDraft = true, updatedAt = now)
        return if (updated.id == 0L) {
            db.inspectionDao().insert(updated)
        } else {
            db.inspectionDao().update(updated)
            updated.id
        }
    }

    suspend fun discardInspectionDraft(hiveId: Long) {
        db.inspectionDao().deleteDraftsForHive(hiveId)
    }

    suspend fun finalizeInspection(
        inspection: InspectionEntity,
        updatedDeepBoxes: Int?,
        updatedMediumBoxes: Int?,
        updatedShallowSupers: Int?,
        updatedQueenExcluder: Boolean?,
        followUpDays: Int?,
        customFollowUpAt: Long? = null
    ): Long {
        val now = System.currentTimeMillis()
        var createdTask: ScheduledTaskEntity? = null
        val savedId = db.withTransaction {
            val hive = db.hiveDao().getByIdOnce(inspection.hiveId)
            var snapshot = inspection.boxConfigSnapshot
            if (hive != null && updatedDeepBoxes != null && updatedMediumBoxes != null && updatedShallowSupers != null && updatedQueenExcluder != null) {
                val changed = hive.deepBoxes != updatedDeepBoxes ||
                    hive.mediumBoxes != updatedMediumBoxes ||
                    hive.shallowSupers != updatedShallowSupers ||
                    hive.hasQueenExcluder != updatedQueenExcluder
                if (changed) {
                    db.hiveDao().update(
                        hive.copy(
                            deepBoxes = updatedDeepBoxes,
                            mediumBoxes = updatedMediumBoxes,
                            shallowSupers = updatedShallowSupers,
                            hasQueenExcluder = updatedQueenExcluder,
                            updatedAt = now
                        )
                    )
                }
                snapshot = "${updatedDeepBoxes}D/${updatedMediumBoxes}M/${updatedShallowSupers}S" +
                    if (updatedQueenExcluder) " +QE" else ""
            }
            val finalized = inspection.copy(
                isDraft = false,
                boxConfigSnapshot = snapshot,
                updatedAt = now
            )
            val id = if (finalized.id == 0L) {
                db.inspectionDao().insert(finalized)
            } else {
                db.inspectionDao().update(finalized)
                finalized.id
            }

            val dueAt = customFollowUpAt ?: followUpDays?.let { days ->
                inspection.inspectedAt + days * 24L * 60L * 60L * 1000L
            }
            if (dueAt != null && hive != null) {
                val task = ScheduledTaskEntity(
                    apiaryId = hive.apiaryId,
                    hiveId = hive.id,
                    title = "Follow-up Inspection: ${hive.name}",
                    taskType = TaskType.SCHEDULED_INSPECTION,
                    dueAt = dueAt,
                    notes = "Scheduled from inspection"
                )
                val taskId = db.scheduledTaskDao().insert(task)
                createdTask = task.copy(id = taskId)
            }
            id
        }
        createdTask?.let { alarmHook.scheduleTaskAlarm(it) }
        prefs.markDataMutated(now)
        return savedId
    }

    suspend fun deleteInspection(id: Long) {
        db.inspectionDao().deleteById(id)
        prefs.markDataMutated()
    }

    suspend fun saveVarroaCount(entry: VarroaCountEntity): Long {
        val id = db.varroaDao().insert(entry)
        prefs.markDataMutated()
        return id
    }

    suspend fun deleteVarroaCount(entry: VarroaCountEntity) {
        db.varroaDao().delete(entry)
        prefs.markDataMutated()
    }

    suspend fun saveTreatment(
        treatment: TreatmentEntity,
        scheduleRemovalReminder: Boolean
    ): Long {
        var createdTask: ScheduledTaskEntity? = null
        val id = db.withTransaction {
            val savedId = if (treatment.id == 0L) {
                db.treatmentDao().insert(treatment)
            } else {
                db.treatmentDao().update(treatment)
                treatment.id
            }
            if (scheduleRemovalReminder && treatment.plannedRemovalAt != null && treatment.status == TreatmentStatus.ACTIVE) {
                val hive = db.hiveDao().getByIdOnce(treatment.hiveId)
                val task = ScheduledTaskEntity(
                    apiaryId = hive?.apiaryId,
                    hiveId = treatment.hiveId,
                    treatmentId = savedId,
                    title = "Remove ${treatment.productName} (${hive?.name ?: "Hive"})",
                    taskType = TaskType.TREATMENT_REMOVAL,
                    dueAt = treatment.plannedRemovalAt,
                    notes = treatment.dosage
                )
                val taskId = db.scheduledTaskDao().insert(task)
                createdTask = task.copy(id = taskId)
            }
            savedId
        }
        createdTask?.let { alarmHook.scheduleTaskAlarm(it) }
        prefs.markDataMutated()
        return id
    }

    suspend fun markTreatmentCompleted(treatment: TreatmentEntity) {
        db.treatmentDao().update(
            treatment.copy(
                status = TreatmentStatus.COMPLETED,
                actualRemovedAt = System.currentTimeMillis()
            )
        )
        prefs.markDataMutated()
    }

    suspend fun applyBulkTreatment(
        hiveIds: List<Long>,
        template: TreatmentEntity,
        scheduleRemovalReminder: Boolean
    ) {
        if (hiveIds.isEmpty()) return
        val groupId = UUID.randomUUID().toString()
        val createdTasks = mutableListOf<ScheduledTaskEntity>()
        db.withTransaction {
            for (hiveId in hiveIds) {
                val savedId = db.treatmentDao().insert(
                    template.copy(id = 0, hiveId = hiveId, bulkGroupId = groupId)
                )
                if (scheduleRemovalReminder && template.plannedRemovalAt != null && template.status == TreatmentStatus.ACTIVE) {
                    val hive = db.hiveDao().getByIdOnce(hiveId)
                    val task = ScheduledTaskEntity(
                        apiaryId = hive?.apiaryId,
                        hiveId = hiveId,
                        treatmentId = savedId,
                        title = "Remove ${template.productName} (${hive?.name ?: "Hive"})",
                        taskType = TaskType.TREATMENT_REMOVAL,
                        dueAt = template.plannedRemovalAt,
                        notificationId = ((System.currentTimeMillis() + savedId * 31) % Int.MAX_VALUE).toInt(),
                        notes = template.dosage
                    )
                    val taskId = db.scheduledTaskDao().insert(task)
                    createdTasks.add(task.copy(id = taskId))
                }
            }
        }
        createdTasks.forEach { alarmHook.scheduleTaskAlarm(it) }
        prefs.markDataMutated()
    }

    suspend fun deleteTreatment(treatment: TreatmentEntity) {
        db.treatmentDao().delete(treatment)
        prefs.markDataMutated()
    }

    suspend fun saveFeeding(feeding: FeedingEntity): Long {
        val id = db.feedingDao().insert(feeding)
        prefs.markDataMutated()
        return id
    }

    suspend fun applyBulkFeeding(hiveIds: List<Long>, template: FeedingEntity) {
        if (hiveIds.isEmpty()) return
        val groupId = UUID.randomUUID().toString()
        db.withTransaction {
            for (hiveId in hiveIds) {
                db.feedingDao().insert(template.copy(id = 0, hiveId = hiveId, bulkGroupId = groupId))
            }
        }
        prefs.markDataMutated()
    }

    suspend fun deleteFeeding(feeding: FeedingEntity) {
        db.feedingDao().delete(feeding)
        prefs.markDataMutated()
    }

    suspend fun saveHarvest(harvest: HarvestEntity): Long {
        val id = db.harvestDao().insert(harvest)
        prefs.markDataMutated()
        return id
    }

    /**
     * Splits a total extracted honey weight across selected hives either equally or proportionally by frame counts.
     */
    suspend fun saveBulkSplitHarvest(
        hiveFrameWeights: Map<Long, Int>,
        totalWeightGrams: Float,
        harvestedAt: Long,
        moisturePercent: Float?,
        floralSource: String?,
        batchCode: String?,
        notes: String?
    ) {
        if (hiveFrameWeights.isEmpty() || totalWeightGrams <= 0f) return
        val totalFrames = hiveFrameWeights.values.sum()
        db.withTransaction {
            hiveFrameWeights.forEach { (hiveId, frames) ->
                val share = if (totalFrames > 0) {
                    totalWeightGrams * (frames.toFloat() / totalFrames.toFloat())
                } else {
                    totalWeightGrams / hiveFrameWeights.size.toFloat()
                }
                db.harvestDao().insert(
                    HarvestEntity(
                        hiveId = hiveId,
                        harvestedAt = harvestedAt,
                        weightGrams = share,
                        framesExtracted = if (frames > 0) frames else null,
                        moisturePercent = moisturePercent,
                        floralSource = floralSource,
                        batchCode = batchCode,
                        notes = notes
                    )
                )
            }
        }
        prefs.markDataMutated()
    }

    suspend fun deleteHarvest(harvest: HarvestEntity) {
        db.harvestDao().delete(harvest)
        prefs.markDataMutated()
    }

    suspend fun savePhoto(photo: PhotoEntity): Long {
        val id = db.photoDao().insert(photo)
        prefs.markDataMutated()
        return id
    }

    suspend fun updatePhoto(photo: PhotoEntity) {
        db.photoDao().update(photo)
        prefs.markDataMutated()
    }

    suspend fun deletePhoto(photo: PhotoEntity) {
        db.photoDao().delete(photo)
        prefs.markDataMutated()
    }

    suspend fun saveTask(task: ScheduledTaskEntity): Long {
        val id = if (task.id == 0L) {
            db.scheduledTaskDao().insert(task)
        } else {
            db.scheduledTaskDao().update(task)
            task.id
        }
        val saved = task.copy(id = id)
        if (!saved.isCompleted) {
            alarmHook.scheduleTaskAlarm(saved)
        } else {
            alarmHook.cancelTaskAlarm(saved.notificationId)
        }
        prefs.markDataMutated()
        return id
    }

    suspend fun toggleTaskCompleted(task: ScheduledTaskEntity) {
        val newCompleted = !task.isCompleted
        val completedAt = if (newCompleted) System.currentTimeMillis() else null
        db.scheduledTaskDao().setCompleted(task.id, newCompleted, completedAt)
        if (newCompleted) {
            alarmHook.cancelTaskAlarm(task.notificationId)
        } else {
            alarmHook.scheduleTaskAlarm(task.copy(isCompleted = false, completedAt = null))
        }
        prefs.markDataMutated()
    }

    suspend fun snoozeTaskOneDay(task: ScheduledTaskEntity) {
        val base = maxOf(task.dueAt, System.currentTimeMillis())
        val newDueAt = base + 24L * 60L * 60L * 1000L
        db.scheduledTaskDao().snooze(task.id, newDueAt)
        alarmHook.scheduleTaskAlarm(task.copy(dueAt = newDueAt, isCompleted = false))
        prefs.markDataMutated()
    }

    suspend fun deleteTask(task: ScheduledTaskEntity) {
        alarmHook.cancelTaskAlarm(task.notificationId)
        db.scheduledTaskDao().delete(task)
        prefs.markDataMutated()
    }

    suspend fun getPendingTasksOnce(): List<ScheduledTaskEntity> = db.scheduledTaskDao().getPendingOnce()

    suspend fun loadFullSnapshot(): DatabaseSnapshot {
        return DatabaseSnapshot(
            apiaries = db.apiaryDao().getAllOnce(),
            hives = db.hiveDao().getAllOnce(),
            queens = db.queenDao().getAllOnce(),
            inspections = db.inspectionDao().getAllCompletedOnce(),
            varroaCounts = db.varroaDao().getAllOnce(),
            treatments = db.treatmentDao().getAllOnce(),
            feedings = db.feedingDao().getAllOnce(),
            harvests = db.harvestDao().getAllOnce(),
            photos = db.photoDao().getAllOnce(),
            tasks = db.scheduledTaskDao().getAllOnce()
        )
    }
}
