package bilecik.kampusnabzi.ui.feature.detail

import bilecik.kampusnabzi.MainDispatcherRule
import bilecik.kampusnabzi.data.fake.FakeNeedRepository
import bilecik.kampusnabzi.data.model.NeedStatus
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class NeedDetailViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val repository = FakeNeedRepository(latencyMillis = 0)

    @Test
    fun toggleSupport_updatesCountAndFlag() = runTest {
        val viewModel = NeedDetailViewModel("kutuphane-24-saat", repository)
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect {} }
        val before = viewModel.uiState.value.need!!

        viewModel.toggleSupport()

        val after = viewModel.uiState.value.need!!
        assertTrue(after.isSupportedByMe)
        assertEquals(before.supportCount + 1, after.supportCount)
    }

    @Test
    fun updateStatus_onOthersNeed_showsError() = runTest {
        val viewModel = NeedDetailViewModel("kutuphane-24-saat", repository)
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect {} }

        viewModel.updateStatus(NeedStatus.RESOLVED)

        assertTrue(viewModel.uiState.value.hasError)
        assertEquals(NeedStatus.OPEN, viewModel.uiState.value.need!!.status)

        viewModel.errorShown()
        assertFalse(viewModel.uiState.value.hasError)
    }

    @Test
    fun unknownId_yieldsNoNeed() = runTest {
        val viewModel = NeedDetailViewModel("olmayan-id", repository)
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect {} }

        assertFalse(viewModel.uiState.value.isLoading)
        assertNull(viewModel.uiState.value.need)
    }
}
