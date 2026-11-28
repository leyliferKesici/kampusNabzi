package bilecik.kampusnabzi.data.fake

import bilecik.kampusnabzi.data.model.Club
import bilecik.kampusnabzi.data.model.ClubDraft
import bilecik.kampusnabzi.data.model.ClubEvent
import bilecik.kampusnabzi.data.model.EventDraft
import bilecik.kampusnabzi.data.repository.ClubRepository
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import java.util.UUID

/** Backend hazır olana kadar bellekte çalışan kulüp repository'si. */
class FakeClubRepository(
    initialClubs: List<Club> = SampleClubs.clubs,
    initialEvents: List<ClubEvent> = SampleEvents.create(),
    private val latencyMillis: Long = 600,
) : ClubRepository {

    private val clubs = MutableStateFlow(initialClubs)
    private val events = MutableStateFlow(initialEvents.sortedBy { it.startsAtMillis })

    override fun observeClubs(): Flow<List<Club>> = clubs

    override fun observeClub(id: String): Flow<Club?> =
        clubs.map { list -> list.firstOrNull { it.id == id } }

    override fun observeEvents(): Flow<List<ClubEvent>> = events

    override suspend fun refresh() {
        delay(latencyMillis)
    }

    override suspend fun toggleAttendance(eventId: String) {
        events.update { list ->
            list.map { event ->
                when {
                    event.id != eventId -> event
                    event.isAttending -> event.copy(isAttending = false, attendeeCount = event.attendeeCount - 1)
                    else -> event.copy(isAttending = true, attendeeCount = event.attendeeCount + 1)
                }
            }
        }
    }

    override suspend fun createClub(draft: ClubDraft): Club {
        delay(latencyMillis)
        val club = Club(
            id = UUID.randomUUID().toString(),
            name = draft.name.trim(),
            description = draft.description.trim(),
            category = draft.category,
            memberCount = 1,
            links = draft.links.map { it.copy(url = it.url.trim()) },
            isVerified = false,
            isMine = true,
        )
        clubs.update { it + club }
        return club
    }

    override suspend fun createEvent(draft: EventDraft): ClubEvent {
        delay(latencyMillis)
        requireOwnClub(draft.clubId)
        val event = ClubEvent(
            id = UUID.randomUUID().toString(),
            clubId = draft.clubId,
            title = draft.title.trim(),
            description = draft.description.trim(),
            location = draft.location.trim(),
            startsAtMillis = draft.startsAtMillis,
            attendeeCount = 0,
            isAttending = false,
            isVerified = false,
        )
        events.update { (it + event).sortedBy { e -> e.startsAtMillis } }
        return event
    }

    override suspend fun updateClub(id: String, draft: ClubDraft): Club {
        delay(latencyMillis)
        val updated = requireOwnClub(id).copy(
            name = draft.name.trim(),
            description = draft.description.trim(),
            category = draft.category,
            links = draft.links.map { it.copy(url = it.url.trim()) },
            isVerified = false,
        )
        clubs.update { list -> list.map { if (it.id == id) updated else it } }
        return updated
    }

    override suspend fun deleteClub(id: String) {
        delay(latencyMillis)
        requireOwnClub(id)
        clubs.update { list -> list.filterNot { it.id == id } }
        events.update { list -> list.filterNot { it.clubId == id } }
    }

    override suspend fun updateEvent(id: String, draft: EventDraft): ClubEvent {
        delay(latencyMillis)
        val event = events.value.firstOrNull { it.id == id }
        checkNotNull(event) { "Etkinlik bulunamadı." }
        requireOwnClub(event.clubId)
        val updated = event.copy(
            title = draft.title.trim(),
            description = draft.description.trim(),
            location = draft.location.trim(),
            startsAtMillis = draft.startsAtMillis,
            isVerified = false,
        )
        events.update { list -> list.map { if (it.id == id) updated else it }.sortedBy { it.startsAtMillis } }
        return updated
    }

    override suspend fun deleteEvent(id: String) {
        delay(latencyMillis)
        val event = events.value.firstOrNull { it.id == id }
        checkNotNull(event) { "Etkinlik bulunamadı." }
        requireOwnClub(event.clubId)
        events.update { list -> list.filterNot { it.id == id } }
    }

    // Yönetici işlemleri: yalnızca FakeAdminRepository çağırır, sahiplik kontrolü yapılmaz.

    fun markClubVerified(id: String) {
        requireClub(id)
        clubs.update { list -> list.map { if (it.id == id) it.copy(isVerified = true) else it } }
    }

    fun removeClubByAdmin(id: String) {
        requireClub(id)
        clubs.update { list -> list.filterNot { it.id == id } }
        events.update { list -> list.filterNot { it.clubId == id } }
    }

    fun markEventVerified(id: String) {
        requireEvent(id)
        events.update { list -> list.map { if (it.id == id) it.copy(isVerified = true) else it } }
    }

    fun removeEventByAdmin(id: String) {
        requireEvent(id)
        events.update { list -> list.filterNot { it.id == id } }
    }

    private fun requireClub(id: String) =
        check(clubs.value.any { it.id == id }) { "Kulüp bulunamadı." }

    private fun requireEvent(id: String) =
        check(events.value.any { it.id == id }) { "Etkinlik bulunamadı." }

    private fun requireOwnClub(clubId: String): Club {
        val club = clubs.value.firstOrNull { it.id == clubId }
        check(club != null && club.isMine) { "Bu işlemi yalnızca kulübü ekleyen kişi yapabilir." }
        return club
    }
}
