package bilecik.kampusnabzi.ui.feature.create

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import bilecik.kampusnabzi.data.model.NeedCategory
import bilecik.kampusnabzi.data.model.NeedDraft
import bilecik.kampusnabzi.data.remote.ApiException
import bilecik.kampusnabzi.data.repository.NeedRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class CreateNeedUiState(
    val title: String = "",
    val description: String = "",
    val category: NeedCategory? = null,
    val isSubmitting: Boolean = false,
    val hasError: Boolean = false,
    /** Sunucunun gönderdiği açıklama (ör. kişisel bilgi uyarısı); yoksa ekran genel mesajı gösterir. */
    val errorMessage: String? = null,
    /** Kayıt başarılı olunca dolar; ekran bunu görünce detaya geçer. */
    val createdNeedId: String? = null,
) {
    val isTitleValid: Boolean
        get() = title.trim().length >= NeedDraft.TITLE_MIN

    val isDescriptionValid: Boolean
        get() = description.trim().length >= NeedDraft.DESCRIPTION_MIN

    val canSubmit: Boolean
        get() = isTitleValid && isDescriptionValid && category != null && !isSubmitting
}

class CreateNeedViewModel(private val repository: NeedRepository) : ViewModel() {

    private val _uiState = MutableStateFlow(CreateNeedUiState())
    val uiState: StateFlow<CreateNeedUiState> = _uiState.asStateFlow()

    fun onTitleChange(value: String) {
        _uiState.update { it.copy(title = value.take(NeedDraft.TITLE_MAX)) }
    }

    fun onDescriptionChange(value: String) {
        _uiState.update { it.copy(description = value.take(NeedDraft.DESCRIPTION_MAX)) }
    }

    fun onCategorySelect(category: NeedCategory) {
        _uiState.update { it.copy(category = category) }
    }

    fun submit() {
        val state = _uiState.value
        val category = state.category
        if (!state.canSubmit || category == null) return

        viewModelScope.launch {
            _uiState.update { it.copy(isSubmitting = true) }
            try {
                val need = repository.createNeed(
                    NeedDraft(title = state.title, description = state.description, category = category),
                )
                _uiState.update { it.copy(isSubmitting = false, createdNeedId = need.id) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                val serverMessage = (e as? ApiException)?.message
                _uiState.update { it.copy(isSubmitting = false, hasError = true, errorMessage = serverMessage) }
            }
        }
    }

    fun errorShown() {
        _uiState.update { it.copy(hasError = false, errorMessage = null) }
    }
}
