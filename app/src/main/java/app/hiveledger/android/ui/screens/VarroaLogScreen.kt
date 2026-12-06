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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.MedicalServices
import androidx.compose.material.icons.filled.NotificationsActive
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
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.hiveledger.android.data.local.ScheduledTaskEntity
import app.hiveledger.android.data.local.VarroaCountEntity
import app.hiveledger.android.data.model.TaskType
import app.hiveledger.android.data.model.VarroaMethod
import app.hiveledger.android.data.model.VarroaSeverity
import app.hiveledger.android.domain.ApicultureCalculators
import app.hiveledger.android.ui.components.FieldSectionHeader
import app.hiveledger.android.ui.components.GlovePrimaryButton
import app.hiveledger.android.ui.components.GloveSecondaryButton
import app.hiveledger.android.ui.components.GloveSegmentedRow
import app.hiveledger.android.ui.components.GloveStepper
import app.hiveledger.android.ui.components.gloveGutter
import app.hiveledger.android.ui.theme.LocalHiveColors
import app.hiveledger.android.ui.theme.SpaceGroteskFamily
import app.hiveledger.android.ui.viewmodel.HiveLedgerUiState
import app.hiveledger.android.ui.viewmodel.HiveLedgerViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VarroaLogScreen(
    hiveId: Long,
    inspectionId: Long?,
    uiState: HiveLedgerUiState,
    viewModel: HiveLedgerViewModel,
    onBack: () -> Unit,
    onGoToTreatment: (Long) -> Unit
) {
    val hiveColors = LocalHiveColors.current
    val gutter = gloveGutter()
    val hive = uiState.hives.firstOrNull { it.id == hiveId }

    var method by remember { mutableStateOf(VarroaMethod.ALCOHOL_WASH) }
    var mitesCounted by remember { mutableIntStateOf(0) }
    var directMitesText by remember { mutableStateOf("") }
    var sampleSizeBees by remember { mutableIntStateOf(300) }
    var durationHours by remember { mutableFloatStateOf(24f) }
    var notes by remember { mutableStateOf("") }

    var showHighMiteDialog by remember { mutableStateOf(false) }

    val calc = remember(method, mitesCounted, sampleSizeBees, durationHours, uiState.preferences.varroaThresholds) {
        ApicultureCalculators.calculateVarroa(
            method = method,
            mitesCounted = mitesCounted,
            sampleSizeBees = if (method.isStickyBoard || method == VarroaMethod.VISUAL_UNCAPPING) null else sampleSizeBees,
            durationHours = if (method.isStickyBoard) durationHours else null,
            thresholds = uiState.preferences.varroaThresholds
        )
    }

    val severityColors = when (calc.severity) {
        VarroaSeverity.LOW -> Triple(hiveColors.successContainer, hiveColors.onSuccessContainer, hiveColors.success)
        VarroaSeverity.CAUTION -> Triple(hiveColors.warningContainer, hiveColors.onWarningContainer, hiveColors.warning)
        VarroaSeverity.ACTION_REQUIRED -> Triple(hiveColors.dangerContainer, hiveColors.onDangerContainer, hiveColors.danger)
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("Varroa Mite Calculator", style = MaterialTheme.typography.titleLarge)
                        Text(hive?.name ?: "Hive", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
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
                        text = "SAVE VARROA RESULT",
                        icon = Icons.Filled.Check,
                        onClick = {
                            val entry = VarroaCountEntity(
                                hiveId = hiveId,
                                inspectionId = inspectionId,
                                method = method,
                                mitesCounted = mitesCounted,
                                sampleSizeBees = if (method.isStickyBoard || method == VarroaMethod.VISUAL_UNCAPPING) null else sampleSizeBees,
                                durationHours = if (method.isStickyBoard) durationHours else null,
                                calculatedPercent = calc.percent,
                                calculatedDailyDrop = calc.dailyDrop,
                                severityLevel = calc.severity,
                                notes = notes.trim().takeIf { it.isNotEmpty() }
                            )
                            viewModel.saveVarroaCount(entry) {
                                if (calc.severity == VarroaSeverity.ACTION_REQUIRED) {
                                    showHighMiteDialog = true
                                } else {
                                    onBack()
                                }
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        testTagName = "save_varroa_button"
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
            // Live calculated result banner
            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = severityColors.first),
                    border = BorderStroke(2.5.dp, severityColors.third)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "CALCULATED INFESTATION",
                                style = MaterialTheme.typography.labelSmall,
                                color = severityColors.second
                            )
                            Text(
                                text = calc.formattedMetric,
                                style = MaterialTheme.typography.displaySmall.copy(
                                    fontFamily = SpaceGroteskFamily,
                                    fontSize = 36.sp
                                ),
                                color = severityColors.second,
                                modifier = Modifier.testTag("varroa_calculated_metric")
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = severityColors.third
                        ) {
                            Text(
                                text = calc.severity.label.uppercase(),
                                style = MaterialTheme.typography.labelLarge,
                                color = androidx.compose.ui.graphics.Color.White,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                            )
                        }
                    }
                }
            }

            item { FieldSectionHeader(title = "1. Test Method") }
            item {
                GloveSegmentedRow(
                    options = VarroaMethod.entries,
                    selected = method,
                    labelProvider = { it.label },
                    onSelect = { method = it }
                )
            }

            item { FieldSectionHeader(title = "2. Mites Counted") }
            item {
                GloveStepper(
                    label = "Mites Counted",
                    subtitle = "Tap + / - with gloves",
                    valueDisplay = mitesCounted.toString(),
                    onDecrement = {
                        if (mitesCounted > 0) {
                            mitesCounted--
                            directMitesText = mitesCounted.toString()
                        }
                    },
                    onIncrement = {
                        mitesCounted++
                        directMitesText = mitesCounted.toString()
                    },
                    decrementEnabled = mitesCounted > 0,
                    testTagPrefix = "varroa_mites"
                )
            }
            item {
                OutlinedTextField(
                    value = directMitesText,
                    onValueChange = { raw ->
                        val digits = raw.filter { it.isDigit() }.take(4)
                        directMitesText = digits
                        mitesCounted = digits.toIntOrNull() ?: 0
                    },
                    label = { Text("Or enter exact mite count via numpad") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            if (method.isStickyBoard) {
                item { FieldSectionHeader(title = "3. Monitoring Duration (Hours)") }
                item {
                    GloveSegmentedRow(
                        options = listOf(24f, 48f, 72f),
                        selected = durationHours,
                        labelProvider = { "${it.toInt()} Hours" },
                        onSelect = { durationHours = it }
                    )
                }
                item {
                    GloveStepper(
                        label = "Custom Hours",
                        valueDisplay = "${durationHours.toInt()}h",
                        onDecrement = { if (durationHours > 6f) durationHours -= 6f },
                        onIncrement = { if (durationHours < 168f) durationHours += 6f },
                        decrementEnabled = durationHours > 6f
                    )
                }
            } else if (method != VarroaMethod.VISUAL_UNCAPPING) {
                item { FieldSectionHeader(title = "3. Bee Sample Size") }
                item {
                    GloveSegmentedRow(
                        options = listOf(200, 300, 500),
                        selected = sampleSizeBees,
                        labelProvider = { "$it Bees" + if (it == 300) " (~½ cup)" else "" },
                        onSelect = { sampleSizeBees = it }
                    )
                }
            }

            item {
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Notes (optional)") },
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            item { Spacer(Modifier.height(24.dp)) }
        }
    }

    // High-Mite Follow-Up Prompt (PRD FR-VAR-03)
    if (showHighMiteDialog) {
        AlertDialog(
            onDismissRequest = {
                showHighMiteDialog = false
                onBack()
            },
            icon = { Icon(Icons.Filled.Warning, contentDescription = null, tint = hiveColors.danger) },
            title = { Text("Action Required: High Varroa Load") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = "${hive?.name ?: "This hive"} measured ${calc.formattedMetric}, exceeding your treatment threshold. Take action now:",
                        style = MaterialTheme.typography.bodyLarge
                    )
                    GlovePrimaryButton(
                        text = "LOG TREATMENT NOW",
                        icon = Icons.Filled.MedicalServices,
                        containerColor = hiveColors.danger,
                        onClick = {
                            showHighMiteDialog = false
                            onGoToTreatment(hiveId)
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                    GloveSecondaryButton(
                        text = "SCHEDULE TREATMENT REMINDER (+1d)",
                        icon = Icons.Filled.NotificationsActive,
                        onClick = {
                            val tomorrow = System.currentTimeMillis() + 24L * 60L * 60L * 1000L
                            viewModel.saveTask(
                                ScheduledTaskEntity(
                                    apiaryId = hive?.apiaryId,
                                    hiveId = hiveId,
                                    title = "Treat Varroa: ${hive?.name ?: "Hive"} (${calc.formattedMetric})",
                                    taskType = TaskType.VARROA_RECHECK,
                                    dueAt = tomorrow,
                                    notes = "High Varroa count detected via ${method.label}"
                                )
                            )
                            showHighMiteDialog = false
                            onBack()
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = {
                    showHighMiteDialog = false
                    onBack()
                }) { Text("Later") }
            }
        )
    }
}
