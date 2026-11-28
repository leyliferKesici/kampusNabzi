package bilecik.kampusnabzi.data.remote

import bilecik.kampusnabzi.data.remote.dto.ClubDto
import bilecik.kampusnabzi.data.remote.dto.ClubListResponse
import bilecik.kampusnabzi.data.remote.dto.ClubRequest
import bilecik.kampusnabzi.data.remote.dto.CreateEventRequest
import bilecik.kampusnabzi.data.remote.dto.EventDto
import bilecik.kampusnabzi.data.remote.dto.EventListResponse
import bilecik.kampusnabzi.data.remote.dto.UpdateEventRequest
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.Path

/** Backend kulüp ve etkinlik uç noktaları (docs/api-contract.md §3.6–3.7). `X-Client-Token` başlığını interceptor ekler. */
interface ClubApi {

    /** §3.6.1: limit verilmediği için tüm kulüpler gelir. */
    @GET("api/v1/clubs")
    suspend fun listClubs(): ClubListResponse

    /** §3.6.2: yoksa 404 CLUB_NOT_FOUND. */
    @GET("api/v1/clubs/{id}")
    suspend fun getClub(@Path("id") id: String): ClubDto

    /** §3.6.3: 201, isVerified=false. */
    @POST("api/v1/clubs")
    suspend fun createClub(@Body body: ClubRequest): ClubDto

    /** §3.6.4: yalnızca sahibi (değilse 403); isVerified=false olur. */
    @PATCH("api/v1/clubs/{id}")
    suspend fun updateClub(@Path("id") id: String, @Body body: ClubRequest): ClubDto

    /** §3.6.5: 204; kulübün etkinlikleri de silinir. */
    @DELETE("api/v1/clubs/{id}")
    suspend fun deleteClub(@Path("id") id: String)

    /** §3.7.1: yalnızca yaklaşan etkinlikler, startsAtMillis artan. */
    @GET("api/v1/events")
    suspend fun listEvents(): EventListResponse

    /** §3.7.3: 201; yalnızca kulübün sahibi (değilse 403); geçmiş tarih 400. */
    @POST("api/v1/events")
    suspend fun createEvent(@Body body: CreateEventRequest): EventDto

    /** §3.7.4: yalnızca kulübün sahibi; isVerified=false olur. */
    @PATCH("api/v1/events/{id}")
    suspend fun updateEvent(@Path("id") id: String, @Body body: UpdateEventRequest): EventDto

    /** §3.7.5: 204. */
    @DELETE("api/v1/events/{id}")
    suspend fun deleteEvent(@Path("id") id: String)

    /** §3.7.6: TOGGLE; katılmıyorsa katılır, katılıyorsa geri alır. */
    @POST("api/v1/events/{id}/attendance")
    suspend fun toggleAttendance(@Path("id") id: String): EventDto
}
