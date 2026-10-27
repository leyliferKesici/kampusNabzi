package bilecik.kampusnabzi.ui.feature.detail

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import bilecik.kampusnabzi.data.model.Need
import bilecik.kampusnabzi.data.model.NeedStatus
import bilecik.kampusnabzi.data.repository.NeedRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class NeedDetailUiState(
    val isLoading: Boolean = true,
    val need: Need? = null,
    val isUpdating: Boolean = false,
    val hasError: Boolean = false,
)

class NeedDetailViewModel(
    private val needId: String,
    private val repository: NeedRepository,
) : ViewModel() {

    private val isUpdating = MutableStateFlow(false)
    private val hasError = MutableStateFlow(false)

    val uiState: StateFlow<NeedDetailUiState> = combine(
        repository.observeNeed(needId),
        isUpdating,
        hasError,
    ) { need, updating, error ->
        NeedDetailUiState(isLoading = false, need = need, isUpdating = updating, hasError = error)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), NeedDetailUiState())

    fun toggleSupport() = runAction { repository.toggleSupport(needId) }

    fun updateStatus(status: NeedStatus) = runAction { repository.updateStatus(needId, status) }

    /** Hata mesajı gösterildikten sonra ekran tarafından çağrılır. */
    fun errorShown() {
        hasError.value = false
    }

    private fun runAction(action: suspend () -> Unit) {
        if (isUpdating.value) return
        viewModelScope.launch {
            isUpdating.value = true
            try {
                action()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                hasError.value = true
            } finally {
                isUpdating.value = false
            }
        }
    }
}
