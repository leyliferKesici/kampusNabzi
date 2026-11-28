package bilecik.kampusnabzi.ui.feature.admin

import bilecik.kampusnabzi.MainDispatcherRule
import bilecik.kampusnabzi.data.fake.FakeAdminRepository
import bilecik.kampusnabzi.data.fake.FakeClubRepository
import bilecik.kampusnabzi.data.fake.FakeNeedRepository
import bilecik.kampusnabzi.data.fake.SampleEvents
import bilecik.kampusnabzi.data.model.ClubCategory
import bilecik.kampusnabzi.data.model.ClubDraft
import bilecik.kampusnabzi.data.model.ClubLink
import bilecik.kampusnabzi.data.model.ClubLinkType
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

@OptIn(ExperimentalCoroutinesApi::class)
class AdminViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val clubs = FakeClubRepository(initialEvents = SampleEvents.create(), latencyMillis = 0)
    private val needs = FakeNeedRepository(latencyMillis = 0)
    private val admin = FakeAdminRepository(clubs, needs, latencyMillis = 0)

    private fun kotlinx.coroutines.test.TestScope.signedInViewModel(): AdminViewModel {
        val vm = AdminViewModel(admin, clubs, needs)
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.uiState.collect {} }
        vm.onKeyChange(FakeAdminRepository.DEMO_KEY)
        vm.signIn()
        return vm
    }

    @Test
    fun wrongKey_doesNotSignIn_andShowsError() = runTest {
        val vm = AdminViewModel(admin, clubs, needs)
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.uiState.collect {} }

        vm.onKeyChange("yanlis-anahtar")
        vm.signIn()

        assertFalse(vm.uiState.value.isSignedIn)
        assertTrue(vm.uiState.value.isWrongKey)
    }

    @Test
    fun correctKey_signsIn_andClearsKeyFromScreen() = runTest {
        val vm = signedInViewModel()

        assertTrue(vm.uiState.value.isSignedIn)
        assertEquals("", vm.uiState.value.key)
    }

    @Test
    fun pendingList_containsOnlyUnverifiedEvents_withClubName() = runTest {
        val vm = signedInViewModel()

        val pending = vm.uiState.value.pendingEvents
        assertEquals(setOf("ornek-film-gecesi", "ornek-borsa-yarismasi"), pending.map { it.event.id }.toSet())
        assertEquals(
            "Anime ve Japon Kültürü Kulübü",
            pending.single { it.event.id == "ornek-film-gecesi" }.clubName,
        )
    }

    @Test
    fun verifyEvent_removesItFromPending_andMarksVerified() = runTest {
        val vm = signedInViewModel()

        vm.verifyEvent("ornek-film-gecesi")

        assertTrue(vm.uiState.value.pendingEvents.none { it.event.id == "ornek-film-gecesi" })
        assertTrue(clubs.observeEvents().first().single { it.id == "ornek-film-gecesi" }.isVerified)
    }

    @Test
    fun userAddedClub_canBeApprovedOrRemoved() = runTest {
        val vm = signedInViewModel()
        val club = clubs.createClub(
            ClubDraft(
                name = "Satranç Kulübü",
                description = "Haftalık turnuvalar ve başlangıç eğitimleri düzenliyoruz.",
                category = ClubCategory.SPORTS,
                links = listOf(ClubLink(ClubLinkType.INSTAGRAM, "https://instagram.com/ornek.kulup")),
            ),
        )
        assertEquals(listOf(club.id), vm.uiState.value.pendingClubs.map { it.id })

        vm.verifyClub(club.id)
        assertTrue(vm.uiState.value.pendingClubs.isEmpty())
        assertTrue(clubs.observeClub(club.id).first()!!.isVerified)

        vm.removeClub(club.id)
        assertNull(clubs.observeClub(club.id).first())
    }

    @Test
    fun removeNeed_deletesIt() = runTest {
        val vm = signedInViewModel()
        val target = vm.uiState.value.needs.first()

        vm.removeNeed(target.id)

        assertTrue(vm.uiState.value.needs.none { it.id == target.id })
        assertNull(needs.observeNeed(target.id).first())
    }

    @Test
    fun actionsWithoutSignIn_areRejected() = runTest {
        try {
            admin.removeEvent("ornek-doga-yuruyusu")
            fail("Yönetici girişi olmadan kaldırılmamalı")
        } catch (expected: IllegalStateException) {
        }
        assertTrue(clubs.observeEvents().first().any { it.id == "ornek-doga-yuruyusu" })
    }

    @Test
    fun signOut_closesPanel() = runTest {
        val vm = signedInViewModel()

        vm.signOut()

        assertFalse(vm.uiState.value.isSignedIn)
    }
}
