package app.hiveledger.android.core.export

import app.hiveledger.android.data.model.UnitSystem
import app.hiveledger.android.data.repository.DatabaseSnapshot
import app.hiveledger.android.domain.ApicultureCalculators
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.OutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

data class ExportFilter(
    val apiaryId: Long? = null,
    val startMillis: Long? = null,
    val endMillis: Long? = null,
    val includeUtf8Bom: Boolean = true,
    val unitSystem: UnitSystem = UnitSystem.METRIC
)

object CsvWriter {
    private const val UTF8_BOM = "\uFEFF"

    fun escapeCell(value: Any?): String {
        val raw = value?.toString() ?: ""
        val needsQuotes = raw.contains(',') || raw.contains('"') || raw.contains('\n') || raw.contains('\r')
        return if (needsQuotes) {
            "\"${raw.replace("\"", "\"\"")}\""
        } else {
            raw
        }
    }

    fun formatCsv(headers: List<String>, rows: List<List<Any?>>, includeBom: Boolean = true): String {
        val sb = StringBuilder()
        if (includeBom) sb.append(UTF8_BOM)
        sb.append(headers.joinToString(",") { escapeCell(it) }).append("\r\n")
        for (row in rows) {
            sb.append(row.joinToString(",") { escapeCell(it) }).append("\r\n")
        }
        return sb.toString()
    }
}

class CsvExportEngine {

