package app.hiveledger.android.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.LocalDrink
import androidx.compose.material.icons.filled.MedicalServices
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import app.hiveledger.android.data.local.FeedingEntity
import app.hiveledger.android.data.local.TreatmentEntity
import app.hiveledger.android.data.model.FeedType
import app.hiveledger.android.data.model.FeedUnit
import app.hiveledger.android.data.model.FeederType
import app.hiveledger.android.data.model.TreatmentPresets
import app.hiveledger.android.data.model.TreatmentStatus
import app.hiveledger.android.data.model.TreatmentTarget
import app.hiveledger.android.data.model.UnitSystem
import app.hiveledger.android.ui.components.FieldSectionHeader
import app.hiveledger.android.ui.components.GlovePrimaryButton
import app.hiveledger.android.ui.components.GloveSegmentedRow
import app.hiveledger.android.ui.components.GloveStepper
import app.hiveledger.android.ui.components.GloveToggleTile
import app.hiveledger.android.ui.components.TileTone
import app.hiveledger.android.ui.components.UiDateFormatter
import app.hiveledger.android.ui.components.gloveGutter
import app.hiveledger.android.ui.theme.LocalHiveColors
import app.hiveledger.android.ui.viewmodel.HiveLedgerUiState
import app.hiveledger.android.ui.viewmodel.HiveLedgerViewModel
import java.util.Locale

