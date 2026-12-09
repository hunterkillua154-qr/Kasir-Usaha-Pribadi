package id.kasirzamrud.offline.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.unit.dp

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
    surfaceVariant = EmeraldDeep,
    onSurfaceVariant = SageAccent,
    error = AlertRed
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
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        typography = KasirTypography,
        shapes = BentoShapes,
        content = content
    )
}
