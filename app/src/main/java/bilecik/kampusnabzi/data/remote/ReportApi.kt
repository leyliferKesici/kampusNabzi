package bilecik.kampusnabzi.data.remote

import bilecik.kampusnabzi.data.remote.dto.CreateReportRequest
import bilecik.kampusnabzi.data.remote.dto.CreateReportResponse
import retrofit2.http.Body
import retrofit2.http.POST

/** Kullanıcının bildirim gönderdiği uç nokta. `X-Client-Token` başlığını interceptor ekler. */
interface ReportApi {

    /**
     * 201 → oluşturuldu. 403 CANNOT_REPORT_OWN (kendi içeriği), 404 *_NOT_FOUND,
     * 409 ALREADY_REPORTED (aynı içeriği tekrar), 422 PII_DETECTED, 429 RATE_LIMITED.
     */
    @POST("api/v1/reports")
    suspend fun submit(@Body body: CreateReportRequest): CreateReportResponse
}
