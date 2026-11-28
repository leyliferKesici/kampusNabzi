package bilecik.kampusnabzi.data.fake

import bilecik.kampusnabzi.data.model.Report
import bilecik.kampusnabzi.data.model.ReportTargetType
import bilecik.kampusnabzi.data.repository.AdminRepository
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Backend hazır olana kadar bellekte çalışan yönetici repository'si. Anahtar olarak
 * [DEMO_KEY] kabul edilir; gerçek anahtar backend'de durur, uygulamaya yazılmaz.
 *
 * İhtiyaçlar backend'den geliyorsa ([needs] `null`) ihtiyaç kaldırma, backend'e yönetici
 * endpoint'i eklenene kadar çalışmaz.
 */
class FakeAdminRepository(
    private val clubs: FakeClubRepository,
    private val needs: FakeNeedRepository?,
    private val reportStore: FakeReportRepository? = null,
    private val latencyMillis: Long = 400,
) : AdminRepository {

    private val signedIn = MutableStateFlow(false)
    override val isSignedIn: StateFlow<Boolean> = signedIn.asStateFlow()

    override suspend fun signIn(key: String): Boolean {
        delay(latencyMillis)
        val valid = key.trim() == DEMO_KEY
        signedIn.value = valid
        return valid
    }

    override fun signOut() {
        signedIn.value = false
    }

    override suspend fun verifyClub(id: String) = asAdmin { clubs.markClubVerified(id) }

    override suspend fun removeClub(id: String) = asAdmin {
        clubs.removeClubByAdmin(id)
        reportStore?.resolveTarget(ReportTargetType.CLUB, id)
    }

    override suspend fun verifyEvent(id: String) = asAdmin { clubs.markEventVerified(id) }

    override suspend fun removeEvent(id: String) = asAdmin {
        clubs.removeEventByAdmin(id)
        reportStore?.resolveTarget(ReportTargetType.EVENT, id)
    }

    override suspend fun removeNeed(id: String) = asAdmin {
        checkNotNull(needs) { "İhtiyaç kaldırma için backend'de yönetici endpoint'i gerekiyor." }
            .removeNeedByAdmin(id)
        reportStore?.resolveTarget(ReportTargetType.NEED, id)
    }

    override val reports: StateFlow<List<Report>> =
        reportStore?.openReports ?: MutableStateFlow(emptyList())

    /** Bildirimler bellekte tutulduğu için yenilemeye gerek yok; yalnızca giriş kontrol edilir. */
    override suspend fun refreshReports() = asAdmin {}

    override suspend fun resolveReport(id: String) = asAdmin {
        checkNotNull(reportStore) { "Bildirim deposu yok." }.resolve(id)
    }

    private suspend fun asAdmin(action: () -> Unit) {
        check(signedIn.value) { "Bu işlem için yönetici girişi gerekli." }
        delay(latencyMillis)
        action()
    }

    companion object {
        /** Yalnızca örnek veriyle çalışırken geçerli deneme anahtarı. */
        const val DEMO_KEY = "demo-admin"
    }
}
