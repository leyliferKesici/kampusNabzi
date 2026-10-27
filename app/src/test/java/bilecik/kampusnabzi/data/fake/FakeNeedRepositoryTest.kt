package bilecik.kampusnabzi.data.fake

import bilecik.kampusnabzi.data.model.NeedCategory
import bilecik.kampusnabzi.data.model.NeedDraft
import bilecik.kampusnabzi.data.model.NeedStatus
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

class FakeNeedRepositoryTest {

    private val repository = FakeNeedRepository(latencyMillis = 0, clock = { 1_000L })

    @Test
    fun toggleSupport_addsThenRemovesSupport() = runTest {
        val before = repository.observeNeed("kutuphane-24-saat").first()!!
        assertFalse(before.isSupportedByMe)

        repository.toggleSupport(before.id)
        val supported = repository.observeNeed(before.id).first()!!
        assertTrue(supported.isSupportedByMe)
        assertEquals(before.supportCount + 1, supported.supportCount)

        repository.toggleSupport(before.id)
        val withdrawn = repository.observeNeed(before.id).first()!!
        assertFalse(withdrawn.isSupportedByMe)
        assertEquals(before.supportCount, withdrawn.supportCount)
    }

    @Test
    fun createNeed_addsOwnOpenNeedToTop() = runTest {
        val created = repository.createNeed(
            NeedDraft(title = "  Yeni ihtiyaç  ", description = "Açıklama metni", category = NeedCategory.FOOD),
        )

        val first = repository.observeNeeds().first().first()
        assertEquals(created.id, first.id)
        assertEquals("Yeni ihtiyaç", first.title)
        assertEquals(NeedStatus.OPEN, first.status)
        assertTrue(first.isMine)
        assertTrue(first.isSupportedByMe)
        assertEquals(1, first.supportCount)
        assertEquals(1_000L, first.createdAtMillis)
    }

    @Test
    fun updateStatus_onOthersNeed_fails() = runTest {
        try {
            repository.updateStatus("kutuphane-24-saat", NeedStatus.RESOLVED)
            fail("Başkasının ihtiyacının durumu değiştirilmemeli")
        } catch (expected: IllegalStateException) {
            val need = repository.observeNeed("kutuphane-24-saat").first()!!
            assertEquals(NeedStatus.OPEN, need.status)
        }
    }

    @Test
    fun updateStatus_onOwnNeed_changesStatus() = runTest {
        repository.updateStatus("tasarimci-araniyor", NeedStatus.IN_PROGRESS)

        val need = repository.observeNeed("tasarimci-araniyor").first()!!
        assertEquals(NeedStatus.IN_PROGRESS, need.status)
    }
}
