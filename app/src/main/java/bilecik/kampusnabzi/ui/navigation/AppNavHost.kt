package bilecik.kampusnabzi.ui.navigation

import androidx.compose.runtime.Composable
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import bilecik.kampusnabzi.ui.feature.create.CreateNeedScreen
import bilecik.kampusnabzi.ui.feature.detail.NeedDetailScreen
import bilecik.kampusnabzi.ui.feature.home.HomeScreen

@Composable
fun AppNavHost() {
    val navController = rememberNavController()

    NavHost(navController = navController, startDestination = HomeRoute) {
        composable<HomeRoute> {
            HomeScreen(
                onCreateNeed = { navController.navigate(CreateNeedRoute) },
                onNeedClick = { needId -> navController.navigate(NeedDetailRoute(needId)) },
            )
        }
        composable<CreateNeedRoute> {
            CreateNeedScreen(onBack = { navController.popBackStack() })
        }
        composable<NeedDetailRoute> { entry ->
            NeedDetailScreen(
                needId = entry.toRoute<NeedDetailRoute>().needId,
                onBack = { navController.popBackStack() },
            )
        }
    }
}
