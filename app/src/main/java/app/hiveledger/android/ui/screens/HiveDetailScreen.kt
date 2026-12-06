package app.hiveledger.android.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.rememberTransformableState
import androidx.compose.foundation.gestures.transformable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.BugReport
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Checklist
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.LocalDrink
import androidx.compose.material.icons.filled.MedicalServices
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import app.hiveledger.android.core.media.MediaStorageManager
import app.hiveledger.android.data.local.FeedingEntity
import app.hiveledger.android.data.local.HarvestEntity
import app.hiveledger.android.data.local.HiveEntity
import app.hiveledger.android.data.local.InspectionEntity
import app.hiveledger.android.data.local.PhotoEntity
import app.hiveledger.android.data.local.QueenEntity
import app.hiveledger.android.data.local.TreatmentEntity
import app.hiveledger.android.data.local.VarroaCountEntity
import app.hiveledger.android.data.model.ColonyStatus
import app.hiveledger.android.data.model.DeadoutCause
import app.hiveledger.android.data.model.HiveColorPalette
import app.hiveledger.android.data.model.PhotoCategory
import app.hiveledger.android.data.model.QueenMarkingColor
import app.hiveledger.android.data.model.QueenOrigin
import app.hiveledger.android.data.model.TreatmentStatus
import app.hiveledger.android.data.model.VarroaSeverity
import app.hiveledger.android.domain.ApicultureCalculators
import app.hiveledger.android.ui.components.EmptyStateCard
import app.hiveledger.android.ui.components.FieldSectionHeader
import app.hiveledger.android.ui.components.GlovePrimaryButton
import app.hiveledger.android.ui.components.GloveSecondaryButton
import app.hiveledger.android.ui.components.GloveSegmentedRow
import app.hiveledger.android.ui.components.GloveToggleTile
import app.hiveledger.android.ui.components.HoneySuperWarningBanner
import app.hiveledger.android.ui.components.QueenMarkingBadge
import app.hiveledger.android.ui.components.StatusBadge
import app.hiveledger.android.ui.components.TileTone
import app.hiveledger.android.ui.components.UiDateFormatter
import app.hiveledger.android.ui.components.gloveGutter
import app.hiveledger.android.ui.theme.LocalHiveColors
import app.hiveledger.android.ui.theme.SpaceGroteskFamily
import app.hiveledger.android.ui.viewmodel.HiveLedgerUiState
import app.hiveledger.android.ui.viewmodel.HiveLedgerViewModel
import java.util.Calendar
import java.util.Locale

private enum class TimelineFilter(val label: String) {
    ALL("All"),
    INSPECTIONS("Inspections"),
    VARROA("Varroa"),
    TREATMENTS("Treatments"),
    FEEDINGS("Feedings"),
    HARVESTS("Harvests"),
    PHOTOS("Photos")
}

private sealed class HiveTimelineItem(val timestamp: Long, val key: String) {
    class InspectionItem(val entity: InspectionEntity) : HiveTimelineItem(entity.inspectedAt, "insp_${entity.id}")
    class VarroaItem(val entity: VarroaCountEntity) : HiveTimelineItem(entity.measuredAt, "var_${entity.id}")
    class TreatmentItem(val entity: TreatmentEntity) : HiveTimelineItem(entity.startedAt, "trt_${entity.id}")
    class FeedingItem(val entity: FeedingEntity) : HiveTimelineItem(entity.fedAt, "fed_${entity.id}")
    class HarvestItem(val entity: HarvestEntity) : HiveTimelineItem(entity.harvestedAt, "har_${entity.id}")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HiveDetailScreen(
    hiveId: Long,
    uiState: HiveLedgerUiState,
    viewModel: HiveLedgerViewModel,
    onBack: () -> Unit,
    onLaunchInspect: (Long) -> Unit,
    onLaunchVarroa: (Long) -> Unit,
    onLaunchFeed: (Long) -> Unit,
    onLaunchTreat: (Long) -> Unit,
    onLaunchHarvest: (Long) -> Unit,
    onLaunchCamera: (Long, Long?) -> Unit
) {
    val hiveColors = LocalHiveColors.current
    val gutter = gloveGutter()
    val hive = uiState.hives.firstOrNull { it.id == hiveId }
    val draft by viewModel.observeDraftForHive(hiveId).collectAsStateWithLifecycle(initialValue = null)

    if (hive == null) {
        Scaffold(
            topBar = {
                TopAppBar(
                    title = { Text("Hive Not Found") },
                    navigationIcon = {
                        IconButton(onClick = onBack) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                        }
                    }
                )
            }
        ) { p ->
            Box(Modifier.fillMaxSize().padding(p), contentAlignment = Alignment.Center) {
                Text("This hive no longer exists.")
            }
        }
        return
    }

