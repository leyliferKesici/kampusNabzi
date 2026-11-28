package bilecik.kampusnabzi.data.fake

import bilecik.kampusnabzi.data.model.Need
import bilecik.kampusnabzi.data.model.NeedDraft
import bilecik.kampusnabzi.data.model.NeedStatus
import bilecik.kampusnabzi.data.repository.NeedRepository
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import java.util.UUID

/**
 * Backend hazır olana kadar bellekte çalışan repository. Uygulama kapanınca
 * değişiklikler kaybolur. [latencyMillis] ağ gecikmesini taklit eder.
 */
class FakeNeedRepository(
    initialNeeds: List<Need> = SampleNeeds.create(),
    private val latencyMillis: Long = 600,
    private val clock: () -> Long = System::currentTimeMillis,
) : NeedRepository {

    private val needs = MutableStateFlow(initialNeeds)

    override fun observeNeeds(): Flow<List<Need>> = needs

    override fun observeNeed(id: String): Flow<Need?> =
        needs.map { list -> list.firstOrNull { it.id == id } }

    override suspend fun refresh() {
        delay(latencyMillis)
    }

    override suspend fun createNeed(draft: NeedDraft): Need {
        delay(latencyMillis)
        val need = Need(
            id = UUID.randomUUID().toString(),
            title = draft.title.trim(),
            description = draft.description.trim(),
            category = draft.category,
            status = NeedStatus.OPEN,
            supportCount = 1,
            isSupportedByMe = true,
            isMine = true,
            createdAtMillis = clock(),
        )
        needs.update { listOf(need) + it }
        return need
    }

    override suspend fun toggleSupport(id: String) {
        updateNeed(id) { need ->
            if (need.isSupportedByMe) {
                need.copy(isSupportedByMe = false, supportCount = need.supportCount - 1)
            } else {
                need.copy(isSupportedByMe = true, supportCount = need.supportCount + 1)
            }
        }
    }

    override suspend fun updateStatus(id: String, status: NeedStatus) {
        updateNeed(id) { need ->
            check(need.isMine) { "Yalnızca ihtiyacın sahibi durumunu değiştirebilir." }
            need.copy(status = status)
        }
    }

    /** Yönetici işlemi: yalnızca FakeAdminRepository çağırır. */
    fun removeNeedByAdmin(id: String) {
        check(needs.value.any { it.id == id }) { "İhtiyaç bulunamadı." }
        needs.update { list -> list.filterNot { it.id == id } }
    }

    private fun updateNeed(id: String, transform: (Need) -> Need) {
        needs.update { list -> list.map { if (it.id == id) transform(it) else it } }
    }
}
