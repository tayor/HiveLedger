package app.hiveledger.android.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.hiveledger.android.data.local.HarvestEntity
import app.hiveledger.android.data.local.HiveEntity
import app.hiveledger.android.data.local.InspectionEntity
import app.hiveledger.android.data.local.TreatmentEntity
import app.hiveledger.android.data.local.VarroaCountEntity
import app.hiveledger.android.data.model.ColonyStatus
import app.hiveledger.android.data.model.HiveColorPalette
import app.hiveledger.android.data.model.Temperament
import app.hiveledger.android.domain.ApicultureCalculators
import app.hiveledger.android.ui.components.EmptyStateCard
import app.hiveledger.android.ui.components.FieldSectionHeader
import app.hiveledger.android.ui.components.StatusBadge
import app.hiveledger.android.ui.components.gloveGutter
import app.hiveledger.android.ui.theme.LocalHiveColors
import app.hiveledger.android.ui.theme.SpaceGroteskFamily
import app.hiveledger.android.ui.viewmodel.HiveLedgerUiState
import java.util.Locale

private enum class HiveSortColumn(val label: String) {
    HONEY("Honey"),
    STRENGTH("Strength"),
    VARROA("Varroa"),
    INSPECTIONS("Checks")
}

private data class HiveSeasonRow(
    val hive: HiveEntity,
    val honeyGrams: Float,
    val avgStrength: Float?,
    val peakStrength: Int?,
    val peakVarroaPct: Float?,
    val latestVarroaPct: Float?,
    val inspectionCount: Int,
    val calmPercent: Int?
)

