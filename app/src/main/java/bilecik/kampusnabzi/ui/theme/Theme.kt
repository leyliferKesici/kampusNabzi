package bilecik.kampusnabzi.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

private val LightColors = lightColorScheme(
    primary = Bordo,
    onPrimary = Color.White,
    primaryContainer = BordoContainer,
    onPrimaryContainer = BordoDeep,
    secondary = Rose40,
    onSecondary = Color.White,
    secondaryContainer = Rose90,
    onSecondaryContainer = Rose10,
    tertiary = Bordo,
    onTertiary = Color.White,
    tertiaryContainer = BordoContainer,
    onTertiaryContainer = BordoDeep,
    background = Color.White,
    onBackground = Ink,
    surface = Color.White,
    onSurface = Ink,
    onSurfaceVariant = InkVariant,
    outline = RoseOutline,
    outlineVariant = RoseOutlineVariant,
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = RoseSurfaceLow,
    surfaceContainer = RoseSurface,
    surfaceContainerHigh = RoseSurfaceHigh,
    surfaceContainerHighest = RoseSurfaceHighest,
)

private val DarkColors = darkColorScheme(
    primary = Bordo80,
    onPrimary = Bordo20,
    primaryContainer = Bordo30,
    onPrimaryContainer = BordoContainer,
    secondary = Rose80,
    secondaryContainer = Rose30,
    tertiary = Bordo80,
    tertiaryContainer = Bordo30,
    onTertiaryContainer = BordoContainer,
    background = NightSurface,
    onBackground = NightOnSurface,
    surface = NightSurface,
    onSurface = NightOnSurface,
    onSurfaceVariant = RoseOutlineVariant,
    outlineVariant = InkVariant,
    surfaceContainerLow = NightSurfaceLow,
    surfaceContainer = NightSurfaceMid,
    surfaceContainerHigh = NightSurfaceHigh,
    surfaceContainerHighest = NightSurfaceHighest,
)

/** Bir rozetin arka plan ve yazı rengi çifti. */
@Immutable
data class ContainerColors(val container: Color, val content: Color)

/** Material şemasında bulunmayan, çözüm durumlarına özel renkler. */
@Immutable
data class StatusColors(
    val open: ContainerColors,
    val inProgress: ContainerColors,
    val resolved: ContainerColors,
)

private val LightStatusColors = StatusColors(
    open = ContainerColors(BordoContainer, BordoDeep),
    inProgress = ContainerColors(Amber90, Amber30),
    resolved = ContainerColors(Green90, Green30),
)

private val DarkStatusColors = StatusColors(
    open = ContainerColors(Bordo30, BordoContainer),
    inProgress = ContainerColors(Amber30, Amber90),
    resolved = ContainerColors(Green30, Green90),
)

private val LocalStatusColors = staticCompositionLocalOf { LightStatusColors }

// Üst şerit iki temada da koyu bordo kalır; durum çubuğu simgeleri hep beyaz olabilsin diye.
private val LightTopBarColors = ContainerColors(Bordo, Color.White)
private val DarkTopBarColors = ContainerColors(Bordo30, BordoContainer)

private val LocalTopBarColors = staticCompositionLocalOf { LightTopBarColors }

object KampusTheme {
    val statusColors: StatusColors
        @Composable @ReadOnlyComposable
        get() = LocalStatusColors.current

    val topBarColors: ContainerColors
        @Composable @ReadOnlyComposable
        get() = LocalTopBarColors.current
}

@Composable
fun KampusNabziTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    CompositionLocalProvider(
        LocalStatusColors provides if (darkTheme) DarkStatusColors else LightStatusColors,
        LocalTopBarColors provides if (darkTheme) DarkTopBarColors else LightTopBarColors,
    ) {
        MaterialTheme(
            colorScheme = if (darkTheme) DarkColors else LightColors,
            typography = Typography,
            shapes = Shapes,
            content = content,
        )
    }
}
