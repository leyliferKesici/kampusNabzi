package bilecik.kampusnabzi.data.model

data class Club(
    val id: String,
    val name: String,
    val description: String,
    val category: ClubCategory,
    /** Bilinmiyorsa `null`; uydurma sayı gösterilmez. */
    val memberCount: Int?,
    /** Kuruluş dönemi, ör. "2024-2025 Güz". */
    val foundedTerm: String? = null,
    val links: List<ClubLink> = emptyList(),
    /** Uygulamadan sonradan eklenen kulüpler yönetici onayına kadar doğrulanmamış sayılır. */
    val isVerified: Boolean = true,
    /** Bu kulübü bu cihazdan ben mi ekledim? Etkinlik ekleme yetkisi buna bağlıdır. */
    val isMine: Boolean = false,
)

enum class ClubCategory {
    TECHNOLOGY,
    SCIENCE,
    ARTS,
    CULTURE,
    SPORTS,
    SOCIAL,
}

/** Kulübün ortak iletişim kanalı. Kişisel hesap veya numara için değildir. */
data class ClubLink(
    val type: ClubLinkType,
    val url: String,
)

enum class ClubLinkType {
    INSTAGRAM,
    WHATSAPP,
    ;

    /**
     * Adresin bu türe uygun bir `https` linki olup olmadığını kontrol eder.
     * WhatsApp'ta yalnızca grup ve kanal linkleri kabul edilir; `wa.me` linkleri
     * kişisel telefon numarası içerdiği için reddedilir.
     */
    fun accepts(url: String): Boolean = pattern.matches(url.trim())

    private val pattern: Regex
        get() = when (this) {
            INSTAGRAM -> Regex("""https://(www\.)?instagram\.com/[A-Za-z0-9._]{1,30}/?(\?\S*)?""")
            WHATSAPP -> Regex("""https://(chat\.whatsapp\.com/[A-Za-z0-9]{10,40}|(www\.)?whatsapp\.com/channel/[A-Za-z0-9]{10,40})/?(\?\S*)?""")
        }
}

/** Yeni kulüp eklerken kullanıcıdan alınan alanlar. */
data class ClubDraft(
    val name: String,
    val description: String,
    val category: ClubCategory,
    val links: List<ClubLink>,
) {
    companion object {
        const val NAME_MIN = 3
        const val NAME_MAX = 60
        const val DESCRIPTION_MIN = 20
        const val DESCRIPTION_MAX = 500
        const val LINKS_MIN = 1
        const val LINKS_MAX = 5
    }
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
    /** Uygulamadan sonradan eklenen etkinlikler yönetici onayına kadar doğrulanmamış sayılır. */
    val isVerified: Boolean = true,
)

/** Yeni etkinlik eklerken kullanıcıdan alınan alanlar. */
data class EventDraft(
    val clubId: String,
    val title: String,
    val startsAtMillis: Long,
    val description: String,
    val location: String,
) {
    companion object {
        const val TITLE_MIN = 5
        const val TITLE_MAX = 80
        const val DESCRIPTION_MIN = 10
        const val DESCRIPTION_MAX = 500
        const val LOCATION_MIN = 3
        const val LOCATION_MAX = 80
    }
}
