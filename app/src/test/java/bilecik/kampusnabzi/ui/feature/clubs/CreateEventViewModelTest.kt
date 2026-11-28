package bilecik.kampusnabzi.ui.feature.clubs

import bilecik.kampusnabzi.MainDispatcherRule
import bilecik.kampusnabzi.data.fake.FakeClubRepository
import bilecik.kampusnabzi.data.model.ClubCategory
import bilecik.kampusnabzi.data.model.ClubDraft
import bilecik.kampusnabzi.data.model.ClubLink
import bilecik.kampusnabzi.data.model.ClubLinkType
import bilecik.kampusnabzi.data.model.EventDraft
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Rule
import org.junit.Test
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId

class CreateEventViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val zone = ZoneId.systemDefault()
    private val today = LocalDate.of(2026, 11, 25)
    private val now = today.atTime(12, 0).atZone(zone).toInstant().toEpochMilli()

    private val repository = FakeClubRepository(latencyMillis = 0)

    private suspend fun createMyClub() = repository.createClub(
        ClubDraft(
            name = "Satranç Kulübü",
            description = "Haftalık turnuvalar ve başlangıç eğitimleri düzenliyoruz.",
            category = ClubCategory.SPORTS,
            links = listOf(ClubLink(ClubLinkType.INSTAGRAM, "https://instagram.com/ornek.kulup")),
        ),
    )

    private fun viewModel(preselected: String? = null) =
        CreateEventViewModel(repository, preselected, clock = { now })

    private fun CreateEventViewModel.fillValidForm() {
        onTitleChange("Hızlı satranç turnuvası")
        onDateSelect(today.plusDays(2))
        onTimeSelect(LocalTime.of(18, 0))
        onDescriptionChange("Herkese açık, 10 dakikalık oyunlar.")
        onLocationChange("Merkez Kütüphane")
    }

    @Test
    fun onlyClubsAddedByMe_canBeSelected() = runTest {
        val vm = viewModel()
        assertTrue("Örnek kulüpler başkasına ait", vm.uiState.value.myClubs.isEmpty())

        val club = createMyClub()

        assertEquals(listOf(club.id), vm.uiState.value.myClubs.map { it.id })
        assertEquals("Tek kulüp otomatik seçilir", club.id, vm.uiState.value.clubId)
    }

    @Test
    fun pastDateTime_cannotBeSubmitted() = runTest {
        val club = createMyClub()
        val vm = viewModel(club.id)
        vm.fillValidForm()
        assertTrue(vm.uiState.value.canSubmit)

        vm.onDateSelect(today)
        vm.onTimeSelect(LocalTime.of(9, 0)) // bugün, şu andan (12.00) önce

        assertTrue(vm.uiState.value.isInPast)
        assertFalse(vm.uiState.value.canSubmit)
    }

    @Test
    fun submit_addsUnverifiedEventToClub() = runTest {
        val club = createMyClub()
        val vm = viewModel(club.id)
        vm.fillValidForm()

        vm.submit()

        assertEquals(club.id, vm.uiState.value.createdForClubId)
        val event = repository.observeEvents().first().single { it.clubId == club.id }
        assertEquals("Hızlı satranç turnuvası", event.title)
        assertEquals("Merkez Kütüphane", event.location)
        assertEquals(today.plusDays(2).atTime(18, 0).atZone(zone).toInstant().toEpochMilli(), event.startsAtMillis)
        assertFalse(event.isVerified)
    }

    @Test
    fun locationSuggestions_comeFromCampusPlaces() = runTest {
        val vm = viewModel()

        vm.onLocationChange("kütüp")

        assertEquals(listOf("Merkez Kütüphane"), vm.uiState.value.locationSuggestions)
    }

    @Test
    fun createEvent_forSomeoneElsesClub_isRejected() = runTest {
        try {
            repository.createEvent(
                EventDraft(
                    clubId = "bilgisayar-ve-teknoloji", // örnek veri, bu cihazdan eklenmedi
                    title = "Sahte etkinlik",
                    startsAtMillis = now + 86_400_000,
                    description = "Başkasının kulübü adına.",
                    location = "Kampüs",
                ),
            )
            fail("Başkasının kulübüne etkinlik eklenmemeli")
        } catch (expected: IllegalStateException) {
            assertTrue(repository.observeEvents().first().none { it.title == "Sahte etkinlik" })
        }
    }
}
