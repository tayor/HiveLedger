package app.hiveledger.android.ui.screens

import android.Manifest
import android.os.Build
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Snooze
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import app.hiveledger.android.data.local.ScheduledTaskEntity
import app.hiveledger.android.data.model.TaskType
import app.hiveledger.android.ui.components.EmptyStateCard
import app.hiveledger.android.ui.components.FieldSectionHeader
import app.hiveledger.android.ui.components.GlovePrimaryButton
import app.hiveledger.android.ui.components.GloveSecondaryButton
import app.hiveledger.android.ui.components.GloveSegmentedRow
import app.hiveledger.android.ui.components.GloveStepper
import app.hiveledger.android.ui.components.StatusBadge
import app.hiveledger.android.ui.components.UiDateFormatter
import app.hiveledger.android.ui.components.gloveGutter
import app.hiveledger.android.ui.theme.LocalHiveColors
import app.hiveledger.android.ui.viewmodel.HiveLedgerUiState
import app.hiveledger.android.ui.viewmodel.HiveLedgerViewModel
import java.util.Calendar

@Composable
fun TasksScreen(
    uiState: HiveLedgerUiState,
    viewModel: HiveLedgerViewModel,
    onOpenHive: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val hiveColors = LocalHiveColors.current
    val gutter = gloveGutter()
    var filterApiaryId by remember { mutableStateOf<Long?>(null) }
    var showAddDialog by remember { mutableStateOf(false) }
    var showCompleted by remember { mutableStateOf(false) }

    val notifPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { _ ->
        showAddDialog = true
    }

    val now = System.currentTimeMillis()
    val endOfToday = Calendar.getInstance().apply {
        set(Calendar.HOUR_OF_DAY, 23)
        set(Calendar.MINUTE, 59)
        set(Calendar.SECOND, 59)
    }.timeInMillis
    val next7Days = now + 7L * 24L * 60L * 60L * 1000L

    val hiveMap = remember(uiState.hives) { uiState.hives.associateBy { it.id } }
    val apiaryMap = remember(uiState.apiaries) { uiState.apiaries.associateBy { it.id } }

    val filteredTasks = remember(uiState.tasks, filterApiaryId, hiveMap) {
        uiState.tasks.filter { t ->
            filterApiaryId == null ||
                t.apiaryId == filterApiaryId ||
                (t.hiveId != null && hiveMap[t.hiveId]?.apiaryId == filterApiaryId)
        }
    }

    val overdue = filteredTasks.filter { !it.isCompleted && it.dueAt < now }
    val today = filteredTasks.filter { !it.isCompleted && it.dueAt in now..endOfToday }
    val upcoming7 = filteredTasks.filter { !it.isCompleted && it.dueAt in (endOfToday + 1)..next7Days }
    val later = filteredTasks.filter { !it.isCompleted && it.dueAt > next7Days }
    val completed = filteredTasks.filter { it.isCompleted }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(gutter)
    ) {
        item {
            GlovePrimaryButton(
                text = "ADD REMINDER / TASK",
                icon = Icons.Filled.Add,
                onClick = {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    } else {
                        showAddDialog = true
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                testTagName = "add_task_button"
            )
        }

        if (uiState.apiaries.isNotEmpty()) {
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = filterApiaryId == null,
                        onClick = { filterApiaryId = null },
                        label = { Text("All Apiaries") }
                    )
                    uiState.apiaries.filter { !it.isArchived }.forEach { ap ->
                        FilterChip(
                            selected = filterApiaryId == ap.id,
                            onClick = { filterApiaryId = ap.id },
                            label = { Text(ap.name) }
                        )
                    }
                }
            }
        }

        if (filteredTasks.isEmpty()) {
            item {
                EmptyStateCard(
                    icon = Icons.Filled.NotificationsActive,
                    title = "No Scheduled Tasks",
                    message = "Schedule inspection reminders, queen checks (+16d post-split), or Varroa strip removals. All notifications fire 100% locally on-device."
                )
            }
        } else {
            if (overdue.isNotEmpty()) {
                item { FieldSectionHeader(title = "Overdue (${overdue.size})") }
                items(overdue, key = { it.id }) { task ->
                    TaskCard(
                        task = task,
                        targetLabel = resolveTargetLabel(task, hiveMap, apiaryMap),
                        isOverdue = true,
                        onToggleDone = { viewModel.toggleTaskCompleted(task) },
                        onSnooze = { viewModel.snoozeTaskOneDay(task) },
                        onOpenHive = task.hiveId?.let { id -> { onOpenHive(id) } },
                        onDelete = { viewModel.deleteTask(task) }
                    )
                }
            }

            if (today.isNotEmpty()) {
                item { FieldSectionHeader(title = "Today (${today.size})") }
                items(today, key = { it.id }) { task ->
                    TaskCard(
                        task = task,
                        targetLabel = resolveTargetLabel(task, hiveMap, apiaryMap),
                        isOverdue = false,
                        onToggleDone = { viewModel.toggleTaskCompleted(task) },
                        onSnooze = { viewModel.snoozeTaskOneDay(task) },
                        onOpenHive = task.hiveId?.let { id -> { onOpenHive(id) } },
                        onDelete = { viewModel.deleteTask(task) }
                    )
                }
            }

            if (upcoming7.isNotEmpty()) {
                item { FieldSectionHeader(title = "Next 7 Days (${upcoming7.size})") }
                items(upcoming7, key = { it.id }) { task ->
                    TaskCard(
                        task = task,
                        targetLabel = resolveTargetLabel(task, hiveMap, apiaryMap),
                        isOverdue = false,
                        onToggleDone = { viewModel.toggleTaskCompleted(task) },
                        onSnooze = { viewModel.snoozeTaskOneDay(task) },
                        onOpenHive = task.hiveId?.let { id -> { onOpenHive(id) } },
                        onDelete = { viewModel.deleteTask(task) }
                    )
                }
            }

            if (later.isNotEmpty()) {
                item { FieldSectionHeader(title = "Later (${later.size})") }
                items(later, key = { it.id }) { task ->
                    TaskCard(
                        task = task,
                        targetLabel = resolveTargetLabel(task, hiveMap, apiaryMap),
                        isOverdue = false,
                        onToggleDone = { viewModel.toggleTaskCompleted(task) },
                        onSnooze = { viewModel.snoozeTaskOneDay(task) },
                        onOpenHive = task.hiveId?.let { id -> { onOpenHive(id) } },
                        onDelete = { viewModel.deleteTask(task) }
                    )
                }
            }

            if (completed.isNotEmpty()) {
                item {
                    TextButton(
                        onClick = { showCompleted = !showCompleted },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(if (showCompleted) "Hide Completed (${completed.size})" else "Show Completed (${completed.size})")
                    }
                }
                if (showCompleted) {
                    items(completed, key = { it.id }) { task ->
                        TaskCard(
                            task = task,
                            targetLabel = resolveTargetLabel(task, hiveMap, apiaryMap),
                            isOverdue = false,
                            onToggleDone = { viewModel.toggleTaskCompleted(task) },
                            onSnooze = {},
                            onOpenHive = task.hiveId?.let { id -> { onOpenHive(id) } },
                            onDelete = { viewModel.deleteTask(task) }
                        )
                    }
                }
            }
        }

        item { Spacer(Modifier.height(24.dp)) }
    }

    if (showAddDialog) {
        AddTaskDialog(
            uiState = uiState,
            onDismiss = { showAddDialog = false },
            onSave = { task ->
                viewModel.saveTask(task)
                showAddDialog = false
            }
        )
    }
}

