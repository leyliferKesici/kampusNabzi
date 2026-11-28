package bilecik.kampusnabzi.ui.feature.clubs

import bilecik.kampusnabzi.MainDispatcherRule
import bilecik.kampusnabzi.data.fake.FakeClubRepository
import bilecik.kampusnabzi.data.fake.SampleClubs
import bilecik.kampusnabzi.data.model.ClubEvent
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ClubsViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val now = 1_000_000L

    private fun event(id: String, clubId: String, startsAt: Long, attending: Boolean = false) = ClubEvent(
        id = id,
        clubId = clubId,
        title = id,
        description = "",
        location = "",
        startsAtMillis = startsAt,
        attendeeCount = 10,
        isAttending = attending,
    )

    private val repository = FakeClubRepository(
        initialEvents = listOf(
            event("gecmis", "bilgisayar-ve-teknoloji", now - 1),
            event("sonra", "tiyatro-ve-sahne-sanatlari", now + 2_000),
            event("once", "bilgisayar-ve-teknoloji", now + 1_000),
            event("kulubu-yok", "olmayan-kulup", now + 500),
        ),
        latencyMillis = 0,
    )

    @Test
    fun upcomingEvents_areFutureOnly_sorted_andJoinedWithClub() = runTest {
        val viewModel = ClubsViewModel(repository, clock = { now })
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect {} }

        val state = viewModel.uiState.value
        assertFalse(state.isLoading)
        assertEquals(listOf("once", "sonra"), state.upcomingEvents.map { it.event.id })
        assertEquals("Bilgisayar ve Teknoloji Kulübü", state.upcomingEvents.first().club.name)
        assertEquals(SampleClubs.clubs.size, state.clubs.size)
    }

    @Test
    fun toggleAttendance_updatesCountAndFlag() = runTest {
        val viewModel = ClubsViewModel(repository, clock = { now })
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect {} }

        viewModel.toggleAttendance("once")
        val attended = viewModel.uiState.value.upcomingEvents.first { it.event.id == "once" }.event
        assertTrue(attended.isAttending)
        assertEquals(11, attended.attendeeCount)

        viewModel.toggleAttendance("once")
        val withdrawn = viewModel.uiState.value.upcomingEvents.first { it.event.id == "once" }.event
        assertFalse(withdrawn.isAttending)
        assertEquals(10, withdrawn.attendeeCount)
    }

    @Test
    fun clubDetail_showsOnlyThatClubsUpcomingEvents() = runTest {
        val viewModel = ClubDetailViewModel("bilgisayar-ve-teknoloji", repository, clock = { now })
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect {} }

        val state = viewModel.uiState.value
        assertEquals("Bilgisayar ve Teknoloji Kulübü", state.club?.name)
        assertEquals(listOf("once"), state.events.map { it.id })
    }
}
