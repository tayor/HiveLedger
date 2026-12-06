package app.hiveledger.android.ui.screens

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.GpsFixed
import androidx.compose.material.icons.filled.Hive
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Unarchive
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import app.hiveledger.android.core.gps.GpsCaptureState
import app.hiveledger.android.data.local.ApiaryEntity
import app.hiveledger.android.data.model.ColonyStatus
import app.hiveledger.android.data.model.SunExposure
import app.hiveledger.android.data.model.WindExposure
import app.hiveledger.android.domain.ApicultureCalculators
import app.hiveledger.android.ui.components.EmptyStateCard
import app.hiveledger.android.ui.components.FieldSectionHeader
import app.hiveledger.android.ui.components.GlovePrimaryButton
import app.hiveledger.android.ui.components.GloveSecondaryButton
import app.hiveledger.android.ui.components.GloveSegmentedRow
import app.hiveledger.android.ui.components.StatusBadge
import app.hiveledger.android.ui.components.UiDateFormatter
import app.hiveledger.android.ui.components.gloveGutter
import app.hiveledger.android.ui.theme.LocalHiveColors
import app.hiveledger.android.ui.theme.SpaceGroteskFamily
import app.hiveledger.android.ui.viewmodel.HiveLedgerUiState
import java.util.Calendar
import java.util.Locale

