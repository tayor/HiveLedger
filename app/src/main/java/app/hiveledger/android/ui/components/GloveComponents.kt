package app.hiveledger.android.ui.components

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
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.hiveledger.android.data.local.QueenEntity
import app.hiveledger.android.data.local.TreatmentEntity
import app.hiveledger.android.data.model.QueenMarkingColor
import app.hiveledger.android.ui.theme.LocalGloveMode
import app.hiveledger.android.ui.theme.LocalHiveColors
import app.hiveledger.android.ui.theme.SpaceGroteskFamily
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class TileTone {
    AMBER,
    SUCCESS,
    DANGER,
    INFO
}

@Composable
fun gloveTargetHeight(primary: Boolean = false): Dp {
    val glove = LocalGloveMode.current
    return when {
        glove && primary -> 74.dp
        glove -> 66.dp
        primary -> 56.dp
        else -> 52.dp
    }
}

@Composable
fun gloveGutter(): Dp = if (LocalGloveMode.current) 14.dp else 10.dp

@Composable
fun GloveToggleTile(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    icon: ImageVector? = null,
    tone: TileTone = TileTone.AMBER,
    testTagName: String? = null
) {
    val haptic = LocalHapticFeedback.current
    val hiveColors = LocalHiveColors.current
    val minHeight = gloveTargetHeight(primary = false)

    val activeFill = when (tone) {
        TileTone.AMBER -> MaterialTheme.colorScheme.primaryContainer
        TileTone.SUCCESS -> hiveColors.successContainer
        TileTone.DANGER -> hiveColors.dangerContainer
        TileTone.INFO -> hiveColors.infoContainer
    }
    val activeBorder = when (tone) {
        TileTone.AMBER -> MaterialTheme.colorScheme.primary
        TileTone.SUCCESS -> hiveColors.success
        TileTone.DANGER -> hiveColors.danger
        TileTone.INFO -> hiveColors.info
    }
    val activeText = when (tone) {
        TileTone.AMBER -> MaterialTheme.colorScheme.onPrimaryContainer
        TileTone.SUCCESS -> hiveColors.onSuccessContainer
        TileTone.DANGER -> hiveColors.onDangerContainer
        TileTone.INFO -> MaterialTheme.colorScheme.onSurface
    }

    val shape = RoundedCornerShape(16.dp)
    Surface(
        modifier = modifier
            .heightIn(min = minHeight)
            .clip(shape)
            .let { if (testTagName != null) it.testTag(testTagName) else it }
            .clickable(role = Role.Checkbox) {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                onClick()
            },
        shape = shape,
        color = if (selected) activeFill else MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(
            width = if (selected) 2.5.dp else 1.5.dp,
            color = if (selected) activeBorder else hiveColors.cardBorder
        ),
        tonalElevation = if (selected) 2.dp else 0.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (selected) {
                Box(
                    modifier = Modifier
                        .size(26.dp)
                        .clip(CircleShape)
                        .background(activeBorder),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.Check,
                        contentDescription = "Selected",
                        tint = Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                }
            } else if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(22.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontWeight = FontWeight.Bold
                    ),
                    color = if (selected) activeText else MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                if (subtitle != null) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (selected) activeText.copy(alpha = 0.85f) else MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
fun GloveStepper(
    label: String,
    valueDisplay: String,
    onDecrement: () -> Unit,
    onIncrement: () -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    decrementEnabled: Boolean = true,
    incrementEnabled: Boolean = true,
    testTagPrefix: String = "stepper"
) {
    val haptic = LocalHapticFeedback.current
    val hiveColors = LocalHiveColors.current
    val buttonSize = if (LocalGloveMode.current) 64.dp else 52.dp

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.5.dp, hiveColors.cardBorder)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                if (subtitle != null) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Spacer(Modifier.width(10.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    modifier = Modifier
                        .size(buttonSize)
                        .clip(RoundedCornerShape(14.dp))
                        .testTag("${testTagPrefix}_dec")
                        .clickable(enabled = decrementEnabled, role = Role.Button) {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            onDecrement()
                        },
                    shape = RoundedCornerShape(14.dp),
                    color = if (decrementEnabled) MaterialTheme.colorScheme.surfaceVariant else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                    border = BorderStroke(1.5.dp, hiveColors.strongBorder.copy(alpha = if (decrementEnabled) 0.8f else 0.25f))
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Filled.Remove,
                            contentDescription = "Decrease $label",
                            modifier = Modifier.size(28.dp),
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }

                Text(
                    text = valueDisplay,
                    style = MaterialTheme.typography.headlineMedium.copy(
                        fontFamily = SpaceGroteskFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 26.sp
                    ),
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .defaultMinSize(minWidth = 56.dp)
                        .testTag("${testTagPrefix}_val")
                )

                Surface(
                    modifier = Modifier
                        .size(buttonSize)
                        .clip(RoundedCornerShape(14.dp))
                        .testTag("${testTagPrefix}_inc")
                        .clickable(enabled = incrementEnabled, role = Role.Button) {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            onIncrement()
                        },
                    shape = RoundedCornerShape(14.dp),
                    color = if (incrementEnabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                    border = BorderStroke(1.5.dp, if (incrementEnabled) MaterialTheme.colorScheme.primary else hiveColors.cardBorder)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Filled.Add,
                            contentDescription = "Increase $label",
                            modifier = Modifier.size(28.dp),
                            tint = MaterialTheme.colorScheme.onPrimary
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun GlovePrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    enabled: Boolean = true,
    containerColor: Color = MaterialTheme.colorScheme.primary,
    contentColor: Color = MaterialTheme.colorScheme.onPrimary,
    testTagName: String? = null
) {
    val haptic = LocalHapticFeedback.current
    Button(
        onClick = {
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            onClick()
        },
        enabled = enabled,
        modifier = modifier
            .heightIn(min = gloveTargetHeight(primary = true))
            .let { if (testTagName != null) it.testTag(testTagName) else it },
        shape = RoundedCornerShape(16.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = containerColor,
            contentColor = contentColor
        ),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp)
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(24.dp)
            )
            Spacer(Modifier.width(10.dp))
        }
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun GloveSecondaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    enabled: Boolean = true,
    borderColor: Color = LocalHiveColors.current.strongBorder,
    contentColor: Color = MaterialTheme.colorScheme.onSurface,
    testTagName: String? = null
) {
    val haptic = LocalHapticFeedback.current
    OutlinedButton(
        onClick = {
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            onClick()
        },
        enabled = enabled,
        modifier = modifier
            .heightIn(min = gloveTargetHeight(primary = false))
            .let { if (testTagName != null) it.testTag(testTagName) else it },
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(2.dp, borderColor),
        colors = ButtonDefaults.outlinedButtonColors(contentColor = contentColor),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp)
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(22.dp)
            )
            Spacer(Modifier.width(8.dp))
        }
        Text(
            text = text,
            style = MaterialTheme.typography.titleSmall,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun <T> GloveSegmentedRow(
    options: List<T>,
    selected: T?,
    labelProvider: (T) -> String,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
    toneProvider: (T) -> TileTone = { TileTone.AMBER }
) {
    val gutter = gloveGutter()
    val rows = if (options.size <= 3) listOf(options) else options.chunked(2)
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(gutter)
    ) {
        rows.forEach { rowItems ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(gutter)
            ) {
                rowItems.forEach { item ->
                    GloveToggleTile(
                        label = labelProvider(item),
                        selected = selected == item,
                        onClick = { onSelect(item) },
                        tone = toneProvider(item),
                        modifier = Modifier.weight(1f)
                    )
                }
                if (rowItems.size == 1 && options.size > 3) {
                    Spacer(Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
fun FieldSectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    trailing: @Composable (() -> Unit)? = null
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = 8.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title.uppercase(Locale.US),
                style = MaterialTheme.typography.titleMedium.copy(
                    fontFamily = SpaceGroteskFamily,
                    letterSpacing = 0.8.sp
                ),
                color = MaterialTheme.colorScheme.onBackground
            )
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        if (trailing != null) {
            trailing()
        }
    }
}

@Composable
fun HoneySuperWarningBanner(
    activeWarnings: List<TreatmentEntity>,
    modifier: Modifier = Modifier
) {
    if (activeWarnings.isEmpty()) return
    val hiveColors = LocalHiveColors.current
    val first = activeWarnings.first()
    val dateFmt = SimpleDateFormat("MMM d, yyyy", Locale.US)
    val untilText = first.withdrawalEndsAt?.let { "Withdrawal until ${dateFmt.format(Date(it))}" }
        ?: first.plannedRemovalAt?.let { "Planned removal ${dateFmt.format(Date(it))}" }
        ?: "Treatment currently active in hive"

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = hiveColors.dangerContainer),
        border = BorderStroke(2.dp, hiveColors.danger)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(
                imageVector = Icons.Filled.Warning,
                contentDescription = "Honey super safety warning",
                tint = hiveColors.danger,
                modifier = Modifier.size(30.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "HONEY SUPERS MUST BE OFF",
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontFamily = SpaceGroteskFamily,
                        fontWeight = FontWeight.Bold
                    ),
                    color = hiveColors.onDangerContainer
                )
                Text(
                    text = "${first.productName} • $untilText" +
                        if (activeWarnings.size > 1) " (+${activeWarnings.size - 1} more)" else "",
                    style = MaterialTheme.typography.bodyMedium,
                    color = hiveColors.onDangerContainer
                )
            }
        }
    }
}