    val queens = remember(uiState.queens, hiveId) { uiState.queens.filter { it.hiveId == hiveId } }
    val currentQueen = queens.firstOrNull { it.isCurrent }
    val inspections = remember(uiState.inspections, hiveId) { uiState.inspections.filter { it.hiveId == hiveId } }
    val varroaList = remember(uiState.varroaCounts, hiveId) { uiState.varroaCounts.filter { it.hiveId == hiveId } }
    val treatments = remember(uiState.treatments, hiveId) { uiState.treatments.filter { it.hiveId == hiveId } }
    val feedings = remember(uiState.feedings, hiveId) { uiState.feedings.filter { it.hiveId == hiveId } }
    val harvests = remember(uiState.harvests, hiveId) { uiState.harvests.filter { it.hiveId == hiveId } }
    val photos = remember(uiState.photos, hiveId) { uiState.photos.filter { it.hiveId == hiveId } }
    val nextTask = remember(uiState.tasks, hiveId) {
        uiState.tasks.filter { it.hiveId == hiveId && !it.isCompleted }.minByOrNull { it.dueAt }
    }

    val activeSuperWarnings = treatments.filter { it.requiresHoneySuperWarning() }

    val now = System.currentTimeMillis()
    val currentSeasonYear = ApicultureCalculators.getSeasonYearForTimestamp(now, uiState.preferences.seasonStartMonth)
    val seasonRange = ApicultureCalculators.getSeasonRange(currentSeasonYear, uiState.preferences.seasonStartMonth)
    val seasonHoneyGrams = harvests
        .filter { it.harvestedAt in seasonRange.startMillis..seasonRange.endMillis }
        .sumOf { it.weightGrams.toDouble() }.toFloat()
    val lifetimeHoneyGrams = harvests.sumOf { it.weightGrams.toDouble() }.toFloat()

