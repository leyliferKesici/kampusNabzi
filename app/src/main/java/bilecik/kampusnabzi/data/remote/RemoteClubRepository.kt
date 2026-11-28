package bilecik.kampusnabzi.data.remote

import bilecik.kampusnabzi.data.model.Club
import bilecik.kampusnabzi.data.model.ClubDraft
import bilecik.kampusnabzi.data.model.ClubEvent
import bilecik.kampusnabzi.data.model.ClubLink
import bilecik.kampusnabzi.data.model.EventDraft
import bilecik.kampusnabzi.data.remote.dto.ClubDto
import bilecik.kampusnabzi.data.remote.dto.ClubLinkDto
import bilecik.kampusnabzi.data.remote.dto.ClubRequest
import bilecik.kampusnabzi.data.remote.dto.CreateEventRequest
import bilecik.kampusnabzi.data.remote.dto.EventDto
import bilecik.kampusnabzi.data.remote.dto.UpdateEventRequest
import bilecik.kampusnabzi.data.repository.ClubRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.update
import kotlinx.serialization.json.Json

/**
 * Backend'e bağlı kulüp repository'si. Kulüpler ve etkinlikler bellekte tutulur; yazma
 * işlemlerinin yanıtı bu önbelleğe işlenir, böylece ekranlar anında güncellenir.
 *
 * Sözleşme §5.3: yetkisiz işlemde gelen `403 FORBIDDEN_NOT_OWNER`, [ClubRepository]'nin
 * beklediği [IllegalStateException]'a çevrilir.
 */
class RemoteClubRepository(
    private val api: ClubApi,
    private val json: Json = ApiFactory.json,
) : ClubRepository {

    private val clubs = MutableStateFlow<List<Club>>(emptyList())
    private val events = MutableStateFlow<List<ClubEvent>>(emptyList())

    override fun observeClubs(): Flow<List<Club>> = clubs

    override fun observeClub(id: String): Flow<Club?> =
        clubs
            .map { list -> list.firstOrNull { it.id == id } }
            .onStart { if (clubs.value.none { it.id == id }) fetchClub(id) }

    override fun observeEvents(): Flow<List<ClubEvent>> = events

    override suspend fun refresh() {
        val clubList = apiCall(json) { api.listClubs() }.items.map(ClubDto::toDomain)
        val eventList = apiCall(json) { api.listEvents() }.items.map(EventDto::toDomain)
        clubs.value = clubList
        events.value = eventList.sortedBy { it.startsAtMillis }
    }

    override suspend fun toggleAttendance(eventId: String) {
        upsertEvent(apiCall(json) { api.toggleAttendance(eventId) }.toDomain())
    }

    override suspend fun createClub(draft: ClubDraft): Club {
        val club = apiCall(json) { api.createClub(draft.toRequest()) }.toDomain()
        upsertClub(club)
        return club
    }

    override suspend fun createEvent(draft: EventDraft): ClubEvent {
        val request = CreateEventRequest(
            clubId = draft.clubId,
            title = draft.title.trim(),
            startsAtMillis = draft.startsAtMillis,
            description = draft.description.trim(),
            location = draft.location.trim(),
        )
        val event = ownerCall { api.createEvent(request) }.toDomain()
        upsertEvent(event)
        return event
    }

    override suspend fun updateClub(id: String, draft: ClubDraft): Club {
        val club = ownerCall { api.updateClub(id, draft.toRequest()) }.toDomain()
        upsertClub(club)
        return club
    }

    override suspend fun deleteClub(id: String) {
        ownerCall { api.deleteClub(id) }
        clubs.update { list -> list.filterNot { it.id == id } }
        events.update { list -> list.filterNot { it.clubId == id } }
    }

    override suspend fun updateEvent(id: String, draft: EventDraft): ClubEvent {
        val request = UpdateEventRequest(
            title = draft.title.trim(),
            description = draft.description.trim(),
            location = draft.location.trim(),
            startsAtMillis = draft.startsAtMillis,
        )
        val event = ownerCall { api.updateEvent(id, request) }.toDomain()
        upsertEvent(event)
        return event
    }

    override suspend fun deleteEvent(id: String) {
        ownerCall { api.deleteEvent(id) }
        events.update { list -> list.filterNot { it.id == id } }
    }

    // Yönetici işlemlerinden sonra önbelleği günceller (RemoteAdminRepository çağırır).

    internal fun onClubChanged(club: Club) = upsertClub(club)

    internal fun onEventChanged(event: ClubEvent) = upsertEvent(event)

    internal fun onClubRemoved(id: String) {
        clubs.update { list -> list.filterNot { it.id == id } }
        events.update { list -> list.filterNot { it.clubId == id } }
    }

    internal fun onEventRemoved(id: String) {
        events.update { list -> list.filterNot { it.id == id } }
    }

    /** Sahiplik gerektiren çağrı: 403, [IllegalStateException] olarak fırlatılır (§5.3). */
    private suspend fun <T> ownerCall(block: suspend () -> T): T =
        try {
            apiCall(json, block)
        } catch (e: ApiException) {
            if (e.httpStatus == 403) throw IllegalStateException(e.message, e) else throw e
        }

    /** Önbellekte olmayan kulübü çeker. 404 veya bağlantı hatasında sessiz kalır; ekran "bulunamadı" gösterir. */
    private suspend fun fetchClub(id: String) {
        try {
            upsertClub(apiCall(json) { api.getClub(id) }.toDomain())
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            // Yok sayılır: bkz. fonksiyon açıklaması.
        }
    }

    private fun upsertClub(club: Club) {
        clubs.update { list ->
            if (list.any { it.id == club.id }) list.map { if (it.id == club.id) club else it } else list + club
        }
    }

    private fun upsertEvent(event: ClubEvent) {
        events.update { list ->
            val updated = if (list.any { it.id == event.id }) {
                list.map { if (it.id == event.id) event else it }
            } else {
                list + event
            }
            updated.sortedBy { it.startsAtMillis }
        }
    }
}

private fun ClubDraft.toRequest() = ClubRequest(
    name = name.trim(),
    description = description.trim(),
    category = category,
    links = links.map { ClubLinkDto(it.type, it.url.trim()) },
)

internal fun ClubDto.toDomain() = Club(
    id = id,
    name = name,
    description = description,
    category = category,
    memberCount = memberCount,
    foundedTerm = foundedTerm,
    links = links.map { ClubLink(it.type, it.url) },
    isVerified = isVerified,
    isMine = isMine,
)

internal fun EventDto.toDomain() = ClubEvent(
    id = id,
    clubId = clubId,
    title = title,
    description = description,
    location = location,
    startsAtMillis = startsAtMillis,
    attendeeCount = attendeeCount,
    isAttending = isAttending,
    isVerified = isVerified,
)
