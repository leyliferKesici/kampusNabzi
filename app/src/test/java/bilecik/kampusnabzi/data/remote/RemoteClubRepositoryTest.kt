package bilecik.kampusnabzi.data.remote

import bilecik.kampusnabzi.data.model.ClubCategory
import bilecik.kampusnabzi.data.model.ClubDraft
import bilecik.kampusnabzi.data.model.ClubLink
import bilecik.kampusnabzi.data.model.ClubLinkType
import bilecik.kampusnabzi.data.model.EventDraft
import bilecik.kampusnabzi.data.remote.dto.AdminSessionResponse
import bilecik.kampusnabzi.data.remote.dto.ClubDto
import bilecik.kampusnabzi.data.remote.dto.ClubListResponse
import bilecik.kampusnabzi.data.remote.dto.ClubRequest
import bilecik.kampusnabzi.data.remote.dto.CreateEventRequest
import bilecik.kampusnabzi.data.remote.dto.EventDto
import bilecik.kampusnabzi.data.remote.dto.EventListResponse
import bilecik.kampusnabzi.data.remote.dto.NeedDto
import bilecik.kampusnabzi.data.remote.dto.NeedListResponse
import bilecik.kampusnabzi.data.remote.dto.PulseDto
import bilecik.kampusnabzi.data.remote.dto.UpdateEventRequest
import bilecik.kampusnabzi.data.remote.dto.CreateNeedRequest
import bilecik.kampusnabzi.data.remote.dto.UpdateStatusRequest
import bilecik.kampusnabzi.data.model.NeedCategory
import bilecik.kampusnabzi.data.model.NeedStatus
import bilecik.kampusnabzi.data.model.ReportReason
import bilecik.kampusnabzi.data.model.ReportTargetType
import bilecik.kampusnabzi.data.remote.dto.ReportDto
import bilecik.kampusnabzi.data.remote.dto.ReportListResponse
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import retrofit2.HttpException
import retrofit2.Response

private fun httpError(status: Int, code: String, message: String) = HttpException(
    Response.error<Any>(
        status,
        """{"error":{"code":"$code","message":"$message"}}""".toResponseBody("application/json".toMediaType()),
    ),
)

private fun clubDto(id: String, mine: Boolean = false, verified: Boolean = true) = ClubDto(
    id = id,
    name = "Kulüp $id",
    description = "Kulübün genel amacını anlatan açıklama.",
    category = ClubCategory.TECHNOLOGY,
    isVerified = verified,
    isMine = mine,
)

private fun eventDto(id: String, clubId: String, startsAt: Long, attending: Boolean = false, count: Int = 3) = EventDto(
    id = id,
    clubId = clubId,
    title = "Etkinlik $id",
    description = "Etkinlik açıklaması",
    location = "Merkez Kütüphane",
    startsAtMillis = startsAt,
    attendeeCount = count,
    isAttending = attending,
    isVerified = true,
)

/** Sunucu yerine geçen sahte kulüp API'si. Sahiplik kuralını sunucu gibi uygular. */
private class FakeClubApi : ClubApi {
    val clubs = mutableMapOf("seed" to clubDto("seed"), "benim" to clubDto("benim", mine = true))
    val events = mutableMapOf(
        "sonra" to eventDto("sonra", "seed", 2_000),
        "once" to eventDto("once", "benim", 1_000),
    )
    var lastClubRequest: ClubRequest? = null
    var lastEventRequest: CreateEventRequest? = null

    private fun requireOwner(clubId: String) {
        val club = clubs[clubId] ?: throw httpError(404, "CLUB_NOT_FOUND", "Bu kulüp bulunamadı.")
        if (!club.isMine) throw httpError(403, "FORBIDDEN_NOT_OWNER", "Bu işlem için kulübün sahibi olmalısın.")
    }

    override suspend fun listClubs() = ClubListResponse(clubs.values.toList())

    override suspend fun getClub(id: String) =
        clubs[id] ?: throw httpError(404, "CLUB_NOT_FOUND", "Bu kulüp bulunamadı.")

    override suspend fun createClub(body: ClubRequest): ClubDto {
        lastClubRequest = body
        return clubDto("yeni", mine = true, verified = false).copy(name = body.name).also { clubs[it.id] = it }
    }

    override suspend fun updateClub(id: String, body: ClubRequest): ClubDto {
        requireOwner(id)
        return clubs.getValue(id).copy(name = body.name, isVerified = false).also { clubs[id] = it }
    }

