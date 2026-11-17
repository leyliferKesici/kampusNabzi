package bilecik.kampusnabzi.data.fake

import bilecik.kampusnabzi.data.model.Club
import bilecik.kampusnabzi.data.model.ClubEvent
import bilecik.kampusnabzi.data.repository.ClubRepository
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update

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
}
