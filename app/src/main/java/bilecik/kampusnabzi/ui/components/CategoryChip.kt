package bilecik.kampusnabzi.ui.components

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import bilecik.kampusnabzi.R
import bilecik.kampusnabzi.data.model.NeedCategory
import bilecik.kampusnabzi.ui.theme.KampusNabziTheme

/** Kartlarda ve detayda kategoriyi gösteren, tıklanamayan etiket. */
@Composable
fun CategoryLabel(
    category: NeedCategory,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.small,
        color = MaterialTheme.colorScheme.surfaceContainerHighest,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("${category.emoji} ", style = MaterialTheme.typography.labelMedium)
            Text(
                text = stringResource(category.labelRes),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/** Filtrelemede ve kategori seçiminde kullanılan seçilebilir çip. */
@Composable
fun CategoryFilterChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    emoji: String? = null,
) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        modifier = modifier,
        label = { Text(if (emoji != null) "$emoji  $label" else label) },
        leadingIcon = if (selected) {
            { Icon(painterResource(R.drawable.ic_check), contentDescription = null) }
        } else {
            null
        },
    )
}

@Preview(showBackground = true)
@Composable
private fun CategoryChipPreview() {
    KampusNabziTheme {
        Row(modifier = Modifier.padding(8.dp)) {
            CategoryLabel(NeedCategory.CAMPUS_ISSUE)
            CategoryFilterChip(
                label = "Ulaşım",
                emoji = NeedCategory.TRANSPORT.emoji,
                selected = true,
                onClick = {},
                modifier = Modifier.padding(start = 8.dp),
            )
        }
    }
}