    var selectedFilter by remember { mutableStateOf(TimelineFilter.ALL) }
    var showEditHiveDialog by remember { mutableStateOf(false) }
    var showQueenDialog by remember { mutableStateOf(false) }
    var showStatusDialog by remember { mutableStateOf(false) }
    var showMoveDialog by remember { mutableStateOf(false) }
    var viewingPhoto by remember { mutableStateOf<PhotoEntity?>(null) }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            viewModel.importPhotoFromUri(
                hiveId = hiveId,
                inspectionId = null,
                uri = uri,
                category = PhotoCategory.GENERAL
            )
        }
    }

    val timelineItems = remember(inspections, varroaList, treatments, feedings, harvests, selectedFilter) {
        val list = mutableListOf<HiveTimelineItem>()
        if (selectedFilter == TimelineFilter.ALL || selectedFilter == TimelineFilter.INSPECTIONS) {
            inspections.forEach { list.add(HiveTimelineItem.InspectionItem(it)) }
        }
        if (selectedFilter == TimelineFilter.ALL || selectedFilter == TimelineFilter.VARROA) {
            varroaList.forEach { list.add(HiveTimelineItem.VarroaItem(it)) }
        }
        if (selectedFilter == TimelineFilter.ALL || selectedFilter == TimelineFilter.TREATMENTS) {
            treatments.forEach { list.add(HiveTimelineItem.TreatmentItem(it)) }
        }
        if (selectedFilter == TimelineFilter.ALL || selectedFilter == TimelineFilter.FEEDINGS) {
            feedings.forEach { list.add(HiveTimelineItem.FeedingItem(it)) }
        }
        if (selectedFilter == TimelineFilter.ALL || selectedFilter == TimelineFilter.HARVESTS) {
            harvests.forEach { list.add(HiveTimelineItem.HarvestItem(it)) }
        }
        list.sortedByDescending { it.timestamp }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Box(
                            modifier = Modifier
                                .size(18.dp)
                                .clip(RoundedCornerShape(5.dp))
                                .background(HiveColorPalette.parseColor(hive.colorTagHex))
                        )
                        Column {
                            Text(hive.name, style = MaterialTheme.typography.titleLarge)
                            Text(
                                text = "${hive.hiveType.label} • ${hive.deepBoxes}D/${hive.mediumBoxes}M/${hive.shallowSupers}S",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.size(48.dp)) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(onClick = { showMoveDialog = true }, modifier = Modifier.size(48.dp)) {
                        Icon(Icons.Filled.SwapHoriz, contentDescription = "Move hive to another apiary")
                    }
                    IconButton(onClick = { showEditHiveDialog = true }, modifier = Modifier.size(48.dp)) {
                        Icon(Icons.Filled.Edit, contentDescription = "Edit hive")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface)
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(gutter)
        ) {
            // Persistent Honey Super Contamination Warning Banner
            if (activeSuperWarnings.isNotEmpty()) {
                item {
                    HoneySuperWarningBanner(activeWarnings = activeSuperWarnings)
                }
            }

            // Resume Unsaved Inspection Draft Banner
            if (draft != null) {
                item {
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = hiveColors.warningContainer),
                        border = BorderStroke(2.dp, hiveColors.warning)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(Icons.Filled.Restore, contentDescription = null, tint = hiveColors.warning)
                                Text(
                                    text = "UNSAVED INSPECTION DRAFT",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = hiveColors.onWarningContainer
                                )
                            }
                            draft?.let { activeDraft ->
                                Text(
                                    text = "Last touched ${UiDateFormatter.dateTime(activeDraft.updatedAt)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = hiveColors.onWarningContainer
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                GlovePrimaryButton(
                                    text = "RESUME",
                                    onClick = { onLaunchInspect(hiveId) },
                                    modifier = Modifier.weight(1f),
                                    testTagName = "resume_draft_button"
                                )
                                GloveSecondaryButton(
                                    text = "DISCARD",
                                    onClick = { viewModel.discardDraft(hiveId) },
                                    modifier = Modifier.weight(0.75f)
                                )
                            }
                        }
                    }
                }
            }

            // Summary Header Card
            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.5.dp, hiveColors.strongBorder)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { showStatusDialog = true }
                                    .testTag("change_status_button"),
                                color = when (hive.status) {
                                    ColonyStatus.ACTIVE -> hiveColors.successContainer
                                    ColonyStatus.DEADOUT -> hiveColors.dangerContainer
                                    else -> hiveColors.warningContainer
                                },
                                border = BorderStroke(1.5.dp, hiveColors.strongBorder)
                            ) {
                                Text(
                                    text = "Status: ${hive.status.label}" +
                                        (hive.deadoutCause?.let { " (${it.label})" } ?: "") + " ▾",
                                    style = MaterialTheme.typography.labelMedium,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                )
                            }
                            Surface(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { showQueenDialog = true }
                                    .testTag("manage_queen_button"),
                                color = Color.Transparent
                            ) {
                                QueenMarkingBadge(queen = currentQueen)
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column {
                                Text("LAST VARROA", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                val lv = varroaList.firstOrNull()
                                Text(
                                    text = lv?.let {
                                        when {
                                            it.calculatedPercent != null -> String.format(Locale.US, "%.2f%%", it.calculatedPercent)
                                            it.calculatedDailyDrop != null -> String.format(Locale.US, "%.1f/24h", it.calculatedDailyDrop)
                                            else -> "${it.mitesCounted} mites"
                                        }
                                    } ?: "None",
                                    style = MaterialTheme.typography.titleMedium.copy(fontFamily = SpaceGroteskFamily),
                                    color = when (lv?.severityLevel) {
                                        VarroaSeverity.ACTION_REQUIRED -> hiveColors.danger
                                        VarroaSeverity.CAUTION -> hiveColors.warning
                                        VarroaSeverity.LOW -> hiveColors.success
                                        null -> MaterialTheme.colorScheme.onSurface
                                    }
                                )
                            }
                            Column {
                                Text("SEASON / LIFE HONEY", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(
                                    text = "${ApicultureCalculators.formatWeight(seasonHoneyGrams, uiState.preferences.unitSystem)} / ${ApicultureCalculators.formatWeight(lifetimeHoneyGrams, uiState.preferences.unitSystem)}",
                                    style = MaterialTheme.typography.titleSmall.copy(fontFamily = SpaceGroteskFamily)
                                )
                            }
                        }

                        if (nextTask != null) {
                            Text(
                                text = "Next Scheduled: ${nextTask.title} (${UiDateFormatter.date(nextTask.dueAt)})",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            // Primary Glove Actions
            item {
                GlovePrimaryButton(
                    text = if (draft != null) "RESUME INSPECTION" else "START GLOVE INSPECTION",
                    icon = Icons.Filled.Checklist,
                    onClick = { onLaunchInspect(hiveId) },
                    modifier = Modifier.fillMaxWidth(),
                    testTagName = "start_inspection_button"
                )
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    GloveSecondaryButton(
                        text = "Varroa",
                        icon = Icons.Filled.BugReport,
                        onClick = { onLaunchVarroa(hiveId) },
                        modifier = Modifier.weight(1f),
                        testTagName = "hive_varroa_button"
                    )
                    GloveSecondaryButton(
                        text = "Feed",
                        icon = Icons.Filled.LocalDrink,
                        onClick = { onLaunchFeed(hiveId) },
                        modifier = Modifier.weight(1f),
                        testTagName = "hive_feed_button"
                    )
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    GloveSecondaryButton(
                        text = "Treat",
                        icon = Icons.Filled.MedicalServices,
                        onClick = { onLaunchTreat(hiveId) },
                        modifier = Modifier.weight(1f),
                        testTagName = "hive_treat_button"
                    )
                    GloveSecondaryButton(
                        text = "Harvest",
                        icon = Icons.Filled.WaterDrop,
                        onClick = { onLaunchHarvest(hiveId) },
                        modifier = Modifier.weight(1f),
                        testTagName = "hive_harvest_button"
                    )
                }
            }

            // Timeline Filter Chips
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    TimelineFilter.entries.forEach { filter ->
                        FilterChip(
                            selected = selectedFilter == filter,
                            onClick = { selectedFilter = filter },
                            label = {
                                Text(
                                    text = if (filter == TimelineFilter.PHOTOS) "${filter.label} (${photos.size})" else filter.label,
                                    style = MaterialTheme.typography.labelMedium
                                )
                            }
                        )
                    }
                }
            }

            // Photo Gallery Section
            if (selectedFilter == TimelineFilter.PHOTOS) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(gutter)
                    ) {
                        GlovePrimaryButton(
                            text = "TAKE PHOTO",
                            icon = Icons.Filled.CameraAlt,
                            onClick = { onLaunchCamera(hiveId, null) },
                            modifier = Modifier.weight(1f)
                        )
                        GloveSecondaryButton(
                            text = "GALLERY",
                            icon = Icons.Filled.PhotoLibrary,
                            onClick = {
                                photoPickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            modifier = Modifier.weight(0.9f)
                        )
                    }
                }
                if (photos.isEmpty()) {
                    item {
                        EmptyStateCard(
                            icon = Icons.Filled.CameraAlt,
                            title = "No Hive Photos Yet",
                            message = "Capture brood patterns, queen sightings, swarm cells, or sticky boards offline."
                        )
                    }
                } else {
                    items(photos.chunked(2)) { pair ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(gutter)
                        ) {
                            pair.forEach { photo ->
                                PhotoThumbCard(
                                    photo = photo,
                                    mediaStorage = viewModel.mediaStorage,
                                    onClick = { viewingPhoto = photo },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            if (pair.size == 1) Spacer(Modifier.weight(1f))
                        }
                    }
                }
            } else {
                // Unified Chronological Timeline
                if (timelineItems.isEmpty()) {
                    item {
                        EmptyStateCard(
                            icon = Icons.Filled.Checklist,
                            title = "No History Yet",
                            message = "Log your first inspection, Varroa check, feeding, treatment, or harvest for ${hive.name}."
                        )
                    }
                } else {
                    items(timelineItems, key = { it.key }) { item ->
                        when (item) {
                            is HiveTimelineItem.InspectionItem -> InspectionTimelineCard(
                                inspection = item.entity,
                                photoCount = photos.count { it.inspectionId == item.entity.id },
                                unitSystem = uiState.preferences.unitSystem,
                                onDelete = { viewModel.deleteInspection(item.entity.id) }
                            )
                            is HiveTimelineItem.VarroaItem -> VarroaTimelineCard(
                                entry = item.entity,
                                onDelete = { viewModel.deleteVarroaCount(item.entity) }
                            )
                            is HiveTimelineItem.TreatmentItem -> TreatmentTimelineCard(
                                treatment = item.entity,
                                onMarkCompleted = { viewModel.markTreatmentCompleted(item.entity) },
                                onDelete = { viewModel.deleteTreatment(item.entity) }
                            )
                            is HiveTimelineItem.FeedingItem -> FeedingTimelineCard(
                                feeding = item.entity,
                                onDelete = { viewModel.deleteFeeding(item.entity) }
                            )
                            is HiveTimelineItem.HarvestItem -> HarvestTimelineCard(
                                harvest = item.entity,
                                unitSystem = uiState.preferences.unitSystem,
                                onDelete = { viewModel.deleteHarvest(item.entity) }
                            )
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(24.dp)) }
        }
    }

    if (showEditHiveDialog) {
        HiveEditorDialog(
            apiaryId = hive.apiaryId,
            existingHives = uiState.hives,
            initial = hive,
            onDismiss = { showEditHiveDialog = false },
            onSave = { updated, _ ->
                viewModel.saveHive(updated)
                showEditHiveDialog = false
            }
        )
    }

    if (showQueenDialog) {
        QueenManagementDialog(
            hiveId = hiveId,
            queens = queens,
            onDismiss = { showQueenDialog = false },
            onSaveQueen = { queen, replace ->
                viewModel.saveQueen(queen, replace)
                showQueenDialog = false
            }
        )
    }

    if (showStatusDialog) {
        HiveStatusDialog(
            hive = hive,
            onDismiss = { showStatusDialog = false },
            onConfirm = { status, cause ->
                viewModel.updateHiveStatus(hive, status, cause)
                showStatusDialog = false
            }
        )
    }

    if (showMoveDialog) {
        MoveHiveDialog(
            hive = hive,
            apiaries = uiState.apiaries.filter { !it.isArchived },
            onDismiss = { showMoveDialog = false },
            onMove = { targetApiaryId ->
                viewModel.moveHiveToApiary(hive, targetApiaryId)
                showMoveDialog = false
            }
        )
    }

    viewingPhoto?.let { photo ->
        FullScreenPhotoDialog(
            photo = photo,
            mediaStorage = viewModel.mediaStorage,
            onDismiss = { viewingPhoto = null },
            onSaveToGallery = { viewModel.savePhotoToDeviceGallery(photo) },
            onUpdateMeta = { cat, cap ->
                viewModel.updatePhotoMetadata(photo, cat, cap)
                viewingPhoto = photo.copy(categoryTag = cat, caption = cap)
            },
            onDelete = {
                viewModel.deletePhoto(photo)
                viewingPhoto = null
            }
        )
    }
}

