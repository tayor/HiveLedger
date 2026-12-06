package app.hiveledger.android.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.BugReport
import androidx.compose.material.icons.filled.Checklist
import androidx.compose.material.icons.filled.GroupWork
import androidx.compose.material.icons.filled.Hive
import androidx.compose.material.icons.filled.LocalDrink
import androidx.compose.material.icons.filled.MedicalServices
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import app.hiveledger.android.data.local.HiveEntity
import app.hiveledger.android.data.local.QueenEntity
import app.hiveledger.android.data.model.BottomBoardType
import app.hiveledger.android.data.model.ColonyOrigin
import app.hiveledger.android.data.model.ColonyStatus
import app.hiveledger.android.data.model.HiveColorPalette
import app.hiveledger.android.data.model.HiveType
import app.hiveledger.android.data.model.QueenMarkingColor
import app.hiveledger.android.data.model.QueenOrigin
import app.hiveledger.android.data.model.VarroaSeverity
import app.hiveledger.android.ui.components.EmptyStateCard
import app.hiveledger.android.ui.components.FieldSectionHeader
import app.hiveledger.android.ui.components.GlovePrimaryButton
import app.hiveledger.android.ui.components.GloveSecondaryButton
import app.hiveledger.android.ui.components.GloveSegmentedRow
import app.hiveledger.android.ui.components.GloveStepper
import app.hiveledger.android.ui.components.GloveToggleTile
import app.hiveledger.android.ui.components.QueenMarkingBadge
import app.hiveledger.android.ui.components.StatusBadge
import app.hiveledger.android.ui.components.UiDateFormatter
import app.hiveledger.android.ui.components.gloveGutter
import app.hiveledger.android.ui.theme.LocalHiveColors
import app.hiveledger.android.ui.theme.SpaceGroteskFamily
import app.hiveledger.android.ui.viewmodel.HiveLedgerUiState
import java.util.Calendar
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ApiaryDetailScreen(
    apiaryId: Long,
    uiState: HiveLedgerUiState,
    onBack: () -> Unit,
    onOpenHive: (Long) -> Unit,
    onLaunchInspect: (Long) -> Unit,
    onLaunchVarroa: (Long) -> Unit,
    onLaunchFeed: (Long) -> Unit,
    onLaunchTreat: (Long) -> Unit,
    onLaunchHarvest: (Long) -> Unit,
    onLaunchBulkAction: (Long) -> Unit,
    onSaveHive: (HiveEntity, QueenEntity?) -> Unit
) {
    val hiveColors = LocalHiveColors.current
    val gutter = gloveGutter()
    val apiary = uiState.apiaries.firstOrNull { it.id == apiaryId }
    val hives = remember(uiState.hives, apiaryId) { uiState.hives.filter { it.apiaryId == apiaryId } }

    var showAddHiveDialog by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = apiary?.name ?: "Apiary",
                            style = MaterialTheme.typography.titleLarge
                        )
                        Text(
                            text = "${hives.size} hives in yard",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.size(48.dp)) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back to Apiaries")
                    }
                },
                actions = {
                    if (hives.isNotEmpty()) {
                        Surface(
                            modifier = Modifier
                                .padding(end = 8.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .testTag("bulk_action_button")
                                .clickable { onLaunchBulkAction(apiaryId) },
                            color = MaterialTheme.colorScheme.primaryContainer,
                            border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    Icons.Filled.GroupWork,
                                    contentDescription = "Bulk Yard Action",
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.size(20.dp)
                                )
                                Text(
                                    text = "BULK",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                        }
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
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(gutter)
                ) {
                    GlovePrimaryButton(
                        text = "ADD HIVE",
                        icon = Icons.Filled.Add,
                        onClick = { showAddHiveDialog = true },
                        modifier = Modifier.weight(1f),
                        testTagName = "add_hive_button"
                    )
                    if (hives.isNotEmpty()) {
                        GloveSecondaryButton(
                            text = "BULK YARD",
                            icon = Icons.Filled.GroupWork,
                            onClick = { onLaunchBulkAction(apiaryId) },
                            modifier = Modifier.weight(0.9f)
                        )
                    }
                }
            }

            if (hives.isEmpty()) {
                item {
                    EmptyStateCard(
                        icon = Icons.Filled.Hive,
                        title = "No Hives in ${apiary?.name ?: "This Yard"}",
                        message = "Add your first colony with its painted box color, equipment stack, and queen year to start 30-second gloved inspections."
                    )
                }
            } else {
                item {
                    FieldSectionHeader(
                        title = "Colonies (${hives.size})",
                        subtitle = "Tap a hive card for full timeline, or tap INSPECT directly"
                    )
                }
                items(hives, key = { it.id }) { hive ->
                    val currentQueen = uiState.queens.firstOrNull { it.hiveId == hive.id && it.isCurrent }
                    val lastInspection = uiState.inspections.firstOrNull { it.hiveId == hive.id }
                    val lastVarroa = uiState.varroaCounts.firstOrNull { it.hiveId == hive.id }
                    val activeWarnings = uiState.treatments.filter { it.hiveId == hive.id && it.requiresHoneySuperWarning() }

                    HiveYardCard(
                        hive = hive,
                        queen = currentQueen,
                        lastInspectionAt = lastInspection?.inspectedAt,
                        lastStrength = lastInspection?.colonyStrength,
                        lastVarroaText = lastVarroa?.let { v ->
                            when {
                                v.calculatedPercent != null -> String.format(Locale.US, "%.2f%%", v.calculatedPercent)
                                v.calculatedDailyDrop != null -> String.format(Locale.US, "%.1f/24h", v.calculatedDailyDrop)
                                else -> "${v.mitesCounted} mites"
                            }
                        },
                        lastVarroaSeverity = lastVarroa?.severityLevel,
                        hasSupersOffWarning = activeWarnings.isNotEmpty(),
                        onOpenHive = { onOpenHive(hive.id) },
                        onInspect = { onLaunchInspect(hive.id) },
                        onVarroa = { onLaunchVarroa(hive.id) },
                        onFeed = { onLaunchFeed(hive.id) },
                        onTreat = { onLaunchTreat(hive.id) },
                        onHarvest = { onLaunchHarvest(hive.id) }
                    )
                }
            }

            item { Spacer(Modifier.height(24.dp)) }
        }
    }

    if (showAddHiveDialog) {
        HiveEditorDialog(
            apiaryId = apiaryId,
            existingHives = uiState.hives,
            initial = null,
            onDismiss = { showAddHiveDialog = false },
            onSave = { hive, queen ->
                onSaveHive(hive, queen)
                showAddHiveDialog = false
            }
        )
    }
}

