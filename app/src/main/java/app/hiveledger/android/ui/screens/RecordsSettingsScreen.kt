package app.hiveledger.android.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.FolderZip
import androidx.compose.material.icons.filled.PanTool
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import app.hiveledger.android.core.export.ExportFilter
import app.hiveledger.android.core.export.PdfExportOptions
import app.hiveledger.android.core.export.PdfReportType
import app.hiveledger.android.data.model.UnitSystem
import app.hiveledger.android.domain.ApicultureCalculators
import app.hiveledger.android.domain.VarroaThresholds
import app.hiveledger.android.ui.components.FieldSectionHeader
import app.hiveledger.android.ui.components.GlovePrimaryButton
import app.hiveledger.android.ui.components.GloveSecondaryButton
import app.hiveledger.android.ui.components.GloveSegmentedRow
import app.hiveledger.android.ui.components.GloveStepper
import app.hiveledger.android.ui.components.GloveToggleTile
import app.hiveledger.android.ui.components.TileTone
import app.hiveledger.android.ui.components.UiDateFormatter
import app.hiveledger.android.ui.components.gloveGutter
import app.hiveledger.android.ui.theme.LocalHiveColors
import app.hiveledger.android.ui.viewmodel.HiveLedgerUiState
import app.hiveledger.android.ui.viewmodel.HiveLedgerViewModel
import java.text.DateFormatSymbols
import java.util.Locale

