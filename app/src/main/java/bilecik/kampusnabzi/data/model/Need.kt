package bilecik.kampusnabzi.data.model

/**
 * Uygulamanın ana modeli. Bilerek kişisel veri içermez: kimin paylaştığı yerine
 * yalnızca "benim mi?" bilgisi tutulur.
 *
 * Saf Kotlin tutulur (Android sınıfı yok) ki ileride iOS ile paylaşılabilsin.
 */
data class Need(
    val id: String,
    val title: String,
    val description: String,
    val category: NeedCategory,
    val status: NeedStatus,
    val supportCount: Int,
    val isSupportedByMe: Boolean,
    val isMine: Boolean,
    val createdAtMillis: Long,
)

/** Yeni ihtiyaç oluştururken kullanıcıdan alınan alanlar. */
data class NeedDraft(
    val title: String,
    val description: String,
    val category: NeedCategory,
) {
    companion object {
        const val TITLE_MIN = 5
        const val TITLE_MAX = 80
        const val DESCRIPTION_MIN = 10
        const val DESCRIPTION_MAX = 500
    }
}
