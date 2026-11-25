package bilecik.kampusnabzi.di

import android.content.Context
import bilecik.kampusnabzi.BuildConfig
import bilecik.kampusnabzi.data.fake.FakeClubRepository
import bilecik.kampusnabzi.data.fake.FakeNeedRepository
import bilecik.kampusnabzi.data.remote.ApiFactory
import bilecik.kampusnabzi.data.remote.ClientTokenProvider
import bilecik.kampusnabzi.data.remote.RemoteNeedRepository
import bilecik.kampusnabzi.data.repository.ClubRepository
import bilecik.kampusnabzi.data.repository.NeedRepository

/**
 * Uygulama genelinde paylaşılan nesneler.
 *
 * `local.properties` içinde `api.baseUrl` tanımlıysa ihtiyaçlar backend'den gelir,
 * tanımlı değilse örnek verilerle çalışılır. Kulüplerin backend karşılığı henüz yok.
 */
class AppContainer(context: Context) {

    val needRepository: NeedRepository =
        if (BuildConfig.API_BASE_URL.isBlank()) {
            FakeNeedRepository()
        } else {
            val prefs = context.getSharedPreferences("kampus_nabzi", Context.MODE_PRIVATE)
            RemoteNeedRepository(ApiFactory.needApi(BuildConfig.API_BASE_URL, ClientTokenProvider(prefs)))
        }

    val clubRepository: ClubRepository = FakeClubRepository()
}
