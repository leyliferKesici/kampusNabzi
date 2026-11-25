package bilecik.kampusnabzi.data.repository

import bilecik.kampusnabzi.data.model.Club
import bilecik.kampusnabzi.data.model.ClubDraft
import bilecik.kampusnabzi.data.model.ClubEvent
import bilecik.kampusnabzi.data.model.EventDraft
import kotlinx.coroutines.flow.Flow

interface ClubRepository {

    fun observeClubs(): Flow<List<Club>>

    /** Tek bir kulüp; bulunamazsa `null`. */
    fun observeClub(id: String): Flow<Club?>

    /** Tüm kulüplerin etkinlikleri, başlangıç zamanına göre sıralı. */
    fun observeEvents(): Flow<List<ClubEvent>>

    /** Verileri kaynaktan yeniden çeker. Ağ hatasında istisna fırlatır. */
    suspend fun refresh()

    /** Katılıyorsa katılımı geri alır, katılmıyorsa katılır. */
    suspend fun toggleAttendance(eventId: String)

    /** Yeni kulüp ekler. Eklenen kulüp doğrulanmamış ve ekleyene ait olarak işaretlenir. */
    suspend fun createClub(draft: ClubDraft): Club

    /**
     * Kulübe yeni etkinlik ekler. Yalnızca kulübü ekleyen kişi (`Club.isMine`) ekleyebilir;
     * aksi halde [IllegalStateException] fırlatır. Eklenen etkinlik doğrulanmamış olur.
     */
    suspend fun createEvent(draft: EventDraft): ClubEvent

    // Düzenleme ve silme yalnızca kulübün sahibine açıktır; aksi halde IllegalStateException.
    // Düzenlenen içerik yeniden doğrulanmamış olur.

    suspend fun updateClub(id: String, draft: ClubDraft): Club

    /** Kulübü ve tüm etkinliklerini siler. */
    suspend fun deleteClub(id: String)

    /** Etkinliği günceller. Etkinliğin kulübü değiştirilemez; `draft.clubId` yok sayılır. */
    suspend fun updateEvent(id: String, draft: EventDraft): ClubEvent

    suspend fun deleteEvent(id: String)
}