@Composable
fun InsightsScreen(
    uiState: HiveLedgerUiState,
    modifier: Modifier = Modifier
) {
    val hiveColors = LocalHiveColors.current
    val gutter = gloveGutter()
    val startMonth = uiState.preferences.seasonStartMonth
    val unitSystem = uiState.preferences.unitSystem
    val now = System.currentTimeMillis()
    val currentSeasonYear = ApicultureCalculators.getSeasonYearForTimestamp(now, startMonth)

    val availableSeasons = remember(uiState.inspections, uiState.harvests, currentSeasonYear, startMonth) {
        val years = mutableSetOf(currentSeasonYear, currentSeasonYear - 1, currentSeasonYear - 2)
        uiState.inspections.forEach { years.add(ApicultureCalculators.getSeasonYearForTimestamp(it.inspectedAt, startMonth)) }
        uiState.harvests.forEach { years.add(ApicultureCalculators.getSeasonYearForTimestamp(it.harvestedAt, startMonth)) }
        years.sortedDescending()
    }

    var selectedSeasonYear by remember(currentSeasonYear) { mutableIntStateOf(currentSeasonYear) }
    var selectedApiaryId by remember { mutableStateOf<Long?>(null) }
    var sortBy by remember { mutableStateOf(HiveSortColumn.HONEY) }
    var selectedHiveId by remember(uiState.hives) { mutableStateOf(uiState.hives.firstOrNull()?.id) }

    val seasonRange = remember(selectedSeasonYear, startMonth) {
        ApicultureCalculators.getSeasonRange(selectedSeasonYear, startMonth)
    }
    val prevSeasonRange = remember(selectedSeasonYear, startMonth) {
        ApicultureCalculators.getSeasonRange(selectedSeasonYear - 1, startMonth)
    }

    val scopedHives = remember(uiState.hives, selectedApiaryId) {
        uiState.hives.filter { selectedApiaryId == null || it.apiaryId == selectedApiaryId }
    }
    val scopedHiveIds = remember(scopedHives) { scopedHives.map { it.id }.toSet() }

    if (selectedHiveId != null && !scopedHiveIds.contains(selectedHiveId)) {
        selectedHiveId = scopedHives.firstOrNull()?.id
    }

    // KPI Calculations
    val seasonHarvests = uiState.harvests.filter { scopedHiveIds.contains(it.hiveId) && it.harvestedAt in seasonRange.startMillis..seasonRange.endMillis }
    val prevHarvests = uiState.harvests.filter { scopedHiveIds.contains(it.hiveId) && it.harvestedAt in prevSeasonRange.startMillis..prevSeasonRange.endMillis }
    val totalHoneyGrams = seasonHarvests.sumOf { it.weightGrams.toDouble() }.toFloat()
    val prevHoneyGrams = prevHarvests.sumOf { it.weightGrams.toDouble() }.toFloat()
    val yoyDelta = ApicultureCalculators.calculateYoYDeltaPercent(totalHoneyGrams, prevHoneyGrams)

    val producingHiveIds = seasonHarvests.map { it.hiveId }.toSet()
    val avgPerProducingGrams = if (producingHiveIds.isNotEmpty()) totalHoneyGrams / producingHiveIds.size else 0f

    val activeColonies = scopedHives.count { it.status == ColonyStatus.ACTIVE || it.status == ColonyStatus.WEAK || it.status == ColonyStatus.QUEENLESS }
    val deadoutColonies = scopedHives.count { it.status == ColonyStatus.DEADOUT }
    val survivalPct = ApicultureCalculators.calculateSurvivalRatePercent(activeColonies, deadoutColonies)

    val sixtyDaysAgo = now - 60L * 24L * 60L * 60L * 1000L
    val activeHiveIds = scopedHives
        .filter { it.status == ColonyStatus.ACTIVE || it.status == ColonyStatus.WEAK || it.status == ColonyStatus.QUEENLESS }
        .map { it.id }.toSet()
    val testedRecently = uiState.varroaCounts
        .filter { activeHiveIds.contains(it.hiveId) && it.measuredAt >= sixtyDaysAgo }
        .map { it.hiveId }.toSet().size
    val varroaCompliancePct = if (activeHiveIds.isNotEmpty()) (testedRecently * 100) / activeHiveIds.size else null

    // Multi-hive comparison rows
    val comparisonRows = remember(scopedHives, uiState.harvests, uiState.inspections, uiState.varroaCounts, seasonRange, sortBy) {
        scopedHives.map { hive ->
            val hHarvest = uiState.harvests
                .filter { it.hiveId == hive.id && it.harvestedAt in seasonRange.startMillis..seasonRange.endMillis }
                .sumOf { it.weightGrams.toDouble() }.toFloat()
            val hInsp = uiState.inspections
                .filter { it.hiveId == hive.id && it.inspectedAt in seasonRange.startMillis..seasonRange.endMillis }
            val strengths = hInsp.mapNotNull { it.colonyStrength }
            val avgStr = if (strengths.isNotEmpty()) strengths.average().toFloat() else null
            val peakStr = strengths.maxOrNull()
            val temps = hInsp.mapNotNull { it.temperament }
            val calmPct = if (temps.isNotEmpty()) (temps.count { it == Temperament.CALM } * 100) / temps.size else null
            val hVar = uiState.varroaCounts
                .filter { it.hiveId == hive.id && it.measuredAt in seasonRange.startMillis..seasonRange.endMillis }
            val pctValues = hVar.mapNotNull { it.calculatedPercent }
            HiveSeasonRow(
                hive = hive,
                honeyGrams = hHarvest,
                avgStrength = avgStr,
                peakStrength = peakStr,
                peakVarroaPct = pctValues.maxOrNull(),
                latestVarroaPct = hVar.firstOrNull { it.calculatedPercent != null }?.calculatedPercent,
                inspectionCount = hInsp.size,
                calmPercent = calmPct
            )
        }.let { rows ->
            when (sortBy) {
                HiveSortColumn.HONEY -> rows.sortedByDescending { it.honeyGrams }
                HiveSortColumn.STRENGTH -> rows.sortedByDescending { it.avgStrength ?: -1f }
                HiveSortColumn.VARROA -> rows.sortedByDescending { it.peakVarroaPct ?: -1f }
                HiveSortColumn.INSPECTIONS -> rows.sortedByDescending { it.inspectionCount }
            }
        }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(gutter)
    ) {
        // Season Selector + Apiary Filter
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("SEASON (Start Month: $startMonth)", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    availableSeasons.forEach { yr ->
                        val range = ApicultureCalculators.getSeasonRange(yr, startMonth)
                        FilterChip(
                            selected = selectedSeasonYear == yr,
                            onClick = { selectedSeasonYear = yr },
                            label = { Text(range.label) }
                        )
                    }
                }
                if (uiState.apiaries.size > 1) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = selectedApiaryId == null,
                            onClick = { selectedApiaryId = null },
                            label = { Text("All Apiaries") }
                        )
                        uiState.apiaries.filter { !it.isArchived }.forEach { ap ->
                            FilterChip(
                                selected = selectedApiaryId == ap.id,
                                onClick = { selectedApiaryId = ap.id },
                                label = { Text(ap.name) }
                            )
                        }
                    }
                }
            }
        }

        if (scopedHives.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Filled.Analytics,
                    title = "No Analytics Data Yet",
                    message = "Add apiaries, hives, inspections, Varroa counts, and honey harvests to unlock offline multi-season performance charts."
                )
            }
        } else {
            // 1. Apiary Year-over-Year KPI Grid
            item { FieldSectionHeader(title = "Apiary KPIs • Season ${seasonRange.label}") }
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        KpiCard(
                            title = "TOTAL HONEY",
                            value = ApicultureCalculators.formatWeight(totalHoneyGrams, unitSystem),
                            badge = yoyDelta?.let {
                                val sign = if (it >= 0f) "+" else ""
                                "$sign${String.format(Locale.US, "%.0f%% YoY", it)}"
                            } ?: "No prior yr",
                            positive = (yoyDelta ?: 0f) >= 0f,
                            modifier = Modifier.weight(1f)
                        )
                        KpiCard(
                            title = "AVG / PRODUCING HIVE",
                            value = ApicultureCalculators.formatWeight(avgPerProducingGrams, unitSystem),
                            badge = "${producingHiveIds.size} producing",
                            positive = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        KpiCard(
                            title = "OVERWINTER SURVIVAL",
                            value = survivalPct?.let { String.format(Locale.US, "%.0f%%", it) } ?: "N/A",
                            badge = "$activeColonies alive • $deadoutColonies loss",
                            positive = (survivalPct ?: 100f) >= 80f,
                            modifier = Modifier.weight(1f)
                        )
                        KpiCard(
                            title = "VARROA 60d COMPLIANCE",
                            value = varroaCompliancePct?.let { "$it%" } ?: "N/A",
                            badge = "$testedRecently / ${activeHiveIds.size} tested",
                            positive = (varroaCompliancePct ?: 0) >= 75,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            // 2. Multi-Hive Ranked Honey Bar Chart & Sortable Comparison Table
            item {
                FieldSectionHeader(
                    title = "Hive Performance Ranking",
                    subtitle = "Compare colonies within Season ${seasonRange.label}"
                )
            }
            item {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    HiveSortColumn.entries.forEach { col ->
                        FilterChip(
                            selected = sortBy == col,
                            onClick = { sortBy = col },
                            label = { Text("Sort: ${col.label}") }
                        )
                    }
                }
            }
            item {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.5.dp, hiveColors.strongBorder)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        val maxHoney = comparisonRows.maxOfOrNull { it.honeyGrams }?.coerceAtLeast(1f) ?: 1f
                        comparisonRows.forEachIndexed { index, row ->
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "${index + 1}. ${row.hive.name}",
                                        style = MaterialTheme.typography.titleSmall,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Text(
                                        text = ApicultureCalculators.formatWeight(row.honeyGrams, unitSystem),
                                        style = MaterialTheme.typography.titleSmall.copy(fontFamily = SpaceGroteskFamily),
                                        color = hiveColors.success
                                    )
                                }
                                // Native horizontal bar
                                val fraction = (row.honeyGrams / maxHoney).coerceIn(0f, 1f)
                                val barColor = HiveColorPalette.parseColor(row.hive.colorTagHex)
                                val barTrackColor = MaterialTheme.colorScheme.surfaceVariant
                                Canvas(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(14.dp)
                                ) {
                                    drawRoundRect(
                                        color = barTrackColor,
                                        size = size,
                                        cornerRadius = CornerRadius(7.dp.toPx(), 7.dp.toPx())
                                    )
                                    if (fraction > 0f) {
                                        drawRoundRect(
                                            color = barColor,
                                            size = Size(size.width * fraction, size.height),
                                            cornerRadius = CornerRadius(7.dp.toPx(), 7.dp.toPx())
                                        )
                                    }
                                }
                                Text(
                                    text = "Str: ${row.avgStrength?.let { String.format(Locale.US, "%.1f", it) } ?: "-"} (pk ${row.peakStrength ?: "-"}) • " +
                                        "Mites: ${row.peakVarroaPct?.let { String.format(Locale.US, "%.1f%%", it) } ?: "-"} • " +
                                        "Checks: ${row.inspectionCount} • Calm: ${row.calmPercent?.let { "$it%" } ?: "-"}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (index < comparisonRows.lastIndex) {
                                HorizontalDivider(color = hiveColors.cardBorder)
                            }
                        }
                    }
                }
            }

            // 3. Select Hive for Deep Multi-Season & Health Trajectory Charts
            item {
                FieldSectionHeader(
                    title = "Single-Hive Deep Charts",
                    subtitle = "Select a colony to inspect health trajectory & multi-season trend"
                )
            }
            item {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    scopedHives.forEach { h ->
                        FilterChip(
                            selected = selectedHiveId == h.id,
                            onClick = { selectedHiveId = h.id },
                            label = { Text(h.name) }
                        )
                    }
                }
            }

            val focusHive = scopedHives.firstOrNull { it.id == selectedHiveId }
            if (focusHive != null) {
                // 3a. Single Hive Health Trajectory Chart (FR-ANA-03)
                item {
                    val hiveInsp = uiState.inspections
                        .filter { it.hiveId == focusHive.id && it.inspectedAt in seasonRange.startMillis..seasonRange.endMillis }
                        .sortedBy { it.inspectedAt }
                    val hiveVarroa = uiState.varroaCounts
                        .filter { it.hiveId == focusHive.id && it.measuredAt in seasonRange.startMillis..seasonRange.endMillis }
                        .sortedBy { it.measuredAt }
                    val hiveTreatments = uiState.treatments
                        .filter { it.hiveId == focusHive.id && it.startedAt in seasonRange.startMillis..seasonRange.endMillis }
                    val hiveHarvests = uiState.harvests
                        .filter { it.hiveId == focusHive.id && it.harvestedAt in seasonRange.startMillis..seasonRange.endMillis }

                    HiveTrajectoryChartCard(
                        hiveName = focusHive.name,
                        seasonLabel = seasonRange.label,
                        rangeStart = seasonRange.startMillis,
                        rangeEnd = seasonRange.endMillis,
                        inspections = hiveInsp,
                        varroaCounts = hiveVarroa,
                        treatments = hiveTreatments,
                        harvests = hiveHarvests,
                        varroaThresholdPct = uiState.preferences.varroaThresholds.washActionPercent
                    )
                }

                // 3b. Same Hive Across Multiple Seasons (FR-ANA-02)
                item {
                    val last3Years = listOf(selectedSeasonYear - 2, selectedSeasonYear - 1, selectedSeasonYear)
                    val seasonBars = last3Years.map { yr ->
                        val r = ApicultureCalculators.getSeasonRange(yr, startMonth)
                        val honey = uiState.harvests
                            .filter { it.hiveId == focusHive.id && it.harvestedAt in r.startMillis..r.endMillis }
                            .sumOf { it.weightGrams.toDouble() }.toFloat()
                        val strList = uiState.inspections
                            .filter { it.hiveId == focusHive.id && it.inspectedAt in r.startMillis..r.endMillis }
                            .mapNotNull { it.colonyStrength }
                        val avgStr = if (strList.isNotEmpty()) strList.average().toFloat() else 0f
                        Triple(r.label, honey, avgStr)
                    }
                    MultiSeasonComparisonCard(
                        hiveName = focusHive.name,
                        seasons = seasonBars,
                        unitSystem = unitSystem
                    )
                }
            }
        }

        item { Spacer(Modifier.height(24.dp)) }
    }
}

