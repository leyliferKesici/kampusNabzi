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

/** Etkinlik ve ait olduğu kulüp; yaklaşan etkinlikler listesinde kulüp adını göstermek için. */
data class ClubEventItem(val event: ClubEvent, val club: Club)

data class ClubsUiState(
    val isLoading: Boolean = true,
    val isRefreshing: Boolean = false,
    val isError: Boolean = false,
    val clubs: List<Club> = emptyList(),
    val upcomingEvents: List<ClubEventItem> = emptyList(),
)

class ClubsViewModel(
    private val repository: ClubRepository,
    private val clock: () -> Long = System::currentTimeMillis,
) : ViewModel() {

    private enum class LoadState { LOADING, REFRESHING, IDLE, ERROR }

    private val loadState = MutableStateFlow(LoadState.LOADING)

    val uiState: StateFlow<ClubsUiState> = combine(
        repository.observeClubs(),
        repository.observeEvents(),
        loadState,
    ) { clubs, events, load ->
        val clubsById = clubs.associateBy { it.id }
        val now = clock()
        ClubsUiState(
            isLoading = load == LoadState.LOADING,
            isRefreshing = load == LoadState.REFRESHING,
            isError = load == LoadState.ERROR,
            clubs = clubs.sortedBy { it.name },
            upcomingEvents = events
                .filter { it.startsAtMillis >= now }
                .sortedBy { it.startsAtMillis }
                .mapNotNull { event -> clubsById[event.clubId]?.let { ClubEventItem(event, it) } },
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ClubsUiState())

    init {
        load(LoadState.LOADING)
    }

    fun refresh() = load(LoadState.REFRESHING)

    fun retry() = load(LoadState.LOADING)

    fun toggleAttendance(eventId: String) {
        viewModelScope.launch { repository.toggleAttendance(eventId) }
    }

    private fun load(state: LoadState) {
        viewModelScope.launch {
            loadState.value = state
            loadState.value = try {
                repository.refresh()
                LoadState.IDLE
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                LoadState.ERROR
            }
        }
    }
}
