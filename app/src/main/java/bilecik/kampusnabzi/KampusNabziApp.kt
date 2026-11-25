package bilecik.kampusnabzi

import android.app.Application
import bilecik.kampusnabzi.di.AppContainer

class KampusNabziApp : Application() {
    val container: AppContainer by lazy { AppContainer(this) }
}