@Composable
private fun KpiCard(
    title: String,
    value: String,
    badge: String,
    positive: Boolean,
    modifier: Modifier = Modifier
) {
    val hiveColors = LocalHiveColors.current
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.5.dp, hiveColors.strongBorder)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(title, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(
                text = value,
                style = MaterialTheme.typography.headlineSmall.copy(fontFamily = SpaceGroteskFamily),
                color = MaterialTheme.colorScheme.onSurface
            )
            StatusBadge(
                text = badge,
                containerColor = if (positive) hiveColors.successContainer else hiveColors.warningContainer,
                contentColor = if (positive) hiveColors.onSuccessContainer else hiveColors.onWarningContainer,
                borderColor = if (positive) hiveColors.success else hiveColors.warning
            )
        }
    }
}

@Composable
private fun HiveTrajectoryChartCard(
    hiveName: String,
    seasonLabel: String,
    rangeStart: Long,
    rangeEnd: Long,
    inspections: List<InspectionEntity>,
    varroaCounts: List<VarroaCountEntity>,
    treatments: List<TreatmentEntity>,
    harvests: List<HarvestEntity>,
    varroaThresholdPct: Float
) {
    val hiveColors = LocalHiveColors.current
    val strengthPoints = inspections.filter { it.colonyStrength != null }
    val varroaPoints = varroaCounts.filter { it.calculatedPercent != null }

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.5.dp, hiveColors.strongBorder)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "$hiveName Health Trajectory ($seasonLabel)",
                style = MaterialTheme.typography.titleMedium
            )
            // High-contrast Legend
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                LegendDot(hiveColors.success, "Strength (1-5)")
                LegendDot(hiveColors.danger, "Varroa % (limit ${varroaThresholdPct}%)")
                LegendDot(hiveColors.warning, "Treatment")
                LegendDot(hiveColors.info, "Harvest")
            }

            if (strengthPoints.isEmpty() && varroaPoints.isEmpty() && treatments.isEmpty() && harvests.isEmpty()) {
                Text(
                    text = "Log inspections or Varroa checks in $seasonLabel to plot this colony's trajectory.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                val strengthColor = hiveColors.success
                val varroaColor = hiveColors.danger
                val treatmentColor = hiveColors.warning
                val harvestColor = hiveColors.info
                val gridColor = hiveColors.cardBorder

                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(200.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))
                        .padding(12.dp)
                ) {
                    val span = (rangeEnd - rangeStart).coerceAtLeast(1L).toFloat()
                    fun xFor(ts: Long): Float = ((ts - rangeStart).toFloat() / span).coerceIn(0f, 1f) * size.width
                    fun yForStrength(s: Int): Float = size.height - ((s.coerceIn(1, 5) - 1) / 4f) * (size.height * 0.85f) - size.height * 0.08f
                    val maxVarroaScale = maxOf(6f, varroaThresholdPct * 2f, (varroaPoints.maxOfOrNull { it.calculatedPercent ?: 0f } ?: 0f) + 1f)
                    fun yForVarroa(pct: Float): Float = size.height - (pct / maxVarroaScale).coerceIn(0f, 1f) * (size.height * 0.85f) - size.height * 0.08f

                    // Horizontal grid lines (Strength 1..5)
                    for (lvl in 1..5) {
                        val y = yForStrength(lvl)
                        drawLine(gridColor, Offset(0f, y), Offset(size.width, y), strokeWidth = 1.dp.toPx())
                    }

                    // Varroa threshold horizontal dashed reference line
                    val threshY = yForVarroa(varroaThresholdPct)
                    drawLine(
                        color = varroaColor.copy(alpha = 0.7f),
                        start = Offset(0f, threshY),
                        end = Offset(size.width, threshY),
                        strokeWidth = 2.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 8f), 0f)
                    )

                    // Treatment vertical markers
                    treatments.forEach { t ->
                        val x = xFor(t.startedAt)
                        drawLine(
                            color = treatmentColor,
                            start = Offset(x, 0f),
                            end = Offset(x, size.height),
                            strokeWidth = 2.5.dp.toPx(),
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 6f), 0f)
                        )
                    }

                    // Harvest vertical markers
                    harvests.forEach { h ->
                        val x = xFor(h.harvestedAt)
                        drawLine(
                            color = harvestColor,
                            start = Offset(x, 0f),
                            end = Offset(x, size.height),
                            strokeWidth = 2.5.dp.toPx()
                        )
                    }

                    // Colony strength line with soft area gradient fill
                    val plottedStrength = strengthPoints.mapNotNull { insp ->
                        insp.colonyStrength?.let { s -> Offset(xFor(insp.inspectedAt), yForStrength(s)) }
                    }
                    if (plottedStrength.size >= 2) {
                        val path = Path()
                        val fillPath = Path()
                        plottedStrength.forEachIndexed { idx, pt ->
                            if (idx == 0) {
                                path.moveTo(pt.x, pt.y)
                                fillPath.moveTo(pt.x, size.height)
                                fillPath.lineTo(pt.x, pt.y)
                            } else {
                                path.lineTo(pt.x, pt.y)
                                fillPath.lineTo(pt.x, pt.y)
                            }
                        }
                        fillPath.lineTo(plottedStrength.last().x, size.height)
                        fillPath.close()
                        drawPath(
                            path = fillPath,
                            brush = Brush.verticalGradient(
                                colors = listOf(strengthColor.copy(alpha = 0.22f), Color.Transparent)
                            )
                        )
                        drawPath(path, color = strengthColor, style = Stroke(width = 3.5.dp.toPx()))
                    }
                    plottedStrength.forEach { pt ->
                        drawCircle(color = strengthColor, radius = 5.5.dp.toPx(), center = pt)
                    }

                    // Varroa % dots
                    varroaPoints.forEach { v ->
                        val pct = v.calculatedPercent ?: return@forEach
                        val pt = Offset(xFor(v.measuredAt), yForVarroa(pct))
                        drawCircle(color = Color.White, radius = 7.dp.toPx(), center = pt)
                        drawCircle(color = varroaColor, radius = 5.dp.toPx(), center = pt)
                    }
                }
            }
        }
    }
}

