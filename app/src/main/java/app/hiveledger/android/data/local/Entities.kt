package app.hiveledger.android.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.TypeConverter
import app.hiveledger.android.data.model.BottomBoardType
import app.hiveledger.android.data.model.BroodPattern
import app.hiveledger.android.data.model.ColonyOrigin
import app.hiveledger.android.data.model.ColonyStatus
import app.hiveledger.android.data.model.DeadoutCause
import app.hiveledger.android.data.model.DroneBroodStatus
import app.hiveledger.android.data.model.FeedType
import app.hiveledger.android.data.model.FeedUnit
import app.hiveledger.android.data.model.FeederType
import app.hiveledger.android.data.model.FoodStoreLevel
import app.hiveledger.android.data.model.HealthFlag
import app.hiveledger.android.data.model.HiveType
import app.hiveledger.android.data.model.PhotoCategory
import app.hiveledger.android.data.model.QueenMarkingColor
import app.hiveledger.android.data.model.QueenOrigin
import app.hiveledger.android.data.model.SunExposure
import app.hiveledger.android.data.model.TaskType
import app.hiveledger.android.data.model.Temperament
import app.hiveledger.android.data.model.TreatmentStatus
import app.hiveledger.android.data.model.TreatmentTarget
import app.hiveledger.android.data.model.VarroaMethod
import app.hiveledger.android.data.model.VarroaSeverity
import app.hiveledger.android.data.model.WeatherCondition
import app.hiveledger.android.data.model.WindExposure

