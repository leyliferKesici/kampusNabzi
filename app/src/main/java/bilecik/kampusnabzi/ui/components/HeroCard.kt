package bilecik.kampusnabzi.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import bilecik.kampusnabzi.ui.theme.HeroGradientEnd
import bilecik.kampusnabzi.ui.theme.HeroGradientStart
import bilecik.kampusnabzi.ui.theme.KampusNabziTheme

/** Bordo renk geçişli, beyaz yazılı öne çıkan kart (nabız özeti, harita başlığı). */
@Composable
fun HeroCard(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.large)
            .background(Brush.linearGradient(listOf(HeroGradientStart, HeroGradientEnd))),
    ) {
        CompositionLocalProvider(LocalContentColor provides Color.White) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                content = content,
            )
        }
    }
}

@Preview
@Composable
private fun HeroCardPreview() {
    KampusNabziTheme {
        HeroCard(modifier = Modifier.padding(16.dp)) {
            Text("Öne çıkan kart", style = MaterialTheme.typography.titleLarge)
            Text("Beyaz yazı, bordo renk geçişi", style = MaterialTheme.typography.bodyMedium)
        }
    }
}
