package bilecik.kampusnabzi.ui.feature.clubs

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import bilecik.kampusnabzi.data.model.ClubCategory
import bilecik.kampusnabzi.data.model.ClubDraft
import bilecik.kampusnabzi.data.model.ClubLink
import bilecik.kampusnabzi.data.model.ClubLinkType
import bilecik.kampusnabzi.data.repository.ClubRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Formdaki tek bir link satırı. */
data class LinkInput(
    val type: ClubLinkType = ClubLinkType.INSTAGRAM,
    val url: String = "",
) {
    val isValid: Boolean
        get() = type.accepts(url)

    /** Kullanıcı yazmaya başladıysa ve link geçersizse uyarı gösterilir. */
    val showError: Boolean
        get() = url.isNotBlank() && !isValid
}

data class CreateClubUiState(
    val name: String = "",
    val description: String = "",
    val category: ClubCategory? = null,
    val links: List<LinkInput> = listOf(LinkInput()),
    val isSubmitting: Boolean = false,
    val hasError: Boolean = false,
    /** Mevcut bir kulüp düzenleniyorsa `true`; form dolu açılır ve "Kaydet" olur. */
    val isEditing: Boolean = false,
    /** Kayıt başarılı olunca dolar; ekran bunu görünce kulüp detayına geçer. */
    val createdClubId: String? = null,
) {
    val isNameValid: Boolean
        get() = name.trim().length >= ClubDraft.NAME_MIN

    val isDescriptionValid: Boolean
        get() = description.trim().length >= ClubDraft.DESCRIPTION_MIN

    val canAddLink: Boolean
        get() = links.size < ClubDraft.LINKS_MAX

    val canSubmit: Boolean
        get() = isNameValid &&
            isDescriptionValid &&
            category != null &&
            links.size >= ClubDraft.LINKS_MIN &&
            links.all { it.isValid } &&
            !isSubmitting
}

/** [editClubId] verilirse form o kulübü düzenler, verilmezse yeni kulüp ekler. */
class CreateClubViewModel(
    private val repository: ClubRepository,
    private val editClubId: String? = null,
) : ViewModel() {

    private val _uiState = MutableStateFlow(CreateClubUiState(isEditing = editClubId != null))
    val uiState: StateFlow<CreateClubUiState> = _uiState.asStateFlow()

    init {
        if (editClubId != null) {
            viewModelScope.launch {
                val club = repository.observeClub(editClubId).first() ?: return@launch
                _uiState.update {
                    it.copy(
                        name = club.name,
                        description = club.description,
                        category = club.category,
                        links = club.links.map { link -> LinkInput(link.type, link.url) }.ifEmpty { listOf(LinkInput()) },
                    )
                }
            }
        }
    }

    fun onNameChange(value: String) {
        _uiState.update { it.copy(name = value.take(ClubDraft.NAME_MAX)) }
    }

    fun onDescriptionChange(value: String) {
        _uiState.update { it.copy(description = value.take(ClubDraft.DESCRIPTION_MAX)) }
    }

    fun onCategorySelect(category: ClubCategory) {
        _uiState.update { it.copy(category = category) }
    }

    fun onLinkTypeChange(index: Int, type: ClubLinkType) = updateLink(index) { it.copy(type = type) }

    fun onLinkUrlChange(index: Int, url: String) = updateLink(index) { it.copy(url = url.trim()) }

    fun addLink() {
        _uiState.update { if (it.canAddLink) it.copy(links = it.links + LinkInput()) else it }
    }

    /** En az bir link satırı her zaman kalır. */
    fun removeLink(index: Int) {
        _uiState.update {
            if (it.links.size > ClubDraft.LINKS_MIN) it.copy(links = it.links.filterIndexed { i, _ -> i != index }) else it
        }
    }

    fun submit() {
        val state = _uiState.value
        val category = state.category
        if (!state.canSubmit || category == null) return

        viewModelScope.launch {
            _uiState.update { it.copy(isSubmitting = true) }
            try {
                val draft = ClubDraft(
                    name = state.name,
                    description = state.description,
                    category = category,
                    links = state.links.map { ClubLink(it.type, it.url) },
                )
                val club = if (editClubId != null) {
                    repository.updateClub(editClubId, draft)
                } else {
                    repository.createClub(draft)
                }
                _uiState.update { it.copy(isSubmitting = false, createdClubId = club.id) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update { it.copy(isSubmitting = false, hasError = true) }
            }
        }
    }

    fun errorShown() {
        _uiState.update { it.copy(hasError = false) }
    }

    private fun updateLink(index: Int, transform: (LinkInput) -> LinkInput) {
        _uiState.update { state ->
            state.copy(links = state.links.mapIndexed { i, link -> if (i == index) transform(link) else link })
        }
    }
}
