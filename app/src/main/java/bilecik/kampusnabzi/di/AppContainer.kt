package bilecik.kampusnabzi.di

import bilecik.kampusnabzi.data.fake.FakeClubRepository
import bilecik.kampusnabzi.data.fake.FakeNeedRepository
import bilecik.kampusnabzi.data.repository.ClubRepository
import bilecik.kampusnabzi.data.repository.NeedRepository

/**
 * Uygulama genelinde paylaşılan nesneler. Backend hazır olduğunda yalnızca
 * repository satırları değişecek.
 */
class AppContainer {
    val needRepository: NeedRepository = FakeNeedRepository()
    val clubRepository: ClubRepository = FakeClubRepository()
}
