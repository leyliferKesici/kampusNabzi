package bilecik.kampusnabzi

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import bilecik.kampusnabzi.ui.navigation.AppNavHost
import bilecik.kampusnabzi.ui.theme.KampusNabziTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val container = (application as KampusNabziApp).container
        setContent {
            KampusNabziTheme {
                AppNavHost(container)
            }
        }
    }
}