@Entity(tableName = "apiaries")
data class ApiaryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val description: String? = null,
    val latitude: Double? = null,
    val longitude: Double? = null,
    val altitudeMeters: Double? = null,
    val gpsAccuracyMeters: Float? = null,
    val gpsCapturedAt: Long? = null,
    val sunExposure: SunExposure = SunExposure.FULL_SUN,
    val windExposure: WindExposure = WindExposure.MODERATE,
    val isArchived: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "hives",
    foreignKeys = [
        ForeignKey(
            entity = ApiaryEntity::class,
            parentColumns = ["id"],
            childColumns = ["apiaryId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("apiaryId")]
)
data class HiveEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val apiaryId: Long,
    val name: String,
    val colorTagHex: String = "#D97706",
    val hiveType: HiveType = HiveType.LANGSTROTH_10,
    val origin: ColonyOrigin = ColonyOrigin.NUCLEUS,
    val parentHiveId: Long? = null,
    val status: ColonyStatus = ColonyStatus.ACTIVE,
    val deadoutCause: DeadoutCause? = null,
    val deepBoxes: Int = 2,
    val mediumBoxes: Int = 0,
    val shallowSupers: Int = 0,
    val hasQueenExcluder: Boolean = false,
    val bottomBoardType: BottomBoardType = BottomBoardType.SCREENED,
    val establishedAt: Long = System.currentTimeMillis(),
    val notes: String? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "queens",
    foreignKeys = [
        ForeignKey(
            entity = HiveEntity::class,
            parentColumns = ["id"],
            childColumns = ["hiveId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("hiveId")]
)
data class QueenEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val hiveId: Long,
    val year: Int? = null,
    val isMarked: Boolean = false,
    val markingColor: QueenMarkingColor? = null,
    val isClipped: Boolean = false,
    val race: String? = null,
    val origin: QueenOrigin = QueenOrigin.PURCHASED,
    val introducedAt: Long = System.currentTimeMillis(),
    val removedAt: Long? = null,
    val isCurrent: Boolean = true,
    val notes: String? = null
)

@Entity(
    tableName = "inspections",
    foreignKeys = [
        ForeignKey(
            entity = HiveEntity::class,
            parentColumns = ["id"],
            childColumns = ["hiveId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("hiveId"), Index("inspectedAt")]
)
data class InspectionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val hiveId: Long,
    val inspectedAt: Long = System.currentTimeMillis(),
    val isDraft: Boolean = false,
    val queenSeen: Boolean = false,
    val eggsSeen: Boolean = false,
    val larvaeSeen: Boolean = false,
    val cappedBroodSeen: Boolean = false,
    val queenCupsSeen: Boolean = false,
    val swarmCellsSeen: Boolean = false,
    val supersedureCellsSeen: Boolean = false,
    val queenlessSuspected: Boolean = false,
    val broodFrames: Float? = null,
    val broodPattern: BroodPattern? = null,
    val droneBrood: DroneBroodStatus? = null,
    val honeyStores: FoodStoreLevel? = null,
    val pollenStores: FoodStoreLevel? = null,
    val colonyStrength: Int? = null,
    val framesOfBees: Float? = null,
    val temperament: Temperament? = null,
    val healthFlagsCsv: String = "",
    val weatherCondition: WeatherCondition? = null,
    val ambientTempC: Float? = null,
    val boxConfigSnapshot: String? = null,
    val quickTagsJson: String? = null,
    val notes: String? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
) {
    fun parsedHealthFlags(): Set<HealthFlag> {
        if (healthFlagsCsv.isBlank()) return emptySet()
        return healthFlagsCsv.split(",")
            .mapNotNull { name -> runCatching { HealthFlag.valueOf(name.trim()) }.getOrNull() }
            .toSet()
    }

    fun parsedQuickTags(): List<String> {
        if (quickTagsJson.isNullOrBlank()) return emptyList()
        return quickTagsJson.split("|").map { it.trim() }.filter { it.isNotEmpty() }
    }
}

@Entity(
    tableName = "varroa_counts",
    foreignKeys = [
        ForeignKey(
            entity = HiveEntity::class,
            parentColumns = ["id"],
            childColumns = ["hiveId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = InspectionEntity::class,
            parentColumns = ["id"],
            childColumns = ["inspectionId"],
            onDelete = ForeignKey.SET_NULL
        )
    ],
    indices = [Index("hiveId"), Index("inspectionId"), Index("measuredAt")]
)
data class VarroaCountEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val hiveId: Long,
    val inspectionId: Long? = null,
    val measuredAt: Long = System.currentTimeMillis(),
    val method: VarroaMethod = VarroaMethod.ALCOHOL_WASH,
    val mitesCounted: Int = 0,
    val sampleSizeBees: Int? = 300,
    val durationHours: Float? = null,
    val calculatedPercent: Float? = null,
    val calculatedDailyDrop: Float? = null,
    val severityLevel: VarroaSeverity = VarroaSeverity.LOW,
    val notes: String? = null
)

@Entity(
    tableName = "treatments",
    foreignKeys = [
        ForeignKey(
            entity = HiveEntity::class,
            parentColumns = ["id"],
            childColumns = ["hiveId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("hiveId"), Index("startedAt")]
)
data class TreatmentEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val hiveId: Long,
    val bulkGroupId: String? = null,
    val targetCondition: TreatmentTarget = TreatmentTarget.VARROA,
    val productName: String,
    val dosage: String? = null,
    val startedAt: Long = System.currentTimeMillis(),
    val plannedRemovalAt: Long? = null,
    val actualRemovedAt: Long? = null,
    val supersAllowed: Boolean = false,
    val withdrawalEndsAt: Long? = null,
    val status: TreatmentStatus = TreatmentStatus.ACTIVE,
    val notes: String? = null
) {
    fun requiresHoneySuperWarning(nowMillis: Long = System.currentTimeMillis()): Boolean {
        if (supersAllowed) return false
        if (status == TreatmentStatus.ACTIVE) return true
        return withdrawalEndsAt != null && withdrawalEndsAt > nowMillis
    }
}

@Entity(
    tableName = "feedings",
    foreignKeys = [
        ForeignKey(
            entity = HiveEntity::class,
            parentColumns = ["id"],
            childColumns = ["hiveId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("hiveId"), Index("fedAt")]
)
data class FeedingEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val hiveId: Long,
    val bulkGroupId: String? = null,
    val fedAt: Long = System.currentTimeMillis(),
    val feedType: FeedType = FeedType.SYRUP_1_1,
    val quantityNormalized: Float,
    val displayUnit: FeedUnit = FeedUnit.L,
    val feederType: FeederType? = FeederType.TOP_FEEDER,
    val notes: String? = null
)

@Entity(
    tableName = "harvests",
    foreignKeys = [
        ForeignKey(
            entity = HiveEntity::class,
            parentColumns = ["id"],
            childColumns = ["hiveId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("hiveId"), Index("harvestedAt")]
)
data class HarvestEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val hiveId: Long,
    val harvestedAt: Long = System.currentTimeMillis(),
    val weightGrams: Float,
    val supersPulled: Int? = null,
    val framesExtracted: Int? = null,
    val moisturePercent: Float? = null,
    val floralSource: String? = null,
    val batchCode: String? = null,
    val notes: String? = null
)

@Entity(
    tableName = "photos",
    foreignKeys = [
        ForeignKey(
            entity = HiveEntity::class,
            parentColumns = ["id"],
            childColumns = ["hiveId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = InspectionEntity::class,
            parentColumns = ["id"],
            childColumns = ["inspectionId"],
            onDelete = ForeignKey.SET_NULL
        )
    ],
    indices = [Index("hiveId"), Index("inspectionId")]
)
data class PhotoEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val hiveId: Long,
    val inspectionId: Long? = null,
    val relativeFilePath: String,
    val thumbnailPath: String,
    val categoryTag: PhotoCategory = PhotoCategory.GENERAL,
    val caption: String? = null,
    val capturedAt: Long = System.currentTimeMillis(),
    val fileSizeBytes: Long = 0L
)

@Entity(
    tableName = "scheduled_tasks",
    foreignKeys = [
        ForeignKey(
            entity = ApiaryEntity::class,
            parentColumns = ["id"],
            childColumns = ["apiaryId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = HiveEntity::class,
            parentColumns = ["id"],
            childColumns = ["hiveId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = TreatmentEntity::class,
            parentColumns = ["id"],
            childColumns = ["treatmentId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("apiaryId"), Index("hiveId"), Index("treatmentId"), Index("dueAt")]
)
data class ScheduledTaskEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val apiaryId: Long? = null,
    val hiveId: Long? = null,
    val treatmentId: Long? = null,
    val title: String,
    val taskType: TaskType = TaskType.SCHEDULED_INSPECTION,
    val dueAt: Long,
    val isCompleted: Boolean = false,
    val completedAt: Long? = null,
    val notificationId: Int = (System.currentTimeMillis() % Int.MAX_VALUE).toInt(),
    val notes: String? = null
)

class ApicultureTypeConverters {
    @TypeConverter fun fromSunExposure(v: SunExposure): String = v.name
    @TypeConverter fun toSunExposure(v: String): SunExposure = SunExposure.valueOf(v)

    @TypeConverter fun fromWindExposure(v: WindExposure): String = v.name
    @TypeConverter fun toWindExposure(v: String): WindExposure = WindExposure.valueOf(v)

    @TypeConverter fun fromHiveType(v: HiveType): String = v.name
    @TypeConverter fun toHiveType(v: String): HiveType = HiveType.valueOf(v)

    @TypeConverter fun fromColonyOrigin(v: ColonyOrigin): String = v.name
    @TypeConverter fun toColonyOrigin(v: String): ColonyOrigin = ColonyOrigin.valueOf(v)

    @TypeConverter fun fromColonyStatus(v: ColonyStatus): String = v.name
    @TypeConverter fun toColonyStatus(v: String): ColonyStatus = ColonyStatus.valueOf(v)

    @TypeConverter fun fromDeadoutCause(v: DeadoutCause?): String? = v?.name
    @TypeConverter fun toDeadoutCause(v: String?): DeadoutCause? = v?.let { DeadoutCause.valueOf(it) }

    @TypeConverter fun fromBottomBoardType(v: BottomBoardType): String = v.name
    @TypeConverter fun toBottomBoardType(v: String): BottomBoardType = BottomBoardType.valueOf(v)

    @TypeConverter fun fromQueenMarkingColor(v: QueenMarkingColor?): String? = v?.name
    @TypeConverter fun toQueenMarkingColor(v: String?): QueenMarkingColor? = v?.let { QueenMarkingColor.valueOf(it) }

    @TypeConverter fun fromQueenOrigin(v: QueenOrigin): String = v.name
    @TypeConverter fun toQueenOrigin(v: String): QueenOrigin = QueenOrigin.valueOf(v)

    @TypeConverter fun fromBroodPattern(v: BroodPattern?): String? = v?.name
    @TypeConverter fun toBroodPattern(v: String?): BroodPattern? = v?.let { BroodPattern.valueOf(it) }

    @TypeConverter fun fromDroneBroodStatus(v: DroneBroodStatus?): String? = v?.name
    @TypeConverter fun toDroneBroodStatus(v: String?): DroneBroodStatus? = v?.let { DroneBroodStatus.valueOf(it) }

    @TypeConverter fun fromFoodStoreLevel(v: FoodStoreLevel?): String? = v?.name
    @TypeConverter fun toFoodStoreLevel(v: String?): FoodStoreLevel? = v?.let { FoodStoreLevel.valueOf(it) }

    @TypeConverter fun fromTemperament(v: Temperament?): String? = v?.name
    @TypeConverter fun toTemperament(v: String?): Temperament? = v?.let { Temperament.valueOf(it) }

    @TypeConverter fun fromWeatherCondition(v: WeatherCondition?): String? = v?.name
    @TypeConverter fun toWeatherCondition(v: String?): WeatherCondition? = v?.let { WeatherCondition.valueOf(it) }

    @TypeConverter fun fromVarroaMethod(v: VarroaMethod): String = v.name
    @TypeConverter fun toVarroaMethod(v: String): VarroaMethod = VarroaMethod.valueOf(v)

    @TypeConverter fun fromVarroaSeverity(v: VarroaSeverity): String = v.name
    @TypeConverter fun toVarroaSeverity(v: String): VarroaSeverity = VarroaSeverity.valueOf(v)

    @TypeConverter fun fromTreatmentTarget(v: TreatmentTarget): String = v.name
    @TypeConverter fun toTreatmentTarget(v: String): TreatmentTarget = TreatmentTarget.valueOf(v)

    @TypeConverter fun fromTreatmentStatus(v: TreatmentStatus): String = v.name
    @TypeConverter fun toTreatmentStatus(v: String): TreatmentStatus = TreatmentStatus.valueOf(v)

    @TypeConverter fun fromFeedType(v: FeedType): String = v.name
    @TypeConverter fun toFeedType(v: String): FeedType = FeedType.valueOf(v)

    @TypeConverter fun fromFeedUnit(v: FeedUnit): String = v.name
    @TypeConverter fun toFeedUnit(v: String): FeedUnit = FeedUnit.valueOf(v)

    @TypeConverter fun fromFeederType(v: FeederType?): String? = v?.name
    @TypeConverter fun toFeederType(v: String?): FeederType? = v?.let { FeederType.valueOf(it) }

    @TypeConverter fun fromPhotoCategory(v: PhotoCategory): String = v.name
    @TypeConverter fun toPhotoCategory(v: String): PhotoCategory = PhotoCategory.valueOf(v)

    @TypeConverter fun fromTaskType(v: TaskType): String = v.name
    @TypeConverter fun toTaskType(v: String): TaskType = TaskType.valueOf(v)
}