    override suspend fun deleteClub(id: String) {
        requireOwner(id)
        clubs.remove(id)
        events.values.removeAll { it.clubId == id }
    }

    override suspend fun listEvents() = EventListResponse(events.values.sortedBy { it.startsAtMillis })

    override suspend fun createEvent(body: CreateEventRequest): EventDto {
        requireOwner(body.clubId)
        lastEventRequest = body
        return eventDto("yeni-etkinlik", body.clubId, body.startsAtMillis, count = 0)
            .copy(title = body.title, isVerified = false)
            .also { events[it.id] = it }
    }

    override suspend fun updateEvent(id: String, body: UpdateEventRequest): EventDto {
        val event = events[id] ?: throw httpError(404, "EVENT_NOT_FOUND", "Bu etkinlik bulunamadı.")
        requireOwner(event.clubId)
        return event.copy(location = body.location, isVerified = false).also { events[id] = it }
    }

    override suspend fun deleteEvent(id: String) {
        val event = events[id] ?: throw httpError(404, "EVENT_NOT_FOUND", "Bu etkinlik bulunamadı.")
        requireOwner(event.clubId)
        events.remove(id)
    }

    override suspend fun toggleAttendance(id: String): EventDto {
        val e = events.getValue(id)
        val updated = e.copy(isAttending = !e.isAttending, attendeeCount = e.attendeeCount + if (e.isAttending) -1 else 1)
        events[id] = updated
        return updated
    }
}

class RemoteClubRepositoryTest {

    private val api = FakeClubApi()
    private val repository = RemoteClubRepository(api)

    private val draft = ClubDraft(
        name = "  Satranç Kulübü  ",
        description = "Haftalık turnuvalar ve başlangıç eğitimleri düzenliyoruz.",
        category = ClubCategory.SPORTS,
        links = listOf(ClubLink(ClubLinkType.INSTAGRAM, " https://instagram.com/ornek.kulup ")),
    )

    @Test
    fun refresh_loadsClubsAndEvents_sortedByStart() = runTest {
        repository.refresh()

        assertEquals(setOf("seed", "benim"), repository.observeClubs().first().map { it.id }.toSet())
        assertEquals(listOf("once", "sonra"), repository.observeEvents().first().map { it.id })
    }

    @Test
    fun observeClub_missingClub_isNull_onNotFound() = runTest {
        assertNull(repository.observeClub("olmayan").first())
    }

    @Test
    fun createClub_sendsTrimmedDraft_andAddsToCache() = runTest {
        val club = repository.createClub(draft)

        assertEquals("Satranç Kulübü", api.lastClubRequest?.name)
        assertEquals("https://instagram.com/ornek.kulup", api.lastClubRequest?.links?.single()?.url)
        assertFalse(club.isVerified)
        assertTrue(repository.observeClubs().first().any { it.id == club.id && it.isMine })
    }

    @Test
    fun forbiddenNotOwner_becomesIllegalStateException() = runTest {
        repository.refresh()
        try {
            repository.updateClub("seed", draft)
            fail("Başkasının kulübü düzenlenmemeli")
        } catch (expected: IllegalStateException) {
        }
        try {
            repository.createEvent(EventDraft("seed", "Sahte etkinlik", 5_000, "Başkasının kulübü adına.", "Kampüs"))
            fail("Başkasının kulübüne etkinlik eklenmemeli")
        } catch (expected: IllegalStateException) {
        }
        assertEquals("Kulüp seed", repository.observeClub("seed").first()?.name)
    }

    @Test
    fun deleteClub_removesItsEventsFromCache() = runTest {
        repository.refresh()

        repository.deleteClub("benim")

        assertNull(repository.observeClubs().first().firstOrNull { it.id == "benim" })
        assertTrue(repository.observeEvents().first().none { it.clubId == "benim" })
    }

    @Test
    fun createAndUpdateEvent_updateCache() = runTest {
        repository.refresh()

        val event = repository.createEvent(
            EventDraft("benim", " Hızlı satranç turnuvası ", 3_000, "Herkese açık, 10 dakikalık oyunlar.", "Merkez Kütüphane"),
        )
        assertEquals("Hızlı satranç turnuvası", api.lastEventRequest?.title)

        repository.updateEvent(event.id, EventDraft("benim", event.title, 3_000, event.description, "Mühendislik Fakültesi"))

        val cached = repository.observeEvents().first().single { it.id == event.id }
        assertEquals("Mühendislik Fakültesi", cached.location)
        assertFalse(cached.isVerified)
    }