@Composable
private fun PhotoThumbCard(
    photo: PhotoEntity,
    mediaStorage: MediaStorageManager,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val hiveColors = LocalHiveColors.current
    Card(
        modifier = modifier.clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.5.dp, hiveColors.cardBorder)
    ) {
        Column {
            AsyncImage(
                model = mediaStorage.resolveFile(photo.thumbnailPath),
                contentDescription = photo.caption ?: photo.categoryTag.label,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1.1f)
            )
            Column(Modifier.padding(8.dp)) {
                Text(photo.categoryTag.label, style = MaterialTheme.typography.labelMedium)
                Text(
                    UiDateFormatter.date(photo.capturedAt),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun FullScreenPhotoDialog(
    photo: PhotoEntity,
    mediaStorage: MediaStorageManager,
    onDismiss: () -> Unit,
    onSaveToGallery: () -> Unit,
    onUpdateMeta: (PhotoCategory, String?) -> Unit,
    onDelete: () -> Unit
) {
    var scale by remember { mutableFloatStateOf(1f) }
    var offset by remember { mutableStateOf(Offset.Zero) }
    var editingMeta by remember { mutableStateOf(false) }
    var category by remember(photo) { mutableStateOf(photo.categoryTag) }
    var caption by remember(photo) { mutableStateOf(photo.caption ?: "") }

    val transformState = rememberTransformableState { zoomChange, panChange, _ ->
        scale = (scale * zoomChange).coerceIn(1f, 5f)
        offset = if (scale > 1f) offset + panChange else Offset.Zero
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = Color.Black
        ) {
            Column(Modifier.fillMaxSize()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Filled.Close, contentDescription = "Close viewer", tint = Color.White)
                    }
                    Row {
                        IconButton(onClick = { editingMeta = !editingMeta }) {
                            Icon(Icons.Filled.Edit, contentDescription = "Edit tag/caption", tint = Color.White)
                        }
                        IconButton(onClick = onSaveToGallery) {
                            Icon(Icons.Filled.Download, contentDescription = "Save copy to gallery", tint = Color.White)
                        }
                        IconButton(onClick = onDelete) {
                            Icon(Icons.Filled.Delete, contentDescription = "Delete photo", tint = Color(0xFFFCA5A5))
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .transformable(state = transformState),
                    contentAlignment = Alignment.Center
                ) {
                    AsyncImage(
                        model = mediaStorage.resolveFile(photo.relativeFilePath),
                        contentDescription = photo.caption ?: photo.categoryTag.label,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer(
                                scaleX = scale,
                                scaleY = scale,
                                translationX = offset.x,
                                translationY = offset.y
                            )
                    )
                }

                Surface(
                    color = Color(0xFF18181B),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "${photo.categoryTag.label} • ${UiDateFormatter.dateTime(photo.capturedAt)} (${photo.fileSizeBytes / 1024} KB)",
                            color = Color.White,
                            style = MaterialTheme.typography.titleSmall
                        )
                        if (!photo.caption.isNullOrBlank()) {
                            Text(photo.caption, color = Color(0xFFD4D4D8), style = MaterialTheme.typography.bodyMedium)
                        }
                        if (editingMeta) {
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                PhotoCategory.entries.forEach { cat ->
                                    FilterChip(
                                        selected = category == cat,
                                        onClick = { category = cat },
                                        label = { Text(cat.label) }
                                    )
                                }
                            }
                            OutlinedTextField(
                                value = caption,
                                onValueChange = { caption = it },
                                label = { Text("Caption") },
                                modifier = Modifier.fillMaxWidth()
                            )
                            GlovePrimaryButton(
                                text = "SAVE CAPTION",
                                onClick = {
                                    onUpdateMeta(category, caption)
                                    editingMeta = false
                                },
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun InspectionTimelineCard(
    inspection: InspectionEntity,
    photoCount: Int,
    unitSystem: app.hiveledger.android.data.model.UnitSystem,
    onDelete: () -> Unit
) {
    val hiveColors = LocalHiveColors.current
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.5.dp, hiveColors.cardBorder)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "INSPECTION • ${UiDateFormatter.dateTime(inspection.inspectedAt)}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary
                )
                IconButton(onClick = onDelete, modifier = Modifier.size(36.dp)) {
                    Icon(Icons.Filled.Delete, contentDescription = "Delete inspection", modifier = Modifier.size(18.dp))
                }
            }
            val queenLine = buildList {
                if (inspection.queenSeen) add("Queen Seen")
                if (inspection.eggsSeen) add("Eggs")
                if (inspection.larvaeSeen) add("Larvae")
                if (inspection.cappedBroodSeen) add("Capped Brood")
                if (inspection.swarmCellsSeen) add("SWARM CELLS")
                if (inspection.queenlessSuspected) add("QUEENLESS")
            }.joinToString(" • ").ifEmpty { "No queen signs logged" }
            Text(queenLine, style = MaterialTheme.typography.titleSmall)

            val metrics = buildList {
                inspection.colonyStrength?.let { add("Strength $it/5") }
                inspection.broodFrames?.let { add("Brood ${it}f (${inspection.broodPattern?.label ?: "-"})") }
                inspection.honeyStores?.let { add("Honey: ${it.label}") }
                inspection.temperament?.let { add(it.label) }
                inspection.ambientTempC?.let { add(ApicultureCalculators.formatTemperature(it, unitSystem)) }
                if (photoCount > 0) add("$photoCount photo(s)")
            }.joinToString("  •  ")
            if (metrics.isNotEmpty()) {
                Text(metrics, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }

            val flags = inspection.parsedHealthFlags()
            if (flags.isNotEmpty()) {
                Text(
                    text = "Health: ${flags.joinToString(", ") { it.label }}",
                    style = MaterialTheme.typography.bodySmall,
                    color = if (flags.any { it.isAlert }) hiveColors.danger else hiveColors.success,
                    fontWeight = FontWeight.Bold
                )
            }
            if (!inspection.notes.isNullOrBlank()) {
                Text(inspection.notes, style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}

@Composable
private fun VarroaTimelineCard(entry: VarroaCountEntity, onDelete: () -> Unit) {
    val hiveColors = LocalHiveColors.current
    val color = when (entry.severityLevel) {
        VarroaSeverity.LOW -> hiveColors.success
        VarroaSeverity.CAUTION -> hiveColors.warning
        VarroaSeverity.ACTION_REQUIRED -> hiveColors.danger
    }
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.5.dp, color)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "VARROA • ${UiDateFormatter.date(entry.measuredAt)}",
                    style = MaterialTheme.typography.labelMedium,
                    color = color
                )
                val valueStr = when {
                    entry.calculatedPercent != null -> String.format(Locale.US, "%.2f%% (%d / %d bees)", entry.calculatedPercent, entry.mitesCounted, entry.sampleSizeBees ?: 300)
                    entry.calculatedDailyDrop != null -> String.format(Locale.US, "%.1f / 24h (%d mites in %.0fh)", entry.calculatedDailyDrop, entry.mitesCounted, entry.durationHours ?: 24f)
                    else -> "${entry.mitesCounted} mites"
                }
                Text("${entry.method.label}: $valueStr", style = MaterialTheme.typography.titleSmall)
                Text("Severity: ${entry.severityLevel.label}", style = MaterialTheme.typography.bodySmall, color = color, fontWeight = FontWeight.Bold)
            }
            IconButton(onClick = onDelete) {
                Icon(Icons.Filled.Delete, contentDescription = "Delete Varroa entry", modifier = Modifier.size(18.dp))
            }
        }
    }
}

@Composable
private fun TreatmentTimelineCard(
    treatment: TreatmentEntity,
    onMarkCompleted: () -> Unit,
    onDelete: () -> Unit
) {
    val hiveColors = LocalHiveColors.current
    val active = treatment.status == TreatmentStatus.ACTIVE
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.5.dp, if (active && !treatment.supersAllowed) hiveColors.danger else hiveColors.cardBorder)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "TREATMENT • ${UiDateFormatter.date(treatment.startedAt)}",
                    style = MaterialTheme.typography.labelMedium,
                    color = if (active) hiveColors.danger else hiveColors.success
                )
                IconButton(onClick = onDelete, modifier = Modifier.size(36.dp)) {
                    Icon(Icons.Filled.Delete, contentDescription = "Delete treatment", modifier = Modifier.size(18.dp))
                }
            }
            Text("${treatment.productName} (${treatment.dosage ?: "standard"})", style = MaterialTheme.typography.titleSmall)
            Text(
                text = "${treatment.targetCondition.label} • ${if (treatment.supersAllowed) "Supers Allowed" else "SUPERS OFF"} • ${treatment.status.label}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            treatment.plannedRemovalAt?.let {
                Text("Planned Removal: ${UiDateFormatter.date(it)}", style = MaterialTheme.typography.bodySmall)
            }
            if (active) {
                GloveSecondaryButton(
                    text = "MARK REMOVED / COMPLETED",
                    icon = Icons.Filled.CheckCircle,
                    onClick = onMarkCompleted,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

@Composable
private fun FeedingTimelineCard(feeding: FeedingEntity, onDelete: () -> Unit) {
    val hiveColors = LocalHiveColors.current
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.5.dp, hiveColors.cardBorder)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "FEEDING • ${UiDateFormatter.date(feeding.fedAt)}",
                    style = MaterialTheme.typography.labelMedium,
                    color = hiveColors.info
                )
                val displayQty = feeding.quantityNormalized / feeding.displayUnit.toBaseFactor
                Text(
                    text = "${feeding.feedType.label} • ${String.format(Locale.US, "%.1f", displayQty)} ${feeding.displayUnit.label}",
                    style = MaterialTheme.typography.titleSmall
                )
                feeding.feederType?.let {
                    Text(it.label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            IconButton(onClick = onDelete) {
                Icon(Icons.Filled.Delete, contentDescription = "Delete feeding", modifier = Modifier.size(18.dp))
            }
        }
    }
}

