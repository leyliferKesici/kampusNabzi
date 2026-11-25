package bilecik.kampusnabzi.data.remote

import bilecik.kampusnabzi.data.remote.dto.ErrorResponse
import kotlinx.serialization.json.Json
import retrofit2.HttpException

/**
 * Backend'in standart hata zarfından (`{"error": {"code", "message"}}`) üretilen istisna.
 * [message] kullanıcıya gösterilebilecek Türkçe açıklamadır.
 */
class ApiException(
    val httpStatus: Int,
    val code: String?,
    override val message: String?,
) : Exception(message)

/** Retrofit çağrısını çalıştırır; HTTP hatasını [ApiException]'a çevirir. Bağlantı hataları olduğu gibi fırlar. */
internal suspend fun <T> apiCall(json: Json, block: suspend () -> T): T =
    try {
        block()
    } catch (e: HttpException) {
        throw e.toApiException(json)
    }

internal fun HttpException.toApiException(json: Json): ApiException {
    val body = response()?.errorBody()?.string()
    val error = body?.let { runCatching { json.decodeFromString<ErrorResponse>(it).error }.getOrNull() }
    return ApiException(httpStatus = code(), code = error?.code, message = error?.message)
}
