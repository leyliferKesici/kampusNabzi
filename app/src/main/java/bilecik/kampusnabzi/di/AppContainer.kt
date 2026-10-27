package bilecik.kampusnabzi.di

import bilecik.kampusnabzi.data.fake.FakeNeedRepository
import bilecik.kampusnabzi.data.repository.NeedRepository

/**
 * Uygulama genelinde paylaşılan nesneler. Backend hazır olduğunda yalnızca
 * [needRepository] satırı değişecek.
 */
class AppContainer {
    val needRepository: NeedRepository = FakeNeedRepository()
}
