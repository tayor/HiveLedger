package app.hiveledger.android.ui.screens

import android.app.Activity
import android.net.Uri
import android.view.WindowManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.BugReport
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.ThumbUp
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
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
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.hiveledger.android.data.local.InspectionEntity
import app.hiveledger.android.data.model.BroodPattern
import app.hiveledger.android.data.model.DroneBroodStatus
import app.hiveledger.android.data.model.FoodStoreLevel
import app.hiveledger.android.data.model.HealthFlag
import app.hiveledger.android.data.model.InspectionQuickTags
import app.hiveledger.android.data.model.PhotoCategory
import app.hiveledger.android.data.model.Temperament
import app.hiveledger.android.data.model.UnitSystem
import app.hiveledger.android.data.model.WeatherCondition
import app.hiveledger.android.domain.ApicultureCalculators
import app.hiveledger.android.ui.components.FieldSectionHeader
import app.hiveledger.android.ui.components.GlovePrimaryButton
import app.hiveledger.android.ui.components.GloveSecondaryButton
import app.hiveledger.android.ui.components.GloveSegmentedRow
import app.hiveledger.android.ui.components.GloveStepper
import app.hiveledger.android.ui.components.GloveToggleTile
import app.hiveledger.android.ui.components.TileTone
import app.hiveledger.android.ui.components.UiDateFormatter
import app.hiveledger.android.ui.components.gloveGutter
import app.hiveledger.android.ui.components.gloveTargetHeight
import app.hiveledger.android.ui.theme.LocalHiveColors
import app.hiveledger.android.ui.theme.SpaceGroteskFamily
import app.hiveledger.android.ui.viewmodel.HiveLedgerUiState
import app.hiveledger.android.ui.viewmodel.HiveLedgerViewModel
import kotlin.math.roundToInt
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GloveInspectionScreen(
    hiveId: Long,
    uiState: HiveLedgerUiState,
    viewModel: HiveLedgerViewModel,
    onBack: () -> Unit,
    onLaunchInlineVarroa: (Long, Long?) -> Unit,
    onLaunchCamera: (Long, Long?) -> Unit
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val hiveColors = LocalHiveColors.current
    val gutter = gloveGutter()
    val hive = uiState.hives.firstOrNull { it.id == hiveId }

    var draft by remember { mutableStateOf<InspectionEntity?>(null) }
    var keepAwake by remember { mutableStateOf(uiState.preferences.keepScreenAwakeDuringInspection) }
    var prefilledHealthy by remember { mutableStateOf(false) }

    // Equipment delta state (initialized from Hive)
    var deepBoxes by remember(hive?.id) { mutableIntStateOf(hive?.deepBoxes ?: 2) }
    var mediumBoxes by remember(hive?.id) { mutableIntStateOf(hive?.mediumBoxes ?: 0) }
    var shallowSupers by remember(hive?.id) { mutableIntStateOf(hive?.shallowSupers ?: 0) }
    var hasExcluder by remember(hive?.id) { mutableStateOf(hive?.hasQueenExcluder ?: false) }
    var showEquipmentPanel by remember { mutableStateOf(false) }

    // Follow-up reminder selection
    var followUpDays by remember { mutableStateOf<Int?>(null) }
    var customFollowUpAt by remember { mutableStateOf<Long?>(null) }
    var showCustomFollowUpPicker by remember { mutableStateOf(false) }
    var showDateBackdatePicker by remember { mutableStateOf(false) }
    var showPhotoSourceDialog by remember { mutableStateOf(false) }

    // Load or create auto-saved Room draft immediately
    LaunchedEffect(hiveId) {
        draft = viewModel.getOrCreateInspectionDraft(hiveId)
    }

    // Keep Screen Awake during active inspection (PRD Section 4.3)
    DisposableEffect(keepAwake) {
        val window = (context as? Activity)?.window
        if (keepAwake) {
            window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        } else {
            window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
        onDispose {
            window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
    }

    val currentDraft = draft
    val attachedPhotos by remember(currentDraft?.id) {
        if (currentDraft != null) viewModel.observePhotosForInspection(currentDraft.id)
        else kotlinx.coroutines.flow.flowOf(emptyList())
    }.collectAsStateWithLifecycle(initialValue = emptyList())

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null && currentDraft != null) {
            viewModel.importPhotoFromUri(
                hiveId = hiveId,
                inspectionId = currentDraft.id,
                uri = uri,
                category = PhotoCategory.BROOD_PATTERN
            )
        }
    }

    fun updateDraft(transform: (InspectionEntity) -> InspectionEntity) {
        val current = draft ?: return
        val updated = transform(current).copy(updatedAt = System.currentTimeMillis())
        draft = updated
        viewModel.persistDraft(updated)
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = hive?.name ?: "Hive Inspection",
                            style = MaterialTheme.typography.titleLarge
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.clickable { showDateBackdatePicker = true }
                        ) {
                            Text(
                                text = currentDraft?.let { UiDateFormatter.dateTime(it.inspectedAt) } ?: "Loading...",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "• Draft auto-saved",
                                style = MaterialTheme.typography.bodySmall,
                                color = hiveColors.success
                            )
                        }
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.size(48.dp)) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back (draft preserved)")
                    }
                },
                actions = {
                    Surface(
                        modifier = Modifier
                            .padding(end = 6.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .testTag("prefill_healthy_button")
                            .clickable {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                prefilledHealthy = true
                                updateDraft {
                                    it.copy(
                                        eggsSeen = true,
                                        larvaeSeen = true,
                                        cappedBroodSeen = true,
                                        queenlessSuspected = false,
                                        swarmCellsSeen = false,
                                        broodPattern = BroodPattern.SOLID,
                                        droneBrood = DroneBroodStatus.NORMAL,
                                        honeyStores = FoodStoreLevel.ADEQUATE,
                                        pollenStores = FoodStoreLevel.ADEQUATE,
                                        colonyStrength = it.colonyStrength ?: 4,
                                        temperament = Temperament.CALM,
                                        healthFlagsCsv = HealthFlag.HEALTHY.name
                                    )
                                }
                            },
                        color = if (prefilledHealthy) hiveColors.successContainer else MaterialTheme.colorScheme.primaryContainer,
                        border = BorderStroke(1.5.dp, if (prefilledHealthy) hiveColors.success else MaterialTheme.colorScheme.primary)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(Icons.Filled.ThumbUp, contentDescription = "Prefill healthy baseline", modifier = Modifier.size(16.dp))
                            Text("Prefill OK", style = MaterialTheme.typography.labelSmall)
                        }
                    }

                    Surface(
                        modifier = Modifier
                            .padding(end = 8.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { keepAwake = !keepAwake },
                        color = if (keepAwake) hiveColors.warningContainer else MaterialTheme.colorScheme.surfaceVariant,
                        border = BorderStroke(1.5.dp, if (keepAwake) hiveColors.warning else hiveColors.cardBorder)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Icon(Icons.Filled.WbSunny, contentDescription = "Keep screen awake", modifier = Modifier.size(16.dp))
                            Text(if (keepAwake) "ON" else "OFF", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface)
            )
        },
        bottomBar = {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shadowElevation = 8.dp,
                border = BorderStroke(1.5.dp, hiveColors.strongBorder)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    GloveSecondaryButton(
                        text = "PHOTO (${attachedPhotos.size})",
                        icon = Icons.Filled.CameraAlt,
                        onClick = { showPhotoSourceDialog = true },
                        modifier = Modifier.weight(0.85f),
                        testTagName = "inspection_photo_button"
                    )
                    GlovePrimaryButton(
                        text = "SAVE INSPECTION",
                        icon = Icons.Filled.Check,
                        enabled = currentDraft != null,
                        containerColor = hiveColors.success,
                        onClick = {
                            val d = currentDraft ?: return@GlovePrimaryButton
                            viewModel.finalizeInspection(
                                inspection = d,
                                deepBoxes = deepBoxes,
                                mediumBoxes = mediumBoxes,
                                shallowSupers = shallowSupers,
                                hasExcluder = hasExcluder,
                                followUpDays = followUpDays,
                                customFollowUpAt = customFollowUpAt,
                                onDone = onBack
                            )
                        },
                        modifier = Modifier.weight(1.3f),
                        testTagName = "save_inspection_button"
                    )
                }
            }
        }
    ) { padding ->
        if (currentDraft == null) {
            Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                Text("Preparing draft...")
            }
            return@Scaffold
        }

        val healthFlags = currentDraft.parsedHealthFlags()
        val selectedQuickTags = currentDraft.parsedQuickTags().toSet()

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(gutter)
        ) {
            if (prefilledHealthy) {
                item {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = hiveColors.successContainer,
                        border = BorderStroke(1.5.dp, hiveColors.success),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Healthy baseline prefilled — verify and tap any exceptions below.",
                            style = MaterialTheme.typography.bodySmall,
                            color = hiveColors.onSuccessContainer,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }
            }

            // 1. QUEEN & BROOD
            item {
                FieldSectionHeader(
                    title = "1. Queen & Brood",
                    subtitle = "Tap all observed signs (no typing required)"
                )
            }
            item {
                Column(verticalArrangement = Arrangement.spacedBy(gutter)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(gutter)) {
                        GloveToggleTile(
                            label = "QUEEN SEEN",
                            selected = currentDraft.queenSeen,
                            onClick = { updateDraft { it.copy(queenSeen = !it.queenSeen) } },
                            tone = TileTone.SUCCESS,
                            modifier = Modifier.weight(1f),
                            testTagName = "tile_queen_seen"
                        )
                        GloveToggleTile(
                            label = "EGGS SEEN",
                            subtitle = "Laid <= 3d ago",
                            selected = currentDraft.eggsSeen,
                            onClick = { updateDraft { it.copy(eggsSeen = !it.eggsSeen) } },
                            tone = TileTone.SUCCESS,
                            modifier = Modifier.weight(1f),
                            testTagName = "tile_eggs_seen"
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(gutter)) {
                        GloveToggleTile(
                            label = "OPEN LARVAE",
                            selected = currentDraft.larvaeSeen,
                            onClick = { updateDraft { it.copy(larvaeSeen = !it.larvaeSeen) } },
                            tone = TileTone.SUCCESS,
                            modifier = Modifier.weight(1f)
                        )
                        GloveToggleTile(
                            label = "CAPPED BROOD",
                            selected = currentDraft.cappedBroodSeen,
                            onClick = { updateDraft { it.copy(cappedBroodSeen = !it.cappedBroodSeen) } },
                            tone = TileTone.SUCCESS,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(gutter)) {
                        GloveToggleTile(
                            label = "QUEEN CUPS",
                            selected = currentDraft.queenCupsSeen,
                            onClick = { updateDraft { it.copy(queenCupsSeen = !it.queenCupsSeen) } },
                            tone = TileTone.AMBER,
                            modifier = Modifier.weight(1f)
                        )
                        GloveToggleTile(
                            label = "SWARM CELLS",
                            subtitle = "Warning",
                            selected = currentDraft.swarmCellsSeen,
                            onClick = { updateDraft { it.copy(swarmCellsSeen = !it.swarmCellsSeen) } },
                            tone = TileTone.DANGER,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(gutter)) {
                        GloveToggleTile(
                            label = "SUPERSEDURE",
                            selected = currentDraft.supersedureCellsSeen,
                            onClick = { updateDraft { it.copy(supersedureCellsSeen = !it.supersedureCellsSeen) } },
                            tone = TileTone.AMBER,
                            modifier = Modifier.weight(1f)
                        )
                        GloveToggleTile(
                            label = "QUEENLESS?",
                            subtitle = "Alert",
                            selected = currentDraft.queenlessSuspected,
                            onClick = { updateDraft { it.copy(queenlessSuspected = !it.queenlessSuspected) } },
                            tone = TileTone.DANGER,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            item {
                val frames = currentDraft.broodFrames ?: 0f
                GloveStepper(
                    label = "Brood Frames",
                    subtitle = "0.5 frame steps",
                    valueDisplay = String.format(Locale.US, "%.1f", frames),
                    onDecrement = {
                        val next = (frames - 0.5f).coerceAtLeast(0f)
                        updateDraft { it.copy(broodFrames = next) }
                    },
                    onIncrement = {
                        val next = (frames + 0.5f).coerceAtMost(20f)
                        updateDraft { it.copy(broodFrames = next) }
                    },
                    decrementEnabled = frames > 0f,
                    incrementEnabled = frames < 20f,
                    testTagPrefix = "brood_frames"
                )
            }

            item {
                Text("Brood Pattern", style = MaterialTheme.typography.titleSmall)
                Spacer(Modifier.height(6.dp))
                GloveSegmentedRow(
                    options = BroodPattern.entries,
                    selected = currentDraft.broodPattern,
                    labelProvider = { it.label },
                    onSelect = { pat -> updateDraft { it.copy(broodPattern = pat) } },
                    toneProvider = {
                        when (it) {
                            BroodPattern.SOLID, BroodPattern.GOOD -> TileTone.SUCCESS
                            BroodPattern.SPOTTY, BroodPattern.NONE -> TileTone.DANGER
                        }
                    }
                )
            }

            item {
                Text("Drone Brood", style = MaterialTheme.typography.titleSmall)
                Spacer(Modifier.height(6.dp))
                GloveSegmentedRow(
                    options = DroneBroodStatus.entries,
                    selected = currentDraft.droneBrood,
                    labelProvider = { it.label },
                    onSelect = { status -> updateDraft { it.copy(droneBrood = status) } },
                    toneProvider = { if (it == DroneBroodStatus.DRONE_LAYER) TileTone.DANGER else TileTone.AMBER }
                )
            }

            // 2. FOOD STORES
            item { FieldSectionHeader(title = "2. Food Stores") }
            item {
                Text("Honey / Nectar Stores", style = MaterialTheme.typography.titleSmall)
                Spacer(Modifier.height(6.dp))
                GloveSegmentedRow(
                    options = FoodStoreLevel.entries,
                    selected = currentDraft.honeyStores,
                    labelProvider = { it.label },
                    onSelect = { lvl -> updateDraft { it.copy(honeyStores = lvl) } },
                    toneProvider = {
                        when (it) {
                            FoodStoreLevel.ABUNDANT, FoodStoreLevel.ADEQUATE -> TileTone.SUCCESS
                            FoodStoreLevel.LOW -> TileTone.AMBER
                            FoodStoreLevel.STARVING -> TileTone.DANGER
                        }
                    }
                )
            }
            item {
                Text("Pollen Stores", style = MaterialTheme.typography.titleSmall)
                Spacer(Modifier.height(6.dp))
                GloveSegmentedRow(
                    options = listOf(FoodStoreLevel.ABUNDANT, FoodStoreLevel.ADEQUATE, FoodStoreLevel.LOW),
                    selected = currentDraft.pollenStores,
                    labelProvider = { it.label },
                    onSelect = { lvl -> updateDraft { it.copy(pollenStores = lvl) } },
                    toneProvider = { if (it == FoodStoreLevel.LOW) TileTone.AMBER else TileTone.SUCCESS }
                )
            }

            // 3. COLONY STRENGTH & TEMPERAMENT
            item { FieldSectionHeader(title = "3. Colony Strength & Behavior") }
            item {
                Text("Colony Strength (1 Critical — 5 Booming)", style = MaterialTheme.typography.titleSmall)
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    (1..5).forEach { score ->
                        val selected = currentDraft.colonyStrength == score
                        val activeBg = when (score) {
                            1, 2 -> hiveColors.danger
                            3 -> MaterialTheme.colorScheme.primary
                            else -> hiveColors.success
                        }
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = gloveTargetHeight(primary = false))
                                .clip(RoundedCornerShape(14.dp))
                                .testTag("strength_$score")
                                .clickable {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    updateDraft { it.copy(colonyStrength = score) }
                                },
                            shape = RoundedCornerShape(14.dp),
                            color = if (selected) activeBg else MaterialTheme.colorScheme.surface,
                            border = BorderStroke(if (selected) 3.dp else 1.5.dp, if (selected) hiveColors.strongBorder else hiveColors.cardBorder)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = score.toString(),
                                    style = MaterialTheme.typography.headlineMedium.copy(
                                        fontFamily = SpaceGroteskFamily,
                                        fontSize = 26.sp
                                    ),
                                    color = if (selected) androidx.compose.ui.graphics.Color.White else MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
            }

            item {
                val bees = currentDraft.framesOfBees ?: 0f
                GloveStepper(
                    label = "Frames of Bees (Optional)",
                    valueDisplay = String.format(Locale.US, "%.0f", bees),
                    onDecrement = { updateDraft { it.copy(framesOfBees = (bees - 1f).coerceAtLeast(0f)) } },
                    onIncrement = { updateDraft { it.copy(framesOfBees = (bees + 1f).coerceAtMost(30f)) } },
                    decrementEnabled = bees > 0f,
                    incrementEnabled = bees < 30f
                )
            }

            item {
                Text("Temperament", style = MaterialTheme.typography.titleSmall)
                Spacer(Modifier.height(6.dp))
                GloveSegmentedRow(
                    options = Temperament.entries,
                    selected = currentDraft.temperament,
                    labelProvider = { it.label },
                    onSelect = { t -> updateDraft { it.copy(temperament = t) } },
                    toneProvider = {
                        when (it) {
                            Temperament.CALM -> TileTone.SUCCESS
                            Temperament.ACTIVE -> TileTone.AMBER
                            Temperament.DEFENSIVE, Temperament.AGGRESSIVE -> TileTone.DANGER
                        }
                    }
                )
            }

            // 4. HEALTH / PESTS & INLINE VARROA
            item { FieldSectionHeader(title = "4. Health, Pests & Varroa") }
            item {
                val pairs = HealthFlag.entries.chunked(2)
                Column(verticalArrangement = Arrangement.spacedBy(gutter)) {
                    pairs.forEach { rowFlags ->
                        Row(horizontalArrangement = Arrangement.spacedBy(gutter)) {
                            rowFlags.forEach { flag ->
                                val isSelected = healthFlags.contains(flag)
                                GloveToggleTile(
                                    label = flag.label,
                                    selected = isSelected,
                                    tone = if (flag.isAlert) TileTone.DANGER else TileTone.SUCCESS,
                                    onClick = {
                                        val next = healthFlags.toMutableSet()
                                        if (flag == HealthFlag.HEALTHY) {
                                            if (isSelected) next.remove(flag) else {
                                                next.clear()
                                                next.add(HealthFlag.HEALTHY)
                                            }
                                        } else {
                                            next.remove(HealthFlag.HEALTHY)
                                            if (isSelected) next.remove(flag) else next.add(flag)
                                        }
                                        updateDraft { it.copy(healthFlagsCsv = next.joinToString(",") { f -> f.name }) }
                                    },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            if (rowFlags.size == 1) Spacer(Modifier.weight(1f))
                        }
                    }
                }
            }

            item {
                GloveSecondaryButton(
                    text = "+ RECORD VARROA WASH / STICKY BOARD",
                    icon = Icons.Filled.BugReport,
                    borderColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.primary,
                    onClick = { onLaunchInlineVarroa(hiveId, currentDraft.id) },
                    modifier = Modifier.fillMaxWidth(),
                    testTagName = "inline_varroa_button"
                )
            }

            // 5. EQUIPMENT STACK & AMBIENT WEATHER
            item {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.5.dp, hiveColors.cardBorder),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { showEquipmentPanel = !showEquipmentPanel }
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("5. EQUIPMENT STACK & WEATHER", style = MaterialTheme.typography.titleSmall)
                            Text(
                                text = "Current: ${deepBoxes}D / ${mediumBoxes}M / ${shallowSupers}S" +
                                    (if (hasExcluder) " +QE" else "") +
                                    (currentDraft.weatherCondition?.let { " • ${it.label}" } ?: ""),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Icon(
                            if (showEquipmentPanel) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                            contentDescription = "Toggle equipment and weather panel"
                        )
                    }
                }
            }

            if (showEquipmentPanel) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(gutter)) {
                        GloveStepper(
                            label = "Deep Brood Boxes",
                            valueDisplay = deepBoxes.toString(),
                            onDecrement = { if (deepBoxes > 0) deepBoxes-- },
                            onIncrement = { if (deepBoxes < 6) deepBoxes++ },
                            decrementEnabled = deepBoxes > 0
                        )
                        GloveStepper(
                            label = "Medium Boxes",
                            valueDisplay = mediumBoxes.toString(),
                            onDecrement = { if (mediumBoxes > 0) mediumBoxes-- },
                            onIncrement = { if (mediumBoxes < 6) mediumBoxes++ },
                            decrementEnabled = mediumBoxes > 0
                        )
                        GloveStepper(
                            label = "Shallow Honey Supers",
                            valueDisplay = shallowSupers.toString(),
                            onDecrement = { if (shallowSupers > 0) shallowSupers-- },
                            onIncrement = { if (shallowSupers < 8) shallowSupers++ },
                            decrementEnabled = shallowSupers > 0
                        )
                        GloveToggleTile(
                            label = "Queen Excluder On",
                            selected = hasExcluder,
                            onClick = { hasExcluder = !hasExcluder }
                        )
                        Text("Ambient Weather (Offline)", style = MaterialTheme.typography.titleSmall)
                        GloveSegmentedRow(
                            options = WeatherCondition.entries,
                            selected = currentDraft.weatherCondition,
                            labelProvider = { it.label },
                            onSelect = { w -> updateDraft { it.copy(weatherCondition = w) } }
                        )
                        val tempC = currentDraft.ambientTempC ?: 22f
                        GloveStepper(
                            label = "Ambient Temp",
                            valueDisplay = ApicultureCalculators.formatTemperature(tempC, uiState.preferences.unitSystem),
                            onDecrement = { updateDraft { it.copy(ambientTempC = (tempC - 1f).coerceAtLeast(-10f)) } },
                            onIncrement = { updateDraft { it.copy(ambientTempC = (tempC + 1f).coerceAtMost(48f)) } }
                        )
                    }
                }
            }

            // 6. QUICK NOTES & TAGS
            item { FieldSectionHeader(title = "6. Quick Tags & Notes") }
            item {
                Column(verticalArrangement = Arrangement.spacedBy(gutter)) {
                    InspectionQuickTags.all.chunked(2).forEach { pair ->
                        Row(horizontalArrangement = Arrangement.spacedBy(gutter)) {
                            pair.forEach { tag ->
                                val selected = selectedQuickTags.contains(tag)
                                GloveToggleTile(
                                    label = tag,
                                    selected = selected,
                                    tone = TileTone.INFO,
                                    onClick = {
                                        val next = selectedQuickTags.toMutableSet()
                                        if (selected) next.remove(tag) else next.add(tag)
                                        updateDraft { it.copy(quickTagsJson = next.joinToString("|")) }
                                    },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            if (pair.size == 1) Spacer(Modifier.weight(1f))
                        }
                    }
                    OutlinedTextField(
                        value = currentDraft.notes ?: "",
                        onValueChange = { txt -> updateDraft { it.copy(notes = txt) } },
                        label = { Text("Optional Free-Text Field Notes") },
                        minLines = 2,
                        maxLines = 5,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            // 7. FOLLOW-UP REMINDER CHIPS
            item {
                FieldSectionHeader(
                    title = "7. Follow-Up Reminder",
                    subtitle = "Automatically schedules a local offline notification"
                )
            }
            item {
                val options = listOf(null to "None", 3 to "+3 Days", 7 to "+7 Days", 10 to "+10 Days", 14 to "+14 Days")
                Column(verticalArrangement = Arrangement.spacedBy(gutter)) {
                    options.chunked(3).forEach { rowOpts ->
                        Row(horizontalArrangement = Arrangement.spacedBy(gutter)) {
                            rowOpts.forEach { (days, label) ->
                                val selected = customFollowUpAt == null && followUpDays == days
                                GloveToggleTile(
                                    label = label,
                                    selected = selected,
                                    onClick = {
                                        customFollowUpAt = null
                                        followUpDays = days
                                    },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            if (rowOpts.size < 3) {
                                GloveToggleTile(
                                    label = customFollowUpAt?.let { UiDateFormatter.monthDay(it) } ?: "Custom",
                                    icon = Icons.Filled.Schedule,
                                    selected = customFollowUpAt != null,
                                    onClick = { showCustomFollowUpPicker = true },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(24.dp)) }
        }
    }

    if (showPhotoSourceDialog && currentDraft != null) {
        AlertDialog(
            onDismissRequest = { showPhotoSourceDialog = false },
            title = { Text("Attach Inspection Photo") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    GlovePrimaryButton(
                        text = "TAKE PHOTO (CAMERAX)",
                        icon = Icons.Filled.CameraAlt,
                        onClick = {
                            showPhotoSourceDialog = false
                            onLaunchCamera(hiveId, currentDraft.id)
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                    GloveSecondaryButton(
                        text = "CHOOSE FROM GALLERY",
                        icon = Icons.Filled.PhotoLibrary,
                        onClick = {
                            showPhotoSourceDialog = false
                            photoPickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {},
            dismissButton = { TextButton(onClick = { showPhotoSourceDialog = false }) { Text("Cancel") } }
        )
    }

    if (showDateBackdatePicker && currentDraft != null) {
        val datePickerState = rememberDatePickerState(initialSelectedDateMillis = currentDraft.inspectedAt)
        DatePickerDialog(
            onDismissRequest = { showDateBackdatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    datePickerState.selectedDateMillis?.let { picked ->
                        updateDraft { it.copy(inspectedAt = picked) }
                    }
                    showDateBackdatePicker = false
                }) { Text("Set Date") }
            },
            dismissButton = { TextButton(onClick = { showDateBackdatePicker = false }) { Text("Cancel") } }
        ) {
            DatePicker(state = datePickerState)
        }
    }

    if (showCustomFollowUpPicker) {
        val pickerState = rememberDatePickerState(
            initialSelectedDateMillis = System.currentTimeMillis() + 7L * 24L * 60L * 60L * 1000L
        )
        DatePickerDialog(
            onDismissRequest = { showCustomFollowUpPicker = false },
            confirmButton = {
                TextButton(onClick = {
                    pickerState.selectedDateMillis?.let { picked ->
                        // Set reminder to 9:00 AM on selected date
                        customFollowUpAt = picked + 9L * 60L * 60L * 1000L
                        followUpDays = null
                    }
                    showCustomFollowUpPicker = false
                }) { Text("Set Reminder") }
            },
            dismissButton = { TextButton(onClick = { showCustomFollowUpPicker = false }) { Text("Cancel") } }
        ) {
            DatePicker(state = pickerState)
        }
    }
}
