package app.hiveledger.android.ui.theme

import android.app.Activity
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat

@Immutable
data class HiveLedgerExtendedColors(
    val success: Color,
    val successContainer: Color,
    val onSuccessContainer: Color,
    val warning: Color,
    val warningContainer: Color,
    val onWarningContainer: Color,
    val danger: Color,
    val dangerContainer: Color,
    val onDangerContainer: Color,
    val info: Color,
    val infoContainer: Color,
    val cardBorder: Color,
    val strongBorder: Color
)

private val DaylightExtendedColors = HiveLedgerExtendedColors(
    success = ForestGreen,
    successContainer = ForestSoftFill,
    onSuccessContainer = ForestOnSoft,
    warning = DeepAmberDark,
    warningContainer = AmberSoftFill,
    onWarningContainer = AmberOnSoft,
    danger = AlertCrimson,
    dangerContainer = CrimsonSoftFill,
    onDangerContainer = CrimsonOnSoft,
    info = CobaltInfo,
    infoContainer = CobaltSoftFill,
    cardBorder = DaylightBorder,
    strongBorder = DaylightStrongBorder
)

private val NightExtendedColors = HiveLedgerExtendedColors(
    success = NightGreen,
    successContainer = Color(0xFF143521),
    onSuccessContainer = Color(0xFFBBF7D0),
    warning = NightAmber,
    warningContainer = Color(0xFF3E290A),
    onWarningContainer = Color(0xFFFDE68A),
    danger = NightCrimson,
    dangerContainer = Color(0xFF451616),
    onDangerContainer = Color(0xFFFECACA),
    info = Color(0xFF60A5FA),
    infoContainer = Color(0xFF172554),
    cardBorder = NightBorder,
    strongBorder = Color(0xFFE5E0D5)
)

val LocalHiveColors = staticCompositionLocalOf { DaylightExtendedColors }
val LocalGloveMode = staticCompositionLocalOf { true }

private val DaylightColorScheme = lightColorScheme(
    primary = DeepAmber,
    onPrimary = Color.White,
    primaryContainer = AmberSoftFill,
    onPrimaryContainer = AmberOnSoft,
    secondary = ForestGreen,
    onSecondary = Color.White,
    secondaryContainer = ForestSoftFill,
    onSecondaryContainer = ForestOnSoft,
    tertiary = CobaltInfo,
    onTertiary = Color.White,
    tertiaryContainer = CobaltSoftFill,
    onTertiaryContainer = Color(0xFF1E3A8A),
    error = AlertCrimson,
    onError = Color.White,
    errorContainer = CrimsonSoftFill,
    onErrorContainer = CrimsonOnSoft,
    background = DaylightCanvas,
    onBackground = InkBlack,
    surface = DaylightCard,
    onSurface = InkBlack,
    surfaceVariant = DaylightSurfaceAlt,
    onSurfaceVariant = InkMuted,
    outline = DaylightBorder,
    outlineVariant = Color(0xFFDAD4C8),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFFBF9F5),
    surfaceContainer = Color(0xFFF3EFE6),
    surfaceContainerHigh = Color(0xFFECE7DB),
    surfaceContainerHighest = Color(0xFFE4DEC8)
)

private val NightColorScheme = darkColorScheme(
    primary = NightAmber,
    onPrimary = InkBlack,
    primaryContainer = Color(0xFF452806),
    onPrimaryContainer = Color(0xFFFDE68A),
    secondary = NightGreen,
    onSecondary = InkBlack,
    secondaryContainer = Color(0xFF143521),
    onSecondaryContainer = Color(0xFFBBF7D0),
    tertiary = Color(0xFF60A5FA),
    onTertiary = InkBlack,
    tertiaryContainer = Color(0xFF172554),
    onTertiaryContainer = Color(0xFFBFDBFE),
    error = NightCrimson,
    onError = Color.White,
    errorContainer = Color(0xFF451616),
    onErrorContainer = Color(0xFFFECACA),
    background = NightCanvas,
    onBackground = NightTextPrimary,
    surface = NightCard,
    onSurface = NightTextPrimary,
    surfaceVariant = NightSurfaceAlt,
    onSurfaceVariant = NightTextMuted,
    outline = NightBorder,
    outlineVariant = Color(0xFF333029),
    surfaceContainerLowest = Color(0xFF0C0C0A),
    surfaceContainerLow = Color(0xFF171613),
    surfaceContainer = Color(0xFF1F1E1A),
    surfaceContainerHigh = Color(0xFF292722),
    surfaceContainerHighest = Color(0xFF34312A)
)

val HiveLedgerShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(26.dp)
)

@Composable
fun HiveLedgerTheme(
    darkTheme: Boolean = false,
    gloveMode: Boolean = true,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) NightColorScheme else DaylightColorScheme
    val extendedColors = if (darkTheme) NightExtendedColors else DaylightExtendedColors

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                val controller = WindowCompat.getInsetsController(window, view)
                controller.isAppearanceLightStatusBars = !darkTheme
                controller.isAppearanceLightNavigationBars = !darkTheme
            }
        }
    }

    CompositionLocalProvider(
        LocalHiveColors provides extendedColors,
        LocalGloveMode provides gloveMode
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            shapes = HiveLedgerShapes,
            content = content
        )
    }
}
