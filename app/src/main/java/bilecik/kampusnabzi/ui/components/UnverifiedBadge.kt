package bilecik.kampusnabzi.ui.components

import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import bilecik.kampusnabzi.R
import bilecik.kampusnabzi.ui.theme.KampusTheme

/** Sonradan eklenen, henüz yönetici onayı almamış içerikleri işaretler. */
@Composable
fun UnverifiedBadge(modifier: Modifier = Modifier) {
    val colors = KampusTheme.statusColors.inProgress
    Surface(
        modifier = modifier,
        shape = CircleShape,
        color = colors.container,
        contentColor = colors.content,
    ) {
        Text(
            text = "⚠ " + stringResource(R.string.club_unverified),
            style = MaterialTheme.typography.labelMedium,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
        )
    }
}
