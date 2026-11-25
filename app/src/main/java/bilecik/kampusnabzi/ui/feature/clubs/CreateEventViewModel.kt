package bilecik.kampusnabzi.ui.feature.clubs

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import bilecik.kampusnabzi.data.campus.CampusPlaces
import bilecik.kampusnabzi.data.model.Club
import bilecik.kampusnabzi.data.model.EventDraft
import bilecik.kampusnabzi.data.repository.ClubRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId

data class CreateEventUiState(
    val isLoadingClubs: Boolean = true,
    /** Etkinlik eklenebilecek kulüpler: yalnızca bu cihazdan eklenenler. */
    val myClubs: List<Club> = emptyList(),
    val clubId: String? = null,
    val title: String = "",
    val date: LocalDate? = null,
    val time: LocalTime? = null,
    val description: String = "",
    val location: String = "",
    val isSubmitting: Boolean = false,
    val hasError: Boolean = false,
    /** Mevcut bir etkinlik düzenleniyorsa `true`; kulüp değiştirilemez. */
    val isEditing: Boolean = false,
    /** Kayıt başarılı olunca dolar; ekran bunu görünce kulüp detayına geçer. */
    val createdForClubId: String? = null,
    val nowMillis: Long = System.currentTimeMillis(),
    val zone: ZoneId = ZoneId.systemDefault(),
) {
    val startsAtMillis: Long?
        get() = if (date != null && time != null) {
            date.atTime(time).atZone(zone).toInstant().toEpochMilli()
        } else {
            null
        }

    val isTitleValid: Boolean
        get() = title.trim().length >= EventDraft.TITLE_MIN

    val isDescriptionValid: Boolean
        get() = description.trim().length >= EventDraft.DESCRIPTION_MIN

    val isLocationValid: Boolean
        get() = location.trim().length >= EventDraft.LOCATION_MIN

    /** Tarih ve saat seçildiyse ama geçmişte kalıyorsa uyarı gösterilir. */
    val isInPast: Boolean
        get() = startsAtMillis?.let { it <= nowMillis } ?: false

    /** Yer alanına yazılana göre kampüs yerlerinden en fazla 3 öneri. */
    val locationSuggestions: List<String>
        get() {
            val query = location.trim()
            if (query.length < 2) return emptyList()
            return CampusPlaces.all
                .map { it.name }
                .filter { it.contains(query, ignoreCase = true) && !it.equals(query, ignoreCase = true) }
                .take(3)
        }

    val canSubmit: Boolean
        get() = clubId != null &&
            isTitleValid &&
            isDescriptionValid &&
            isLocationValid &&
            startsAtMillis != null &&
            !isInPast &&
            !isSubmitting
}

/** [editEventId] verilirse form o etkinliği düzenler, verilmezse yeni etkinlik ekler. */
class CreateEventViewModel(
    private val repository: ClubRepository,
    preselectedClubId: String?,
    private val editEventId: String? = null,
    private val clock: () -> Long = System::currentTimeMillis,
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        CreateEventUiState(nowMillis = clock(), isEditing = editEventId != null),
    )
    val uiState: StateFlow<CreateEventUiState> = _uiState.asStateFlow()

    init {
        if (editEventId != null) {
            viewModelScope.launch {
                val event = repository.observeEvents().first().firstOrNull { it.id == editEventId } ?: return@launch
                val start = Instant.ofEpochMilli(event.startsAtMillis).atZone(_uiState.value.zone)
                _uiState.update {
                    it.copy(
                        clubId = event.clubId,
                        title = event.title,
                        date = start.toLocalDate(),
                        time = start.toLocalTime().withSecond(0).withNano(0),
                        description = event.description,
                        location = event.location,
                    )
                }
            }
        }
        viewModelScope.launch {
            repository.observeClubs().collect { clubs ->
                val mine = clubs.filter { it.isMine }.sortedBy { it.name }
                _uiState.update { state ->
                    val selected = state.clubId
                        ?: preselectedClubId?.takeIf { id -> mine.any { it.id == id } }
                        ?: mine.singleOrNull()?.id
                    state.copy(isLoadingClubs = false, myClubs = mine, clubId = selected)
                }
            }
        }
    }

    fun onClubSelect(clubId: String) = _uiState.update { it.copy(clubId = clubId) }

    fun onTitleChange(value: String) = _uiState.update { it.copy(title = value.take(EventDraft.TITLE_MAX)) }

    fun onDateSelect(date: LocalDate) = _uiState.update { it.copy(date = date, nowMillis = clock()) }

    fun onTimeSelect(time: LocalTime) = _uiState.update { it.copy(time = time, nowMillis = clock()) }

    fun onDescriptionChange(value: String) =
        _uiState.update { it.copy(description = value.take(EventDraft.DESCRIPTION_MAX)) }

    fun onLocationChange(value: String) = _uiState.update { it.copy(location = value.take(EventDraft.LOCATION_MAX)) }

    fun submit() {
        _uiState.update { it.copy(nowMillis = clock()) }
        val state = _uiState.value
        val clubId = state.clubId
        val startsAt = state.startsAtMillis
        if (!state.canSubmit || clubId == null || startsAt == null) return

        viewModelScope.launch {
            _uiState.update { it.copy(isSubmitting = true) }
            try {
                val draft = EventDraft(
                    clubId = clubId,
                    title = state.title,
                    startsAtMillis = startsAt,
                    description = state.description,
                    location = state.location,
                )
                if (editEventId != null) {
                    repository.updateEvent(editEventId, draft)
                } else {
                    repository.createEvent(draft)
                }
                _uiState.update { it.copy(isSubmitting = false, createdForClubId = clubId) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.update { it.copy(isSubmitting = false, hasError = true) }
            }
        }
    }

    fun errorShown() = _uiState.update { it.copy(hasError = false) }
}