enum class CareMode(val label: String) {
    FEEDING("Feeding"),
    TREATMENT("Treatment")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FeedingTreatmentScreen(
    initialMode: CareMode,
    singleHiveId: Long?,
    bulkApiaryId: Long?,
    uiState: HiveLedgerUiState,
    viewModel: HiveLedgerViewModel,
    onBack: () -> Unit,
    onLaunchBulkHarvest: ((Long) -> Unit)? = null
) {
    val hiveColors = LocalHiveColors.current
    val gutter = gloveGutter()
    val isBulk = bulkApiaryId != null && singleHiveId == null
    val apiaryHives = remember(uiState.hives, bulkApiaryId) {
        if (bulkApiaryId != null) uiState.hives.filter { it.apiaryId == bulkApiaryId } else emptyList()
    }
    val singleHive = remember(uiState.hives, singleHiveId) { uiState.hives.firstOrNull { it.id == singleHiveId } }

    var mode by remember { mutableStateOf(initialMode) }
    var selectedBulkHiveIds by remember(apiaryHives) { mutableStateOf(apiaryHives.map { it.id }.toSet()) }

    // Feeding state
    var feedType by remember { mutableStateOf(FeedType.SYRUP_1_1) }
    var feedQty by remember { mutableFloatStateOf(2.0f) }
    var feedUnit by remember(uiState.preferences.unitSystem) {
        mutableStateOf(
            if (uiState.preferences.unitSystem == UnitSystem.IMPERIAL) FeedUnit.QT else FeedUnit.L
        )
    }
    var feederType by remember { mutableStateOf(FeederType.TOP_FEEDER) }
    var feedNotes by remember { mutableStateOf("") }

    // Treatment state
    var targetCondition by remember { mutableStateOf(TreatmentTarget.VARROA) }
    var selectedPreset by remember { mutableStateOf(TreatmentPresets.all.first()) }
    var productName by remember { mutableStateOf(TreatmentPresets.all.first().name) }
    var dosage by remember { mutableStateOf(TreatmentPresets.all.first().defaultDosage) }
    var durationDays by remember { mutableIntStateOf(TreatmentPresets.all.first().defaultDays ?: 0) }
    var supersAllowed by remember { mutableStateOf(TreatmentPresets.all.first().supersAllowed) }
    var withdrawalExtraDays by remember { mutableIntStateOf(0) }
    var scheduleRemovalReminder by remember { mutableStateOf(true) }
    var treatmentNotes by remember { mutableStateOf("") }

    val targetIds = if (isBulk) selectedBulkHiveIds.toList() else listOfNotNull(singleHiveId)
    val now = System.currentTimeMillis()
    val dayMillis = 24L * 60L * 60L * 1000L

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = if (isBulk) "Bulk Apiary Care" else "${mode.label}: ${singleHive?.name ?: "Hive"}",
                            style = MaterialTheme.typography.titleLarge
                        )
                        if (isBulk) {
                            Text(
                                text = "${selectedBulkHiveIds.size} of ${apiaryHives.size} hives selected",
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
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface)
            )
        },
        bottomBar = {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shadowElevation = 8.dp,
                border = BorderStroke(1.5.dp, hiveColors.strongBorder)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(14.dp)
                ) {
                    GlovePrimaryButton(
                        text = when {
                            mode == CareMode.FEEDING && isBulk -> "APPLY FEED TO ${targetIds.size} HIVES"
                            mode == CareMode.FEEDING -> "SAVE FEEDING"
                            isBulk -> "APPLY TREATMENT TO ${targetIds.size} HIVES"
                            else -> "SAVE TREATMENT"
                        },
                        icon = Icons.Filled.Check,
                        enabled = targetIds.isNotEmpty() && (mode == CareMode.FEEDING || productName.isNotBlank()),
                        containerColor = if (mode == CareMode.TREATMENT && !supersAllowed) hiveColors.danger else MaterialTheme.colorScheme.primary,
                        onClick = {
                            if (mode == CareMode.FEEDING) {
                                val template = FeedingEntity(
                                    hiveId = targetIds.first(),
                                    fedAt = now,
                                    feedType = feedType,
                                    quantityNormalized = feedQty * feedUnit.toBaseFactor,
                                    displayUnit = feedUnit,
                                    feederType = feederType,
                                    notes = feedNotes.trim().takeIf { it.isNotEmpty() }
                                )
                                if (isBulk) {
                                    viewModel.applyBulkFeeding(targetIds, template)
                                } else {
                                    viewModel.saveFeeding(template)
                                }
                            } else {
                                val plannedRemovalAt = if (durationDays > 0) now + durationDays * dayMillis else null
                                val withdrawalEndsAt = if (!supersAllowed && (durationDays + withdrawalExtraDays) > 0) {
                                    now + (durationDays + withdrawalExtraDays) * dayMillis
                                } else null
                                val template = TreatmentEntity(
                                    hiveId = targetIds.first(),
                                    targetCondition = targetCondition,
                                    productName = productName.trim(),
                                    dosage = dosage.trim().takeIf { it.isNotEmpty() },
                                    startedAt = now,
                                    plannedRemovalAt = plannedRemovalAt,
                                    supersAllowed = supersAllowed,
                                    withdrawalEndsAt = withdrawalEndsAt,
                                    status = if (durationDays > 0) TreatmentStatus.ACTIVE else TreatmentStatus.COMPLETED,
                                    notes = treatmentNotes.trim().takeIf { it.isNotEmpty() }
                                )
                                if (isBulk) {
                                    viewModel.applyBulkTreatment(targetIds, template, scheduleRemovalReminder)
                                } else {
                                    viewModel.saveTreatment(template, scheduleRemovalReminder)
                                }
                            }
                            onBack()
                        },
                        modifier = Modifier.fillMaxWidth(),
                        testTagName = "save_care_button"
                    )
                }
            }
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(gutter)
        ) {
            // Mode Switcher (plus Bulk Split Harvest shortcut if in Bulk Apiary mode)
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(gutter)) {
                    GloveToggleTile(
                        label = "FEEDING",
                        icon = Icons.Filled.LocalDrink,
                        selected = mode == CareMode.FEEDING,
                        onClick = { mode = CareMode.FEEDING },
                        tone = TileTone.INFO,
                        modifier = Modifier.weight(1f)
                    )
                    GloveToggleTile(
                        label = "TREATMENT",
                        icon = Icons.Filled.MedicalServices,
                        selected = mode == CareMode.TREATMENT,
                        onClick = { mode = CareMode.TREATMENT },
                        tone = TileTone.DANGER,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            if (singleHiveId == null && bulkApiaryId != null && onLaunchBulkHarvest != null) {
                item {
                    GloveToggleTile(
                        label = "Or Split Bulk Honey Extraction Across Yard",
                        icon = Icons.Filled.WaterDrop,
                        selected = false,
                        tone = TileTone.SUCCESS,
                        onClick = { onLaunchBulkHarvest(bulkApiaryId) }
                    )
                }
            }

            // Bulk Hive Selection Checkboxes
            if (isBulk) {
                item {
                    FieldSectionHeader(
                        title = "Select Target Hives (${selectedBulkHiveIds.size}/${apiaryHives.size})",
                        subtitle = "Deselect any hive you want to skip"
                    )
                }
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        apiaryHives.chunked(2).forEach { pair ->
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                pair.forEach { h ->
                                    val checked = selectedBulkHiveIds.contains(h.id)
                                    GloveToggleTile(
                                        label = h.name,
                                        subtitle = h.status.label,
                                        selected = checked,
                                        onClick = {
                                            selectedBulkHiveIds = if (checked) selectedBulkHiveIds - h.id else selectedBulkHiveIds + h.id
                                        },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                if (pair.size == 1) Spacer(Modifier.weight(1f))
                            }
                        }
                    }
                }
            }

            if (mode == CareMode.FEEDING) {
                item { FieldSectionHeader(title = "Feed Type") }
                item {
                    GloveSegmentedRow(
                        options = FeedType.entries,
                        selected = feedType,
                        labelProvider = { it.label },
                        onSelect = { ft ->
                            feedType = ft
                            feedUnit = if (ft.isLiquid) {
                                if (uiState.preferences.unitSystem == UnitSystem.IMPERIAL) FeedUnit.QT else FeedUnit.L
                            } else {
                                if (ft == FeedType.POLLEN_PATTY) FeedUnit.PATTIES
                                else if (uiState.preferences.unitSystem == UnitSystem.IMPERIAL) FeedUnit.LBS else FeedUnit.KG
                            }
                        }
                    )
                }
                item {
                    GloveStepper(
                        label = "Quantity (${feedUnit.label})",
                        valueDisplay = String.format(Locale.US, "%.1f", feedQty),
                        onDecrement = { if (feedQty > 0.5f) feedQty -= 0.5f },
                        onIncrement = { feedQty += 0.5f },
                        decrementEnabled = feedQty > 0.5f
                    )
                }
                item {
                    Text("Unit", style = MaterialTheme.typography.titleSmall)
                    Spacer(Modifier.height(6.dp))
                    GloveSegmentedRow(
                        options = FeedUnit.entries,
                        selected = feedUnit,
                        labelProvider = { it.label },
                        onSelect = { feedUnit = it }
                    )
                }
                item {
                    Text("Feeder Type", style = MaterialTheme.typography.titleSmall)
                    Spacer(Modifier.height(6.dp))
                    GloveSegmentedRow(
                        options = FeederType.entries,
                        selected = feederType,
                        labelProvider = { it.label },
                        onSelect = { feederType = it }
                    )
                }
                item {
                    OutlinedTextField(
                        value = feedNotes,
                        onValueChange = { feedNotes = it },
                        label = { Text("Feeding Notes") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            } else {
                // TREATMENT FORM
                item { FieldSectionHeader(title = "Target Condition") }
                item {
                    GloveSegmentedRow(
                        options = TreatmentTarget.entries,
                        selected = targetCondition,
                        labelProvider = { it.label },
                        onSelect = { targetCondition = it }
                    )
                }
                item { FieldSectionHeader(title = "Treatment Product Preset") }
                item {
                    GloveSegmentedRow(
                        options = TreatmentPresets.all,
                        selected = selectedPreset,
                        labelProvider = { it.name },
                        onSelect = { preset ->
                            selectedPreset = preset
                            if (preset.name != "Custom") {
                                productName = preset.name
                                dosage = preset.defaultDosage
                                durationDays = preset.defaultDays ?: 0
                                supersAllowed = preset.supersAllowed
                                targetCondition = preset.target
                            } else {
                                productName = ""
                            }
                        }
                    )
                }
                item {
                    OutlinedTextField(
                        value = productName,
                        onValueChange = { productName = it },
                        label = { Text("Treatment Product / Agent *") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                item {
                    OutlinedTextField(
                        value = dosage,
                        onValueChange = { dosage = it },
                        label = { Text("Dosage / Concentration (e.g., 2 strips, 2g vapor)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                item {
                    GloveStepper(
                        label = "Duration Until Removal (Days)",
                        subtitle = if (durationDays > 0) "Remove on ${UiDateFormatter.date(now + durationDays * dayMillis)}" else "Single-day / immediate application",
                        valueDisplay = "${durationDays}d",
                        onDecrement = { if (durationDays > 0) durationDays-- },
                        onIncrement = { if (durationDays < 90) durationDays++ },
                        decrementEnabled = durationDays > 0
                    )
                }
                item { FieldSectionHeader(title = "Honey Super Safety Guardrail") }
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(gutter)) {
                        GloveToggleTile(
                            label = "SUPERS MUST BE OFF",
                            subtitle = "Shows warning banner",
                            selected = !supersAllowed,
                            tone = TileTone.DANGER,
                            onClick = { supersAllowed = false },
                            modifier = Modifier.weight(1f)
                        )
                        GloveToggleTile(
                            label = "SUPERS ALLOWED",
                            subtitle = "Honey-safe label",
                            selected = supersAllowed,
                            tone = TileTone.SUCCESS,
                            onClick = { supersAllowed = true },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                if (!supersAllowed) {
                    item {
                        GloveStepper(
                            label = "Extra Withdrawal Buffer After Removal",
                            subtitle = "Keeps banner active post-removal",
                            valueDisplay = "+${withdrawalExtraDays}d",
                            onDecrement = { if (withdrawalExtraDays > 0) withdrawalExtraDays-- },
                            onIncrement = { if (withdrawalExtraDays < 60) withdrawalExtraDays++ },
                            decrementEnabled = withdrawalExtraDays > 0
                        )
                    }
                }
                if (durationDays > 0) {
                    item {
                        GloveToggleTile(
                            label = "Auto-Schedule Removal Notification",
                            subtitle = "Alerts morning of ${UiDateFormatter.date(now + durationDays * dayMillis)}",
                            icon = Icons.Filled.NotificationsActive,
                            selected = scheduleRemovalReminder,
                            tone = TileTone.AMBER,
                            onClick = { scheduleRemovalReminder = !scheduleRemovalReminder }
                        )
                    }
                }
                item {
                    OutlinedTextField(
                        value = treatmentNotes,
                        onValueChange = { treatmentNotes = it },
                        label = { Text("Treatment Notes") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            item { Spacer(Modifier.height(24.dp)) }
        }
    }
}
