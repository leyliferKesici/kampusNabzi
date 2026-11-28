package bilecik.kampusnabzi.data.remote

import bilecik.kampusnabzi.data.model.Report
import bilecik.kampusnabzi.data.model.ReportTargetType
import bilecik.kampusnabzi.data.remote.dto.ReportDto
import bilecik.kampusnabzi.data.repository.AdminRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.serialization.json.Json

/**
 * Backend'e bağlı yönetici repository'si (docs/api-contract.md §3.8). Anahtarı sunucu
 * doğrular; anahtar yalnızca bellekte tutulur, cihaza kaydedilmez.
 *
 * İşlemlerden sonra kulüp ve ihtiyaç önbellekleri güncellenir ki ekranlar hemen değişsin.
 */
class RemoteAdminRepository(
    private val api: AdminApi,
    private val clubs: RemoteClubRepository,
    private val needs: RemoteNeedRepository,
    private val json: Json = ApiFactory.json,
) : AdminRepository {

    private var key: String? = null
    private val signedIn = MutableStateFlow(false)
    override val isSignedIn: StateFlow<Boolean> = signedIn.asStateFlow()

    /**
     * §3.8.1: 200 → `true`, 401 → `false`. 429 (çok fazla başarısız deneme) ise sunucunun
     * "çok fazla deneme" mesajını taşıyan [ApiException] fırlatılır ki ekran "anahtar geçersiz"
     * yerine bu mesajı gösterebilsin.
     */
    override suspend fun signIn(key: String): Boolean {
        val trimmed = key.trim()
        return try {
            apiCall(json) { api.createSession(trimmed) }
            this.key = trimmed
            signedIn.value = true
            true
        } catch (e: ApiException) {
            signOut()
            if (e.httpStatus == 401) false else throw e
        }
    }

    override fun signOut() {
        key = null
        signedIn.value = false
        reportList.value = emptyList()
    }

    override suspend fun verifyClub(id: String) {
        clubs.onClubChanged(asAdmin { api.verifyClub(it, id) }.toDomain())
    }

    override suspend fun removeClub(id: String) {
        asAdmin { api.removeClub(it, id) }
        clubs.onClubRemoved(id)
        dropReportsOf(ReportTargetType.CLUB, id)
    }

    override suspend fun verifyEvent(id: String) {
        clubs.onEventChanged(asAdmin { api.verifyEvent(it, id) }.toDomain())
    }

    override suspend fun removeEvent(id: String) {
        asAdmin { api.removeEvent(it, id) }
        clubs.onEventRemoved(id)
        dropReportsOf(ReportTargetType.EVENT, id)
    }

    override suspend fun removeNeed(id: String) {
        asAdmin { api.removeNeed(it, id) }
        needs.onNeedRemoved(id)
        dropReportsOf(ReportTargetType.NEED, id)
    }

    private val reportList = MutableStateFlow<List<Report>>(emptyList())
    override val reports: StateFlow<List<Report>> = reportList.asStateFlow()

    override suspend fun refreshReports() {
        reportList.value = asAdmin { api.listReports(it) }.items.map(ReportDto::toDomain)
    }

    override suspend fun resolveReport(id: String) {
        asAdmin { api.resolveReport(it, id) }
        reportList.update { list -> list.filterNot { it.id == id } }
    }

    /** Sunucu, kaldırılan içeriğin bildirimlerini kendisi kapatır; ekranda da hemen düşürülür. */
    private fun dropReportsOf(type: ReportTargetType, id: String) {
        reportList.update { list -> list.filterNot { it.targetType == type && it.targetId == id } }
    }

    /**
     * Anahtarla çağrı yapar. Sözleşme §5.3: `401 ADMIN_AUTH_REQUIRED` [IllegalStateException]'a
     * çevrilir; anahtar sunucuda değiştiyse oturum kapanır ve giriş ekranı yeniden görünür.
     */
    private suspend fun <T> asAdmin(call: suspend (key: String) -> T): T {
        val currentKey = checkNotNull(key) { "Bu işlem için yönetici girişi gerekli." }
        return try {
            apiCall(json) { call(currentKey) }
        } catch (e: ApiException) {
            if (e.httpStatus == 401) {
                signOut()
                throw IllegalStateException(e.message, e)
            }
            throw e
        }
    }
}