    @Test
    fun toggleAttendance_updatesCountAndFlag() = runTest {
        repository.refresh()

        repository.toggleAttendance("once")
        val attended = repository.observeEvents().first().single { it.id == "once" }
        assertTrue(attended.isAttending)
        assertEquals(4, attended.attendeeCount)

        repository.toggleAttendance("once")
        assertFalse(repository.observeEvents().first().single { it.id == "once" }.isAttending)
    }

    /** Sözleşme §2.4 ve §2.5 örnekleri; sunucunun ek alanları (id, clubName, isMine, createdAtMillis) yok sayılır. */
    @Test
    fun contractExampleJson_isParsed() {
        val club = ApiFactory.json.decodeFromString<ClubListResponse>(
            """
            {"items":[{"id":"9f2a1c40-6d3e-4b1a-9c2f-1a2b3c4d5e6f","name":"BŞEÜ Yazılım Topluluğu",
            "description":"Kampüste yazılım geliştirme etkinlikleri düzenleyen öğrenci kulübü.","category":"TECHNOLOGY",
            "memberCount":null,"foundedTerm":null,
            "links":[{"id":"a1b2","type":"INSTAGRAM","url":"https://instagram.com/bseuyazilim"}],
            "isVerified":false,"isMine":true,"createdAtMillis":1763480000000}]}
            """.trimIndent(),
        ).items.single().toDomain()
        assertNull(club.memberCount)
        assertEquals(ClubLinkType.INSTAGRAM, club.links.single().type)
        assertTrue(club.isMine)

        val event = ApiFactory.json.decodeFromString<EventListResponse>(
            """
            {"items":[{"id":"e1f2","clubId":"9f2a","clubName":"BŞEÜ Yazılım Topluluğu","title":"Kotlin Multiplatform Atölyesi",
            "description":"Temelden ileri seviyeye atölye.","location":"Mühendislik Fakültesi","startsAtMillis":1795600000000,
            "attendeeCount":12,"isAttending":true,"isVerified":false,"isMine":true,"createdAtMillis":1763480100000}]}
            """.trimIndent(),
        ).items.single().toDomain()
        assertEquals(1_795_600_000_000L, event.startsAtMillis)
        assertEquals(12, event.attendeeCount)
        assertTrue(event.isAttending)

        assertTrue(ApiFactory.json.decodeFromString<AdminSessionResponse>("""{"ok":true}""").ok)
    }
}

/** Sahte yönetici API'si: doğru anahtar "dogru-anahtar". */
private class FakeAdminApi(private val clubApi: FakeClubApi) : AdminApi {
    var sessionStatus: Int? = null
    val removedNeeds = mutableListOf<String>()

    private fun check(key: String) {
        if (key != "dogru-anahtar") throw httpError(401, "ADMIN_AUTH_REQUIRED", "Geçerli bir X-Admin-Key gerekli.")
    }

    override suspend fun createSession(key: String): AdminSessionResponse {
        sessionStatus?.let { throw httpError(it, "RATE_LIMITED", "Çok fazla istek gönderdin. Lütfen biraz bekleyip tekrar dene.") }
        check(key)
        return AdminSessionResponse(ok = true)
    }

    override suspend fun verifyClub(key: String, id: String): ClubDto {
        check(key)
        return clubApi.clubs.getValue(id).copy(isVerified = true).also { clubApi.clubs[id] = it }
    }

    override suspend fun verifyEvent(key: String, id: String): EventDto {
        check(key)
        return clubApi.events.getValue(id).copy(isVerified = true).also { clubApi.events[id] = it }
    }

    override suspend fun removeClub(key: String, id: String) {
        check(key)
        clubApi.clubs.remove(id)
        clubApi.events.values.removeAll { it.clubId == id }
    }

    override suspend fun removeEvent(key: String, id: String) {
        check(key)
        clubApi.events.remove(id)
    }

    override suspend fun removeNeed(key: String, id: String) {
        check(key)
        removedNeeds += id
    }

    val reports = mutableListOf(
        ReportDto(
            id = "r1", targetType = ReportTargetType.NEED, targetId = "a", targetTitle = "Başlık a",
            reason = ReportReason.SPAM, description = "Aynı ilan tekrar tekrar paylaşılmış.",
            reporterCode = "#K2P9QM", reporterReportCount = 1, authorCode = "#A7F3K2", authorReportedCount = 3,
            createdAtMillis = 5L,
        ),
        ReportDto(
            id = "r2", targetType = ReportTargetType.APP, reason = ReportReason.BUG,
            description = "Takvimde ay değişince noktalar kayboluyor.", reporterCode = "#T7HW4R",
            reporterReportCount = 2, createdAtMillis = 4L,
        ),
    )

