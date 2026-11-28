package bilecik.kampusnabzi.data.remote

import bilecik.kampusnabzi.data.model.Need
import bilecik.kampusnabzi.data.model.NeedDraft
import bilecik.kampusnabzi.data.model.NeedStatus
import bilecik.kampusnabzi.data.remote.dto.CreateNeedRequest
import bilecik.kampusnabzi.data.remote.dto.NeedDto
import bilecik.kampusnabzi.data.remote.dto.UpdateStatusRequest
import bilecik.kampusnabzi.data.repository.NeedRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.update
import kotlinx.serialization.json.Json

/**
 * Backend'e bağlı repository. Sunucudan gelen ihtiyaçlar bellekte tutulur; yazma
 * işlemlerinin yanıtı (güncel ihtiyaç) bu önbelleğe işlenir, böylece ekranlar anında güncellenir.
 */
class RemoteNeedRepository(
    private val api: NeedApi,
    private val json: Json = ApiFactory.json,
) : NeedRepository {

    private val needs = MutableStateFlow<List<Need>>(emptyList())

    override fun observeNeeds(): Flow<List<Need>> = needs

    override fun observeNeed(id: String): Flow<Need?> =
        needs
            .map { list -> list.firstOrNull { it.id == id } }
            .onStart { if (needs.value.none { it.id == id }) fetchNeed(id) }

    override suspend fun refresh() {
        val response = apiCall(json) { api.listNeeds() }
        needs.value = response.items.map(NeedDto::toDomain)
    }

    override suspend fun createNeed(draft: NeedDraft): Need {
        val request = CreateNeedRequest(
            title = draft.title.trim(),
            description = draft.description.trim(),
            category = draft.category,
        )
        val need = apiCall(json) { api.createNeed(request) }.toDomain()
        needs.update { list -> listOf(need) + list.filterNot { it.id == need.id } }
        return need
    }

    override suspend fun toggleSupport(id: String) {
        upsert(apiCall(json) { api.toggleSupport(id) }.toDomain())
    }

    override suspend fun updateStatus(id: String, status: NeedStatus) {
        upsert(apiCall(json) { api.updateStatus(id, UpdateStatusRequest(status)) }.toDomain())
    }

    /**
     * Önbellekte olmayan tek bir ihtiyacı çeker. Bulunamazsa veya bağlantı yoksa sessiz kalır;
     * ekran "bulunamadı" durumunu gösterir. Akışı çökertmemek için hata fırlatılmaz.
     */
    private suspend fun fetchNeed(id: String) {
        try {
            upsert(apiCall(json) { api.getNeed(id) }.toDomain())
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            // Yok sayılır: bkz. fonksiyon açıklaması.
        }
    }

    /** Yönetici ihtiyacı kaldırdıktan sonra önbellekten çıkarır (RemoteAdminRepository çağırır). */
    internal fun onNeedRemoved(id: String) {
        needs.update { list -> list.filterNot { it.id == id } }
    }

    private fun upsert(need: Need) {
        needs.update { list ->
            if (list.any { it.id == need.id }) {
                list.map { if (it.id == need.id) need else it }
            } else {
                list + need
            }
        }
    }
}

internal fun NeedDto.toDomain() = Need(
    id = id,
    title = title,
    description = description,
    category = category,
    status = status,
    supportCount = supportCount,
    isSupportedByMe = isSupportedByMe,
    isMine = isMine,
    createdAtMillis = createdAtMillis,
)
