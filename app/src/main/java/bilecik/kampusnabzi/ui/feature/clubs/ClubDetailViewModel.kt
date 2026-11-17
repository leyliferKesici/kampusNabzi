package bilecik.kampusnabzi.ui.feature.clubs

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import bilecik.kampusnabzi.data.model.Club
import bilecik.kampusnabzi.data.model.ClubEvent
import bilecik.kampusnabzi.data.repository.ClubRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class ClubDetailUiState(
    val isLoading: Boolean = true,
    val club: Club? = null,
    val events: List<ClubEvent> = emptyList(),
    val hasError: Boolean = false,
)

class ClubDetailViewModel(
    private val clubId: String,
    private val repository: ClubRepository,
    private val clock: () -> Long = System::currentTimeMillis,
) : ViewModel() {

    private val hasError = MutableStateFlow(false)

    val uiState: StateFlow<ClubDetailUiState> = combine(
        repository.observeClub(clubId),
        repository.observeEvents(),
        hasError,
    ) { club, events, error ->
        val now = clock()
        ClubDetailUiState(
            isLoading = false,
            club = club,
            events = events.filter { it.clubId == clubId && it.startsAtMillis >= now },
            hasError = error,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ClubDetailUiState())

    fun toggleAttendance(eventId: String) {
        viewModelScope.launch {
            try {
                repository.toggleAttendance(eventId)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                hasError.value = true
            }
        }
    }

    fun errorShown() {
        hasError.value = false
    }
}
