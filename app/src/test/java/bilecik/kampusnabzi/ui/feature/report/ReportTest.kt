package bilecik.kampusnabzi.ui.feature.report

import bilecik.kampusnabzi.MainDispatcherRule
import bilecik.kampusnabzi.data.fake.FakeAdminRepository
import bilecik.kampusnabzi.data.fake.FakeClubRepository
import bilecik.kampusnabzi.data.fake.FakeNeedRepository
import bilecik.kampusnabzi.data.fake.FakeReportRepository
import bilecik.kampusnabzi.data.model.ClubCategory
import bilecik.kampusnabzi.data.model.ClubDraft
import bilecik.kampusnabzi.data.model.ClubLink
import bilecik.kampusnabzi.data.model.ClubLinkType
import bilecik.kampusnabzi.data.model.NeedCategory
import bilecik.kampusnabzi.data.model.NeedDraft
import bilecik.kampusnabzi.data.model.ReportDraft
import bilecik.kampusnabzi.data.model.ReportReason
import bilecik.kampusnabzi.data.model.ReportTargetType
import bilecik.kampusnabzi.data.remote.RemoteReportRepository
import bilecik.kampusnabzi.data.remote.ReportApi
import bilecik.kampusnabzi.data.remote.dto.CreateReportRequest
import bilecik.kampusnabzi.data.remote.dto.CreateReportResponse
import bilecik.kampusnabzi.data.remote.dto.ReportListResponse
import bilecik.kampusnabzi.data.remote.ApiFactory
import bilecik.kampusnabzi.ui.feature.admin.AdminViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ReportTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val needs = FakeNeedRepository(latencyMillis = 0)
    private val clubs = FakeClubRepository(latencyMillis = 0)
    private val reports = FakeReportRepository(needs, clubs, latencyMillis = 0, initialReports = emptyList(), myCode = "#BENIM1")
    private val admin = FakeAdminRepository(clubs, needs, reports, latencyMillis = 0)

    private fun TestScope.signedInAdmin(): AdminViewModel {
        val vm = AdminViewModel(admin, clubs, needs)
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.uiState.collect {} }
        vm.onKeyChange(FakeAdminRepository.DEMO_KEY)
        vm.signIn()
        return vm
    }

    @Test
    fun appReport_preselectsBug_andOffersOnlyAppReasons() {
        val vm = ReportViewModel(reports, ReportTargetType.APP, null)

        assertEquals(ReportReason.BUG, vm.uiState.value.reason)
        assertEquals(ReportReason.forApp, vm.uiState.value.reasons)
    }

    @Test
    fun contentReport_needsReasonAndDescription() {
        val vm = ReportViewModel(reports, ReportTargetType.NEED, "aksam-servisi")
        assertFalse(vm.uiState.value.canSubmit)
        assertFalse("Uygulama hatası nedeni içerikte yok", ReportReason.BUG in vm.uiState.value.reasons)

        vm.onReasonSelect(ReportReason.MISLEADING)
        vm.onDescriptionChange("kısa")
        assertFalse(vm.uiState.value.canSubmit)

        vm.onDescriptionChange("Servis saatleri yanlış yazılmış görünüyor.")
        assertTrue(vm.uiState.value.canSubmit)

        vm.onDescriptionChange("a".repeat(400))
        assertEquals(ReportDraft.DESCRIPTION_MAX, vm.uiState.value.description.length)
    }

    @Test
    fun submit_showsInAdminPanel_withPseudonymCodesAndCounts() = runTest {
        val vm = ReportViewModel(reports, ReportTargetType.NEED, "aksam-servisi")
        vm.onReasonSelect(ReportReason.MISLEADING)
        vm.onDescriptionChange("Servis saatleri yanlış yazılmış görünüyor.")
        vm.submit()
        assertTrue(vm.uiState.value.isSent)

        val panel = signedInAdmin()
        val report = panel.uiState.value.reports.single()
        assertEquals(needs.observeNeed("aksam-servisi").first()?.title, report.targetTitle)
        assertEquals("#BENIM1", report.reporterCode)
        assertEquals(1, report.reporterReportCount)
        assertEquals(FakeReportRepository.pseudonym("aksam-servisi"), report.authorCode)
        assertEquals(1, report.authorReportedCount)
    }

    @Test
    fun sameContentTwice_isRejectedWithMessage() = runTest {
        reports.submit(ReportDraft(ReportTargetType.NEED, "aksam-servisi", ReportReason.SPAM, "Aynı ilan tekrar paylaşılmış."))

        val vm = ReportViewModel(reports, ReportTargetType.NEED, "aksam-servisi")
        vm.onReasonSelect(ReportReason.SPAM)
        vm.onDescriptionChange("Aynı ilan tekrar paylaşılmış.")
        vm.submit()

        assertTrue(vm.uiState.value.hasError)
        assertTrue(vm.uiState.value.errorMessage!!.contains("zaten"))
        assertEquals(1, reports.openReports.value.size)
    }

    @Test
    fun ownContent_cannotBeReported() = runTest {
        val mine = needs.createNeed(NeedDraft("Kendi ihtiyacım", "Bunu ben paylaştım, bildiremem.", NeedCategory.OTHER))
        val vm = ReportViewModel(reports, ReportTargetType.NEED, mine.id)
        vm.onReasonSelect(ReportReason.SPAM)
        vm.onDescriptionChange("Kendi paylaşımımı bildirmeye çalışıyorum.")
        vm.submit()

        assertTrue(vm.uiState.value.hasError)
        assertTrue(reports.openReports.value.isEmpty())
    }

    @Test
    fun officialClub_hasNoAuthor_andOwnClub_cannotBeReported() = runTest {
        reports.submit(ReportDraft(ReportTargetType.CLUB, "bilgisayar-ve-teknoloji", ReportReason.OTHER, "Bilgiler güncel değil gibi."))
        assertNull(reports.openReports.value.single().authorCode)

        // Uygulamadan eklenen kulüp ekleyenine aittir; ekleyen kendi kulübünü bildiremez.
        val club = clubs.createClub(
            ClubDraft("Satranç Kulübü", "Haftalık turnuvalar ve başlangıç eğitimleri düzenliyoruz.", ClubCategory.SPORTS,
                listOf(ClubLink(ClubLinkType.INSTAGRAM, "https://instagram.com/ornek.kulup"))),
        )
        val result = runCatching {
            reports.submit(ReportDraft(ReportTargetType.CLUB, club.id, ReportReason.MISLEADING, "Sahte bir kulüp gibi görünüyor."))
        }
        assertTrue(result.exceptionOrNull() is IllegalStateException)
        assertEquals(1, reports.openReports.value.size)
    }

    @Test
    fun admin_dismiss_and_removeContent_closeReports() = runTest {
        reports.submit(ReportDraft(ReportTargetType.NEED, "aksam-servisi", ReportReason.SPAM, "Aynı ilan tekrar paylaşılmış."))
        reports.submit(ReportDraft(ReportTargetType.APP, null, ReportReason.BUG, "Takvimde noktalar kayboluyor."))
        val panel = signedInAdmin()
        assertEquals(2, panel.uiState.value.reports.size)

        val bug = panel.uiState.value.reports.first { it.targetType == ReportTargetType.APP }
        panel.resolveReport(bug.id)
        assertEquals(1, panel.uiState.value.reports.size)

        panel.removeReportedContent(panel.uiState.value.reports.single())
        assertTrue(panel.uiState.value.reports.isEmpty())
        assertNull("İhtiyaç da kaldırıldı", needs.observeNeed("aksam-servisi").first())
    }

    @Test
    fun reports_areHidden_untilAdminSignsIn() = runTest {
        reports.submit(ReportDraft(ReportTargetType.APP, null, ReportReason.BUG, "Takvimde noktalar kayboluyor."))
        val vm = AdminViewModel(admin, clubs, needs)
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.uiState.collect {} }

        assertTrue(vm.uiState.value.reports.isEmpty())
    }

    @Test
    fun remoteSubmit_sendsTrimmedRequest() = runTest {
        var sent: CreateReportRequest? = null
        val api = object : ReportApi {
            override suspend fun submit(body: CreateReportRequest): CreateReportResponse {
                sent = body
                return CreateReportResponse("r1", 1L)
            }
        }
        RemoteReportRepository(api).submit(ReportDraft(ReportTargetType.APP, null, ReportReason.BUG, "  Takvim donuyor.  "))

        assertEquals(CreateReportRequest(ReportTargetType.APP, null, ReportReason.BUG, "Takvim donuyor."), sent)
    }

    @Test
    fun reportListJson_isParsed() {
        val list = ApiFactory.json.decodeFromString<ReportListResponse>(
            """
            {"items":[{"id":"r1","targetType":"EVENT","targetId":"e1","targetTitle":"Film gecesi","reason":"INAPPROPRIATE",
            "description":"Açıklamada hakaret var.","reporterCode":"#K2P9QM","reporterReportCount":1,
            "authorCode":"#A7F3K2","authorReportedCount":2,"createdAtMillis":1795600000000,"status":"OPEN"}]}
            """.trimIndent(),
        )
        assertEquals(ReportTargetType.EVENT, list.items.single().targetType)
        assertEquals("#A7F3K2", list.items.single().authorCode)
    }
}
