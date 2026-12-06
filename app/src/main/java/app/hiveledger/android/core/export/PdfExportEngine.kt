package app.hiveledger.android.core.export

import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import app.hiveledger.android.core.media.MediaStorageManager
import app.hiveledger.android.data.model.ColonyStatus
import app.hiveledger.android.data.model.UnitSystem
import app.hiveledger.android.data.repository.DatabaseSnapshot
import app.hiveledger.android.domain.ApicultureCalculators
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.OutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class PdfReportType(val title: String) {
    APIARY_DOSSIER("Complete Apiary Dossier"),
    SINGLE_HIVE_HISTORY("Single Hive History Report"),
    COMPLIANCE_LOG("Treatment & Harvest Compliance Report")
}

data class PdfExportOptions(
    val reportType: PdfReportType,
    val apiaryId: Long? = null,
    val hiveId: Long? = null,
    val startMillis: Long? = null,
    val endMillis: Long? = null,
    val includePhotoThumbnails: Boolean = true,
    val unitSystem: UnitSystem = UnitSystem.METRIC
)

class PdfExportEngine(private val mediaStorage: MediaStorageManager) {

    private val pageWidth = 595 // A4 points
    private val pageHeight = 842
    private val margin = 36f
    private val contentWidth = pageWidth - margin * 2

