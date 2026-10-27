package bilecik.kampusnabzi.data.repository

import bilecik.kampusnabzi.data.model.Need
import bilecik.kampusnabzi.data.model.NeedDraft
import bilecik.kampusnabzi.data.model.NeedStatus
import kotlinx.coroutines.flow.Flow

/**
 * ViewModel'lerin gördüğü tek veri kapısı. Şimdilik [bilecik.kampusnabzi.data.fake.FakeNeedRepository]
 * kullanılır; backend hazır olduğunda Retrofit tabanlı bir uygulaması eklenecek.
 */
interface NeedRepository {

    /** Tüm ihtiyaçlar; veri değiştikçe yeniden yayınlanır. */
    fun observeNeeds(): Flow<List<Need>>

    /** Tek bir ihtiyaç; bulunamazsa `null`. */
    fun observeNeed(id: String): Flow<Need?>

    /** Verileri kaynaktan yeniden çeker. Ağ hatasında istisna fırlatır. */
    suspend fun refresh()

    suspend fun createNeed(draft: NeedDraft): Need

    /** Destek verilmişse geri alır, verilmemişse destek verir. */
    suspend fun toggleSupport(id: String)

    /** Yalnızca ihtiyacın sahibi çağırabilir. */
    suspend fun updateStatus(id: String, status: NeedStatus)
}
