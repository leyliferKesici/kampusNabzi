package bilecik.kampusnabzi.ui.feature.home

import bilecik.kampusnabzi.MainDispatcherRule
import bilecik.kampusnabzi.data.fake.FakeNeedRepository
import bilecik.kampusnabzi.data.model.NeedCategory
import bilecik.kampusnabzi.data.model.NeedStatus
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class HomeViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val repository = FakeNeedRepository(latencyMillis = 0)

    @Test
    fun loadsNeeds_withResolvedOnesLast() = runTest {
        val viewModel = HomeViewModel(repository)
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect {} }

        val state = viewModel.uiState.value
        assertFalse(state.isLoading)
        assertEquals(9, state.needs.size)
        val firstResolvedIndex = state.needs.indexOfFirst { it.status == NeedStatus.RESOLVED }
        assertTrue(state.needs.drop(firstResolvedIndex).all { it.status == NeedStatus.RESOLVED })
        assertEquals(5, state.openCount)
        assertEquals(2, state.inProgressCount)
        assertEquals(2, state.resolvedCount)
    }

    @Test
    fun selectCategory_filtersList_butKeepsTotals() = runTest {
        val viewModel = HomeViewModel(repository)
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect {} }

        viewModel.selectCategory(NeedCategory.ACADEMIC)

        val state = viewModel.uiState.value
        assertEquals(NeedCategory.ACADEMIC, state.selectedCategory)
        assertEquals(2, state.needs.size)
        assertTrue(state.needs.all { it.category == NeedCategory.ACADEMIC })
        assertEquals(5, state.openCount)

        viewModel.selectCategory(null)
        assertEquals(9, viewModel.uiState.value.needs.size)
    }
}
