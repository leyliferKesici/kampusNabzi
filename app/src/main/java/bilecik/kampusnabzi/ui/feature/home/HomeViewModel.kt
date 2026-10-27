package bilecik.kampusnabzi.ui.feature.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import bilecik.kampusnabzi.data.model.Need
import bilecik.kampusnabzi.data.model.NeedCategory
import bilecik.kampusnabzi.data.model.NeedStatus
import bilecik.kampusnabzi.data.repository.NeedRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class HomeUiState(
    val isLoading: Boolean = true,
    val isRefreshing: Boolean = false,
    val isError: Boolean = false,
    val needs: List<Need> = emptyList(),
    val selectedCategory: NeedCategory? = null,
    val openCount: Int = 0,
    val inProgressCount: Int = 0,
    val resolvedCount: Int = 0,
)

class HomeViewModel(private val repository: NeedRepository) : ViewModel() {

    private enum class LoadState { LOADING, REFRESHING, IDLE, ERROR }

    private val selectedCategory = MutableStateFlow<NeedCategory?>(null)
    private val loadState = MutableStateFlow(LoadState.LOADING)

    val uiState: StateFlow<HomeUiState> = combine(
        repository.observeNeeds(),
        selectedCategory,
        loadState,
    ) { needs, category, load ->
        // Çözülmemiş ihtiyaçlar önce, her grupta en yeni üstte.
        val sorted = needs.sortedWith(
            compareBy<Need> { it.status == NeedStatus.RESOLVED }.thenByDescending { it.createdAtMillis },
        )
        HomeUiState(
            isLoading = load == LoadState.LOADING,
            isRefreshing = load == LoadState.REFRESHING,
            isError = load == LoadState.ERROR,
            needs = if (category == null) sorted else sorted.filter { it.category == category },
            selectedCategory = category,
            openCount = needs.count { it.status == NeedStatus.OPEN },
            inProgressCount = needs.count { it.status == NeedStatus.IN_PROGRESS },
            resolvedCount = needs.count { it.status == NeedStatus.RESOLVED },
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), HomeUiState())

    init {
        load(LoadState.LOADING)
    }

    fun refresh() = load(LoadState.REFRESHING)

    fun retry() = load(LoadState.LOADING)

    fun selectCategory(category: NeedCategory?) {
        selectedCategory.value = category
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
