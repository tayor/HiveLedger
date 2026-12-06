package app.hiveledger.android.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface ApiaryDao {
    @Query("SELECT * FROM apiaries ORDER BY isArchived ASC, name ASC")
    fun observeAll(): Flow<List<ApiaryEntity>>

    @Query("SELECT * FROM apiaries WHERE id = :id")
    fun observeById(id: Long): Flow<ApiaryEntity?>

    @Query("SELECT * FROM apiaries ORDER BY id ASC")
    suspend fun getAllOnce(): List<ApiaryEntity>

    @Query("SELECT * FROM apiaries WHERE id = :id")
    suspend fun getByIdOnce(id: Long): ApiaryEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(apiary: ApiaryEntity): Long

    @Update
    suspend fun update(apiary: ApiaryEntity)

    @Delete
    suspend fun delete(apiary: ApiaryEntity)
}

@Dao
interface HiveDao {
    @Query("SELECT * FROM hives ORDER BY name ASC")
    fun observeAll(): Flow<List<HiveEntity>>

    @Query("SELECT * FROM hives WHERE apiaryId = :apiaryId ORDER BY name ASC")
    fun observeByApiary(apiaryId: Long): Flow<List<HiveEntity>>

    @Query("SELECT * FROM hives WHERE id = :id")
    fun observeById(id: Long): Flow<HiveEntity?>

    @Query("SELECT * FROM hives ORDER BY id ASC")
    suspend fun getAllOnce(): List<HiveEntity>

    @Query("SELECT * FROM hives WHERE id = :id")
    suspend fun getByIdOnce(id: Long): HiveEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(hive: HiveEntity): Long

    @Update
    suspend fun update(hive: HiveEntity)

    @Delete
    suspend fun delete(hive: HiveEntity)
}

@Dao
interface QueenDao {
    @Query("SELECT * FROM queens ORDER BY isCurrent DESC, introducedAt DESC")
    fun observeAll(): Flow<List<QueenEntity>>

    @Query("SELECT * FROM queens WHERE hiveId = :hiveId ORDER BY isCurrent DESC, introducedAt DESC")
    fun observeByHive(hiveId: Long): Flow<List<QueenEntity>>

    @Query("SELECT * FROM queens WHERE hiveId = :hiveId AND isCurrent = 1 LIMIT 1")
    fun observeCurrentForHive(hiveId: Long): Flow<QueenEntity?>

    @Query("SELECT * FROM queens ORDER BY id ASC")
    suspend fun getAllOnce(): List<QueenEntity>

    @Query("UPDATE queens SET isCurrent = 0, removedAt = :removedAt WHERE hiveId = :hiveId AND isCurrent = 1")
    suspend fun retireCurrentQueens(hiveId: Long, removedAt: Long)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(queen: QueenEntity): Long

    @Update
    suspend fun update(queen: QueenEntity)

    @Delete
    suspend fun delete(queen: QueenEntity)
}

@Dao
interface InspectionDao {
    @Query("SELECT * FROM inspections WHERE isDraft = 0 ORDER BY inspectedAt DESC")
    fun observeAllCompleted(): Flow<List<InspectionEntity>>

    @Query("SELECT * FROM inspections WHERE hiveId = :hiveId AND isDraft = 0 ORDER BY inspectedAt DESC")
    fun observeCompletedByHive(hiveId: Long): Flow<List<InspectionEntity>>

    @Query("SELECT * FROM inspections WHERE hiveId = :hiveId AND isDraft = 1 ORDER BY updatedAt DESC LIMIT 1")
    fun observeDraftForHive(hiveId: Long): Flow<InspectionEntity?>

    @Query("SELECT * FROM inspections WHERE hiveId = :hiveId AND isDraft = 1 ORDER BY updatedAt DESC LIMIT 1")
    suspend fun getDraftForHiveOnce(hiveId: Long): InspectionEntity?

    @Query("SELECT * FROM inspections WHERE id = :id")
    suspend fun getByIdOnce(id: Long): InspectionEntity?

    @Query("SELECT * FROM inspections WHERE isDraft = 0 ORDER BY inspectedAt DESC")
    suspend fun getAllCompletedOnce(): List<InspectionEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(inspection: InspectionEntity): Long

    @Update
    suspend fun update(inspection: InspectionEntity)

    @Query("DELETE FROM inspections WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM inspections WHERE hiveId = :hiveId AND isDraft = 1")
    suspend fun deleteDraftsForHive(hiveId: Long)
}

@Dao
interface VarroaDao {
    @Query("SELECT * FROM varroa_counts ORDER BY measuredAt DESC")
    fun observeAll(): Flow<List<VarroaCountEntity>>

    @Query("SELECT * FROM varroa_counts WHERE hiveId = :hiveId ORDER BY measuredAt DESC")
    fun observeByHive(hiveId: Long): Flow<List<VarroaCountEntity>>

