package bilecik.kampusnabzi.ui.feature.clubs

import bilecik.kampusnabzi.MainDispatcherRule
import bilecik.kampusnabzi.data.fake.FakeClubRepository
import bilecik.kampusnabzi.data.model.ClubCategory
import bilecik.kampusnabzi.data.model.ClubDraft
import bilecik.kampusnabzi.data.model.ClubLink
import bilecik.kampusnabzi.data.model.ClubLinkType
import bilecik.kampusnabzi.data.model.EventDraft
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Rule
import org.junit.Test
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId

@OptIn(ExperimentalCoroutinesApi::class)
class EditDeleteClubTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val zone = ZoneId.systemDefault()
    private val now = LocalDate.of(2026, 11, 25).atTime(12, 0).atZone(zone).toInstant().toEpochMilli()
    private val repository = FakeClubRepository(latencyMillis = 0)

    private suspend fun myClub() = repository.createClub(
        ClubDraft(
            name = "Satranç Kulübü",
            description = "Haftalık turnuvalar ve başlangıç eğitimleri düzenliyoruz.",
            category = ClubCategory.SPORTS,
            links = listOf(ClubLink(ClubLinkType.INSTAGRAM, "https://instagram.com/ornek.kulup")),
        ),
    )

    private suspend fun myEvent(clubId: String) = repository.createEvent(
        EventDraft(
            clubId = clubId,
            title = "Hızlı satranç turnuvası",
            startsAtMillis = now + 2 * 86_400_000,
            description = "Herkese açık, 10 dakikalık oyunlar.",
            location = "Merkez Kütüphane",
        ),
    )

    @Test
    fun editClub_formOpensFilled_andSaveUpdatesClub() = runTest {
        val club = myClub()
        val vm = CreateClubViewModel(repository, editClubId = club.id)

        val state = vm.uiState.value
        assertTrue(state.isEditing)
        assertEquals("Satranç Kulübü", state.name)
        assertEquals("https://instagram.com/ornek.kulup", state.links.single().url)

        vm.onNameChange("Satranç ve Zekâ Oyunları Kulübü")
        vm.submit()

        assertEquals(club.id, vm.uiState.value.createdClubId)
        assertEquals("Satranç ve Zekâ Oyunları Kulübü", repository.observeClub(club.id).first()?.name)
        assertEquals("Yeni kulüp eklenmemeli", 1, repository.observeClubs().first().count { it.isMine })
    }

    @Test
    fun editEvent_formOpensFilled_andSaveUpdatesEvent() = runTest {
        val club = myClub()
        val event = myEvent(club.id)
        val vm = CreateEventViewModel(repository, preselectedClubId = club.id, editEventId = event.id, clock = { now })

        val state = vm.uiState.value
        assertTrue(state.isEditing)
        assertEquals("Hızlı satranç turnuvası", state.title)
        assertEquals(LocalTime.of(12, 0), state.time)

        vm.onLocationChange("Mühendislik Fakültesi")
        vm.submit()

        val updated = repository.observeEvents().first().single { it.id == event.id }
        assertEquals("Mühendislik Fakültesi", updated.location)
        assertFalse(updated.isVerified)
    }

    @Test
    fun deleteClub_removesClubAndItsEvents_andSignalsScreen() = runTest {
        val club = myClub()
        myEvent(club.id)
        val vm = ClubDetailViewModel(club.id, repository, clock = { now })
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.uiState.collect {} }

        vm.deleteClub()

        assertTrue(vm.uiState.value.isDeleted)
        assertNull(repository.observeClub(club.id).first())
        assertTrue(repository.observeEvents().first().none { it.clubId == club.id })
    }

    @Test
    fun deleteEvent_removesOnlyThatEvent() = runTest {
        val club = myClub()
        val first = myEvent(club.id)
        val second = myEvent(club.id)
        val vm = ClubDetailViewModel(club.id, repository, clock = { now })
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.uiState.collect {} }

        vm.deleteEvent(first.id)

        assertEquals(listOf(second.id), vm.uiState.value.events.map { it.id })
    }

    @Test
    fun someoneElsesClub_cannotBeEditedOrDeleted() = runTest {
        val draft = ClubDraft("Sahte ad", "Başkasının kulübünü değiştirme denemesi.", ClubCategory.ARTS, emptyList())
        try {
            repository.updateClub("bilgisayar-ve-teknoloji", draft)
            fail("Başkasının kulübü düzenlenmemeli")
        } catch (expected: IllegalStateException) {
        }
        try {
            repository.deleteClub("bilgisayar-ve-teknoloji")
            fail("Başkasının kulübü silinmemeli")
        } catch (expected: IllegalStateException) {
        }
        assertEquals("Bilgisayar ve Teknoloji Kulübü", repository.observeClub("bilgisayar-ve-teknoloji").first()?.name)
    }
}