@Composable
private fun MultiSeasonComparisonCard(
    hiveName: String,
    seasons: List<Triple<String, Float, Float>>,
    unitSystem: app.hiveledger.android.data.model.UnitSystem
) {
    val hiveColors = LocalHiveColors.current
    val maxHoney = seasons.maxOfOrNull { it.second }?.coerceAtLeast(1f) ?: 1f

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.5.dp, hiveColors.strongBorder)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "$hiveName Across Seasons",
                style = MaterialTheme.typography.titleMedium
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(150.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.Bottom
            ) {
                seasons.forEach { (label, honeyGrams, avgStr) ->
                    val honeyFrac = (honeyGrams / maxHoney).coerceIn(0.04f, 1f)
                    val strFrac = (avgStr / 5f).coerceIn(0.04f, 1f)
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Bottom,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            text = ApicultureCalculators.formatWeight(honeyGrams, unitSystem),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(Modifier.height(4.dp))
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.Bottom,
                            modifier = Modifier.height(92.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(22.dp)
                                    .height((90f * honeyFrac).dp)
                                    .clip(RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp))
                                    .background(MaterialTheme.colorScheme.primary)
                            )
                            Box(
                                modifier = Modifier
                                    .width(22.dp)
                                    .height((90f * strFrac).dp)
                                    .clip(RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp))
                                    .background(hiveColors.success)
                            )
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(label, style = MaterialTheme.typography.labelMedium)
                        Text(
                            text = if (avgStr > 0f) "Str ${String.format(Locale.US, "%.1f", avgStr)}" else "Str -",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                LegendDot(MaterialTheme.colorScheme.primary, "Honey Yield")
                LegendDot(hiveColors.success, "Avg Strength (1-5)")
            }
        }
    }
}

@Composable
private fun LegendDot(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
        Box(
            modifier = Modifier
                .size(10.dp)
                .clip(CircleShape)
                .background(color)
        )
        Text(label, style = MaterialTheme.typography.labelSmall)
    }
}
