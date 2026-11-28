package bilecik.kampusnabzi.ui.feature.admin

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import bilecik.kampusnabzi.data.model.Club
import bilecik.kampusnabzi.data.model.ClubEvent
import bilecik.kampusnabzi.data.model.Need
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

    val uiState: StateFlow<AdminUiState> = combine(
        admin.isSignedIn,
        clubs.observeClubs(),
        clubs.observeEvents(),
        needs.observeNeeds(),
        form,
    ) { signedIn, clubList, events, needList, form ->
        val clubNames = clubList.associate { it.id to it.name }
        AdminUiState(
            isSignedIn = signedIn,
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