@Composable
private fun HarvestTimelineCard(
    harvest: HarvestEntity,
    unitSystem: app.hiveledger.android.data.model.UnitSystem,
    onDelete: () -> Unit
) {
    val hiveColors = LocalHiveColors.current
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.5.dp, hiveColors.success)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "HARVEST • ${UiDateFormatter.date(harvest.harvestedAt)}",
                    style = MaterialTheme.typography.labelMedium,
                    color = hiveColors.success
                )
                Text(
                    text = ApicultureCalculators.formatWeight(harvest.weightGrams, unitSystem) +
                        (harvest.floralSource?.let { " • $it" } ?: ""),
                    style = MaterialTheme.typography.titleMedium.copy(fontFamily = SpaceGroteskFamily)
                )
                val extras = buildList {
                    harvest.supersPulled?.let { add("$it super(s)") }
                    harvest.framesExtracted?.let { add("$it frames") }
                    harvest.moisturePercent?.let { add("${String.format(Locale.US, "%.1f", it)}% moisture") }
                    harvest.batchCode?.let { add("Batch $it") }
                }.joinToString(" • ")
                if (extras.isNotEmpty()) {
                    Text(extras, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            IconButton(onClick = onDelete) {
                Icon(Icons.Filled.Delete, contentDescription = "Delete harvest", modifier = Modifier.size(18.dp))
            }
        }
    }
}

