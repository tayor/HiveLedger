package app.hiveledger.android.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters

@Database(
    entities = [
        ApiaryEntity::class,
        HiveEntity::class,
        QueenEntity::class,
        InspectionEntity::class,
        VarroaCountEntity::class,
        TreatmentEntity::class,
        FeedingEntity::class,
        HarvestEntity::class,
        PhotoEntity::class,
        ScheduledTaskEntity::class
    ],
    version = HiveLedgerDatabase.SCHEMA_VERSION,
    exportSchema = false
)
@TypeConverters(ApicultureTypeConverters::class)
abstract class HiveLedgerDatabase : RoomDatabase() {
    abstract fun apiaryDao(): ApiaryDao
    abstract fun hiveDao(): HiveDao
    abstract fun queenDao(): QueenDao
    abstract fun inspectionDao(): InspectionDao
    abstract fun varroaDao(): VarroaDao
    abstract fun treatmentDao(): TreatmentDao
    abstract fun feedingDao(): FeedingDao
    abstract fun harvestDao(): HarvestDao
    abstract fun photoDao(): PhotoDao
    abstract fun scheduledTaskDao(): ScheduledTaskDao

    fun checkpointWal() {
        openHelper.writableDatabase.query("PRAGMA wal_checkpoint(FULL)").use { cursor ->
            cursor.moveToFirst()
        }
    }

    companion object {
        const val DB_NAME = "hiveledger.db"
        const val SCHEMA_VERSION = 1

        @Volatile
        private var INSTANCE: HiveLedgerDatabase? = null

        fun getInstance(context: Context): HiveLedgerDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: buildDatabase(context.applicationContext).also { INSTANCE = it }
            }
        }

        private fun buildDatabase(appContext: Context): HiveLedgerDatabase {
            return Room.databaseBuilder(
                appContext,
                HiveLedgerDatabase::class.java,
                DB_NAME
            ).build()
        }

        fun closeAndClearInstance() {
            synchronized(this) {
                INSTANCE?.close()
                INSTANCE = null
            }
        }
    }
}