    @Query("SELECT * FROM varroa_counts ORDER BY measuredAt DESC")
    suspend fun getAllOnce(): List<VarroaCountEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entry: VarroaCountEntity): Long

    @Delete
    suspend fun delete(entry: VarroaCountEntity)
}

@Dao
interface TreatmentDao {
    @Query("SELECT * FROM treatments ORDER BY startedAt DESC")
    fun observeAll(): Flow<List<TreatmentEntity>>

    @Query("SELECT * FROM treatments WHERE hiveId = :hiveId ORDER BY startedAt DESC")
    fun observeByHive(hiveId: Long): Flow<List<TreatmentEntity>>

    @Query("SELECT * FROM treatments ORDER BY startedAt DESC")
    suspend fun getAllOnce(): List<TreatmentEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(treatment: TreatmentEntity): Long

    @Update
    suspend fun update(treatment: TreatmentEntity)

    @Delete
    suspend fun delete(treatment: TreatmentEntity)
}

@Dao
interface FeedingDao {
    @Query("SELECT * FROM feedings ORDER BY fedAt DESC")
    fun observeAll(): Flow<List<FeedingEntity>>

    @Query("SELECT * FROM feedings WHERE hiveId = :hiveId ORDER BY fedAt DESC")
    fun observeByHive(hiveId: Long): Flow<List<FeedingEntity>>

    @Query("SELECT * FROM feedings ORDER BY fedAt DESC")
    suspend fun getAllOnce(): List<FeedingEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(feeding: FeedingEntity): Long

    @Delete
    suspend fun delete(feeding: FeedingEntity)
}

@Dao
interface HarvestDao {
    @Query("SELECT * FROM harvests ORDER BY harvestedAt DESC")
    fun observeAll(): Flow<List<HarvestEntity>>

    @Query("SELECT * FROM harvests WHERE hiveId = :hiveId ORDER BY harvestedAt DESC")
    fun observeByHive(hiveId: Long): Flow<List<HarvestEntity>>

    @Query("SELECT * FROM harvests ORDER BY harvestedAt DESC")
    suspend fun getAllOnce(): List<HarvestEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(harvest: HarvestEntity): Long

    @Delete
    suspend fun delete(harvest: HarvestEntity)
}

@Dao
interface PhotoDao {
    @Query("SELECT * FROM photos ORDER BY capturedAt DESC")
    fun observeAll(): Flow<List<PhotoEntity>>

    @Query("SELECT * FROM photos WHERE hiveId = :hiveId ORDER BY capturedAt DESC")
    fun observeByHive(hiveId: Long): Flow<List<PhotoEntity>>

    @Query("SELECT * FROM photos WHERE inspectionId = :inspectionId ORDER BY capturedAt DESC")
    fun observeByInspection(inspectionId: Long): Flow<List<PhotoEntity>>

    @Query("SELECT * FROM photos ORDER BY capturedAt DESC")
    suspend fun getAllOnce(): List<PhotoEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(photo: PhotoEntity): Long

    @Update
    suspend fun update(photo: PhotoEntity)

    @Delete
    suspend fun delete(photo: PhotoEntity)
}

@Dao
interface ScheduledTaskDao {
    @Query("SELECT * FROM scheduled_tasks ORDER BY isCompleted ASC, dueAt ASC")
    fun observeAll(): Flow<List<ScheduledTaskEntity>>

    @Query("SELECT * FROM scheduled_tasks WHERE hiveId = :hiveId ORDER BY isCompleted ASC, dueAt ASC")
    fun observeByHive(hiveId: Long): Flow<List<ScheduledTaskEntity>>

    @Query("SELECT * FROM scheduled_tasks WHERE isCompleted = 0 ORDER BY dueAt ASC")
    suspend fun getPendingOnce(): List<ScheduledTaskEntity>

    @Query("SELECT * FROM scheduled_tasks WHERE id = :id")
    suspend fun getByIdOnce(id: Long): ScheduledTaskEntity?

    @Query("SELECT * FROM scheduled_tasks ORDER BY dueAt ASC")
    suspend fun getAllOnce(): List<ScheduledTaskEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(task: ScheduledTaskEntity): Long

    @Update
    suspend fun update(task: ScheduledTaskEntity)

    @Query("UPDATE scheduled_tasks SET isCompleted = :completed, completedAt = :completedAt WHERE id = :id")
    suspend fun setCompleted(id: Long, completed: Boolean, completedAt: Long?)

    @Query("UPDATE scheduled_tasks SET dueAt = :newDueAt WHERE id = :id")
    suspend fun snooze(id: Long, newDueAt: Long)

    @Delete
    suspend fun delete(task: ScheduledTaskEntity)
}
