package bilecik.kampusnabzi.ui.feature.report

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import bilecik.kampusnabzi.data.model.ReportDraft
import bilecik.kampusnabzi.data.model.ReportReason
import bilecik.kampusnabzi.data.model.ReportTargetType
import bilecik.kampusnabzi.data.remote.ApiException
import bilecik.kampusnabzi.data.repository.ReportRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ReportUiState(
    val targetType: ReportTargetType,
    val reason: ReportReason? = null,
    val description: String = "",
    val isSubmitting: Boolean = false,
    /** Gönderim başarılı olunca `true`; ekran teşekkür eder ve kapanır. */
    val isSent: Boolean = false,
    val hasError: Boolean = false,
    /** Sunucunun ya da kuralın açıklaması (ör. "Bu içeriği zaten bildirdin"); yoksa genel mesaj. */
    val errorMessage: String? = null,
) {
    val reasons: List<ReportReason> get() = ReportReason.optionsFor(targetType)

    val isDescriptionValid: Boolean
        get() = description.trim().length in ReportDraft.DESCRIPTION_MIN..ReportDraft.DESCRIPTION_MAX

    val canSubmit: Boolean get() = reason != null && isDescriptionValid && !isSubmitting && !isSent
}

class ReportViewModel(
    private val repository: ReportRepository,
    private val targetType: ReportTargetType,
    private val targetId: String?,
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        // Uygulama hatası bildiriminde tek anlamlı neden seçili gelir.
        ReportUiState(targetType = targetType, reason = if (targetType == ReportTargetType.APP) ReportReason.BUG else null),
    )
    val uiState: StateFlow<ReportUiState> = _uiState.asStateFlow()

    fun onReasonSelect(reason: ReportReason) {
        _uiState.update { it.copy(reason = reason) }
    }

    fun onDescriptionChange(text: String) {
        _uiState.update { it.copy(description = text.take(ReportDraft.DESCRIPTION_MAX)) }
    }

    fun submit() {
        val state = _uiState.value
        val reason = state.reason
        if (!state.canSubmit || reason == null) return

        viewModelScope.launch {
            _uiState.update { it.copy(isSubmitting = true) }
            try {
                repository.submit(ReportDraft(targetType, targetId, reason, state.description))
                _uiState.update { it.copy(isSubmitting = false, isSent = true) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                // Sunucunun mesajı (ApiException) veya kural ihlali (ör. tekrar bildirme) kullanıcıya gösterilir.
                val message = when (e) {
                    is ApiException -> e.message
                    is IllegalStateException -> e.message
                    else -> null
                }
                _uiState.update { it.copy(isSubmitting = false, hasError = true, errorMessage = message) }
            }
        }
    }

    fun errorShown() {
        _uiState.update { it.copy(hasError = false, errorMessage = null) }
    }
}
