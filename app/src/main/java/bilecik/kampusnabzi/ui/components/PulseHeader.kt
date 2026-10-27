package bilecik.kampusnabzi.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import bilecik.kampusnabzi.R
import bilecik.kampusnabzi.ui.theme.KampusNabziTheme

/** Ana sayfanın üstündeki özet kartı: atan kalp ve durumlara göre sayılar. */
@Composable
fun PulseHeader(
    openCount: Int,
    inProgressCount: Int,
    resolvedCount: Int,
    modifier: Modifier = Modifier,
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer,
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
        ),
        shape = MaterialTheme.shapes.large,
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                BeatingHeart()
                Column {
                    Text(
                        text = stringResource(R.string.pulse_title),
                        style = MaterialTheme.typography.titleLarge,
                    )
                    Text(
                        text = stringResource(R.string.university_name),
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            }
            Row(modifier = Modifier.fillMaxWidth()) {
                PulseStat(openCount, stringResource(R.string.pulse_open), Modifier.weight(1f))
                PulseStat(inProgressCount, stringResource(R.string.pulse_in_progress), Modifier.weight(1f))
                PulseStat(resolvedCount, stringResource(R.string.pulse_resolved), Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun BeatingHeart() {
    val transition = rememberInfiniteTransition(label = "pulse")
    // Kalp atışı: iki kısa vuruş, ardından dinlenme.
    val scale by transition.animateFloat(
        initialValue = 1f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = keyframes {
                durationMillis = 1200
                1f at 0
                1.2f at 120 using FastOutSlowInEasing
                1f at 240
                1.15f at 360 using FastOutSlowInEasing
                1f at 520
            },
            repeatMode = RepeatMode.Restart,
        ),
        label = "heartScale",
    )
    Icon(
        painter = painterResource(R.drawable.ic_favorite),
        contentDescription = null,
        tint = MaterialTheme.colorScheme.tertiary,
        modifier = Modifier
            .size(36.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            },
    )
}

@Composable
private fun PulseStat(
    value: Int,
    label: String,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier) {
        Text(text = value.toString(), style = MaterialTheme.typography.headlineSmall)
        Text(text = label, style = MaterialTheme.typography.labelMedium)
    }
}

@Preview(showBackground = true)
@Composable
private fun PulseHeaderPreview() {
    KampusNabziTheme {
        PulseHeader(
            openCount = 5,
            inProgressCount = 2,
            resolvedCount = 2,
            modifier = Modifier.padding(16.dp),
        )
    }
}
