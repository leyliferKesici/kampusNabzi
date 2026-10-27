package bilecik.kampusnabzi.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import bilecik.kampusnabzi.R
import bilecik.kampusnabzi.data.model.NeedStatus
import bilecik.kampusnabzi.ui.theme.KampusNabziTheme

/** Açık → Çözüm sürecinde → Çözüldü adımlarını yatay bir ilerleme çizgisiyle gösterir. */
@Composable
fun StatusProgress(
    status: NeedStatus,
    modifier: Modifier = Modifier,
) {
    val steps = NeedStatus.entries
    val activeColor = status.colors.content
    val inactiveColor = MaterialTheme.colorScheme.outlineVariant

    Row(modifier = modifier.fillMaxWidth()) {
        steps.forEachIndexed { index, step ->
            val reached = step.ordinal <= status.ordinal
            Column(
                modifier = Modifier.weight(1f),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    StepLine(
                        visible = index > 0,
                        reached = reached,
                        activeColor = activeColor,
                        inactiveColor = inactiveColor,
                        modifier = Modifier.weight(1f),
                    )
                    Box(
                        modifier = Modifier
                            .size(24.dp)
                            .background(if (reached) activeColor else inactiveColor, CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (reached) {
                            Icon(
                                painter = painterResource(R.drawable.ic_check),
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.surface,
                                modifier = Modifier.size(16.dp),
                            )
                        }
                    }
                    StepLine(
                        visible = index < steps.lastIndex,
                        reached = step.ordinal < status.ordinal,
                        activeColor = activeColor,
                        inactiveColor = inactiveColor,
                        modifier = Modifier.weight(1f),
                    )
                }
                Text(
                    text = stringResource(step.labelRes),
                    style = MaterialTheme.typography.labelMedium,
                    color = if (step == status) {
                        MaterialTheme.colorScheme.onSurface
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}

@Composable
private fun StepLine(
    visible: Boolean,
    reached: Boolean,
    activeColor: Color,
    inactiveColor: Color,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .height(3.dp)
            .then(
                if (visible) {
                    Modifier.background(if (reached) activeColor else inactiveColor)
                } else {
                    Modifier
                },
            ),
    )
}

@Preview(showBackground = true)
@Composable
private fun StatusProgressPreview() {
    KampusNabziTheme {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(24.dp),
        ) {
            NeedStatus.entries.forEach { StatusProgress(it) }
        }
    }
}
