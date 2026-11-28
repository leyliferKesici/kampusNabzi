package bilecik.kampusnabzi.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import bilecik.kampusnabzi.R
import bilecik.kampusnabzi.data.model.ClubCategory
import bilecik.kampusnabzi.data.model.ClubEvent
import bilecik.kampusnabzi.ui.theme.KampusNabziTheme
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

private val TurkishLocale = Locale.forLanguageTag("tr-TR")
private val DayFormatter = DateTimeFormatter.ofPattern("d", TurkishLocale)
private val MonthFormatter = DateTimeFormatter.ofPattern("MMM", TurkishLocale)
private val TimeFormatter = DateTimeFormatter.ofPattern("EEEE HH:mm", TurkishLocale)

/**
 * Etkinlik kartı. [clubLabel] verilirse (ör. "💻 Bilişim Kulübü") kartta gösterilir;
 * kulüp detayında zaten belli olduğu için verilmez. [accentColor] tarih kutusunun rengidir,
 * genellikle kulübün kategori rengi.
 */
@Composable
fun EventCard(
    event: ClubEvent,
    onToggleAttendance: () -> Unit,
    modifier: Modifier = Modifier,
    clubLabel: String? = null,
    accentColor: Color = MaterialTheme.colorScheme.primary,
    enabled: Boolean = true,
    /** Verilirse (etkinliğin kulübü benimse) kartta Düzenle / Sil butonları görünür. */
    onEdit: (() -> Unit)? = null,
    onDelete: (() -> Unit)? = null,
    /** Verilirse (başkasının etkinliğiyse) kartta Bildir butonu görünür. */
    onReport: (() -> Unit)? = null,
) {
    val start = remember(event.startsAtMillis) {
        Instant.ofEpochMilli(event.startsAtMillis).atZone(ZoneId.systemDefault())
    }
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        ),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                DateBadge(
                    day = DayFormatter.format(start),
                    month = MonthFormatter.format(start),
                    color = accentColor,
                )
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    if (clubLabel != null) {
                        Text(
                            text = clubLabel,
                            style = MaterialTheme.typography.labelMedium,
                            color = accentColor.readableOnSurface(),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    if (!event.isVerified) UnverifiedBadge()
                    Text(
                        text = event.title,
                        style = MaterialTheme.typography.titleSmall,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = "🕒 " + TimeFormatter.format(start).replaceFirstChar { it.titlecase(TurkishLocale) },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = "📍 ${event.location}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = pluralStringResource(R.plurals.event_attendee_count, event.attendeeCount, event.attendeeCount),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f),
                )
                AttendButton(
                    isAttending = event.isAttending,
                    enabled = enabled,
                    onClick = onToggleAttendance,
                )
            }
            if (onEdit != null || onDelete != null || onReport != null) {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    onEdit?.let { TextButton(onClick = it) { Text(stringResource(R.string.action_edit)) } }
                    onDelete?.let {
                        TextButton(onClick = it) {
                            Text(stringResource(R.string.action_delete), color = MaterialTheme.colorScheme.error)
                        }
                    }
                    onReport?.let {
                        TextButton(onClick = it) {
                            Text(stringResource(R.string.action_report), color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DateBadge(day: String, month: String, color: Color) {
    Surface(
        shape = MaterialTheme.shapes.small,
        color = color,
        contentColor = Color.White,
    ) {
        Column(
            modifier = Modifier
                .width(52.dp)
                .padding(vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(day, style = MaterialTheme.typography.titleLarge)
            Text(month, style = MaterialTheme.typography.labelMedium)
        }
    }
}

@Composable
private fun AttendButton(
    isAttending: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    if (isAttending) {
        OutlinedButton(onClick = onClick, enabled = enabled) {
            Icon(
                painter = painterResource(R.drawable.ic_check),
                contentDescription = null,
                modifier = Modifier.size(18.dp),
            )
            Text(stringResource(R.string.event_attending), modifier = Modifier.padding(start = 6.dp))
        }
    } else {
        FilledTonalButton(onClick = onClick, enabled = enabled) {
            Text(stringResource(R.string.event_attend))
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun EventCardPreview() {
    // Yalnızca ön izleme için; uygulamada örnek etkinlik yok.
    val start = System.currentTimeMillis() + 2 * 24 * 60 * 60 * 1000L
    val event = ClubEvent(
        id = "onizleme",
        clubId = "onizleme",
        title = "Kulüp tanışma toplantısı",
        description = "Yeni üyelerle tanışma.",
        location = "Merkez Kütüphane",
        startsAtMillis = start,
        attendeeCount = 12,
        isAttending = false,
        isVerified = false,
    )
    KampusNabziTheme {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            EventCard(
                event = event,
                clubLabel = "💻 Bilgisayar ve Teknoloji Kulübü",
                accentColor = ClubCategory.TECHNOLOGY.color,
                onToggleAttendance = {},
            )
            EventCard(event = event.copy(isAttending = true, attendeeCount = 13), onToggleAttendance = {})
        }
    }
}