@Composable
fun QueenMarkingBadge(
    queen: QueenEntity?,
    modifier: Modifier = Modifier
) {
    val hiveColors = LocalHiveColors.current
    val color = queen?.markingColor ?: queen?.year?.let { QueenMarkingColor.forYear(it) }
    val dotColor = color?.let { Color(it.hex) } ?: MaterialTheme.colorScheme.outline

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(1.dp, hiveColors.cardBorder)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(14.dp)
                    .clip(CircleShape)
                    .background(dotColor)
                    .border(1.5.dp, MaterialTheme.colorScheme.outline, CircleShape)
            )
            val label = when {
                queen == null -> "No Queen Profile"
                queen.isMarked -> "Q${queen.year ?: ""} • ${color?.label ?: "Marked"}" + if (queen.isClipped) " (Clipped)" else ""
                else -> "Q${queen.year ?: ""} • Unmarked"
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
fun StatusBadge(
    text: String,
    containerColor: Color,
    contentColor: Color,
    borderColor: Color,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(10.dp),
        color = containerColor,
        border = BorderStroke(1.5.dp, borderColor)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = contentColor,
                    modifier = Modifier.size(16.dp)
                )
            }
            Text(
                text = text,
                style = MaterialTheme.typography.labelMedium,
                color = contentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun EmptyStateCard(
    icon: ImageVector,
    title: String,
    message: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val hiveColors = LocalHiveColors.current
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.5.dp, hiveColors.cardBorder)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(34.dp)
                )
            }
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                textAlign = TextAlign.Center
            )
            Text(
                text = message,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            if (actionLabel != null && onAction != null) {
                Spacer(Modifier.height(6.dp))
                GlovePrimaryButton(
                    text = actionLabel,
                    onClick = onAction,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

object UiDateFormatter {
    fun date(millis: Long): String = SimpleDateFormat("MMM d, yyyy", Locale.US).format(Date(millis))
    fun dateTime(millis: Long): String = SimpleDateFormat("MMM d, yyyy • HH:mm", Locale.US).format(Date(millis))
    fun monthDay(millis: Long): String = SimpleDateFormat("MMM d", Locale.US).format(Date(millis))
}
