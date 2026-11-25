package bilecik.kampusnabzi.data.remote

import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import java.util.concurrent.TimeUnit

object ApiFactory {

    /** Sunucu yeni alan eklerse uygulama bozulmasın diye bilinmeyen alanlar yok sayılır. */
    val json = Json { ignoreUnknownKeys = true }

    fun needApi(baseUrl: String, tokenProvider: ClientTokenProvider): NeedApi {
        val client = OkHttpClient.Builder()
            .addInterceptor(ClientTokenInterceptor(tokenProvider))
            .connectTimeout(10, TimeUnit.SECONDS)
            .readTimeout(15, TimeUnit.SECONDS)
            .build()

        return Retrofit.Builder()
            // Retrofit adresin "/" ile bitmesini şart koşar.
            .baseUrl(if (baseUrl.endsWith("/")) baseUrl else "$baseUrl/")
            .client(client)
            .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
            .build()
            .create(NeedApi::class.java)
    }
}