private fun resolveTargetLabel(
    task: ScheduledTaskEntity,
    hiveMap: Map<Long, app.hiveledger.android.data.local.HiveEntity>,
    apiaryMap: Map<Long, app.hiveledger.android.data.local.ApiaryEntity>
): String {
    val hive = task.hiveId?.let { hiveMap[it] }
    val apiary = (task.apiaryId ?: hive?.apiaryId)?.let { apiaryMap[it] }
    return when {
        hive != null && apiary != null -> "${apiary.name} • ${hive.name}"
        hive != null -> hive.name
        apiary != null -> apiary.name
        else -> "General Apiary Task"
    }
}

@Composable
private fun TaskCard(
    task: ScheduledTaskEntity,
    targetLabel: String,
    isOverdue: Boolean,
    onToggleDone: () -> Unit,
    onSnooze: () -> Unit,
    onOpenHive: (() -> Unit)?,
    onDelete: () -> Unit
) {
    val hiveColors = LocalHiveColors.current
    val borderColor = when {
        task.isCompleted -> hiveColors.cardBorder
        isOverdue -> hiveColors.danger
        task.taskType.isHighPriority -> hiveColors.warning
        else -> hiveColors.strongBorder
    }

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isOverdue && !task.isCompleted) hiveColors.dangerContainer else MaterialTheme.colorScheme.surface
        ),
        border = BorderStroke(if (isOverdue) 2.dp else 1.5.dp, borderColor)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                StatusBadge(
                    text = if (isOverdue && !task.isCompleted) "OVERDUE • ${task.taskType.label}" else task.taskType.label,
                    containerColor = if (isOverdue) hiveColors.danger else MaterialTheme.colorScheme.surfaceVariant,
                    contentColor = if (isOverdue) androidx.compose.ui.graphics.Color.White else MaterialTheme.colorScheme.onSurface,
                    borderColor = borderColor
                )
                IconButton(onClick = onDelete, modifier = Modifier.size(36.dp)) {
                    Icon(Icons.Filled.Delete, contentDescription = "Delete task", modifier = Modifier.size(18.dp))
                }
            }

            Text(
                text = task.title,
                style = MaterialTheme.typography.titleMedium,
                color = if (isOverdue && !task.isCompleted) hiveColors.onDangerContainer else MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = "$targetLabel  •  Due ${UiDateFormatter.dateTime(task.dueAt)}",
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.Bold,
                color = if (isOverdue && !task.isCompleted) hiveColors.onDangerContainer else MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (!task.notes.isNullOrBlank()) {
                Text(task.notes, style = MaterialTheme.typography.bodyMedium)
            }

            if (!task.isCompleted) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    GlovePrimaryButton(
                        text = "DONE",
                        icon = Icons.Filled.CheckCircle,
                        containerColor = hiveColors.success,
                        onClick = onToggleDone,
                        modifier = Modifier.weight(1f)
                    )
                    GloveSecondaryButton(
                        text = "+1 DAY",
                        icon = Icons.Filled.Snooze,
                        onClick = onSnooze,
                        modifier = Modifier.weight(0.85f)
                    )
                    if (onOpenHive != null) {
                        GloveSecondaryButton(
                            text = "HIVE",
                            onClick = onOpenHive,
                            modifier = Modifier.weight(0.75f)
                        )
                    }
                }
            } else {
                TextButton(onClick = onToggleDone) { Text("Mark Pending Again") }
            }
        }
    }
}

