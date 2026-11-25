package bilecik.kampusnabzi.ui.components

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth

class MonthCalendarTest {

    @Test
    fun november2026_startsOnSunday_soSixLeadingBlanks() {
        // 1 Kasım 2026 pazar: pazartesiden başlayan takvimde 6 boş hücre.
        val grid = monthGrid(YearMonth.of(2026, 11))

        assertEquals(6, grid.indexOfFirst { it != null })
        assertEquals(LocalDate.of(2026, 11, 1), grid[6])
        assertEquals(0, grid.size % 7)
        assertEquals(30, grid.count { it != null })
    }

    @Test
    fun everyDay_fallsInItsWeekdayColumn() {
        val grid = monthGrid(YearMonth.of(2026, 2))

        grid.forEachIndexed { index, date ->
            if (date != null) assertEquals(DayOfWeek.of(index % 7 + 1), date.dayOfWeek)
        }
    }

    @Test
    fun monthStartingOnMonday_hasNoLeadingBlanks() {
        // 1 Haziran 2026 pazartesi
        val grid = monthGrid(YearMonth.of(2026, 6))

        assertEquals(LocalDate.of(2026, 6, 1), grid.first())
        assertNull(grid.last()) // 30 Haziran salı; hafta pazar gününe kadar boşlukla tamamlanır
    }
}