    private val dateFmt: SimpleDateFormat
        get() = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    private val dateTimeFmt: SimpleDateFormat
        get() = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US)

    private class PaginatedPdfCanvas(
        private val doc: PdfDocument,
        private val pageWidth: Int,
        private val pageHeight: Int,
        private val margin: Float
    ) {
        var pageNumber = 0
        private var currentPage: PdfDocument.Page? = null
        lateinit var canvas: Canvas
        var y = margin

        val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(100, 116, 139)
            textSize = 8.5f
        }

        init {
            startNewPage()
        }

        fun startNewPage() {
            finishCurrentPage()
            pageNumber++
            val info = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create()
            val page = doc.startPage(info)
            currentPage = page
            canvas = page.canvas
            y = margin
        }

        fun ensureSpace(neededHeight: Float) {
            if (y + neededHeight > pageHeight - margin - 20f) {
                startNewPage()
            }
        }

        fun finishCurrentPage() {
            currentPage?.let { page ->
                page.canvas.drawText(
                    "HiveLedger • Offline Apiary Record • Page $pageNumber",
                    margin,
                    pageHeight - 16f,
                    footerPaint
                )
                doc.finishPage(page)
            }
            currentPage = null
        }
    }

    suspend fun generatePdf(
        snapshot: DatabaseSnapshot,
        options: PdfExportOptions,
        outputStream: OutputStream
    ) = withContext(Dispatchers.IO) {
        val doc = PdfDocument()
        var ctx: PaginatedPdfCanvas? = null
        try {
            ctx = PaginatedPdfCanvas(doc, pageWidth, pageHeight, margin)

            val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.rgb(17, 17, 17)
                textSize = 20f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.rgb(71, 85, 105)
                textSize = 10f
            }
            val sectionPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.rgb(180, 83, 9)
                textSize = 13f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.rgb(17, 17, 17)
                textSize = 9.5f
            }
            val boldBodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.rgb(17, 17, 17)
                textSize = 9.5f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            val rulePaint = Paint().apply {
                color = Color.rgb(217, 119, 6)
                strokeWidth = 1.5f
            }
            val boxFillPaint = Paint().apply {
                color = Color.rgb(246, 244, 239)
                style = Paint.Style.FILL
            }
            val boxStrokePaint = Paint().apply {
                color = Color.rgb(203, 213, 225)
                style = Paint.Style.STROKE
                strokeWidth = 1f
            }

            fun inRange(ts: Long): Boolean {
                val after = options.startMillis == null || ts >= options.startMillis
                val before = options.endMillis == null || ts <= options.endMillis
                return after && before
            }

            val scopedApiaries = when {
                options.hiveId != null -> {
                    val h = snapshot.hives.firstOrNull { it.id == options.hiveId }
                    snapshot.apiaries.filter { it.id == h?.apiaryId }
                }
                options.apiaryId != null -> snapshot.apiaries.filter { it.id == options.apiaryId }
                else -> snapshot.apiaries
            }
            val apiaryMap = scopedApiaries.associateBy { it.id }

            val scopedHives = when {
                options.hiveId != null -> snapshot.hives.filter { it.id == options.hiveId }
                else -> snapshot.hives.filter { apiaryMap.containsKey(it.apiaryId) }
            }
            val hiveIds = scopedHives.map { it.id }.toSet()
            val hiveMap = scopedHives.associateBy { it.id }

            val inspections = snapshot.inspections.filter { hiveIds.contains(it.hiveId) && inRange(it.inspectedAt) }
            val varroaCounts = snapshot.varroaCounts.filter { hiveIds.contains(it.hiveId) && inRange(it.measuredAt) }
            val treatments = snapshot.treatments.filter { hiveIds.contains(it.hiveId) && inRange(it.startedAt) }
            val harvests = snapshot.harvests.filter { hiveIds.contains(it.hiveId) && inRange(it.harvestedAt) }

            // Cover header
            ctx.canvas.drawText("HIVELEDGER • ${options.reportType.title.uppercase(Locale.US)}", margin, ctx.y + 18f, titlePaint)
            ctx.y += 28f
            val scopeDesc = when {
                options.hiveId != null -> "Hive: ${scopedHives.firstOrNull()?.name ?: "Unknown"}"
                options.apiaryId != null -> {
                    val ap = scopedApiaries.firstOrNull()
                    val gps = if (ap?.latitude != null && ap.longitude != null) {
                        " • GPS: ${ApicultureCalculators.formatCoordinates(ap.latitude, ap.longitude, ap.gpsAccuracyMeters)}"
                    } else ""
                    "Apiary: ${ap?.name ?: "All"}$gps"
                }
                else -> "Scope: All Apiaries (${scopedApiaries.size})"
            }
            ctx.canvas.drawText(scopeDesc, margin, ctx.y, subPaint)
            ctx.y += 14f
            val dateScope = if (options.startMillis != null || options.endMillis != null) {
                "Range: ${options.startMillis?.let { dateFmt.format(Date(it)) } ?: "Start"} to ${options.endMillis?.let { dateFmt.format(Date(it)) } ?: "Now"}"
            } else {
                "Range: All Time"
            }
            ctx.canvas.drawText("$dateScope • Exported: ${dateTimeFmt.format(Date())}", margin, ctx.y, subPaint)
            ctx.y += 10f
            ctx.canvas.drawLine(margin, ctx.y, pageWidth - margin, ctx.y, rulePaint)
            ctx.y += 16f

            // KPI Summary Box
            val totalHoneyGrams = harvests.sumOf { it.weightGrams.toDouble() }.toFloat()
            val activeCount = scopedHives.count { it.status == ColonyStatus.ACTIVE || it.status == ColonyStatus.WEAK || it.status == ColonyStatus.QUEENLESS }
            val deadoutCount = scopedHives.count { it.status == ColonyStatus.DEADOUT }
            val survival = ApicultureCalculators.calculateSurvivalRatePercent(activeCount, deadoutCount)

            ctx.ensureSpace(56f)
            ctx.canvas.drawRect(margin, ctx.y, pageWidth - margin, ctx.y + 46f, boxFillPaint)
            ctx.canvas.drawRect(margin, ctx.y, pageWidth - margin, ctx.y + 46f, boxStrokePaint)
            val colW = contentWidth / 4f
            val kpis = listOf(
                "HIVES" to "${scopedHives.size} ($activeCount active)",
                "HONEY HARVESTED" to ApicultureCalculators.formatWeight(totalHoneyGrams, options.unitSystem),
                "SURVIVAL RATE" to (survival?.let { String.format(Locale.US, "%.0f%%", it) } ?: "N/A"),
                "LOGS INCLUDED" to "${inspections.size} insp / ${treatments.size} trt"
            )
            kpis.forEachIndexed { idx, (label, value) ->
                val x = margin + 10f + idx * colW
                ctx.canvas.drawText(label, x, ctx.y + 16f, subPaint)
                ctx.canvas.drawText(value, x, ctx.y + 33f, boldBodyPaint)
            }
            ctx.y += 62f

            fun drawSectionHeader(title: String) {
                ctx.ensureSpace(32f)
                ctx.canvas.drawText(title, margin, ctx.y, sectionPaint)
                ctx.y += 6f
                ctx.canvas.drawLine(margin, ctx.y, pageWidth - margin, ctx.y, boxStrokePaint)
                ctx.y += 14f
            }

            fun drawWrappedText(text: String, paint: Paint, xOffset: Float = 0f, lineHeight: Float = 13f) {
                val maxW = contentWidth - xOffset
                val words = text.split(" ")
                var line = ""
                for (word in words) {
                    val candidate = if (line.isEmpty()) word else "$line $word"
                    if (paint.measureText(candidate) > maxW && line.isNotEmpty()) {
                        ctx.ensureSpace(lineHeight)
                        ctx.canvas.drawText(line, margin + xOffset, ctx.y, paint)
                        ctx.y += lineHeight
                        line = word
                    } else {
                        line = candidate
                    }
                }
                if (line.isNotEmpty()) {
                    ctx.ensureSpace(lineHeight)
                    ctx.canvas.drawText(line, margin + xOffset, ctx.y, paint)
                    ctx.y += lineHeight
                }
            }

            // Section 1: Hive Roster (for Apiary Dossier & Single Hive)
            if (options.reportType != PdfReportType.COMPLIANCE_LOG) {
                drawSectionHeader("1. HIVE ROSTER & QUEEN PROFILES")
                scopedHives.forEach { hive ->
                    ctx.ensureSpace(26f)
                    val q = snapshot.queens.firstOrNull { it.hiveId == hive.id && it.isCurrent }
                    val qText = q?.let {
                        "Queen: ${it.year ?: "?"} ${it.markingColor?.label ?: "Unmarked"} (${it.race ?: it.origin.label})"
                    } ?: "Queen: Not recorded"
                    val config = "${hive.deepBoxes}D/${hive.mediumBoxes}M/${hive.shallowSupers}S"
                    ctx.canvas.drawText("${hive.name}  [${hive.status.label}]  •  ${hive.hiveType.label}  •  $config", margin, ctx.y, boldBodyPaint)
                    ctx.y += 12f
                    ctx.canvas.drawText("    $qText  •  Origin: ${hive.origin.label}", margin, ctx.y, bodyPaint)
                    ctx.y += 15f
                }
                ctx.y += 6f
            }

            // Section 2: Inspection Logs (for Apiary Dossier & Single Hive)
            if (options.reportType != PdfReportType.COMPLIANCE_LOG) {
                drawSectionHeader("2. CHRONOLOGICAL INSPECTION LOGS (${inspections.size})")
                if (inspections.isEmpty()) {
                    drawWrappedText("No completed inspections recorded in this period.", subPaint)
                    ctx.y += 8f
                } else {
                    inspections.forEach { insp ->
                        ctx.ensureSpace(44f)
                        val hiveName = hiveMap[insp.hiveId]?.name ?: "Hive #${insp.hiveId}"
                        val header = "${dateTimeFmt.format(Date(insp.inspectedAt))}  •  $hiveName  •  Strength: ${insp.colonyStrength ?: "-"}/5"
                        ctx.canvas.drawText(header, margin, ctx.y, boldBodyPaint)
                        ctx.y += 12f

                        val queenBadges = buildList {
                            if (insp.queenSeen) add("Queen Seen")
                            if (insp.eggsSeen) add("Eggs")
                            if (insp.larvaeSeen) add("Larvae")
                            if (insp.cappedBroodSeen) add("Capped Brood")
                            if (insp.swarmCellsSeen) add("SWARM CELLS")
                            if (insp.queenlessSuspected) add("QUEENLESS SUSPECT")
                        }.joinToString(", ").ifEmpty { "No queen flags" }

                        val detail = "Queen/Brood: $queenBadges | Brood Frames: ${insp.broodFrames ?: "-"} (${insp.broodPattern?.label ?: "-"}) | Honey: ${insp.honeyStores?.label ?: "-"} | Pollen: ${insp.pollenStores?.label ?: "-"} | Temper: ${insp.temperament?.label ?: "-"}"
                        drawWrappedText(detail, bodyPaint, xOffset = 8f, lineHeight = 12f)

                        val flags = insp.parsedHealthFlags()
                        if (flags.isNotEmpty()) {
                            drawWrappedText("Health Flags: ${flags.joinToString(", ") { it.label }}", bodyPaint, xOffset = 8f, lineHeight = 12f)
                        }
                        if (!insp.notes.isNullOrBlank()) {
                            drawWrappedText("Notes: ${insp.notes}", subPaint, xOffset = 8f, lineHeight = 12f)
                        }

                        if (options.includePhotoThumbnails) {
                            val inspPhotos = snapshot.photos.filter { it.inspectionId == insp.id }.take(4)
                            if (inspPhotos.isNotEmpty()) {
                                ctx.ensureSpace(64f)
                                var px = margin + 8f
                                inspPhotos.forEach { photo ->
                                    val thumbFile = mediaStorage.resolveFile(photo.thumbnailPath)
                                    if (thumbFile.exists()) {
                                        val bmp = BitmapFactory.decodeFile(thumbFile.absolutePath)
                                        if (bmp != null) {
                                            val dst = Rect(px.toInt(), ctx.y.toInt(), (px + 54f).toInt(), (ctx.y + 54f).toInt())
                                            ctx.canvas.drawBitmap(bmp, null, dst, null)
                                            bmp.recycle()
                                            px += 60f
                                        }
                                    }
                                }
                                ctx.y += 60f
                            }
                        }
                        ctx.y += 6f
                    }
                }
            }

            // Section 3: Varroa & Treatment Compliance Table
            val trtTitle = if (options.reportType == PdfReportType.COMPLIANCE_LOG) {
                "1. VARROA MONITORING & TREATMENT COMPLIANCE"
            } else {
                "3. VARROA MONITORING & TREATMENT COMPLIANCE"
            }
            drawSectionHeader(trtTitle)
            if (varroaCounts.isEmpty() && treatments.isEmpty()) {
                drawWrappedText("No Varroa counts or treatments recorded in this period.", subPaint)
            } else {
                varroaCounts.forEach { v ->
                    val hiveName = hiveMap[v.hiveId]?.name ?: "Hive #${v.hiveId}"
                    val metric = when {
                        v.calculatedPercent != null -> String.format(Locale.US, "%.2f%%", v.calculatedPercent)
                        v.calculatedDailyDrop != null -> String.format(Locale.US, "%.1f/24h", v.calculatedDailyDrop)
                        else -> "${v.mitesCounted} mites"
                    }
                    drawWrappedText(
                        "[VARROA] ${dateFmt.format(Date(v.measuredAt))} • $hiveName • ${v.method.label}: $metric (${v.severityLevel.label})",
                        bodyPaint,
                        lineHeight = 12.5f
                    )
                }
                treatments.forEach { t ->
                    val hiveName = hiveMap[t.hiveId]?.name ?: "Hive #${t.hiveId}"
                    val supers = if (t.supersAllowed) "Supers Allowed" else "SUPERS OFF"
                    val removal = t.plannedRemovalAt?.let { " • Removal: ${dateFmt.format(Date(it))}" } ?: ""
                    drawWrappedText(
                        "[TREATMENT] ${dateFmt.format(Date(t.startedAt))} • $hiveName • ${t.productName} (${t.dosage ?: "-"}) • ${t.status.label} • $supers$removal",
                        boldBodyPaint,
                        lineHeight = 12.5f
                    )
                }
            }
            ctx.y += 10f

            // Section 4: Honey Harvest Ledger
            val harTitle = if (options.reportType == PdfReportType.COMPLIANCE_LOG) {
                "2. HONEY HARVEST LEDGER"
            } else {
                "4. HONEY HARVEST LEDGER"
            }
            drawSectionHeader(harTitle)
            if (harvests.isEmpty()) {
                drawWrappedText("No honey harvests recorded in this period.", subPaint)
            } else {
                harvests.forEach { h ->
                    val hiveName = hiveMap[h.hiveId]?.name ?: "Hive #${h.hiveId}"
                    val moisture = h.moisturePercent?.let { " • ${String.format(Locale.US, "%.1f", it)}% moisture" } ?: ""
                    val floral = h.floralSource?.let { " • $it" } ?: ""
                    val batch = h.batchCode?.let { " • Lot $it" } ?: ""
                    drawWrappedText(
                        "${dateFmt.format(Date(h.harvestedAt))} • $hiveName • ${ApicultureCalculators.formatWeight(h.weightGrams, options.unitSystem)}$floral$moisture$batch",
                        bodyPaint,
                        lineHeight = 12.5f
                    )
                }
                ctx.y += 6f
                ctx.ensureSpace(20f)
                ctx.canvas.drawText(
                    "GRAND TOTAL HARVESTED: ${ApicultureCalculators.formatWeight(totalHoneyGrams, options.unitSystem)}",
                    margin,
                    ctx.y,
                    boldBodyPaint
                )
            }

            ctx.finishCurrentPage()
            doc.writeTo(outputStream)
            outputStream.flush()
        } finally {
            runCatching { ctx?.finishCurrentPage() }
            runCatching { doc.close() }
        }
    }
}
