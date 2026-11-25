package bilecik.kampusnabzi.data.remote

import bilecik.kampusnabzi.data.remote.dto.CreateNeedRequest
import bilecik.kampusnabzi.data.remote.dto.NeedDto
import bilecik.kampusnabzi.data.remote.dto.NeedListResponse
import bilecik.kampusnabzi.data.remote.dto.UpdateStatusRequest
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.Path

/** Backend ihtiyaç uç noktaları (docs/api-contract.md §3). `X-Client-Token` başlığını interceptor ekler. */
interface NeedApi {

    @GET("api/v1/needs")
    suspend fun listNeeds(): NeedListResponse

    @GET("api/v1/needs/{id}")
    suspend fun getNeed(@Path("id") id: String): NeedDto

    @POST("api/v1/needs")
    suspend fun createNeed(@Body body: CreateNeedRequest): NeedDto

    /** Destek yoksa ekler, varsa geri alır; güncel ihtiyacı döner. */
    @POST("api/v1/needs/{id}/support")
    suspend fun toggleSupport(@Path("id") id: String): NeedDto

    @PATCH("api/v1/needs/{id}/status")
    suspend fun updateStatus(@Path("id") id: String, @Body body: UpdateStatusRequest): NeedDto
}
