package bilecik.kampusnabzi

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import bilecik.kampusnabzi.ui.navigation.AppNavHost
import bilecik.kampusnabzi.ui.theme.KampusNabziTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Üst şeritler her temada koyu bordo olduğu için durum çubuğu simgeleri hep beyaz.
        enableEdgeToEdge(statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT))
        val container = (application as KampusNabziApp).container
        setContent {
            KampusNabziTheme {
                AppNavHost(container)
            }
        }
    }
}
