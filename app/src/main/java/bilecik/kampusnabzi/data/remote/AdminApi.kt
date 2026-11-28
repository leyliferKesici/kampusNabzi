package bilecik.kampusnabzi.data.remote

import bilecik.kampusnabzi.data.remote.dto.AdminSessionResponse
import bilecik.kampusnabzi.data.remote.dto.ClubDto
import bilecik.kampusnabzi.data.remote.dto.EventDto
import bilecik.kampusnabzi.data.remote.dto.ReportListResponse
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.Path

/**
 * Backend yönetici uç noktaları (docs/api-contract.md §3.8). Anahtar her istekte
 * `X-Admin-Key` başlığıyla gider; eksik veya hatalıysa 401 ADMIN_AUTH_REQUIRED.
 */
interface AdminApi {

    /** §3.8.1: 200 {ok:true} / 401 / 429. */
    @POST("api/v1/admin/session")
    suspend fun createSession(@Header(ADMIN_KEY_HEADER) key: String): AdminSessionResponse

    /** §3.8.2: gövdesiz gönderilir, varsayılan isVerified=true. */
    @PATCH("api/v1/admin/clubs/{id}/verify")
    suspend fun verifyClub(@Header(ADMIN_KEY_HEADER) key: String, @Path("id") id: String): ClubDto

    @PATCH("api/v1/admin/events/{id}/verify")
    suspend fun verifyEvent(@Header(ADMIN_KEY_HEADER) key: String, @Path("id") id: String): EventDto

    /** 204; kulüp etkinlikleriyle birlikte silinir. */
    @DELETE("api/v1/admin/clubs/{id}")
    suspend fun removeClub(@Header(ADMIN_KEY_HEADER) key: String, @Path("id") id: String)

    @DELETE("api/v1/admin/events/{id}")
    suspend fun removeEvent(@Header(ADMIN_KEY_HEADER) key: String, @Path("id") id: String)

    @DELETE("api/v1/admin/needs/{id}")
    suspend fun removeNeed(@Header(ADMIN_KEY_HEADER) key: String, @Path("id") id: String)

    /** Açık bildirimler, en yeni önce (önerilen sözleşme). */
    @GET("api/v1/admin/reports")
    suspend fun listReports(@Header(ADMIN_KEY_HEADER) key: String): ReportListResponse

    /** Bildirimi kapatır; 204, yoksa 404 REPORT_NOT_FOUND (önerilen sözleşme). */
    @PATCH("api/v1/admin/reports/{id}/resolve")
    suspend fun resolveReport(@Header(ADMIN_KEY_HEADER) key: String, @Path("id") id: String)

    companion object {
        const val ADMIN_KEY_HEADER = "X-Admin-Key"
    }
}
