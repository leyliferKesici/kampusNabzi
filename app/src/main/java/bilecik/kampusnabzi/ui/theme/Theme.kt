package bilecik.kampusnabzi.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable

private val LightColors = lightColorScheme(
    primary = Navy40,
    primaryContainer = Navy90,
    secondary = Teal40,
    secondaryContainer = Teal90,
    tertiary = Coral40,
    tertiaryContainer = Coral90,
)

private val DarkColors = darkColorScheme(
    primary = Navy80,
    onPrimary = Navy20,
    secondary = Teal80,
    tertiary = Coral80,
)

@Composable
fun KampusNabziTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        typography = Typography,
        content = content,
    )
}
