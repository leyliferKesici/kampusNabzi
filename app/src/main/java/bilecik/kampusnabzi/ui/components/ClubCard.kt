package bilecik.kampusnabzi.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import bilecik.kampusnabzi.R
import bilecik.kampusnabzi.data.fake.SampleClubs
import bilecik.kampusnabzi.data.model.Club
import bilecik.kampusnabzi.data.model.ClubCategory
import bilecik.kampusnabzi.ui.theme.KampusNabziTheme

/** Kulübü temsil eden yuvarlak emoji rozeti. */
@Composable
fun ClubAvatar(
    category: ClubCategory,
    modifier: Modifier = Modifier,
    size: Dp = 48.dp,
) {
    Surface(
        modifier = modifier.size(size),
        shape = CircleShape,
        color = category.color.copy(alpha = 0.15f),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = category.emoji,
                style = if (size > 56.dp) {
                    MaterialTheme.typography.headlineMedium
                } else {
                    MaterialTheme.typography.titleLarge
                },
            )
        }
    }
}

/** "Teknoloji · 214 üye" gibi özet; üye sayısı bilinmiyorsa yalnızca kategori. */
@Composable
fun clubSummary(club: Club): String {
    val category = stringResource(club.category.labelRes)
    val members = club.memberCount?.let { pluralStringResource(R.plurals.club_member_count, it, it) }
    return if (members != null) "$category · $members" else category
}

/** Kulüpler listesindeki kart. */
@Composable
fun ClubCard(
    club: Club,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    StripedCard(stripeColor = club.category.color, onClick = onClick, modifier = modifier) {
        Row(
            modifier = Modifier.padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            ClubAvatar(club.category)
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(club.name, style = MaterialTheme.typography.titleMedium)
                if (!club.isVerified) UnverifiedBadge()
                Text(
                    text = clubSummary(club),
                    style = MaterialTheme.typography.labelMedium,
                    color = club.category.color.readableOnSurface(),
                )
                Text(
                    text = club.description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun ClubCardPreview() {
    KampusNabziTheme {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            SampleClubs.clubs.take(3).forEach { ClubCard(club = it, onClick = {}) }
        }
    }
}
