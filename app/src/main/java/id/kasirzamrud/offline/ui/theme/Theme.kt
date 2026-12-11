package id.kasirzamrud.offline.ui.theme

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat

val LocalIsDarkTheme = compositionLocalOf { false }

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

private val LightColors = lightColorScheme(
    primary = EmeraldPrimary,
    onPrimary = WarmCreamBg,
    secondary = SageAccent,
    onSecondary = TextForestInk,
    tertiary = ChampagneGold,
    background = WarmCreamBg,
    onBackground = TextForestInk,
    surface = WarmCardWhite,
    onSurface = TextForestInk,
    surfaceVariant = MintSoft,
    onSurfaceVariant = TextForestMuted,
    error = AlertRed
)

private val DarkColors = darkColorScheme(
    primary = SageAccent,
    onPrimary = EmeraldDarkSurface,
    secondary = EmeraldDeep,
    onSecondary = TextDarkMode,
    tertiary = ChampagneGold,
    background = EmeraldDarkSurface,
    onBackground = TextDarkMode,
    surface = EmeraldDarkCard,
    onSurface = TextDarkMode,
    surfaceVariant = EmeraldDarkSurfaceVariant,
    onSurfaceVariant = EmeraldDarkMuted,
    error = AlertRedDark
)

val BentoShapes = Shapes(
    small = RoundedCornerShape(16.dp),
    medium = RoundedCornerShape(24.dp),
    large = RoundedCornerShape(28.dp)
)

@Composable
fun KasirZamrudTheme(
    darkTheme: Boolean,
    content: @Composable () -> Unit
) {
    val view = LocalView.current
    if (!view.isInEditMode) {
        LaunchedEffect(darkTheme, view) {
            val window = view.context.findActivity()?.window
            if (window != null) {
                val controller = WindowCompat.getInsetsController(window, view)
                controller.isAppearanceLightStatusBars = !darkTheme
                controller.isAppearanceLightNavigationBars = !darkTheme
            }
        }
    }

    CompositionLocalProvider(LocalIsDarkTheme provides darkTheme) {
        MaterialTheme(
            colorScheme = if (darkTheme) DarkColors else LightColors,
            typography = KasirTypography,
            shapes = BentoShapes,
            content = content
        )
    }
}
