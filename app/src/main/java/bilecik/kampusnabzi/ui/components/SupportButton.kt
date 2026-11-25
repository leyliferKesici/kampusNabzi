package bilecik.kampusnabzi.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import bilecik.kampusnabzi.R
import bilecik.kampusnabzi.ui.theme.KampusNabziTheme

/**
 * Kartlarda kullanılan küçük destek sayacı. [isJoin] "Ekip arıyorum" ilanları içindir:
 * "destek" yerine "katılımcı" yazar.
 */
@Composable
fun SupportCount(
    count: Int,
    isSupportedByMe: Boolean,
    modifier: Modifier = Modifier,
    isJoin: Boolean = false,
) {
    val tint = if (isSupportedByMe) {
        MaterialTheme.colorScheme.tertiary
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Icon(
            painter = painterResource(
                if (isSupportedByMe) R.drawable.ic_favorite else R.drawable.ic_favorite_border,
            ),
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(18.dp),
        )
        Text(
            text = pluralStringResource(if (isJoin) R.plurals.join_count else R.plurals.support_count, count, count),
            style = MaterialTheme.typography.labelLarge,
            color = tint,
        )
    }
}

/** Detay ekranındaki büyük destek ver / geri al butonu. [isJoin] ise "Katıl" / "Katıldın" yazar. */
@Composable
fun SupportButton(
    isSupportedByMe: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    isJoin: Boolean = false,
) {
    AnimatedContent(targetState = isSupportedByMe, modifier = modifier, label = "support") { supported ->
        if (supported) {
            OutlinedButton(
                onClick = onClick,
                enabled = enabled,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp),
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_favorite),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.tertiary,
                )
                Column(modifier = Modifier.padding(start = 8.dp)) {
                    Text(stringResource(if (isJoin) R.string.join_given else R.string.support_given))
                    Text(
                        text = stringResource(R.string.support_withdraw_hint),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        } else {
            Button(
                onClick = onClick,
                enabled = enabled,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp),
            ) {
                Icon(painterResource(R.drawable.ic_favorite_border), contentDescription = null)
                Text(
                    text = stringResource(if (isJoin) R.string.join_give else R.string.support_give),
                    modifier = Modifier.padding(start = 8.dp),
                )
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun SupportButtonPreview() {
    KampusNabziTheme {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            SupportCount(count = 128, isSupportedByMe = false)
            SupportCount(count = 47, isSupportedByMe = true)
            SupportButton(isSupportedByMe = false, onClick = {})
            SupportButton(isSupportedByMe = true, onClick = {})
        }
    }
}
