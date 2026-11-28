package bilecik.kampusnabzi.data.remote

import bilecik.kampusnabzi.data.repository.AdminRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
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
    }

    override suspend fun verifyClub(id: String) {
        clubs.onClubChanged(asAdmin { api.verifyClub(it, id) }.toDomain())
    }

    override suspend fun removeClub(id: String) {
        asAdmin { api.removeClub(it, id) }
        clubs.onClubRemoved(id)
    }

    override suspend fun verifyEvent(id: String) {
        clubs.onEventChanged(asAdmin { api.verifyEvent(it, id) }.toDomain())
    }

    override suspend fun removeEvent(id: String) {
        asAdmin { api.removeEvent(it, id) }
        clubs.onEventRemoved(id)
    }

    override suspend fun removeNeed(id: String) {
        asAdmin { api.removeNeed(it, id) }
        needs.onNeedRemoved(id)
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