@Composable
fun ApiaryListScreen(
    uiState: HiveLedgerUiState,
    gpsState: GpsCaptureState,
    onOpenApiary: (Long) -> Unit,
    onSaveApiary: (ApiaryEntity) -> Unit,
    onToggleArchive: (ApiaryEntity) -> Unit,
    onStartGpsCapture: () -> Unit,
    onResetGpsCapture: () -> Unit,
    onNotifyMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val hiveColors = LocalHiveColors.current
    val gutter = gloveGutter()

    var showEditorDialog by remember { mutableStateOf(false) }
    var editingApiary by remember { mutableStateOf<ApiaryEntity?>(null) }
    var showArchived by remember { mutableStateOf(false) }

    val activeApiaries = remember(uiState.apiaries) { uiState.apiaries.filter { !it.isArchived } }
    val archivedApiaries = remember(uiState.apiaries) { uiState.apiaries.filter { it.isArchived } }

    val now = System.currentTimeMillis()
    val currentSeasonYear = ApicultureCalculators.getSeasonYearForTimestamp(now, uiState.preferences.seasonStartMonth)
    val seasonRange = ApicultureCalculators.getSeasonRange(currentSeasonYear, uiState.preferences.seasonStartMonth)

    val totalActiveHives = uiState.hives.count { it.status == ColonyStatus.ACTIVE || it.status == ColonyStatus.WEAK || it.status == ColonyStatus.QUEENLESS }
    val seasonHoneyGrams = uiState.harvests
        .filter { it.harvestedAt in seasonRange.startMillis..seasonRange.endMillis }
        .sumOf { it.weightGrams.toDouble() }.toFloat()
    val overdueTasks = uiState.tasks.count { !it.isCompleted && it.dueAt < now }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(gutter)
    ) {
        // Rugged field summary strip with modern tonal gradient
        item {
            Card(
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.horizontalGradient(
                                listOf(
                                    MaterialTheme.colorScheme.primary.copy(alpha = 0.10f),
                                    MaterialTheme.colorScheme.secondary.copy(alpha = 0.06f)
                                )
                            )
                        )
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    SummaryMetric(
                        label = "ACTIVE HIVES",
                        value = totalActiveHives.toString(),
                        modifier = Modifier.weight(1f)
                    )
                    SummaryMetric(
                        label = "SEASON ${seasonRange.label}",
                        value = ApicultureCalculators.formatWeight(seasonHoneyGrams, uiState.preferences.unitSystem),
                        modifier = Modifier.weight(1.2f)
                    )
                    SummaryMetric(
                        label = "OVERDUE",
                        value = overdueTasks.toString(),
                        highlightDanger = overdueTasks > 0,
                        modifier = Modifier.weight(0.9f)
                    )
                }
            }
        }

        item {
            GlovePrimaryButton(
                text = "ADD APIARY / BEE YARD",
                icon = Icons.Filled.Add,
                onClick = {
                    editingApiary = null
                    onResetGpsCapture()
                    showEditorDialog = true
                },
                modifier = Modifier.fillMaxWidth(),
                testTagName = "add_apiary_button"
            )
        }

        if (activeApiaries.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Filled.Hive,
                    title = "No Apiaries Yet",
                    message = "Add your backyard yard or rural out-yard to start logging glove-friendly hive inspections, Varroa checks, and harvests completely offline."
                )
            }
        } else {
            item {
                FieldSectionHeader(
                    title = "Your Apiaries (${activeApiaries.size})",
                    subtitle = "Tap an apiary to inspect colonies or run bulk yard actions"
                )
            }
            items(activeApiaries, key = { it.id }) { apiary ->
                ApiaryOverviewCard(
                    apiary = apiary,
                    uiState = uiState,
                    seasonRangeStart = seasonRange.startMillis,
                    seasonRangeEnd = seasonRange.endMillis,
                    onClick = { onOpenApiary(apiary.id) },
                    onEdit = {
                        editingApiary = apiary
                        onResetGpsCapture()
                        showEditorDialog = true
                    },
                    onToggleArchive = { onToggleArchive(apiary) },
                    onCopyGps = { lat, lon ->
                        val coords = "${String.format(Locale.US, "%.6f", lat)}, ${String.format(Locale.US, "%.6f", lon)}"
                        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                        cm.setPrimaryClip(ClipData.newPlainText("Apiary GPS", coords))
                        onNotifyMessage("Coordinates copied: $coords")
                    },
                    onOpenExternalMap = { lat, lon, name ->
                        val uri = Uri.parse("geo:$lat,$lon?q=$lat,$lon(${Uri.encode(name)})")
                        val intent = Intent(Intent.ACTION_VIEW, uri)
                        runCatching { context.startActivity(intent) }.onFailure {
                            onNotifyMessage("No external map app installed on device")
                        }
                    }
                )
            }
        }

        if (archivedApiaries.isNotEmpty()) {
            item {
                TextButton(
                    onClick = { showArchived = !showArchived },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = if (showArchived) "Hide Archived Apiaries (${archivedApiaries.size})" else "Show Archived Apiaries (${archivedApiaries.size})",
                        style = MaterialTheme.typography.titleSmall
                    )
                }
            }
            if (showArchived) {
                items(archivedApiaries, key = { it.id }) { apiary ->
                    ApiaryOverviewCard(
                        apiary = apiary,
                        uiState = uiState,
                        seasonRangeStart = seasonRange.startMillis,
                        seasonRangeEnd = seasonRange.endMillis,
                        onClick = { onOpenApiary(apiary.id) },
                        onEdit = {
                            editingApiary = apiary
                            onResetGpsCapture()
                            showEditorDialog = true
                        },
                        onToggleArchive = { onToggleArchive(apiary) },
                        onCopyGps = { _, _ -> },
                        onOpenExternalMap = { _, _, _ -> }
                    )
                }
            }
        }

        item { Spacer(Modifier.height(24.dp)) }
    }

    if (showEditorDialog) {
        ApiaryEditorDialog(
            initial = editingApiary,
            gpsState = gpsState,
            onStartGpsCapture = onStartGpsCapture,
            onResetGpsCapture = onResetGpsCapture,
            onDismiss = {
                onResetGpsCapture()
                showEditorDialog = false
            },
            onSave = { apiary ->
                onSaveApiary(apiary)
                onResetGpsCapture()
                showEditorDialog = false
            }
        )
    }
}

