package bilecik.kampusnabzi.ui.feature.clubs

import bilecik.kampusnabzi.MainDispatcherRule
import bilecik.kampusnabzi.data.fake.FakeClubRepository
import bilecik.kampusnabzi.data.model.ClubCategory
import bilecik.kampusnabzi.data.model.ClubDraft
import bilecik.kampusnabzi.data.model.ClubLinkType
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class CreateClubViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val repository = FakeClubRepository(latencyMillis = 0)
    private val viewModel = CreateClubViewModel(repository)

    private fun fillValidForm() {
        viewModel.onNameChange("Satranç Kulübü")
        viewModel.onDescriptionChange("Haftalık turnuvalar ve başlangıç eğitimleri düzenliyoruz.")
        viewModel.onCategorySelect(ClubCategory.SPORTS)
        viewModel.onLinkUrlChange(0, "https://instagram.com/ornek.kulup")
    }

    @Test
    fun linkValidation_acceptsClubChannels_rejectsPersonalOrInsecureLinks() {
        assertTrue(ClubLinkType.INSTAGRAM.accepts("https://instagram.com/ornek.kulup"))
        assertTrue(ClubLinkType.INSTAGRAM.accepts("https://www.instagram.com/ornek_kulup/"))
        assertTrue(ClubLinkType.WHATSAPP.accepts("https://chat.whatsapp.com/AbCdEf123456GhIj"))
        assertTrue(ClubLinkType.WHATSAPP.accepts("https://whatsapp.com/channel/0029VaAbCdEf1234"))

        assertFalse("http kabul edilmemeli", ClubLinkType.INSTAGRAM.accepts("http://instagram.com/ornek"))
        assertFalse("wa.me telefon numarası içerir", ClubLinkType.WHATSAPP.accepts("https://wa.me/905321234567"))
        assertFalse("yanlış tür", ClubLinkType.WHATSAPP.accepts("https://instagram.com/ornek"))
        assertFalse("başka site", ClubLinkType.INSTAGRAM.accepts("https://instagram.com.sahte.com/x"))
    }

    @Test
    fun canSubmit_requiresAllFieldsAndValidLinks() {
        assertFalse(viewModel.uiState.value.canSubmit)

        fillValidForm()
        assertTrue(viewModel.uiState.value.canSubmit)

        viewModel.onLinkTypeChange(0, ClubLinkType.WHATSAPP)
        assertFalse("Instagram linki WhatsApp türünde geçersiz", viewModel.uiState.value.canSubmit)
        assertTrue(viewModel.uiState.value.links[0].showError)
    }

    @Test
    fun links_areLimitedBetweenMinAndMax() {
        repeat(10) { viewModel.addLink() }
        assertEquals(ClubDraft.LINKS_MAX, viewModel.uiState.value.links.size)

        repeat(10) { viewModel.removeLink(0) }
        assertEquals(ClubDraft.LINKS_MIN, viewModel.uiState.value.links.size)
    }

    @Test
    fun submit_createsUnverifiedClubOwnedByMe() = runTest {
        fillValidForm()

        viewModel.submit()

        val id = viewModel.uiState.value.createdClubId
        assertNotNull(id)
        val club = repository.observeClub(id!!).first()!!
        assertEquals("Satranç Kulübü", club.name)
        assertFalse(club.isVerified)
        assertTrue(club.isMine)
        assertEquals(ClubLinkType.INSTAGRAM, club.links.single().type)
    }
}
