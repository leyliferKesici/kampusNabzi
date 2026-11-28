package bilecik.kampusnabzi.ui.feature.admin

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import bilecik.kampusnabzi.data.model.Club
import bilecik.kampusnabzi.data.model.ClubEvent
import bilecik.kampusnabzi.data.model.Need
import bilecik.kampusnabzi.data.model.Report
import bilecik.kampusnabzi.data.model.ReportTargetType
import bilecik.kampusnabzi.data.remote.ApiException
import bilecik.kampusnabzi.data.repository.AdminRepository
import bilecik.kampusnabzi.data.repository.ClubRepository
import bilecik.kampusnabzi.data.repository.NeedRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Onay bekleyen etkinlik ve kulübünün adı (kulüp bulunamazsa `null`). */
data class PendingEvent(val event: ClubEvent, val clubName: String?)

data class AdminUiState(
    val isSignedIn: Boolean = false,
    val key: String = "",
    val isSigningIn: Boolean = false,
    val isWrongKey: Boolean = false,
    /** Açık kullanıcı bildirimleri, en yeni önce. */
    val reports: List<Report> = emptyList(),
    val pendingClubs: List<Club> = emptyList(),
    val pendingEvents: List<PendingEvent> = emptyList(),
    /** Tüm ihtiyaç paylaşımları, en yeni önce. */
    val needs: List<Need> = emptyList(),
    /** İşlemi süren içerikler; butonları kapatmak için. */
    val busyIds: Set<String> = emptySet(),
    val hasError: Boolean = false,
    /** Sunucunun mesajı (ör. çok fazla başarısız deneme); yoksa genel hata mesajı gösterilir. */
    val errorMessage: String? = null,
) {
    val canSignIn: Boolean get() = key.isNotBlank() && !isSigningIn
}

/** Giriş formu ve işlem durumu; liste verileri repository'lerden gelir. */
private data class FormState(
    val key: String = "",
    val isSigningIn: Boolean = false,
    val isWrongKey: Boolean = false,
    val busyIds: Set<String> = emptySet(),
    val hasError: Boolean = false,
    val errorMessage: String? = null,
)

class AdminViewModel(
    private val admin: AdminRepository,
    clubs: ClubRepository,
    needs: NeedRepository,
) : ViewModel() {

    private val form = MutableStateFlow(FormState())

    private val session = combine(admin.isSignedIn, admin.reports, form) { signedIn, reports, form ->
        Triple(signedIn, if (signedIn) reports else emptyList(), form)
    }

    val uiState: StateFlow<AdminUiState> = combine(
        session,
        clubs.observeClubs(),
        clubs.observeEvents(),
        needs.observeNeeds(),
    ) { (signedIn, reports, form), clubList, events, needList ->
        val clubNames = clubList.associate { it.id to it.name }
        AdminUiState(
            isSignedIn = signedIn,
            reports = reports,
            key = form.key,
            isSigningIn = form.isSigningIn,
            isWrongKey = form.isWrongKey,
            pendingClubs = clubList.filterNot { it.isVerified },
            pendingEvents = events.filterNot { it.isVerified }.map { PendingEvent(it, clubNames[it.clubId]) },
            needs = needList.sortedByDescending { it.createdAtMillis },
            busyIds = form.busyIds,
            hasError = form.hasError,
            errorMessage = form.errorMessage,
        )
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5_000),
        AdminUiState(isSignedIn = admin.isSignedIn.value),
    )

    fun onKeyChange(key: String) {
        form.update { it.copy(key = key, isWrongKey = false) }
    }

    fun signIn() {
        val key = form.value.key
        if (key.isBlank() || form.value.isSigningIn) return
        form.update { it.copy(isSigningIn = true, isWrongKey = false) }
        viewModelScope.launch {
            try {
                val valid = admin.signIn(key)
                // Anahtar doğruysa ekranda tutulmaz.
                form.update { it.copy(isSigningIn = false, isWrongKey = !valid, key = if (valid) "" else it.key) }
                if (valid) admin.refreshReports()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                form.update {
                    it.copy(isSigningIn = false, hasError = true, errorMessage = (e as? ApiException)?.message)
                }
            }
        }
    }

    fun signOut() = admin.signOut()

    fun verifyClub(id: String) = runAction(id) { admin.verifyClub(id) }

    fun removeClub(id: String) = runAction(id) { admin.removeClub(id) }

    fun verifyEvent(id: String) = runAction(id) { admin.verifyEvent(id) }

    fun removeEvent(id: String) = runAction(id) { admin.removeEvent(id) }

    fun removeNeed(id: String) = runAction(id) { admin.removeNeed(id) }

    /** "Yok say" / "Çözüldü": bildirimi kapatır, içeriğe dokunmaz. */
    fun resolveReport(id: String) = runAction(id) { admin.resolveReport(id) }

    /** Bildirilen içeriği kaldırır; o içeriğin açık bildirimleri de kapanır. */
    fun removeReportedContent(report: Report) = runAction(report.id) {
        val targetId = report.targetId
        when {
            targetId == null || report.targetType == ReportTargetType.APP -> admin.resolveReport(report.id)
            report.targetType == ReportTargetType.NEED -> admin.removeNeed(targetId)
            report.targetType == ReportTargetType.CLUB -> admin.removeClub(targetId)
            report.targetType == ReportTargetType.EVENT -> admin.removeEvent(targetId)
        }
    }

    fun errorShown() {
        form.update { it.copy(hasError = false, errorMessage = null) }
    }

    private fun runAction(id: String, action: suspend () -> Unit) {
        if (id in form.value.busyIds) return
        form.update { it.copy(busyIds = it.busyIds + id) }
        viewModelScope.launch {
            try {
                action()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                form.update { it.copy(hasError = true) }
            } finally {
                form.update { it.copy(busyIds = it.busyIds - id) }
            }
        }
    }
}
