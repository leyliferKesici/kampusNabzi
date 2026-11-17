package bilecik.kampusnabzi.data.model

data class Club(
    val id: String,
    val name: String,
    val description: String,
    val category: ClubCategory,
    val memberCount: Int,
)

enum class ClubCategory {
    TECHNOLOGY,
    SCIENCE,
    ARTS,
    CULTURE,
    SPORTS,
    SOCIAL,
}

/** Kulüp etkinliği. Katılım, ihtiyaçlardaki destek gibi anonim tutulur. */
data class ClubEvent(
    val id: String,
    val clubId: String,
    val title: String,
    val description: String,
    val location: String,
    val startsAtMillis: Long,
    val attendeeCount: Int,
    val isAttending: Boolean,
)
