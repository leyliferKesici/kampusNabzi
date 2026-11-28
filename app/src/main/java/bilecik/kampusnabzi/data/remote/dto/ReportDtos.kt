package bilecik.kampusnabzi.data.remote.dto

import bilecik.kampusnabzi.data.model.ReportReason
import bilecik.kampusnabzi.data.model.ReportTargetType
import kotlinx.serialization.Serializable

// Bildirim uç noktalarının JSON biçimleri. Backend'e önerilen sözleşme: POST /api/v1/reports,
// GET /api/v1/admin/reports, PATCH /api/v1/admin/reports/:id/resolve.
// Backend docs/api-contract.md'ye eklediğinde alan adları buradakilerle birebir aynı olmalı.

@Serializable
data class CreateReportRequest(
    val targetType: ReportTargetType,
    /** Uygulama hatasında (`APP`) `null`. */
    val targetId: String?,
    val reason: ReportReason,
    val description: String,
)

@Serializable
data class CreateReportResponse(
    val id: String,
    val createdAtMillis: Long,
)

/** Yönetici panelindeki bildirim. Kişiler yalnızca takma kodla (ör. `#A7F3K2`) gelir. */
@Serializable
data class ReportDto(
    val id: String,
    val targetType: ReportTargetType,
    val targetId: String? = null,
    val targetTitle: String? = null,
    val reason: ReportReason,
    val description: String,
    val reporterCode: String,
    val reporterReportCount: Int,
    val authorCode: String? = null,
    val authorReportedCount: Int = 0,
    val createdAtMillis: Long,
)

@Serializable
data class ReportListResponse(val items: List<ReportDto>)
