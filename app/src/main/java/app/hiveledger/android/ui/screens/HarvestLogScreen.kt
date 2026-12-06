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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import app.hiveledger.android.data.local.HarvestEntity
import app.hiveledger.android.data.model.FloralSources
import app.hiveledger.android.data.model.UnitSystem
import app.hiveledger.android.domain.ApicultureCalculators
import app.hiveledger.android.ui.components.FieldSectionHeader
import app.hiveledger.android.ui.components.GlovePrimaryButton
import app.hiveledger.android.ui.components.GloveSegmentedRow
import app.hiveledger.android.ui.components.GloveStepper
import app.hiveledger.android.ui.components.GloveToggleTile
import app.hiveledger.android.ui.components.HoneySuperWarningBanner
import app.hiveledger.android.ui.components.gloveGutter
import app.hiveledger.android.ui.theme.LocalHiveColors
import app.hiveledger.android.ui.viewmodel.HiveLedgerUiState
import app.hiveledger.android.ui.viewmodel.HiveLedgerViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HarvestLogScreen(
    singleHiveId: Long?,
    bulkApiaryId: Long?,
    uiState: HiveLedgerUiState,
    viewModel: HiveLedgerViewModel,
    onBack: () -> Unit
) {
    val hiveColors = LocalHiveColors.current
    val gutter = gloveGutter()
    val isBulk = bulkApiaryId != null && singleHiveId == null
    val apiaryHives = remember(uiState.hives, bulkApiaryId) {
        if (bulkApiaryId != null) uiState.hives.filter { it.apiaryId == bulkApiaryId } else emptyList()
    }
    val singleHive = remember(uiState.hives, singleHiveId) { uiState.hives.firstOrNull { it.id == singleHiveId } }

    var amountText by remember { mutableStateOf("") }
    var unitLabel by remember(uiState.preferences.unitSystem) {
        mutableStateOf(if (uiState.preferences.unitSystem == UnitSystem.IMPERIAL) "lbs" else "kg")
    }
    var supersPulled by remember { mutableIntStateOf(1) }
    var framesExtracted by remember { mutableIntStateOf(10) }
    var moistureText by remember { mutableStateOf("") }
    var floralSource by remember { mutableStateOf(FloralSources.all.first()) }
    var customFloral by remember { mutableStateOf("") }
    var batchCode by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }

    // For Bulk Split Extraction
    var splitProportionally by remember { mutableStateOf(true) }
    val selectedBulkIds = remember(apiaryHives) { mutableStateMapOf<Long, Boolean>().apply { apiaryHives.forEach { put(it.id, true) } } }
    val hiveFrames = remember(apiaryHives) { mutableStateMapOf<Long, Int>().apply { apiaryHives.forEach { put(it.id, 10) } } }

    val targetHiveIds = if (isBulk) selectedBulkIds.filterValues { it }.keys.toList() else listOfNotNull(singleHiveId)
    val activeWarnings = remember(uiState.treatments, targetHiveIds) {
        uiState.treatments.filter { targetHiveIds.contains(it.hiveId) && it.requiresHoneySuperWarning() }
    }

    val amountVal = amountText.toFloatOrNull() ?: 0f
    val weightGrams = ApicultureCalculators.harvestInputToGrams(amountVal, unitLabel)

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = if (isBulk) "Bulk Split Honey Extraction" else "Log Harvest: ${singleHive?.name ?: "Hive"}",
                            style = MaterialTheme.typography.titleLarge
                        )
                        if (weightGrams > 0f) {
                            Text(
                                text = "Total: ${ApicultureCalculators.formatWeight(weightGrams, uiState.preferences.unitSystem)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = hiveColors.success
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
                        text = if (isBulk) "SPLIT ACROSS ${targetHiveIds.size} HIVES" else "SAVE HONEY HARVEST",
                        icon = Icons.Filled.Check,
                        enabled = weightGrams > 0f && targetHiveIds.isNotEmpty(),
                        containerColor = hiveColors.success,
                        onClick = {
                            val resolvedFloral = if (floralSource == "Custom") customFloral.trim().takeIf { it.isNotEmpty() } else floralSource
                            val moisture = moistureText.toFloatOrNull()
                            if (isBulk) {
                                val weightsMap = targetHiveIds.associateWith { id ->
                                    if (splitProportionally) (hiveFrames[id] ?: 1) else 0
                                }
                                viewModel.saveBulkSplitHarvest(
                                    hiveFrameWeights = weightsMap,
                                    totalWeightGrams = weightGrams,
                                    harvestedAt = System.currentTimeMillis(),
                                    moisturePercent = moisture,
                                    floralSource = resolvedFloral,
                                    batchCode = batchCode.trim().takeIf { it.isNotEmpty() },
                                    notes = notes.trim().takeIf { it.isNotEmpty() }
                                )
                            } else if (singleHiveId != null) {
                                viewModel.saveHarvest(
                                    HarvestEntity(
                                        hiveId = singleHiveId,
                                        weightGrams = weightGrams,
                                        supersPulled = supersPulled,
                                        framesExtracted = framesExtracted,
                                        moisturePercent = moisture,
                                        floralSource = resolvedFloral,
                                        batchCode = batchCode.trim().takeIf { it.isNotEmpty() },
                                        notes = notes.trim().takeIf { it.isNotEmpty() }
                                    )
                                )
                            }
                            onBack()
                        },
                        modifier = Modifier.fillMaxWidth(),
                        testTagName = "save_harvest_button"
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
            if (activeWarnings.isNotEmpty()) {
                item { HoneySuperWarningBanner(activeWarnings = activeWarnings) }
            }

            item { FieldSectionHeader(title = "1. Extracted Yield") }
            item {
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = it.filter { ch -> ch.isDigit() || ch == '.' } },
                    label = { Text(if (isBulk) "Total Extracted Batch ($unitLabel) *" else "Yield Amount ($unitLabel) *") },
                    placeholder = { Text("e.g., 18.5") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("harvest_amount_input")
                )
            }
            item {
                GloveSegmentedRow(
                    options = listOf("kg", "lbs", "L", "gal"),
                    selected = unitLabel,
                    labelProvider = { it },
                    onSelect = { unitLabel = it }
                )
            }

            if (isBulk) {
                item { FieldSectionHeader(title = "2. Contributing Hives & Split Mode") }
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(gutter)) {
                        GloveToggleTile(
                            label = "By Frame Count",
                            selected = splitProportionally,
                            onClick = { splitProportionally = true },
                            modifier = Modifier.weight(1f)
                        )
                        GloveToggleTile(
                            label = "Equal Split",
                            selected = !splitProportionally,
                            onClick = { splitProportionally = false },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        apiaryHives.forEach { h ->
                            val checked = selectedBulkIds[h.id] == true
                            GloveToggleTile(
                                label = h.name,
                                selected = checked,
                                onClick = { selectedBulkIds[h.id] = !checked }
                            )
                            if (checked && splitProportionally) {
                                val f = hiveFrames[h.id] ?: 10
                                GloveStepper(
                                    label = "${h.name} Frames Pulled",
                                    valueDisplay = f.toString(),
                                    onDecrement = { if (f > 1) hiveFrames[h.id] = f - 1 },
                                    onIncrement = { hiveFrames[h.id] = f + 1 },
                                    decrementEnabled = f > 1
                                )
                            }
                        }
                    }
                }
            } else {
                item {
                    GloveStepper(
                        label = "Supers Removed",
                        valueDisplay = supersPulled.toString(),
                        onDecrement = { if (supersPulled > 0) supersPulled-- },
                        onIncrement = { supersPulled++ },
                        decrementEnabled = supersPulled > 0
                    )
                }
                item {
                    GloveStepper(
                        label = "Frames Extracted",
                        valueDisplay = framesExtracted.toString(),
                        onDecrement = { if (framesExtracted > 0) framesExtracted-- },
                        onIncrement = { framesExtracted++ },
                        decrementEnabled = framesExtracted > 0
                    )
                }
            }

            item { FieldSectionHeader(title = "Quality & Floral Source") }
            item {
                GloveSegmentedRow(
                    options = FloralSources.all,
                    selected = floralSource,
                    labelProvider = { it },
                    onSelect = { floralSource = it }
                )
            }
            if (floralSource == "Custom") {
                item {
                    OutlinedTextField(
                        value = customFloral,
                        onValueChange = { customFloral = it },
                        label = { Text("Custom Floral Variety") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = moistureText,
                        onValueChange = { moistureText = it.filter { ch -> ch.isDigit() || ch == '.' } },
                        label = { Text("Moisture % (e.g. 17.4)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = batchCode,
                        onValueChange = { batchCode = it },
                        label = { Text("Batch / Lot Code") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
            item {
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Harvest Notes") },
                    modifier = Modifier.fillMaxWidth()
                )
            }

            item { Spacer(Modifier.height(24.dp)) }
        }
    }
}