    override suspend fun listReports(key: String): ReportListResponse {
        check(key)
        return ReportListResponse(reports.toList())
    }

    override suspend fun resolveReport(key: String, id: String) {
        check(key)
        reports.removeAll { it.id == id }
    }
}

private class SimpleNeedApi : NeedApi {
    private fun need(id: String) = NeedDto(id, "Başlık $id", "Açıklama metni", NeedCategory.ACADEMIC, NeedStatus.OPEN, 1, false, false, 1L)
    override suspend fun listNeeds() = NeedListResponse(listOf(need("a"), need("b")), PulseDto(2, 0, 0))
    override suspend fun getNeed(id: String) = need(id)
    override suspend fun createNeed(body: CreateNeedRequest) = need("yeni")
    override suspend fun toggleSupport(id: String) = need(id)
    override suspend fun updateStatus(id: String, body: UpdateStatusRequest) = need(id)
}

class RemoteAdminRepositoryTest {

    private val clubApi = FakeClubApi().apply {
        clubs["bekleyen"] = clubDto("bekleyen", verified = false)
    }
    private val adminApi = FakeAdminApi(clubApi)
    private val clubs = RemoteClubRepository(clubApi)
    private val needs = RemoteNeedRepository(SimpleNeedApi())
    private val admin = RemoteAdminRepository(adminApi, clubs, needs)

    @Test
    fun wrongKey_returnsFalse() = runTest {
        assertFalse(admin.signIn("yanlis"))
        assertFalse(admin.isSignedIn.value)
    }

    @Test
    fun correctKey_signsIn() = runTest {
        assertTrue(admin.signIn(" dogru-anahtar "))
        assertTrue(admin.isSignedIn.value)
    }

    @Test
    fun tooManyAttempts_throwsWithServerMessage() = runTest {
        adminApi.sessionStatus = 429
        try {
            admin.signIn("dogru-anahtar")
            fail("429 'anahtar geçersiz' gibi sessizce false dönmemeli")
        } catch (e: ApiException) {
            assertEquals(429, e.httpStatus)
            assertTrue(e.message!!.contains("Çok fazla"))
        }
        assertFalse(admin.isSignedIn.value)
    }

    @Test
    fun verifyAndRemove_updateCaches() = runTest {
        clubs.refresh()
        needs.refresh()
        admin.signIn("dogru-anahtar")

        admin.verifyClub("bekleyen")
        assertTrue(clubs.observeClub("bekleyen").first()!!.isVerified)

        admin.removeClub("benim")
        assertNull(clubs.observeClubs().first().firstOrNull { it.id == "benim" })
        assertTrue(clubs.observeEvents().first().none { it.clubId == "benim" })

        admin.removeNeed("a")
        assertEquals(listOf("a"), adminApi.removedNeeds)
        assertTrue(needs.observeNeeds().first().none { it.id == "a" })
    }

    @Test
    fun reports_areLoaded_withPseudonymCodes_andRemovedWhenHandled() = runTest {
        needs.refresh()
        admin.signIn("dogru-anahtar")

        admin.refreshReports()
        val report = admin.reports.value.first { it.id == "r1" }
        assertEquals("#A7F3K2", report.authorCode)
        assertEquals(3, report.authorReportedCount)
        assertEquals("#K2P9QM", report.reporterCode)
        assertNull(admin.reports.value.first { it.id == "r2" }.authorCode)

        admin.resolveReport("r2")
        assertTrue(admin.reports.value.none { it.id == "r2" })

        admin.removeNeed("a")
        assertTrue("İçerik kaldırılınca bildirimi de düşer", admin.reports.value.none { it.targetId == "a" })
    }

    @Test
    fun signOut_clearsReports() = runTest {
        admin.signIn("dogru-anahtar")
        admin.refreshReports()
        admin.signOut()
        assertTrue(admin.reports.value.isEmpty())
    }

    @Test
    fun actionsWithoutSignIn_areRejected() = runTest {
        try {
            admin.removeEvent("once")
            fail("Girişsiz işlem yapılmamalı")
        } catch (expected: IllegalStateException) {
        }
        assertTrue(clubApi.events.containsKey("once"))
    }
}
