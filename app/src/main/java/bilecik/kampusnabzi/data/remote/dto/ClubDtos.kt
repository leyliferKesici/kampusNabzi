package bilecik.kampusnabzi.data.remote.dto

import bilecik.kampusnabzi.data.model.ClubCategory
import bilecik.kampusnabzi.data.model.ClubLinkType
import kotlinx.serialization.Serializable

// Backend sözleşmesi: backend dalındaki docs/api-contract.md (§2.4–2.6, §3.6–3.8).
// Alan adları birebir aynı tutulmalı. Sunucunun ek alanları (createdAtMillis, clubName,
// link id, EventDto.isMine) ignoreUnknownKeys sayesinde yok sayılır.

/** §2.4 `ClubLinkDto`; sunucunun döndürdüğü `id` kullanılmaz. */
@Serializable
data class ClubLinkDto(
    val type: ClubLinkType,
    val url: String,
)

/** §2.4 `ClubDto` (Kotlin `Club`). */
@Serializable
data class ClubDto(
    val id: String,
    val name: String,
    val description: String,
    val category: ClubCategory,
    val memberCount: Int? = null,
    val foundedTerm: String? = null,
    val links: List<ClubLinkDto> = emptyList(),
    val isVerified: Boolean,
    val isMine: Boolean,
)

/** §2.4 `GET /api/v1/clubs` yanıtı. */
@Serializable
data class ClubListResponse(val items: List<ClubDto>)

/** §2.5 `EventDto` (Kotlin `ClubEvent`). */
@Serializable
data class EventDto(
    val id: String,
    val clubId: String,
    val title: String,
    val description: String,
    val location: String,
    val startsAtMillis: Long,
    val attendeeCount: Int,
    val isAttending: Boolean,
    val isVerified: Boolean,
)

/** §2.5 `GET /api/v1/events` yanıtı. */
@Serializable
data class EventListResponse(val items: List<EventDto>)

/** §3.6.3 ve §3.6.4: kulüp ekleme ve düzenleme gövdesi (tam taslak). `memberCount` gönderilmez. */
@Serializable
data class ClubRequest(
    val name: String,
    val description: String,
    val category: ClubCategory,
    val links: List<ClubLinkDto>,
)

/** §3.7.3 etkinlik ekleme gövdesi. */
@Serializable
data class CreateEventRequest(
    val clubId: String,
    val title: String,
    val startsAtMillis: Long,
    val description: String,
    val location: String,
)

/** §3.7.4 etkinlik düzenleme gövdesi; kulüp değiştirilemez. */
@Serializable
data class UpdateEventRequest(
    val title: String,
    val description: String,
    val location: String,
    val startsAtMillis: Long,
)

/** §2.6 `POST /api/v1/admin/session` yanıtı. */
@Serializable
data class AdminSessionResponse(val ok: Boolean)