    private fun fmtDate(millis: Long?): String =
        millis?.let { SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US).format(Date(it)) } ?: ""

    private fun inRange(ts: Long, filter: ExportFilter): Boolean {
        val afterStart = filter.startMillis == null || ts >= filter.startMillis
        val beforeEnd = filter.endMillis == null || ts <= filter.endMillis
        return afterStart && beforeEnd
    }

    suspend fun writeCombinedSummaryCsv(
        snapshot: DatabaseSnapshot,
        filter: ExportFilter,
        outputStream: OutputStream
    ) = withContext(Dispatchers.IO) {
        val apiaries = snapshot.apiaries.filter { filter.apiaryId == null || it.id == filter.apiaryId }
        val apiaryMap = apiaries.associateBy { it.id }
        val hives = snapshot.hives.filter { apiaryMap.containsKey(it.apiaryId) }
        val hiveIds = hives.map { it.id }.toSet()

        val headers = listOf(
            "Apiary", "Hive", "Status", "Hive Type", "Queen Year", "Queen Color",
            "Inspections", "Latest Strength (1-5)", "Latest Varroa",
            "Active Treatments", "Total Harvest (${ApicultureCalculators.displayWeightUnit(filter.unitSystem)})",
            "Feedings Count"
        )

        val rows = hives.map { hive ->
            val apiaryName = apiaryMap[hive.apiaryId]?.name ?: ""
            val currentQueen = snapshot.queens.firstOrNull { it.hiveId == hive.id && it.isCurrent }
            val hiveInspections = snapshot.inspections.filter { it.hiveId == hive.id && inRange(it.inspectedAt, filter) }
            val hiveVarroa = snapshot.varroaCounts.filter { it.hiveId == hive.id && inRange(it.measuredAt, filter) }
            val hiveTreatments = snapshot.treatments.filter { it.hiveId == hive.id && inRange(it.startedAt, filter) }
            val hiveHarvests = snapshot.harvests.filter { it.hiveId == hive.id && inRange(it.harvestedAt, filter) }
            val hiveFeedings = snapshot.feedings.filter { it.hiveId == hive.id && inRange(it.fedAt, filter) }

            val latestStrength = hiveInspections.firstOrNull { it.colonyStrength != null }?.colonyStrength?.toString() ?: ""
            val latestVarroa = hiveVarroa.firstOrNull()?.let { v ->
                when {
                    v.calculatedPercent != null -> String.format(Locale.US, "%.2f%%", v.calculatedPercent)
                    v.calculatedDailyDrop != null -> String.format(Locale.US, "%.1f/24h", v.calculatedDailyDrop)
                    else -> "${v.mitesCounted} mites"
                }
            } ?: ""
            val activeTreatments = hiveTreatments.count { it.requiresHoneySuperWarning() }
            val totalGrams = hiveHarvests.sumOf { it.weightGrams.toDouble() }.toFloat()
            val harvestVal = String.format(
                Locale.US,
                "%.2f",
                ApicultureCalculators.weightToDisplayValue(totalGrams, filter.unitSystem)
            )

            listOf(
                apiaryName,
                hive.name,
                hive.status.label,
                hive.hiveType.label,
                currentQueen?.year ?: "",
                currentQueen?.markingColor?.label ?: "",
                hiveInspections.size,
                latestStrength,
                latestVarroa,
                activeTreatments,
                harvestVal,
                hiveFeedings.size
            )
        }

        val csv = CsvWriter.formatCsv(headers, rows, filter.includeUtf8Bom)
        outputStream.write(csv.toByteArray(Charsets.UTF_8))
        outputStream.flush()
    }

    suspend fun writeRelationalCsvZipBundle(
        snapshot: DatabaseSnapshot,
        filter: ExportFilter,
        outputStream: OutputStream
    ) = withContext(Dispatchers.IO) {
        val apiaries = snapshot.apiaries.filter { filter.apiaryId == null || it.id == filter.apiaryId }
        val apiaryIds = apiaries.map { it.id }.toSet()
        val hives = snapshot.hives.filter { apiaryIds.contains(it.apiaryId) }
        val hiveIds = hives.map { it.id }.toSet()

        val files = linkedMapOf<String, String>()

        files["apiaries.csv"] = CsvWriter.formatCsv(
            headers = listOf("id", "name", "description", "latitude", "longitude", "altitude_m", "gps_accuracy_m", "sun_exposure", "wind_exposure", "is_archived", "created_at"),
            rows = apiaries.map {
                listOf(it.id, it.name, it.description, it.latitude, it.longitude, it.altitudeMeters, it.gpsAccuracyMeters, it.sunExposure.name, it.windExposure.name, it.isArchived, fmtDate(it.createdAt))
            },
            includeBom = filter.includeUtf8Bom
        )

        files["hives.csv"] = CsvWriter.formatCsv(
            headers = listOf("id", "apiary_id", "name", "color_hex", "hive_type", "origin", "parent_hive_id", "status", "deadout_cause", "deep_boxes", "medium_boxes", "shallow_supers", "queen_excluder", "bottom_board", "established_at", "notes"),
            rows = hives.map {
                listOf(it.id, it.apiaryId, it.name, it.colorTagHex, it.hiveType.name, it.origin.name, it.parentHiveId, it.status.name, it.deadoutCause?.name, it.deepBoxes, it.mediumBoxes, it.shallowSupers, it.hasQueenExcluder, it.bottomBoardType.name, fmtDate(it.establishedAt), it.notes)
            },
            includeBom = filter.includeUtf8Bom
        )

        files["queens.csv"] = CsvWriter.formatCsv(
            headers = listOf("id", "hive_id", "year", "is_marked", "marking_color", "is_clipped", "race", "origin", "introduced_at", "removed_at", "is_current", "notes"),
            rows = snapshot.queens.filter { hiveIds.contains(it.hiveId) }.map {
                listOf(it.id, it.hiveId, it.year, it.isMarked, it.markingColor?.name, it.isClipped, it.race, it.origin.name, fmtDate(it.introducedAt), fmtDate(it.removedAt), it.isCurrent, it.notes)
            },
            includeBom = filter.includeUtf8Bom
        )

        files["inspections.csv"] = CsvWriter.formatCsv(
            headers = listOf("id", "hive_id", "inspected_at", "queen_seen", "eggs_seen", "larvae_seen", "capped_brood", "queen_cups", "swarm_cells", "supersedure_cells", "queenless_suspected", "brood_frames", "brood_pattern", "drone_brood", "honey_stores", "pollen_stores", "colony_strength", "frames_of_bees", "temperament", "health_flags", "weather", "ambient_temp_c", "box_config", "quick_tags", "notes"),
            rows = snapshot.inspections.filter { hiveIds.contains(it.hiveId) && inRange(it.inspectedAt, filter) }.map {
                listOf(it.id, it.hiveId, fmtDate(it.inspectedAt), it.queenSeen, it.eggsSeen, it.larvaeSeen, it.cappedBroodSeen, it.queenCupsSeen, it.swarmCellsSeen, it.supersedureCellsSeen, it.queenlessSuspected, it.broodFrames, it.broodPattern?.name, it.droneBrood?.name, it.honeyStores?.name, it.pollenStores?.name, it.colonyStrength, it.framesOfBees, it.temperament?.name, it.healthFlagsCsv, it.weatherCondition?.name, it.ambientTempC, it.boxConfigSnapshot, it.quickTagsJson, it.notes)
            },
            includeBom = filter.includeUtf8Bom
        )

        files["varroa_counts.csv"] = CsvWriter.formatCsv(
            headers = listOf("id", "hive_id", "inspection_id", "measured_at", "method", "mites_counted", "sample_size_bees", "duration_hours", "calculated_percent", "calculated_daily_drop", "severity", "notes"),
            rows = snapshot.varroaCounts.filter { hiveIds.contains(it.hiveId) && inRange(it.measuredAt, filter) }.map {
                listOf(it.id, it.hiveId, it.inspectionId, fmtDate(it.measuredAt), it.method.name, it.mitesCounted, it.sampleSizeBees, it.durationHours, it.calculatedPercent, it.calculatedDailyDrop, it.severityLevel.name, it.notes)
            },
            includeBom = filter.includeUtf8Bom
        )

        files["treatments.csv"] = CsvWriter.formatCsv(
            headers = listOf("id", "hive_id", "bulk_group_id", "target_condition", "product_name", "dosage", "started_at", "planned_removal_at", "actual_removed_at", "supers_allowed", "withdrawal_ends_at", "status", "notes"),
            rows = snapshot.treatments.filter { hiveIds.contains(it.hiveId) && inRange(it.startedAt, filter) }.map {
                listOf(it.id, it.hiveId, it.bulkGroupId, it.targetCondition.name, it.productName, it.dosage, fmtDate(it.startedAt), fmtDate(it.plannedRemovalAt), fmtDate(it.actualRemovedAt), it.supersAllowed, fmtDate(it.withdrawalEndsAt), it.status.name, it.notes)
            },
            includeBom = filter.includeUtf8Bom
        )

        files["feedings.csv"] = CsvWriter.formatCsv(
            headers = listOf("id", "hive_id", "bulk_group_id", "fed_at", "feed_type", "quantity_normalized", "display_unit", "feeder_type", "notes"),
            rows = snapshot.feedings.filter { hiveIds.contains(it.hiveId) && inRange(it.fedAt, filter) }.map {
                listOf(it.id, it.hiveId, it.bulkGroupId, fmtDate(it.fedAt), it.feedType.name, it.quantityNormalized, it.displayUnit.name, it.feederType?.name, it.notes)
            },
            includeBom = filter.includeUtf8Bom
        )

        files["harvests.csv"] = CsvWriter.formatCsv(
            headers = listOf("id", "hive_id", "harvested_at", "weight_grams", "display_weight", "supers_pulled", "frames_extracted", "moisture_percent", "floral_source", "batch_code", "notes"),
            rows = snapshot.harvests.filter { hiveIds.contains(it.hiveId) && inRange(it.harvestedAt, filter) }.map {
                listOf(it.id, it.hiveId, fmtDate(it.harvestedAt), it.weightGrams, ApicultureCalculators.formatWeight(it.weightGrams, filter.unitSystem), it.supersPulled, it.framesExtracted, it.moisturePercent, it.floralSource, it.batchCode, it.notes)
            },
            includeBom = filter.includeUtf8Bom
        )

        ZipOutputStream(outputStream).use { zos ->
            files.forEach { (fileName, content) ->
                zos.putNextEntry(ZipEntry(fileName))
                zos.write(content.toByteArray(Charsets.UTF_8))
                zos.closeEntry()
            }
        }
    }
}
