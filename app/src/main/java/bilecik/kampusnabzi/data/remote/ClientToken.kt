package bilecik.kampusnabzi.data.remote

import android.content.SharedPreferences
import androidx.core.content.edit
import okhttp3.Interceptor
import okhttp3.Response
import java.util.UUID

/**
 * Uygulama ilk açıldığında üretilen anonim istemci anahtarı. Kişiyle ilişkilendirilmez;
 * backend yalnızca özetini tutar ve "bu ihtiyaç benim mi / destek verdim mi?" sorularını cevaplar.
 */
class ClientTokenProvider(private val prefs: SharedPreferences) {

    val token: String by lazy {
        prefs.getString(KEY, null) ?: newToken().also { prefs.edit { putString(KEY, it) } }
    }

    companion object {
        private const val KEY = "client_token"

        /** İki UUID: sözleşmedeki 16–128 karakter sınırına uyar (73 karakter). */
        fun newToken(): String = "${UUID.randomUUID()}-${UUID.randomUUID()}"
    }
}

/** Her isteğe `X-Client-Token` başlığını ekler. */
class ClientTokenInterceptor(private val tokenProvider: ClientTokenProvider) : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response =
        chain.proceed(
            chain.request().newBuilder()
                .header("X-Client-Token", tokenProvider.token)
                .build(),
        )
}
