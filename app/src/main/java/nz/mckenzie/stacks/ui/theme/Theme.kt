package nz.mckenzie.stacks.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

private val DarkScheme = darkColorScheme(
    primary = Amber,
    onPrimary = Color(0xFF241505),
    primaryContainer = AmberContainer,
    onPrimaryContainer = Color(0xFFF3D3A6),
    secondary = Color(0xFFB9C7B6),
    onSecondary = Color(0xFF16210F),
    secondaryContainer = Color(0xFF25301F),
    onSecondaryContainer = Color(0xFFD6E3CE),
    tertiary = Color(0xFFA8B8CC),
    background = Ink,
    onBackground = Chalk,
    surface = Ink,
    onSurface = Chalk,
    surfaceVariant = InkSurfaceHigh,
    onSurfaceVariant = ChalkMuted,
    surfaceContainerLowest = Color(0xFF0B0B0C),
    surfaceContainerLow = InkSurface,
    surfaceContainer = InkSurface,
    surfaceContainerHigh = InkSurfaceHigh,
    surfaceContainerHighest = Color(0xFF242429),
    outline = InkOutline,
    outlineVariant = Color(0xFF232327),
    error = ErrorRed,
    onError = Color(0xFF2B0A06),
    errorContainer = Color(0xFF3B1410),
    onErrorContainer = Color(0xFFFFD9D2),
    inverseSurface = Chalk,
    inverseOnSurface = Ink,
)

private val LightScheme = lightColorScheme(
    primary = PaperAccent,
    onPrimary = Color.White,
    primaryContainer = PaperAccentContainer,
    onPrimaryContainer = Color(0xFF3A2205),
    secondary = Color(0xFF4F6350),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFE3EBDE),
    onSecondaryContainer = Color(0xFF101C0F),
    tertiary = Color(0xFF3F5A72),
    background = Paper,
    onBackground = PaperInk,
    surface = Paper,
    onSurface = PaperInk,
    surfaceVariant = PaperSurfaceHigh,
    onSurfaceVariant = PaperMuted,
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = PaperSurface,
    surfaceContainer = PaperSurface,
    surfaceContainerHigh = PaperSurfaceHigh,
    surfaceContainerHighest = Color(0xFFEBE3D4),
    outline = PaperOutline,
    outlineVariant = Color(0xFFEDE6D9),
    error = Color(0xFFB3261E),
    onError = Color.White,
    errorContainer = Color(0xFFF9DEDC),
    onErrorContainer = Color(0xFF410E0B),
    inverseSurface = PaperInk,
    inverseOnSurface = Paper,
)

enum class ThemeChoice { Dark, Light, System }

@Composable
fun StacksTheme(
    choice: ThemeChoice = ThemeChoice.Dark,
    content: @Composable () -> Unit,
) {
    val dark = when (choice) {
        ThemeChoice.Dark -> true
        ThemeChoice.Light -> false
        ThemeChoice.System -> isSystemInDarkTheme()
    }
    val scheme = if (dark) DarkScheme else LightScheme
    val view = LocalView.current
    if (!view.isInEditMode) {
        val context = LocalContext.current
        SideEffect {
            val window = (context as? Activity)?.window ?: return@SideEffect
            WindowCompat.getInsetsController(window, view).apply {
                isAppearanceLightStatusBars = !dark
                isAppearanceLightNavigationBars = !dark
            }
        }
    }
    MaterialTheme(
        colorScheme = scheme,
        typography = StacksTypography,
        shapes = StacksShapes,
        content = content,
    )
}
