package bilecik.kampusnabzi.ui.components

import androidx.annotation.StringRes
import bilecik.kampusnabzi.R
import bilecik.kampusnabzi.data.model.ReportReason
import bilecik.kampusnabzi.data.model.ReportTargetType

// Bildirim modelinin ekrana ait metin ve emoji eşlemeleri; model saf Kotlin kalsın diye burada.

@get:StringRes
val ReportReason.labelRes: Int
    get() = when (this) {
        ReportReason.INAPPROPRIATE -> R.string.report_reason_inappropriate
        ReportReason.PERSONAL_INFO -> R.string.report_reason_personal_info
        ReportReason.MISLEADING -> R.string.report_reason_misleading
        ReportReason.SPAM -> R.string.report_reason_spam
        ReportReason.BUG -> R.string.report_reason_bug
        ReportReason.OTHER -> R.string.report_reason_other
    }

val ReportReason.emoji: String
    get() = when (this) {
        ReportReason.INAPPROPRIATE -> "🚫"
        ReportReason.PERSONAL_INFO -> "🔒"
        ReportReason.MISLEADING -> "❓"
        ReportReason.SPAM -> "🔁"
        ReportReason.BUG -> "🐞"
        ReportReason.OTHER -> "💬"
    }

@get:StringRes
val ReportTargetType.labelRes: Int
    get() = when (this) {
        ReportTargetType.NEED -> R.string.report_target_need
        ReportTargetType.CLUB -> R.string.report_target_club
        ReportTargetType.EVENT -> R.string.report_target_event
        ReportTargetType.APP -> R.string.report_target_app
    }
