package bilecik.kampusnabzi.data.remote

import bilecik.kampusnabzi.data.model.Report
import bilecik.kampusnabzi.data.model.ReportDraft
import bilecik.kampusnabzi.data.remote.dto.CreateReportRequest
import bilecik.kampusnabzi.data.remote.dto.ReportDto
import bilecik.kampusnabzi.data.repository.ReportRepository
import kotlinx.serialization.json.Json

/** Bildirimleri backend'e gönderir. Sunucunun Türkçe hata mesajı [ApiException] ile ekrana taşınır. */
class RemoteReportRepository(
    private val api: ReportApi,
    private val json: Json = ApiFactory.json,
) : ReportRepository {

    override suspend fun submit(draft: ReportDraft) {
        apiCall(json) {
            api.submit(
                CreateReportRequest(
                    targetType = draft.targetType,
                    targetId = draft.targetId,
                    reason = draft.reason,
                    description = draft.description.trim(),
                ),
            )
        }
    }
}

internal fun ReportDto.toDomain() = Report(
    id = id,
    targetType = targetType,
    targetId = targetId,
    targetTitle = targetTitle,
    reason = reason,
    description = description,
    reporterCode = reporterCode,
    reporterReportCount = reporterReportCount,
    authorCode = authorCode,
    authorReportedCount = authorReportedCount,
    createdAtMillis = createdAtMillis,
)