@Composable
private fun SummaryMetric(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    highlightDanger: Boolean = false
) {
    val hiveColors = LocalHiveColors.current
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.headlineSmall.copy(fontFamily = SpaceGroteskFamily),
            color = if (highlightDanger) hiveColors.danger else MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
private fun ApiaryOverviewCard(
    apiary: ApiaryEntity,
    uiState: HiveLedgerUiState,
    seasonRangeStart: Long,
    seasonRangeEnd: Long,
    onClick: () -> Unit,
    onEdit: () -> Unit,
    onToggleArchive: () -> Unit,
    onCopyGps: (Double, Double) -> Unit,
    onOpenExternalMap: (Double, Double, String) -> Unit
) {
    val hiveColors = LocalHiveColors.current
    val now = System.currentTimeMillis()
    val apiaryHives = remember(uiState.hives, apiary.id) { uiState.hives.filter { it.apiaryId == apiary.id } }
    val hiveIds = remember(apiaryHives) { apiaryHives.map { it.id }.toSet() }
    val activeHiveCount = apiaryHives.count { it.status == ColonyStatus.ACTIVE || it.status == ColonyStatus.WEAK || it.status == ColonyStatus.QUEENLESS }

    val seasonHoney = uiState.harvests
        .filter { hiveIds.contains(it.hiveId) && it.harvestedAt in seasonRangeStart..seasonRangeEnd }
        .sumOf { it.weightGrams.toDouble() }.toFloat()

    val lastInspection = uiState.inspections
        .filter { hiveIds.contains(it.hiveId) }
        .maxOfOrNull { it.inspectedAt }

    val treatmentsDue = uiState.treatments.count {
        hiveIds.contains(it.hiveId) &&
            it.requiresHoneySuperWarning(now) &&
            (it.plannedRemovalAt != null && it.plannedRemovalAt <= now + 3L * 24L * 60L * 60L * 1000L)
    }
    val activeWithdrawals = uiState.treatments.count { hiveIds.contains(it.hiveId) && it.requiresHoneySuperWarning(now) }
    val overdueTasks = uiState.tasks.count {
        !it.isCompleted && (it.apiaryId == apiary.id || (it.hiveId != null && hiveIds.contains(it.hiveId))) && it.dueAt < now
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("apiary_card_${apiary.id}")
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.5.dp, if (apiary.isArchived) hiveColors.cardBorder else hiveColors.strongBorder)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = apiary.name,
                        style = MaterialTheme.typography.headlineSmall.copy(fontFamily = SpaceGroteskFamily),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    if (!apiary.description.isNullOrBlank()) {
                        Text(
                            text = apiary.description,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Row {
                    IconButton(onClick = onEdit, modifier = Modifier.size(48.dp)) {
                        Icon(Icons.Filled.Edit, contentDescription = "Edit ${apiary.name}")
                    }
                    IconButton(onClick = onToggleArchive, modifier = Modifier.size(48.dp)) {
                        Icon(
                            if (apiary.isArchived) Icons.Filled.Unarchive else Icons.Filled.Archive,
                            contentDescription = if (apiary.isArchived) "Unarchive apiary" else "Archive apiary"
                        )
                    }
                }
            }

            // Metrics strip
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant)
                    .padding(12.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text("HIVES", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(
                        text = "$activeHiveCount active / ${apiaryHives.size}",
                        style = MaterialTheme.typography.titleSmall
                    )
                }
                Column {
                    Text("SEASON HONEY", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(
                        text = ApicultureCalculators.formatWeight(seasonHoney, uiState.preferences.unitSystem),
                        style = MaterialTheme.typography.titleSmall
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text("LAST INSPECTED", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(
                        text = lastInspection?.let { UiDateFormatter.monthDay(it) } ?: "Never",
                        style = MaterialTheme.typography.titleSmall
                    )
                }
            }

            // Sun / Wind + Offline GPS row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                StatusBadge(
                    text = "${apiary.sunExposure.label} • ${apiary.windExposure.label}",
                    containerColor = MaterialTheme.colorScheme.surfaceVariant,
                    contentColor = MaterialTheme.colorScheme.onSurface,
                    borderColor = hiveColors.cardBorder,
                    icon = Icons.Filled.WbSunny
                )
            }

            if (apiary.latitude != null && apiary.longitude != null) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = hiveColors.infoContainer,
                    border = BorderStroke(1.dp, hiveColors.info)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                Icons.Filled.LocationOn,
                                contentDescription = "GPS coordinates",
                                tint = hiveColors.info,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = ApicultureCalculators.formatCoordinates(
                                    apiary.latitude,
                                    apiary.longitude,
                                    apiary.gpsAccuracyMeters
                                ),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        Row {
                            IconButton(
                                onClick = { onCopyGps(apiary.latitude, apiary.longitude) },
                                modifier = Modifier.size(40.dp)
                            ) {
                                Icon(Icons.Filled.ContentCopy, contentDescription = "Copy GPS coordinates", modifier = Modifier.size(18.dp))
                            }
                            IconButton(
                                onClick = { onOpenExternalMap(apiary.latitude, apiary.longitude, apiary.name) },
                                modifier = Modifier.size(40.dp)
                            ) {
                                Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = "Open in external map app", modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }

            // Urgent alert badges
            if (treatmentsDue > 0 || overdueTasks > 0 || activeWithdrawals > 0) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (treatmentsDue > 0) {
                        StatusBadge(
                            text = "$treatmentsDue removal due",
                            containerColor = hiveColors.dangerContainer,
                            contentColor = hiveColors.onDangerContainer,
                            borderColor = hiveColors.danger,
                            icon = Icons.Filled.Warning
                        )
                    } else if (activeWithdrawals > 0) {
                        StatusBadge(
                            text = "$activeWithdrawals supers off",
                            containerColor = hiveColors.warningContainer,
                            contentColor = hiveColors.onWarningContainer,
                            borderColor = hiveColors.warning,
                            icon = Icons.Filled.Warning
                        )
                    }
                    if (overdueTasks > 0) {
                        StatusBadge(
                            text = "$overdueTasks overdue",
                            containerColor = hiveColors.dangerContainer,
                            contentColor = hiveColors.onDangerContainer,
                            borderColor = hiveColors.danger,
                            icon = Icons.Filled.NotificationsActive
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ApiaryEditorDialog(
    initial: ApiaryEntity?,
    gpsState: GpsCaptureState,
    onStartGpsCapture: () -> Unit,
    onResetGpsCapture: () -> Unit,
    onDismiss: () -> Unit,
    onSave: (ApiaryEntity) -> Unit
) {
    var name by remember(initial) { mutableStateOf(initial?.name ?: "") }
    var description by remember(initial) { mutableStateOf(initial?.description ?: "") }
    var sunExposure by remember(initial) { mutableStateOf(initial?.sunExposure ?: SunExposure.FULL_SUN) }
    var windExposure by remember(initial) { mutableStateOf(initial?.windExposure ?: WindExposure.MODERATE) }
    var latText by remember(initial) { mutableStateOf(initial?.latitude?.let { String.format(Locale.US, "%.6f", it) } ?: "") }
    var lonText by remember(initial) { mutableStateOf(initial?.longitude?.let { String.format(Locale.US, "%.6f", it) } ?: "") }
    var altitude by remember(initial) { mutableStateOf(initial?.altitudeMeters) }
    var accuracy by remember(initial) { mutableStateOf(initial?.gpsAccuracyMeters) }
    var capturedAt by remember(initial) { mutableStateOf(initial?.gpsCapturedAt) }

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        val granted = grants[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            grants[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (granted) {
            onStartGpsCapture()
        }
    }

    LaunchedEffect(gpsState) {
        if (gpsState is GpsCaptureState.Locked) {
            latText = String.format(Locale.US, "%.6f", gpsState.fix.latitude)
            lonText = String.format(Locale.US, "%.6f", gpsState.fix.longitude)
            altitude = gpsState.fix.altitudeMeters
            accuracy = gpsState.fix.accuracyMeters
            capturedAt = gpsState.fix.capturedAt
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (initial == null) "New Apiary" else "Edit Apiary",
                style = MaterialTheme.typography.headlineSmall
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Apiary Name *") },
                    placeholder = { Text("e.g., North Meadow Out-Yard") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("apiary_name_input")
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Forage / Site Notes") },
                    placeholder = { Text("Clover pasture, creek 200m east") },
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )

                Text("Sun Exposure", style = MaterialTheme.typography.titleSmall)
                GloveSegmentedRow(
                    options = SunExposure.entries,
                    selected = sunExposure,
                    labelProvider = { it.label },
                    onSelect = { sunExposure = it }
                )

                Text("Wind Protection", style = MaterialTheme.typography.titleSmall)
                GloveSegmentedRow(
                    options = WindExposure.entries,
                    selected = windExposure,
                    labelProvider = { it.label },
                    onSelect = { windExposure = it }
                )

                Text("Offline GNSS Coordinates (Zero Maps)", style = MaterialTheme.typography.titleSmall)
                GloveSecondaryButton(
                    text = when (gpsState) {
                        is GpsCaptureState.Acquiring -> "Acquiring GPS... (${gpsState.secondsElapsed}s)"
                        else -> "Capture GPS Location"
                    },
                    icon = Icons.Filled.GpsFixed,
                    onClick = {
                        locationPermissionLauncher.launch(
                            arrayOf(
                                Manifest.permission.ACCESS_FINE_LOCATION,
                                Manifest.permission.ACCESS_COARSE_LOCATION
                            )
                        )
                    },
                    modifier = Modifier.fillMaxWidth(),
                    testTagName = "capture_gps_button"
                )

                when (gpsState) {
                    is GpsCaptureState.Acquiring -> {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                            val accText = gpsState.bestFix?.let { "Best fix ±${it.accuracyMeters.toInt()}m" } ?: "Searching satellites..."
                            Text(accText, style = MaterialTheme.typography.bodySmall)
                            if (gpsState.bestFix != null) {
                                TextButton(onClick = {
                                    val f = gpsState.bestFix
                                    latText = String.format(Locale.US, "%.6f", f.latitude)
                                    lonText = String.format(Locale.US, "%.6f", f.longitude)
                                    altitude = f.altitudeMeters
                                    accuracy = f.accuracyMeters
                                    capturedAt = f.capturedAt
                                    onResetGpsCapture()
                                }) {
                                    Text("Use Now")
                                }
                            }
                        }
                    }
                    is GpsCaptureState.Error -> {
                        Text(
                            text = gpsState.message,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                    is GpsCaptureState.Locked -> {
                        Text(
                            text = "Locked: ${ApicultureCalculators.formatCoordinates(gpsState.fix.latitude, gpsState.fix.longitude, gpsState.fix.accuracyMeters)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = LocalHiveColors.current.success,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    GpsCaptureState.Idle -> {}
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = latText,
                        onValueChange = { latText = it },
                        label = { Text("Latitude") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = lonText,
                        onValueChange = { lonText = it },
                        label = { Text("Longitude") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        },
        confirmButton = {
            GlovePrimaryButton(
                text = "SAVE",
                enabled = name.trim().isNotEmpty(),
                onClick = {
                    val lat = latText.trim().toDoubleOrNull()
                    val lon = lonText.trim().toDoubleOrNull()
                    val entity = (initial ?: ApiaryEntity(name = name.trim())).copy(
                        name = name.trim(),
                        description = description.trim().takeIf { it.isNotEmpty() },
                        sunExposure = sunExposure,
                        windExposure = windExposure,
                        latitude = lat,
                        longitude = lon,
                        altitudeMeters = if (lat != null && lon != null) altitude else null,
                        gpsAccuracyMeters = if (lat != null && lon != null) accuracy else null,
                        gpsCapturedAt = if (lat != null && lon != null) capturedAt ?: System.currentTimeMillis() else null
                    )
                    onSave(entity)
                },
                testTagName = "save_apiary_button"
            )
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
