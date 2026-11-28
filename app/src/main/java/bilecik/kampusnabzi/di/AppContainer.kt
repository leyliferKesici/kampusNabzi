package bilecik.kampusnabzi.di

import android.content.Context
import bilecik.kampusnabzi.BuildConfig
import bilecik.kampusnabzi.data.fake.FakeAdminRepository
import bilecik.kampusnabzi.data.fake.FakeClubRepository
import bilecik.kampusnabzi.data.fake.FakeNeedRepository
import bilecik.kampusnabzi.data.fake.FakeReportRepository
import bilecik.kampusnabzi.data.remote.AdminApi
import bilecik.kampusnabzi.data.remote.ApiFactory
import bilecik.kampusnabzi.data.remote.ClientTokenProvider
import bilecik.kampusnabzi.data.remote.ClubApi
import bilecik.kampusnabzi.data.remote.NeedApi
import bilecik.kampusnabzi.data.remote.RemoteAdminRepository
import bilecik.kampusnabzi.data.remote.RemoteClubRepository
import bilecik.kampusnabzi.data.remote.RemoteNeedRepository
import bilecik.kampusnabzi.data.remote.RemoteReportRepository
import bilecik.kampusnabzi.data.remote.ReportApi
import bilecik.kampusnabzi.data.repository.AdminRepository
import bilecik.kampusnabzi.data.repository.ClubRepository
import bilecik.kampusnabzi.data.repository.NeedRepository
import bilecik.kampusnabzi.data.repository.ReportRepository

/**
 * Uygulama genelinde paylaşılan nesneler.
 *
 * `local.properties` içinde `api.baseUrl` tanımlıysa ihtiyaçlar, kulüpler, etkinlikler ve
 * yönetici işlemleri backend'den gelir; tanımlı değilse hepsi örnek verilerle cihazda çalışır.
 */
class AppContainer(context: Context) {

    val needRepository: NeedRepository
    val clubRepository: ClubRepository
    val adminRepository: AdminRepository
    val reportRepository: ReportRepository

    init {
        if (BuildConfig.API_BASE_URL.isBlank()) {
            val needs = FakeNeedRepository()
            val clubs = FakeClubRepository()
            val reports = FakeReportRepository(needs, clubs)
            needRepository = needs
            clubRepository = clubs
            reportRepository = reports
            adminRepository = FakeAdminRepository(clubs, needs, reports)
        } else {
            val prefs = context.getSharedPreferences("kampus_nabzi", Context.MODE_PRIVATE)
            val retrofit = ApiFactory.retrofit(BuildConfig.API_BASE_URL, ClientTokenProvider(prefs))
            val needs = RemoteNeedRepository(retrofit.create(NeedApi::class.java))
            val clubs = RemoteClubRepository(retrofit.create(ClubApi::class.java))
            needRepository = needs
            clubRepository = clubs
            adminRepository = RemoteAdminRepository(retrofit.create(AdminApi::class.java), clubs, needs)
            reportRepository = RemoteReportRepository(retrofit.create(ReportApi::class.java))
        }
    }
}
