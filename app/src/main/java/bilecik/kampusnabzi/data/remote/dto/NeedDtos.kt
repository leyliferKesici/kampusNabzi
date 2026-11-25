package bilecik.kampusnabzi.data.remote.dto

import bilecik.kampusnabzi.data.model.NeedCategory
import bilecik.kampusnabzi.data.model.NeedStatus
import kotlinx.serialization.Serializable

// Backend sözleşmesi: backend dalındaki docs/api-contract.md. Alan adları birebir aynı tutulmalı.

@Serializable
data class NeedDto(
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

@Serializable
data class PulseDto(
    val openCount: Int,
    val inProgressCount: Int,
    val resolvedCount: Int,
)

@Serializable
data class NeedListResponse(
    val items: List<NeedDto>,
    val pulse: PulseDto,
)

@Serializable
data class CreateNeedRequest(
    val title: String,
    val description: String,
    val category: NeedCategory,
)

@Serializable
data class UpdateStatusRequest(val status: NeedStatus)

@Serializable
data class ErrorResponse(val error: ErrorBody)

@Serializable
data class ErrorBody(
    val code: String,
    val message: String,
    val details: List<ErrorDetail>? = null,
)

@Serializable
data class ErrorDetail(
    val field: String,
    val message: String,
)