@Composable
fun RecordsSettingsScreen(
    uiState: HiveLedgerUiState,
    isBusy: Boolean,
    viewModel: HiveLedgerViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val hiveColors = LocalHiveColors.current
    val gutter = gloveGutter()
    val prefs = uiState.preferences

    // Export filter state
    var pdfReportType by remember { mutableStateOf(PdfReportType.APIARY_DOSSIER) }
    var selectedApiaryId by remember { mutableStateOf<Long?>(null) }
    var selectedHiveId by remember { mutableStateOf<Long?>(uiState.hives.firstOrNull()?.id) }
    var currentSeasonOnly by remember { mutableStateOf(false) }
    var includePhotoThumbnails by remember { mutableStateOf(true) }
    var includeCsvBom by remember { mutableStateOf(true) }

    var pendingRestoreUri by remember { mutableStateOf<Uri?>(null) }

    val now = System.currentTimeMillis()
    val currentSeasonYear = ApicultureCalculators.getSeasonYearForTimestamp(now, prefs.seasonStartMonth)
    val seasonRange = ApicultureCalculators.getSeasonRange(currentSeasonYear, prefs.seasonStartMonth)

    fun buildPdfOptions() = PdfExportOptions(
        reportType = pdfReportType,
        apiaryId = if (pdfReportType == PdfReportType.SINGLE_HIVE_HISTORY) null else selectedApiaryId,
        hiveId = if (pdfReportType == PdfReportType.SINGLE_HIVE_HISTORY) selectedHiveId else null,
        startMillis = if (currentSeasonOnly) seasonRange.startMillis else null,
        endMillis = if (currentSeasonOnly) seasonRange.endMillis else null,
        includePhotoThumbnails = includePhotoThumbnails,
        unitSystem = prefs.unitSystem
    )

    fun buildCsvFilter() = ExportFilter(
        apiaryId = selectedApiaryId,
        startMillis = if (currentSeasonOnly) seasonRange.startMillis else null,
        endMillis = if (currentSeasonOnly) seasonRange.endMillis else null,
        includeUtf8Bom = includeCsvBom,
        unitSystem = prefs.unitSystem
    )

    // SAF Launchers (zero legacy storage permissions!)
    val pdfCreateLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/pdf")
    ) { uri ->
        if (uri != null) viewModel.exportPdfToUri(uri, buildPdfOptions())
    }

    val csvSummaryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        if (uri != null) viewModel.exportCsvSummaryToUri(uri, buildCsvFilter())
    }

    val csvZipLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/zip")
    ) { uri ->
        if (uri != null) viewModel.exportRelationalCsvZipToUri(uri, buildCsvFilter())
    }

    val backupCreateLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/zip")
    ) { uri ->
        if (uri != null) viewModel.exportFullBackupToUri(uri)
    }

    val backupOpenLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) pendingRestoreUri = uri
    }

    val monthNames = remember { DateFormatSymbols(Locale.US).shortMonths.take(12) }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(gutter)
    ) {
        if (isBusy) {
            item { LinearProgressIndicator(modifier = Modifier.fillMaxWidth()) }
        }

        // Optional 30-day backup reminder nudge (PRD FR-EXP-03)
        if (prefs.shouldShowBackupNudge()) {
            item {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = hiveColors.warningContainer),
                    border = BorderStroke(2.dp, hiveColors.warning)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Filled.Warning, contentDescription = null, tint = hiveColors.warning)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "LOCAL BACKUP RECOMMENDED",
                                style = MaterialTheme.typography.titleSmall,
                                color = hiveColors.onWarningContainer
                            )
                            Text(
                                text = "HiveLedger is 100% offline. Save a .hiveledger.zip backup to keep your records safe.",
                                style = MaterialTheme.typography.bodySmall,
                                color = hiveColors.onWarningContainer
                            )
                        }
                    }
                }
            }
        }

        // SECTION 1: PDF EXPORT
        item {
            FieldSectionHeader(
                title = "PDF Field Reports (Offline)",
                subtitle = "Print-ready A4 documents generated locally via Android PdfDocument"
            )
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
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    GloveSegmentedRow(
                        options = PdfReportType.entries,
                        selected = pdfReportType,
                        labelProvider = { it.title },
                        onSelect = { pdfReportType = it }
                    )

                    if (pdfReportType == PdfReportType.SINGLE_HIVE_HISTORY && uiState.hives.isNotEmpty()) {
                        Text("Target Hive", style = MaterialTheme.typography.titleSmall)
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            uiState.hives.forEach { h ->
                                FilterChip(
                                    selected = selectedHiveId == h.id,
                                    onClick = { selectedHiveId = h.id },
                                    label = { Text(h.name) }
                                )
                            }
                        }
                    } else if (uiState.apiaries.isNotEmpty()) {
                        Text("Apiary Scope", style = MaterialTheme.typography.titleSmall)
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            FilterChip(
                                selected = selectedApiaryId == null,
                                onClick = { selectedApiaryId = null },
                                label = { Text("All Apiaries") }
                            )
                            uiState.apiaries.forEach { ap ->
                                FilterChip(
                                    selected = selectedApiaryId == ap.id,
                                    onClick = { selectedApiaryId = ap.id },
                                    label = { Text(ap.name) }
                                )
                            }
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        GloveToggleTile(
                            label = if (currentSeasonOnly) "Season ${seasonRange.label}" else "All Time",
                            selected = currentSeasonOnly,
                            onClick = { currentSeasonOnly = !currentSeasonOnly },
                            modifier = Modifier.weight(1f)
                        )
                        GloveToggleTile(
                            label = "Include Photos",
                            selected = includePhotoThumbnails,
                            onClick = { includePhotoThumbnails = !includePhotoThumbnails },
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        GlovePrimaryButton(
                            text = "SAVE PDF",
                            icon = Icons.Filled.PictureAsPdf,
                            enabled = !isBusy,
                            onClick = {
                                pdfCreateLauncher.launch("HiveLedger_${pdfReportType.name.lowercase()}.pdf")
                            },
                            modifier = Modifier.weight(1f),
                            testTagName = "export_pdf_button"
                        )
                        GloveSecondaryButton(
                            text = "SHARE",
                            icon = Icons.Filled.Share,
                            enabled = !isBusy,
                            onClick = {
                                viewModel.generateAndSharePdf(buildPdfOptions()) { shareIntent ->
                                    runCatching { context.startActivity(Intent.createChooser(shareIntent, "Share HiveLedger PDF")) }
                                }
                            },
                            modifier = Modifier.weight(0.7f)
                        )
                    }
                }
            }
        }

        // SECTION 2: CSV EXPORT
        item {
            FieldSectionHeader(
                title = "CSV Spreadsheet Exports",
                subtitle = "RFC-4180 compliant for Excel & LibreOffice"
            )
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
                    GloveToggleTile(
                        label = "UTF-8 BOM (Best for Excel)",
                        selected = includeCsvBom,
                        onClick = { includeCsvBom = !includeCsvBom }
                    )
                    GloveSecondaryButton(
                        text = "EXPORT COMBINED SUMMARY (.CSV)",
                        icon = Icons.Filled.TableChart,
                        enabled = !isBusy,
                        onClick = { csvSummaryLauncher.launch("HiveLedger_Summary.csv") },
                        modifier = Modifier.fillMaxWidth(),
                        testTagName = "export_csv_button"
                    )
                    GloveSecondaryButton(
                        text = "EXPORT RELATIONAL 8-TABLE BUNDLE (.ZIP)",
                        icon = Icons.Filled.FolderZip,
                        enabled = !isBusy,
                        onClick = { csvZipLauncher.launch("HiveLedger_CSV_Bundle.zip") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }

        // SECTION 3: FULL LOCAL BACKUP & RESTORE
        item {
            FieldSectionHeader(
                title = "Complete Offline Backup & Restore",
                subtitle = if (prefs.lastBackupAt > 0L) "Last backup: ${UiDateFormatter.dateTime(prefs.lastBackupAt)}" else "No backup created yet"
            )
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
                    GlovePrimaryButton(
                        text = "EXPORT FULL BACKUP (.HIVELEDGER.ZIP)",
                        icon = Icons.Filled.Backup,
                        enabled = !isBusy,
                        onClick = {
                            backupCreateLauncher.launch("HiveLedger_Backup_${System.currentTimeMillis()}.hiveledger.zip")
                        },
                        modifier = Modifier.fillMaxWidth(),
                        testTagName = "export_backup_button"
                    )
                    GloveSecondaryButton(
                        text = "RESTORE FROM BACKUP ARCHIVE",
                        icon = Icons.Filled.Restore,
                        enabled = !isBusy,
                        onClick = { backupOpenLauncher.launch(arrayOf("application/zip", "application/octet-stream", "*/*")) },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }

        // SECTION 4: GLOBAL SETTINGS
        item { FieldSectionHeader(title = "Field Ergonomics & Theme") }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                GloveToggleTile(
                    label = "Glove Mode (64dp+ Targets & Wide Gutters)",
                    icon = Icons.Filled.PanTool,
                    selected = prefs.gloveModeEnabled,
                    tone = TileTone.AMBER,
                    onClick = { viewModel.setGloveMode(!prefs.gloveModeEnabled) },
                    testTagName = "toggle_glove_mode"
                )
                GloveToggleTile(
                    label = if (prefs.darkModeEnabled) "Night / Indoor Dark Mode" else "Daylight High-Contrast Mode (Sunlit)",
                    icon = if (prefs.darkModeEnabled) Icons.Filled.DarkMode else Icons.Filled.WbSunny,
                    selected = prefs.darkModeEnabled,
                    tone = TileTone.INFO,
                    onClick = { viewModel.setDarkMode(!prefs.darkModeEnabled) },
                    testTagName = "toggle_dark_mode"
                )
                GloveToggleTile(
                    label = "Keep Screen Awake During Inspections",
                    selected = prefs.keepScreenAwakeDuringInspection,
                    tone = TileTone.SUCCESS,
                    onClick = { viewModel.setKeepScreenAwake(!prefs.keepScreenAwakeDuringInspection) }
                )
            }
        }

        item { FieldSectionHeader(title = "Units & Season Boundaries") }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                GloveSegmentedRow(
                    options = UnitSystem.entries,
                    selected = prefs.unitSystem,
                    labelProvider = { it.label },
                    onSelect = { viewModel.setUnitSystem(it) }
                )
                Text(
                    text = "Season Start Month (Use Aug/Sep for Southern Hemisphere)",
                    style = MaterialTheme.typography.titleSmall
                )
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    monthNames.forEachIndexed { idx, name ->
                        val monthNum = idx + 1
                        FilterChip(
                            selected = prefs.seasonStartMonth == monthNum,
                            onClick = { viewModel.setSeasonStartMonth(monthNum) },
                            label = { Text(name) }
                        )
                    }
                }
            }
        }

        item { FieldSectionHeader(title = "Varroa Alert Thresholds") }
        item {
            val th = prefs.varroaThresholds
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                GloveStepper(
                    label = "Wash / Roll Caution %",
                    valueDisplay = String.format(Locale.US, "%.1f%%", th.washCautionPercent),
                    onDecrement = {
                        val v = (th.washCautionPercent - 0.5f).coerceAtLeast(0.5f)
                        viewModel.setVarroaThresholds(th.copy(washCautionPercent = v))
                    },
                    onIncrement = {
                        val v = (th.washCautionPercent + 0.5f).coerceAtMost(th.washActionPercent - 0.5f)
                        viewModel.setVarroaThresholds(th.copy(washCautionPercent = v))
                    }
                )
                GloveStepper(
                    label = "Wash / Roll Action %",
                    valueDisplay = String.format(Locale.US, "%.1f%%", th.washActionPercent),
                    onDecrement = {
                        val v = (th.washActionPercent - 0.5f).coerceAtLeast(th.washCautionPercent + 0.5f)
                        viewModel.setVarroaThresholds(th.copy(washActionPercent = v))
                    },
                    onIncrement = {
                        val v = (th.washActionPercent + 0.5f).coerceAtMost(10.0f)
                        viewModel.setVarroaThresholds(th.copy(washActionPercent = v))
                    }
                )
                GloveStepper(
                    label = "Sticky Board Action (/24h)",
                    valueDisplay = String.format(Locale.US, "%.0f/24h", th.stickyActionDaily),
                    onDecrement = {
                        val v = (th.stickyActionDaily - 1f).coerceAtLeast(2f)
                        viewModel.setVarroaThresholds(th.copy(stickyActionDaily = v))
                    },
                    onIncrement = {
                        val v = (th.stickyActionDaily + 1f).coerceAtMost(50f)
                        viewModel.setVarroaThresholds(th.copy(stickyActionDaily = v))
                    }
                )
            }
        }

        // Local Storage Footprint
        item {
            val kb = uiState.mediaStorageBytes / 1024.0
            val footprintStr = if (kb >= 1024.0) String.format(Locale.US, "%.2f MB", kb / 1024.0) else String.format(Locale.US, "%.0f KB", kb)
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                border = BorderStroke(1.dp, hiveColors.cardBorder)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Description, contentDescription = null)
                        Column {
                            Text("Local Photo Storage", style = MaterialTheme.typography.titleSmall)
                            Text("${uiState.photos.size} photos stored offline on-device", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                    Text(footprintStr, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                }
            }
        }

        item { Spacer(Modifier.height(24.dp)) }
    }

    pendingRestoreUri?.let { uri ->
        AlertDialog(
            onDismissRequest = { pendingRestoreUri = null },
            title = { Text("Restore Full Backup?") },
            text = {
                Text(
                    "Restoring this archive will replace all current apiaries, hives, inspections, photos, and reminders on this device after verifying its SHA-256 checksum. Continue?"
                )
            },
            confirmButton = {
                GlovePrimaryButton(
                    text = "RESTORE NOW",
                    containerColor = hiveColors.danger,
                    onClick = {
                        viewModel.restoreFullBackupFromUri(uri)
                        pendingRestoreUri = null
                    }
                )
            },
            dismissButton = {
                TextButton(onClick = { pendingRestoreUri = null }) { Text("Cancel") }
            }
        )
    }
}