@Composable
private fun QueenManagementDialog(
    hiveId: Long,
    queens: List<QueenEntity>,
    onDismiss: () -> Unit,
    onSaveQueen: (QueenEntity, Boolean) -> Unit
) {
    val currentQueen = queens.firstOrNull { it.isCurrent }
    val currentYear = Calendar.getInstance().get(Calendar.YEAR)
    var replaceMode by remember { mutableStateOf(currentQueen == null) }
    var yearText by remember(currentQueen, replaceMode) {
        mutableStateOf(if (replaceMode) currentYear.toString() else (currentQueen?.year ?: currentYear).toString())
    }
    val parsedYear = yearText.toIntOrNull() ?: currentYear
    var isMarked by remember(currentQueen, replaceMode) { mutableStateOf(if (replaceMode) true else currentQueen?.isMarked ?: true) }
    var markingColor by remember(parsedYear, currentQueen, replaceMode) {
        mutableStateOf(
            if (replaceMode) QueenMarkingColor.forYear(parsedYear)
            else currentQueen?.markingColor ?: QueenMarkingColor.forYear(parsedYear)
        )
    }
    var isClipped by remember(currentQueen, replaceMode) { mutableStateOf(if (replaceMode) false else currentQueen?.isClipped ?: false) }
    var race by remember(currentQueen, replaceMode) { mutableStateOf(if (replaceMode) "Italian" else currentQueen?.race ?: "") }
    var origin by remember(currentQueen, replaceMode) { mutableStateOf(if (replaceMode) QueenOrigin.PURCHASED else currentQueen?.origin ?: QueenOrigin.PURCHASED) }
    var notes by remember(currentQueen, replaceMode) { mutableStateOf(if (replaceMode) "" else currentQueen?.notes ?: "") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Queen Profile & History") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (currentQueen != null) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        GloveToggleTile(
                            label = "Edit Current",
                            selected = !replaceMode,
                            onClick = { replaceMode = false },
                            modifier = Modifier.weight(1f)
                        )
                        GloveToggleTile(
                            label = "Replace Queen",
                            selected = replaceMode,
                            onClick = { replaceMode = true },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                OutlinedTextField(
                    value = yearText,
                    onValueChange = {
                        yearText = it.filter { c -> c.isDigit() }.take(4)
                        yearText.toIntOrNull()?.let { yr -> markingColor = QueenMarkingColor.forYear(yr) }
                    },
                    label = { Text("Queen Year (Auto-suggests color)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                GloveToggleTile(
                    label = "Marked (${markingColor.label})",
                    subtitle = "International 5-year code for $parsedYear: ${QueenMarkingColor.forYear(parsedYear).label}",
                    selected = isMarked,
                    onClick = { isMarked = !isMarked }
                )

                if (isMarked) {
                    GloveSegmentedRow(
                        options = QueenMarkingColor.entries,
                        selected = markingColor,
                        labelProvider = { it.label },
                        onSelect = { markingColor = it }
                    )
                }

                GloveToggleTile(
                    label = "Clipped Wing",
                    selected = isClipped,
                    onClick = { isClipped = !isClipped }
                )

                OutlinedTextField(
                    value = race,
                    onValueChange = { race = it },
                    label = { Text("Race / Lineage (Italian, Carniolan, Buckfast...)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                GloveSegmentedRow(
                    options = QueenOrigin.entries,
                    selected = origin,
                    labelProvider = { it.label },
                    onSelect = { origin = it }
                )

                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Queen Notes") },
                    modifier = Modifier.fillMaxWidth()
                )

                if (queens.size > 1) {
                    FieldSectionHeader(title = "Past Queens (${queens.count { !it.isCurrent }})")
                    queens.filter { !it.isCurrent }.forEach { oldQ ->
                        Text(
                            text = "• ${oldQ.year ?: "?"} ${oldQ.markingColor?.label ?: "Unmarked"} (${oldQ.race ?: oldQ.origin.label}) — Retired ${oldQ.removedAt?.let { UiDateFormatter.date(it) } ?: ""}",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            }
        },
        confirmButton = {
            GlovePrimaryButton(
                text = if (replaceMode) "INSTALL NEW QUEEN" else "SAVE QUEEN",
                onClick = {
                    val entity = if (replaceMode || currentQueen == null) {
                        QueenEntity(
                            hiveId = hiveId,
                            year = parsedYear,
                            isMarked = isMarked,
                            markingColor = if (isMarked) markingColor else null,
                            isClipped = isClipped,
                            race = race.trim().takeIf { it.isNotEmpty() },
                            origin = origin,
                            isCurrent = true,
                            notes = notes.trim().takeIf { it.isNotEmpty() }
                        )
                    } else {
                        currentQueen.copy(
                            year = parsedYear,
                            isMarked = isMarked,
                            markingColor = if (isMarked) markingColor else null,
                            isClipped = isClipped,
                            race = race.trim().takeIf { it.isNotEmpty() },
                            origin = origin,
                            notes = notes.trim().takeIf { it.isNotEmpty() }
                        )
                    }
                    onSaveQueen(entity, replaceMode)
                }
            )
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
private fun HiveStatusDialog(
    hive: HiveEntity,
    onDismiss: () -> Unit,
    onConfirm: (ColonyStatus, DeadoutCause?) -> Unit
) {
    var status by remember { mutableStateOf(hive.status) }
    var cause by remember { mutableStateOf(hive.deadoutCause ?: DeadoutCause.UNKNOWN) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Update Colony Status") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                GloveSegmentedRow(
                    options = ColonyStatus.entries,
                    selected = status,
                    labelProvider = { it.label },
                    onSelect = { status = it },
                    toneProvider = {
                        when (it) {
                            ColonyStatus.ACTIVE -> TileTone.SUCCESS
                            ColonyStatus.DEADOUT -> TileTone.DANGER
                            else -> TileTone.AMBER
                        }
                    }
                )
                if (status == ColonyStatus.DEADOUT) {
                    Text(
                        text = "Cause of Death / Winter Loss Tag",
                        style = MaterialTheme.typography.titleSmall,
                        color = LocalHiveColors.current.danger
                    )
                    GloveSegmentedRow(
                        options = DeadoutCause.entries,
                        selected = cause,
                        labelProvider = { it.label },
                        onSelect = { cause = it },
                        toneProvider = { TileTone.DANGER }
                    )
                }
            }
        },
        confirmButton = {
            GlovePrimaryButton(
                text = "UPDATE STATUS",
                onClick = { onConfirm(status, if (status == ColonyStatus.DEADOUT) cause else null) }
            )
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
private fun MoveHiveDialog(
    hive: HiveEntity,
    apiaries: List<app.hiveledger.android.data.local.ApiaryEntity>,
    onDismiss: () -> Unit,
    onMove: (Long) -> Unit
) {
    var selectedApiaryId by remember { mutableStateOf(hive.apiaryId) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Move '${hive.name}' to Apiary") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                apiaries.forEach { ap ->
                    GloveToggleTile(
                        label = ap.name,
                        selected = selectedApiaryId == ap.id,
                        onClick = { selectedApiaryId = ap.id }
                    )
                }
            }
        },
        confirmButton = {
            GlovePrimaryButton(
                text = "MOVE HIVE",
                enabled = selectedApiaryId != hive.apiaryId,
                onClick = { onMove(selectedApiaryId) }
            )
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
