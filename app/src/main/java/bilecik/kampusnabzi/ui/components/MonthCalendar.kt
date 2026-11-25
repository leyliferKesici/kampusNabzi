package bilecik.kampusnabzi.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import bilecik.kampusnabzi.R
import bilecik.kampusnabzi.ui.theme.KampusNabziTheme
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale

private val TurkishLocale = Locale.forLanguageTag("tr-TR")
private val MonthTitleFormatter = DateTimeFormatter.ofPattern("LLLL yyyy", TurkishLocale)
private val WeekdayLabels = listOf("Pzt", "Sal", "Çar", "Per", "Cum", "Cmt", "Paz")

/**
 * Ayın günlerini pazartesiden başlayan haftalara dizer. Ayın ilk gününden önceki ve son
 * gününden sonraki boş hücreler `null`'dır; liste uzunluğu her zaman 7'nin katıdır.
 */
fun monthGrid(month: YearMonth): List<LocalDate?> {
    val leading = month.atDay(1).dayOfWeek.value - 1 // Pazartesi = 0
    val days = (1..month.lengthOfMonth()).map { month.atDay(it) }
    val cells = List<LocalDate?>(leading) { null } + days
    val trailing = (7 - cells.size % 7) % 7
    return cells + List(trailing) { null }
}

/**
 * Aylık takvim. Etkinlik olan günler ([eventDays]) altında noktayla, bugün çerçeveyle,
 * seçili gün dolu daireyle gösterilir.
 */
@Composable
fun MonthCalendar(
    month: YearMonth,
    eventDays: Set<LocalDate>,
    selectedDate: LocalDate?,
    today: LocalDate,
    onDateSelect: (LocalDate) -> Unit,
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit,
    modifier: Modifier = Modifier,
    canGoBack: Boolean = true,
) {
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            val previousLabel = stringResource(R.string.calendar_prev_month)
            val nextLabel = stringResource(R.string.calendar_next_month)
            TextButton(
                onClick = onPreviousMonth,
                enabled = canGoBack,
                modifier = Modifier.semantics { contentDescription = previousLabel },
            ) { Text("‹", style = MaterialTheme.typography.titleLarge) }
            Text(
                text = month.format(MonthTitleFormatter).replaceFirstChar { it.titlecase(TurkishLocale) },
                style = MaterialTheme.typography.titleMedium,
                textAlign = TextAlign.Center,
                modifier = Modifier.weight(1f),
            )
            TextButton(
                onClick = onNextMonth,
                modifier = Modifier.semantics { contentDescription = nextLabel },
            ) { Text("›", style = MaterialTheme.typography.titleLarge) }
        }

        Row {
            WeekdayLabels.forEach { label ->
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f),
                )
            }
        }

        monthGrid(month).chunked(7).forEach { week ->
            Row {
                week.forEach { date ->
                    Box(modifier = Modifier.weight(1f).aspectRatio(1f), contentAlignment = Alignment.Center) {
                        if (date != null) {
                            DayCell(
                                date = date,
                                hasEvents = date in eventDays,
                                isSelected = date == selectedDate,
                                isToday = date == today,
                                isPast = date.isBefore(today),
                                onClick = { onDateSelect(date) },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DayCell(
    date: LocalDate,
    hasEvents: Boolean,
    isSelected: Boolean,
    isToday: Boolean,
    isPast: Boolean,
    onClick: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val textColor = when {
        isSelected -> colors.onPrimary
        isPast -> colors.onSurfaceVariant.copy(alpha = 0.5f)
        else -> colors.onSurface
    }
    Column(
        modifier = Modifier
            .size(40.dp)
            .clip(CircleShape)
            .then(if (isSelected) Modifier.background(colors.primary) else Modifier)
            .then(if (isToday && !isSelected) Modifier.border(1.5.dp, colors.primary, CircleShape) else Modifier)
            .clickable(onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(date.dayOfMonth.toString(), style = MaterialTheme.typography.bodyMedium, color = textColor)
        Box(
            modifier = Modifier
                .padding(top = 2.dp)
                .size(5.dp)
                .then(
                    if (hasEvents) {
                        Modifier.background(if (isSelected) colors.onPrimary else colors.primary, CircleShape)
                    } else {
                        Modifier
                    },
                ),
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun MonthCalendarPreview() {
    val today = LocalDate.of(2026, 11, 25)
    KampusNabziTheme {
        MonthCalendar(
            month = YearMonth.from(today),
            eventDays = setOf(today.plusDays(1), today.plusDays(3), today.minusDays(4)),
            selectedDate = today.plusDays(1),
            today = today,
            onDateSelect = {},
            onPreviousMonth = {},
            onNextMonth = {},
            modifier = Modifier.padding(16.dp),
        )
    }
}
