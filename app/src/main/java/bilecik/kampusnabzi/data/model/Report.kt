package bilecik.kampusnabzi.data.model

/** Neyin bildirildiği. [APP] içerikten bağımsız uygulama hatası bildirimidir. */
enum class ReportTargetType { NEED, CLUB, EVENT, APP }

enum class ReportReason {
    INAPPROPRIATE,
    PERSONAL_INFO,
    MISLEADING,
    SPAM,
    BUG,
    OTHER,
    ;

    companion object {
        /** İçerik bildirirken seçilebilen nedenler. */
        val forContent = listOf(INAPPROPRIATE, PERSONAL_INFO, MISLEADING, SPAM, OTHER)

        /** Uygulama hatası bildirirken seçilebilen nedenler. */
        val forApp = listOf(BUG, OTHER)

        fun optionsFor(type: ReportTargetType) = if (type == ReportTargetType.APP) forApp else forContent
    }
}

/** Kullanıcının gönderdiği bildirim. [targetId] uygulama hatasında `null` olur. */
data class ReportDraft(
    val targetType: ReportTargetType,
    val targetId: String?,
    val reason: ReportReason,
    val description: String,
) {
    companion object {
        const val DESCRIPTION_MIN = 10
        const val DESCRIPTION_MAX = 300
    }
}

/**
 * Yönetici panelinde görünen bildirim. Kişiler gerçek kimlikle değil, anonim anahtardan
 * türetilen sabit bir takma kodla gösterilir (ör. `#A7F3K2`); kimlik öğrenilemez ama aynı
 * kişinin tekrar eden davranışı görülebilir.
 */
data class Report(
    val id: String,
    val targetType: ReportTargetType,
    val targetId: String?,
    /** Bildirilen içeriğin başlığı ya da adı; içerik kaldırıldıysa veya uygulama hatasıysa `null`. */
    val targetTitle: String?,
    val reason: ReportReason,
    val description: String,
    /** Bildiren kişinin takma kodu. */
    val reporterCode: String,
    /** Bildiren kişinin şimdiye kadar yaptığı toplam bildirim sayısı. */
    val reporterReportCount: Int,
    /** İçeriği paylaşanın takma kodu; resmi (sahipsiz) içerikte ve uygulama hatasında `null`. */
    val authorCode: String?,
    /** Paylaşanın içerikleri hakkında yapılmış toplam bildirim sayısı. */
    val authorReportedCount: Int,
    val createdAtMillis: Long,
)
