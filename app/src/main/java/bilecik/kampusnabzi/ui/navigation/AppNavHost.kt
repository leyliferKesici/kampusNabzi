package bilecik.kampusnabzi.ui.navigation

import androidx.compose.runtime.Composable
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import bilecik.kampusnabzi.di.AppContainer
import bilecik.kampusnabzi.ui.feature.create.CreateNeedScreen
import bilecik.kampusnabzi.ui.feature.create.CreateNeedViewModel
import bilecik.kampusnabzi.ui.feature.detail.NeedDetailScreen
import bilecik.kampusnabzi.ui.feature.detail.NeedDetailViewModel
import bilecik.kampusnabzi.ui.feature.home.HomeScreen
import bilecik.kampusnabzi.ui.feature.home.HomeViewModel

@Composable
fun AppNavHost(container: AppContainer) {
    val navController = rememberNavController()

    NavHost(navController = navController, startDestination = HomeRoute) {
        composable<HomeRoute> {
            HomeScreen(
                viewModel = viewModel { HomeViewModel(container.needRepository) },
                onCreateNeed = { navController.navigate(CreateNeedRoute) },
                onNeedClick = { needId -> navController.navigate(NeedDetailRoute(needId)) },
            )
        }
        composable<CreateNeedRoute> {
            CreateNeedScreen(
                viewModel = viewModel { CreateNeedViewModel(container.needRepository) },
                onBack = { navController.popBackStack() },
                onCreated = { needId ->
                    // Oluşturma ekranını yığından çıkarıp yeni ihtiyacın detayına geç.
                    navController.navigate(NeedDetailRoute(needId)) {
                        popUpTo(HomeRoute)
                    }
                },
            )
        }
        composable<NeedDetailRoute> { entry ->
            val needId = entry.toRoute<NeedDetailRoute>().needId
            NeedDetailScreen(
                viewModel = viewModel { NeedDetailViewModel(needId, container.needRepository) },
                onBack = { navController.popBackStack() },
            )
        }
    }
}