@Composable
private fun HiveYardCard(
    hive: HiveEntity,
    queen: QueenEntity?,
    lastInspectionAt: Long?,
    lastStrength: Int?,
    lastVarroaText: String?,
    lastVarroaSeverity: VarroaSeverity?,
    hasSupersOffWarning: Boolean,
    onOpenHive: () -> Unit,
    onInspect: () -> Unit,
    onVarroa: () -> Unit,
    onFeed: () -> Unit,
    onTreat: () -> Unit,
    onHarvest: () -> Unit
) {
    val hiveColors = LocalHiveColors.current
    val tagColor = HiveColorPalette.parseColor(hive.colorTagHex)

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("hive_card_${hive.id}")
            .clickable(onClick = onOpenHive),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(
            width = if (hasSupersOffWarning) 2.dp else 1.5.dp,
            color = if (hasSupersOffWarning) hiveColors.danger else hiveColors.strongBorder
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Painted physical box color swatch indicator
                Box(
                    modifier = Modifier
                        .width(14.dp)
                        .height(52.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(tagColor)
                        .border(1.5.dp, hiveColors.strongBorder, RoundedCornerShape(6.dp))
                )
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = hive.name,
                            style = MaterialTheme.typography.headlineSmall.copy(fontFamily = SpaceGroteskFamily)
                        )
                        val statusColors = when (hive.status) {
                            ColonyStatus.ACTIVE -> Triple(hiveColors.successContainer, hiveColors.onSuccessContainer, hiveColors.success)
                            ColonyStatus.QUEENLESS, ColonyStatus.WEAK -> Triple(hiveColors.warningContainer, hiveColors.onWarningContainer, hiveColors.warning)
                            ColonyStatus.DEADOUT -> Triple(hiveColors.dangerContainer, hiveColors.onDangerContainer, hiveColors.danger)
                            else -> Triple(MaterialTheme.colorScheme.surfaceVariant, MaterialTheme.colorScheme.onSurface, hiveColors.cardBorder)
                        }
                        StatusBadge(
                            text = hive.status.label,
                            containerColor = statusColors.first,
                            contentColor = statusColors.second,
                            borderColor = statusColors.third
                        )
                    }
                    Text(
                        text = "${hive.hiveType.label} • ${hive.deepBoxes}D / ${hive.mediumBoxes}M / ${hive.shallowSupers}S" +
                            if (hive.hasQueenExcluder) " • QE" else "",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Badges row: Queen, Varroa, Strength, Last Inspection
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                QueenMarkingBadge(queen = queen)
                if (lastVarroaText != null && lastVarroaSeverity != null) {
                    val vColors = when (lastVarroaSeverity) {
                        VarroaSeverity.LOW -> Triple(hiveColors.successContainer, hiveColors.onSuccessContainer, hiveColors.success)
                        VarroaSeverity.CAUTION -> Triple(hiveColors.warningContainer, hiveColors.onWarningContainer, hiveColors.warning)
                        VarroaSeverity.ACTION_REQUIRED -> Triple(hiveColors.dangerContainer, hiveColors.onDangerContainer, hiveColors.danger)
                    }
                    StatusBadge(
                        text = "Mites: $lastVarroaText",
                        containerColor = vColors.first,
                        contentColor = vColors.second,
                        borderColor = vColors.third
                    )
                }
            }

            if (hasSupersOffWarning) {
                StatusBadge(
                    text = "ACTIVE TREATMENT — SUPERS OFF",
                    containerColor = hiveColors.dangerContainer,
                    contentColor = hiveColors.onDangerContainer,
                    borderColor = hiveColors.danger,
                    icon = Icons.Filled.Warning
                )
            }

            val metaLine = buildString {
                append("Last inspected: ")
                append(lastInspectionAt?.let { UiDateFormatter.date(it) } ?: "Not yet")
                if (lastStrength != null) append("  •  Strength: $lastStrength/5")
            }
            Text(
                text = metaLine,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            // 1-tap 72dp Glove-First INSPECT primary CTA
            GlovePrimaryButton(
                text = "INSPECT ${hive.name.uppercase()}",
                icon = Icons.Filled.Checklist,
                onClick = onInspect,
                modifier = Modifier.fillMaxWidth(),
                testTagName = "inspect_hive_${hive.id}"
            )

            // Quick secondary glove actions row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                QuickYardChip("Varroa", Icons.Filled.BugReport, onVarroa, Modifier.weight(1f))
                QuickYardChip("Feed", Icons.Filled.LocalDrink, onFeed, Modifier.weight(1f))
                QuickYardChip("Treat", Icons.Filled.MedicalServices, onTreat, Modifier.weight(1f))
                QuickYardChip("Harvest", Icons.Filled.WaterDrop, onHarvest, Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun QuickYardChip(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val hiveColors = LocalHiveColors.current
    Surface(
        modifier = modifier
            .height(54.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(1.5.dp, hiveColors.cardBorder)
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(icon, contentDescription = label, modifier = Modifier.size(18.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
fun HiveEditorDialog(
    apiaryId: Long,
    existingHives: List<HiveEntity>,
    initial: HiveEntity?,
    onDismiss: () -> Unit,
    onSave: (HiveEntity, QueenEntity?) -> Unit
) {
    val currentYear = Calendar.getInstance().get(Calendar.YEAR)
    var name by remember(initial) { mutableStateOf(initial?.name ?: "") }
    var colorHex by remember(initial) { mutableStateOf(initial?.colorTagHex ?: HiveColorPalette.swatches.first().first) }
    var hiveType by remember(initial) { mutableStateOf(initial?.hiveType ?: HiveType.LANGSTROTH_10) }
    var origin by remember(initial) { mutableStateOf(initial?.origin ?: ColonyOrigin.NUCLEUS) }
    var bottomBoard by remember(initial) { mutableStateOf(initial?.bottomBoardType ?: BottomBoardType.SCREENED) }
    var deepBoxes by remember(initial) { mutableIntStateOf(initial?.deepBoxes ?: 2) }
    var mediumBoxes by remember(initial) { mutableIntStateOf(initial?.mediumBoxes ?: 0) }
    var shallowSupers by remember(initial) { mutableIntStateOf(initial?.shallowSupers ?: 0) }
    var hasQueenExcluder by remember(initial) { mutableStateOf(initial?.hasQueenExcluder ?: false) }
    var notes by remember(initial) { mutableStateOf(initial?.notes ?: "") }

    // Initial Queen fields (when creating new hive)
    var addInitialQueen by remember { mutableStateOf(initial == null) }
    var queenYearText by remember { mutableStateOf(currentYear.toString()) }
    var queenMarked by remember { mutableStateOf(true) }
    var queenRace by remember { mutableStateOf("Italian") }
    var queenOrigin by remember { mutableStateOf(QueenOrigin.PURCHASED) }

    val parsedQueenYear = queenYearText.toIntOrNull() ?: currentYear
    val autoQueenColor = QueenMarkingColor.forYear(parsedQueenYear)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (initial == null) "Add Hive" else "Edit ${initial.name}",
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
                    label = { Text("Hive Identifier / Name *") },
                    placeholder = { Text("e.g., H-01, Blue Langstroth") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("hive_name_input")
                )

                Text("Box Color Tag", style = MaterialTheme.typography.titleSmall)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    HiveColorPalette.swatches.take(6).forEach { (hex, label) ->
                        val selected = colorHex == hex
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(HiveColorPalette.parseColor(hex))
                                .border(
                                    width = if (selected) 3.5.dp else 1.5.dp,
                                    color = if (selected) MaterialTheme.colorScheme.onBackground else Color.Gray,
                                    shape = CircleShape
                                )
                                .clickable { colorHex = hex }
                        )
                    }
                }

                Text("Hive Type", style = MaterialTheme.typography.titleSmall)
                GloveSegmentedRow(
                    options = HiveType.entries,
                    selected = hiveType,
                    labelProvider = { it.label },
                    onSelect = { hiveType = it }
                )

                Text("Equipment Stack", style = MaterialTheme.typography.titleSmall)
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
                    label = "Queen Excluder Installed",
                    selected = hasQueenExcluder,
                    onClick = { hasQueenExcluder = !hasQueenExcluder }
                )

                Text("Bottom Board", style = MaterialTheme.typography.titleSmall)
                GloveSegmentedRow(
                    options = BottomBoardType.entries,
                    selected = bottomBoard,
                    labelProvider = { it.label },
                    onSelect = { bottomBoard = it }
                )

                Text("Colony Origin", style = MaterialTheme.typography.titleSmall)
                GloveSegmentedRow(
                    options = ColonyOrigin.entries,
                    selected = origin,
                    labelProvider = { it.label },
                    onSelect = { origin = it }
                )

                if (initial == null) {
                    GloveToggleTile(
                        label = "Record Initial Queen Profile",
                        subtitle = "Auto color for $parsedQueenYear: ${autoQueenColor.label}",
                        selected = addInitialQueen,
                        onClick = { addInitialQueen = !addInitialQueen }
                    )
                    if (addInitialQueen) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = queenYearText,
                                onValueChange = { queenYearText = it.filter { ch -> ch.isDigit() }.take(4) },
                                label = { Text("Queen Year") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = queenRace,
                                onValueChange = { queenRace = it },
                                label = { Text("Lineage / Race") },
                                singleLine = true,
                                modifier = Modifier.weight(1.3f)
                            )
                        }
                        GloveToggleTile(
                            label = "Marked (${autoQueenColor.label} — International Code)",
                            selected = queenMarked,
                            onClick = { queenMarked = !queenMarked }
                        )
                    }
                }

                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Notes") },
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            GlovePrimaryButton(
                text = "SAVE HIVE",
                enabled = name.trim().isNotEmpty(),
                onClick = {
                    val hive = (initial ?: HiveEntity(apiaryId = apiaryId, name = name.trim())).copy(
                        name = name.trim(),
                        colorTagHex = colorHex,
                        hiveType = hiveType,
                        origin = origin,
                        bottomBoardType = bottomBoard,
                        deepBoxes = deepBoxes,
                        mediumBoxes = mediumBoxes,
                        shallowSupers = shallowSupers,
                        hasQueenExcluder = hasQueenExcluder,
                        notes = notes.trim().takeIf { it.isNotEmpty() }
                    )
                    val initialQueen = if (initial == null && addInitialQueen) {
                        QueenEntity(
                            hiveId = 0L,
                            year = parsedQueenYear,
                            isMarked = queenMarked,
                            markingColor = if (queenMarked) autoQueenColor else null,
                            race = queenRace.trim().takeIf { it.isNotEmpty() },
                            origin = queenOrigin,
                            isCurrent = true
                        )
                    } else null
                    onSave(hive, initialQueen)
                },
                testTagName = "save_hive_button"
            )
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
