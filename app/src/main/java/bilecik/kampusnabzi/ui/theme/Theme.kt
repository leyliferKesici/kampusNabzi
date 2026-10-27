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
    primary = Navy40,
    primaryContainer = Navy90,
    secondary = Teal40,
    secondaryContainer = Teal90,
    tertiary = Coral40,
    tertiaryContainer = Coral90,
    background = Surface99,
    surface = Surface99,
)

private val DarkColors = darkColorScheme(
    primary = Navy80,
    onPrimary = Navy20,
    primaryContainer = Navy30,
    secondary = Teal80,
    secondaryContainer = Teal30,
    tertiary = Coral80,
    tertiaryContainer = Coral30,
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
    open = ContainerColors(Navy90, Navy20),
    inProgress = ContainerColors(Amber90, Amber30),
    resolved = ContainerColors(Green90, Green30),
)

private val DarkStatusColors = StatusColors(
    open = ContainerColors(Navy30, Navy90),
    inProgress = ContainerColors(Amber30, Amber90),
    resolved = ContainerColors(Green30, Green90),
)

private val LocalStatusColors = staticCompositionLocalOf { LightStatusColors }

object KampusTheme {
    val statusColors: StatusColors
        @Composable @ReadOnlyComposable
        get() = LocalStatusColors.current
}

@Composable
fun KampusNabziTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    CompositionLocalProvider(
        LocalStatusColors provides if (darkTheme) DarkStatusColors else LightStatusColors,
    ) {
        MaterialTheme(
            colorScheme = if (darkTheme) DarkColors else LightColors,
            typography = Typography,
            shapes = Shapes,
            content = content,
        )
    }
}
