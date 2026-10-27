package bilecik.kampusnabzi.ui.feature.create

import bilecik.kampusnabzi.MainDispatcherRule
import bilecik.kampusnabzi.data.fake.FakeNeedRepository
import bilecik.kampusnabzi.data.model.NeedCategory
import bilecik.kampusnabzi.data.model.NeedDraft
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class CreateNeedViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val repository = FakeNeedRepository(latencyMillis = 0)
    private val viewModel = CreateNeedViewModel(repository)

    @Test
    fun canSubmit_requiresAllFieldsValid() {
        assertFalse(viewModel.uiState.value.canSubmit)

        viewModel.onTitleChange("Kısa")
        viewModel.onDescriptionChange("Yeterince uzun bir açıklama")
        viewModel.onCategorySelect(NeedCategory.ACADEMIC)
        assertFalse("Başlık en az 5 karakter olmalı", viewModel.uiState.value.canSubmit)

        viewModel.onTitleChange("Yeterli başlık")
        assertTrue(viewModel.uiState.value.canSubmit)
    }

    @Test
    fun onTitleChange_truncatesAtMaxLength() {
        viewModel.onTitleChange("a".repeat(NeedDraft.TITLE_MAX + 20))

        assertEquals(NeedDraft.TITLE_MAX, viewModel.uiState.value.title.length)
    }

    @Test
    fun submit_createsNeedAndExposesId() = runTest {
        viewModel.onTitleChange("Hafta sonu kütüphane")
        viewModel.onDescriptionChange("Hafta sonları da açık olsun")
        viewModel.onCategorySelect(NeedCategory.ACADEMIC)

        viewModel.submit()

        val createdId = viewModel.uiState.value.createdNeedId
        assertNotNull(createdId)
        assertEquals(createdId, repository.observeNeeds().first().first().id)
    }

    @Test
    fun submit_withInvalidForm_doesNothing() = runTest {
        viewModel.onTitleChange("Geçerli başlık")

        viewModel.submit()

        assertNull(viewModel.uiState.value.createdNeedId)
        assertEquals(9, repository.observeNeeds().first().size)
    }
}
