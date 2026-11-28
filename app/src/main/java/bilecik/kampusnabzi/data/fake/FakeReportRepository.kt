package bilecik.kampusnabzi.data.fake

import bilecik.kampusnabzi.data.model.Report
import bilecik.kampusnabzi.data.model.ReportDraft
import bilecik.kampusnabzi.data.model.ReportReason
import bilecik.kampusnabzi.data.model.ReportTargetType
import bilecik.kampusnabzi.data.repository.ClubRepository
import bilecik.kampusnabzi.data.repository.NeedRepository
import bilecik.kampusnabzi.data.repository.ReportRepository
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import java.util.UUID

/**
 * Backend olmadan çalışan bildirim deposu. Bildirimleri hem kullanıcı tarafı ([submit]) hem de
 * [FakeAdminRepository] kullanır. Kişiler sunucudaki gibi takma kodla gösterilir:
 * bu cihaz [myCode], örnek içeriklerin paylaşanları ise kimliğinden türetilen sabit kodlarla.
 */
class FakeReportRepository(
    private val needs: NeedRepository,
    private val clubs: ClubRepository,
    private val latencyMillis: Long = 500,
    private val clock: () -> Long = System::currentTimeMillis,
    initialReports: List<Report> = SampleReports.create(System.currentTimeMillis()),
    val myCode: String = pseudonym(UUID.randomUUID().toString()),
) : ReportRepository {

    private val reports = MutableStateFlow(initialReports)

    /** Açık bildirimler, en yeni önce. */
    val openReports: StateFlow<List<Report>> = reports.asStateFlow()

    override suspend fun submit(draft: ReportDraft) {
        delay(latencyMillis)
        val target = resolveTarget(draft.targetType, draft.targetId)
        check(target.authorCode != myCode || draft.targetType == ReportTargetType.APP) {
            "Kendi paylaşımını bildiremezsin."
        }
        val alreadyReported = draft.targetType != ReportTargetType.APP && reports.value.any {
            it.reporterCode == myCode && it.targetType == draft.targetType && it.targetId == draft.targetId
        }
        check(!alreadyReported) { "Bu içeriği zaten bildirdin; yönetici inceleyecek." }

        val report = Report(
            id = UUID.randomUUID().toString(),
            targetType = draft.targetType,
            targetId = draft.targetId,
            targetTitle = target.title,
            reason = draft.reason,
            description = draft.description.trim(),
            reporterCode = myCode,
            reporterReportCount = 0,
            authorCode = target.authorCode,
            authorReportedCount = 0,
            createdAtMillis = clock(),
        )
        reports.update { recount(listOf(report) + it) }
    }

    fun resolve(id: String) {
        check(reports.value.any { it.id == id }) { "Bildirim bulunamadı." }
        reports.update { list -> recount(list.filterNot { it.id == id }) }
    }

    /** Kaldırılan içeriğin açık bildirimlerini kapatır. */
    fun resolveTarget(type: ReportTargetType, id: String) {
        reports.update { list -> recount(list.filterNot { it.targetType == type && it.targetId == id }) }
    }

    private data class Target(val title: String?, val authorCode: String?)

    private suspend fun resolveTarget(type: ReportTargetType, id: String?): Target = when (type) {
        ReportTargetType.APP -> Target(title = null, authorCode = null)
        ReportTargetType.NEED -> {
            val need = checkNotNull(needs.observeNeeds().first().firstOrNull { it.id == id }) { "İçerik bulunamadı." }
            Target(need.title, if (need.isMine) myCode else pseudonym(need.id))
        }
        ReportTargetType.CLUB -> {
            val club = checkNotNull(clubs.observeClubs().first().firstOrNull { it.id == id }) { "İçerik bulunamadı." }
            // Resmi kulüplerin sahibi yoktur.
            Target(club.name, if (club.isMine) myCode else null)
        }
        ReportTargetType.EVENT -> {
            val event = checkNotNull(clubs.observeEvents().first().firstOrNull { it.id == id }) { "İçerik bulunamadı." }
            val club = clubs.observeClubs().first().firstOrNull { it.id == event.clubId }
            Target(event.title, if (club?.isMine == true) myCode else null)
        }
    }

    companion object {
        /** Kimlikten sabit, geri çevrilemeyen 6 karakterlik takma kod üretir (sunucudaki HMAC kodunun taklidi). */
        fun pseudonym(seed: String): String {
            val alphabet = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
            var hash = seed.hashCode().toLong() and 0xFFFFFFFFL
            val code = StringBuilder()
            repeat(6) {
                code.append(alphabet[(hash % alphabet.length).toInt()])
                hash = hash / alphabet.length + seed.length * 7919L
            }
            return "#$code"
        }

        /** Takma kodlara göre sayıları yeniden hesaplar; sıralama en yeni önce. */
        internal fun recount(list: List<Report>): List<Report> = list
            .map { report ->
                report.copy(
                    reporterReportCount = list.count { it.reporterCode == report.reporterCode },
                    authorReportedCount = report.authorCode?.let { code -> list.count { it.authorCode == code } } ?: 0,
                )
            }
            .sortedByDescending { it.createdAtMillis }
    }
}

/** Sunumda yönetici panelinin boş kalmaması için örnek bildirimler. */
object SampleReports {
    fun create(nowMillis: Long): List<Report> = FakeReportRepository.recount(
        listOf(
            Report(
                id = "ornek-bildirim-spam",
                targetType = ReportTargetType.NEED,
                targetId = "teknik-cizim-seti",
                targetTitle = "İkinci el teknik çizim seti",
                reason = ReportReason.SPAM,
                description = "Aynı ilan birkaç kez paylaşılmış gibi görünüyor, kontrol edilebilir mi?",
                reporterCode = "#K2P9QM",
                reporterReportCount = 0,
                authorCode = FakeReportRepository.pseudonym("teknik-cizim-seti"),
                authorReportedCount = 0,
                createdAtMillis = nowMillis - 2 * 60 * 60 * 1000L,
            ),
            Report(
                id = "ornek-bildirim-hata",
                targetType = ReportTargetType.APP,
                targetId = null,
                targetTitle = null,
                reason = ReportReason.BUG,
                description = "Takvimde ay değiştirince etkinlik noktaları bir an kayboluyor.",
                reporterCode = "#T7HW4R",
                reporterReportCount = 0,
                authorCode = null,
                authorReportedCount = 0,
                createdAtMillis = nowMillis - 26 * 60 * 60 * 1000L,
            ),
        ),
    )
}
