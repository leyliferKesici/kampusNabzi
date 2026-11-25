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
    initialEvents: List<ClubEvent> = SampleClubs.createEvents(),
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
        val club = clubs.value.firstOrNull { it.id == draft.clubId }
        check(club != null && club.isMine) { "Yalnızca kulübü ekleyen kişi etkinlik ekleyebilir." }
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
}