@Composable
private fun AddTaskDialog(
    uiState: HiveLedgerUiState,
    onDismiss: () -> Unit,
    onSave: (ScheduledTaskEntity) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var taskType by remember { mutableStateOf(TaskType.SCHEDULED_INSPECTION) }
    var daysFromNow by remember { mutableIntStateOf(7) }
    var selectedHiveId by remember { mutableStateOf<Long?>(uiState.hives.firstOrNull()?.id) }
    var notes by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Schedule Offline Reminder") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Task Title *") },
                    placeholder = { Text("e.g., Check laying queen after split") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Text("Category", style = MaterialTheme.typography.titleSmall)
                GloveSegmentedRow(
                    options = TaskType.entries,
                    selected = taskType,
                    labelProvider = { it.label },
                    onSelect = {
                        taskType = it
                        if (title.isBlank()) title = it.label
                    }
                )
                GloveStepper(
                    label = "Due In (Days)",
                    subtitle = UiDateFormatter.date(System.currentTimeMillis() + daysFromNow * 24L * 60L * 60L * 1000L),
                    valueDisplay = "+${daysFromNow}d",
                    onDecrement = { if (daysFromNow > 0) daysFromNow-- },
                    onIncrement = { if (daysFromNow < 180) daysFromNow++ },
                    decrementEnabled = daysFromNow > 0
                )
                if (uiState.hives.isNotEmpty()) {
                    Text("Link to Hive (Optional)", style = MaterialTheme.typography.titleSmall)
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = selectedHiveId == null,
                            onClick = { selectedHiveId = null },
                            label = { Text("General") }
                        )
                        uiState.hives.forEach { h ->
                            FilterChip(
                                selected = selectedHiveId == h.id,
                                onClick = { selectedHiveId = h.id },
                                label = { Text(h.name) }
                            )
                        }
                    }
                }
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Notes") },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            GlovePrimaryButton(
                text = "SCHEDULE",
                enabled = title.trim().isNotEmpty(),
                onClick = {
                    val hive = uiState.hives.firstOrNull { it.id == selectedHiveId }
                    val due = System.currentTimeMillis() + daysFromNow * 24L * 60L * 60L * 1000L
                    onSave(
                        ScheduledTaskEntity(
                            apiaryId = hive?.apiaryId,
                            hiveId = selectedHiveId,
                            title = title.trim(),
                            taskType = taskType,
                            dueAt = due,
                            notes = notes.trim().takeIf { it.isNotEmpty() }
                        )
                    )
                }
            )
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
