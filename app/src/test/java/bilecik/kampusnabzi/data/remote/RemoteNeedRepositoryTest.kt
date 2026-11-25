package bilecik.kampusnabzi.data.remote

import bilecik.kampusnabzi.data.model.NeedCategory
import bilecik.kampusnabzi.data.model.NeedDraft
import bilecik.kampusnabzi.data.model.NeedStatus
import bilecik.kampusnabzi.data.remote.dto.CreateNeedRequest
import bilecik.kampusnabzi.data.remote.dto.NeedDto
import bilecik.kampusnabzi.data.remote.dto.NeedListResponse
import bilecik.kampusnabzi.data.remote.dto.PulseDto
import bilecik.kampusnabzi.data.remote.dto.UpdateStatusRequest
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import retrofit2.HttpException
import retrofit2.Response

class RemoteNeedRepositoryTest {

    private fun dto(id: String, supportCount: Int = 3, supported: Boolean = false, mine: Boolean = false) = NeedDto(
        id = id,
        title = "Başlık $id",
        description = "Açıklama metni",
        category = NeedCategory.ACADEMIC,
        status = NeedStatus.OPEN,
        supportCount = supportCount,
        isSupportedByMe = supported,
        isMine = mine,
        createdAtMillis = 1_000L,
    )

    private fun httpError(status: Int, body: String) =
        HttpException(Response.error<Any>(status, body.toResponseBody("application/json".toMediaType())))

    /** Sunucu yerine geçen basit sahte API. */
    private inner class FakeApi : NeedApi {
        val server = mutableMapOf("a" to dto("a"), "b" to dto("b"))
        var createError: HttpException? = null
        var lastCreate: CreateNeedRequest? = null

        override suspend fun listNeeds() = NeedListResponse(server.values.toList(), PulseDto(2, 0, 0))

        override suspend fun getNeed(id: String) =
            server[id] ?: throw httpError(404, """{"error":{"code":"NEED_NOT_FOUND","message":"Bulunamadı"}}""")

        override suspend fun createNeed(body: CreateNeedRequest): NeedDto {
            createError?.let { throw it }
            lastCreate = body
            return dto("yeni", supportCount = 1, supported = true, mine = true).also { server[it.id] = it }
        }

        override suspend fun toggleSupport(id: String): NeedDto {
            val need = server.getValue(id)
            val updated = need.copy(
                isSupportedByMe = !need.isSupportedByMe,
                supportCount = need.supportCount + if (need.isSupportedByMe) -1 else 1,
            )
            return updated.also { server[id] = it }
        }

        override suspend fun updateStatus(id: String, body: UpdateStatusRequest): NeedDto =
            server.getValue(id).copy(status = body.status).also { server[id] = it }
    }

    private val api = FakeApi()
    private val repository = RemoteNeedRepository(api)

    @Test
    fun refresh_loadsNeedsFromServer() = runTest {
        repository.refresh()

        assertEquals(listOf("a", "b"), repository.observeNeeds().first().map { it.id })
    }

    @Test
    fun toggleSupport_updatesCachedNeedWithServerResponse() = runTest {
        repository.refresh()

        repository.toggleSupport("a")

        val need = repository.observeNeed("a").first()!!
        assertTrue(need.isSupportedByMe)
        assertEquals(4, need.supportCount)
    }

    @Test
    fun createNeed_sendsTrimmedDraft_andPutsNeedOnTop() = runTest {
        repository.refresh()

        val created = repository.createNeed(NeedDraft("  Yeni ihtiyaç  ", "  Açıklama metni  ", NeedCategory.FOOD))

        assertEquals("Yeni ihtiyaç", api.lastCreate?.title)
        assertEquals("Açıklama metni", api.lastCreate?.description)
        assertEquals(created.id, repository.observeNeeds().first().first().id)
        assertTrue(created.isMine)
    }

    @Test
    fun createNeed_withPii_throwsApiExceptionWithServerMessage() = runTest {
        api.createError = httpError(
            422,
            """{"error":{"code":"PII_DETECTED","message":"Kişisel bilgi paylaşma."}}""",
        )

        try {
            repository.createNeed(NeedDraft("Başlık", "Açıklama metni", NeedCategory.FOOD))
            fail("ApiException bekleniyordu")
        } catch (e: ApiException) {
            assertEquals(422, e.httpStatus)
            assertEquals("PII_DETECTED", e.code)
            assertEquals("Kişisel bilgi paylaşma.", e.message)
        }
    }

    @Test
    fun observeNeed_fetchesNeedMissingFromCache() = runTest {
        val need = repository.observeNeed("b").first()

        assertEquals("b", need?.id)
    }

    @Test
    fun observeNeed_unknownId_emitsNullInsteadOfCrashing() = runTest {
        assertNull(repository.observeNeed("olmayan").first())
    }

    @Test
    fun updateStatus_updatesCachedNeed() = runTest {
        repository.refresh()

        repository.updateStatus("b", NeedStatus.RESOLVED)

        assertEquals(NeedStatus.RESOLVED, repository.observeNeed("b").first()?.status)
    }

    @Test
    fun contractExampleJson_decodesIntoDtos() {
        // docs/api-contract.md §3.1 örneği (+ bilinmeyen bir alan: yok sayılmalı)
        val body = """
            {"items":[{"id":"teknik-cizim-seti","title":"İkinci el teknik çizim seti",
            "description":"Birinci sınıf teknik resim dersi için kullanılmış bir çizim seti arıyorum.",
            "category":"SUPPLIES","status":"OPEN","supportCount":3,"isSupportedByMe":false,
            "isMine":false,"createdAtMillis":1763391000000,"yeniAlan":true}],
            "pulse":{"openCount":5,"inProgressCount":2,"resolvedCount":2}}
        """.trimIndent()

        val response = ApiFactory.json.decodeFromString<NeedListResponse>(body)

        val need = response.items.single().toDomain()
        assertEquals(NeedCategory.SUPPLIES, need.category)
        assertEquals(NeedStatus.OPEN, need.status)
        assertEquals(1_763_391_000_000L, need.createdAtMillis)
        assertEquals(5, response.pulse.openCount)
    }

    @Test
    fun clientToken_fitsContractLength() {
        val token = ClientTokenProvider.newToken()

        assertTrue(token.length in 16..128)
    }
}
