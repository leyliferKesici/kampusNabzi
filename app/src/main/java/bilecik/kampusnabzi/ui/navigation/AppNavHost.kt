package bilecik.kampusnabzi.ui.navigation

import androidx.compose.runtime.Composable
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import bilecik.kampusnabzi.data.model.ReportTargetType
import bilecik.kampusnabzi.di.AppContainer
import bilecik.kampusnabzi.ui.feature.report.ReportScreen
import bilecik.kampusnabzi.ui.feature.report.ReportViewModel
import bilecik.kampusnabzi.ui.feature.admin.AdminScreen
import bilecik.kampusnabzi.ui.feature.admin.AdminViewModel
import bilecik.kampusnabzi.ui.feature.clubs.ClubDetailScreen
import bilecik.kampusnabzi.ui.feature.clubs.ClubDetailViewModel
import bilecik.kampusnabzi.ui.feature.clubs.ClubsScreen
import bilecik.kampusnabzi.ui.feature.clubs.ClubsViewModel
import bilecik.kampusnabzi.ui.feature.clubs.CreateClubScreen
import bilecik.kampusnabzi.ui.feature.clubs.CreateClubViewModel
import bilecik.kampusnabzi.ui.feature.clubs.CreateEventScreen
import bilecik.kampusnabzi.ui.feature.clubs.CreateEventViewModel
import bilecik.kampusnabzi.ui.feature.create.CreateNeedScreen
import bilecik.kampusnabzi.ui.feature.create.CreateNeedViewModel
import bilecik.kampusnabzi.ui.feature.detail.NeedDetailScreen
import bilecik.kampusnabzi.ui.feature.detail.NeedDetailViewModel
import bilecik.kampusnabzi.ui.feature.home.HomeScreen
import bilecik.kampusnabzi.ui.feature.home.HomeViewModel
import bilecik.kampusnabzi.ui.feature.main.MainTab
import bilecik.kampusnabzi.ui.feature.main.MainTabsScreen
import bilecik.kampusnabzi.ui.feature.map.CampusMapScreen

@Composable
fun AppNavHost(container: AppContainer) {
    val navController = rememberNavController()

    NavHost(navController = navController, startDestination = HomeRoute) {
        composable<HomeRoute> {
            // ViewModel'ler sekme sayfalarının dışında oluşturulur ki sekme değişince sıfırlanmasın.
            val homeViewModel = viewModel { HomeViewModel(container.needRepository) }
            val clubsViewModel = viewModel { ClubsViewModel(container.clubRepository) }
            MainTabsScreen(
                onTitleLongPress = { navController.navigate(AdminRoute) },
                onReportBug = { navController.navigate(ReportRoute(ReportTargetType.APP.name)) },
            ) { tab, modifier ->
                when (tab) {
                    MainTab.NEEDS -> HomeScreen(
                        viewModel = homeViewModel,
                        onCreateNeed = { navController.navigate(CreateNeedRoute) },
                        onNeedClick = { needId -> navController.navigate(NeedDetailRoute(needId)) },
                        modifier = modifier,
                    )
                    MainTab.CLUBS -> ClubsScreen(
                        viewModel = clubsViewModel,
                        onClubClick = { clubId -> navController.navigate(ClubDetailRoute(clubId)) },
                        onAddClub = { navController.navigate(ClubFormRoute()) },
                        onAddEvent = { navController.navigate(EventFormRoute()) },
                        modifier = modifier,
                        onReportEvent = { eventId, title ->
                            navController.navigate(ReportRoute(ReportTargetType.EVENT.name, eventId, title))
                        },
                    )
                    MainTab.MAP -> CampusMapScreen(modifier = modifier)
                }
            }
        }
        composable<AdminRoute> {
            AdminScreen(
                viewModel = viewModel {
                    AdminViewModel(container.adminRepository, container.clubRepository, container.needRepository)
                },
                onBack = { navController.popBackStack() },
            )
        }
        composable<ReportRoute> { entry ->
            val route = entry.toRoute<ReportRoute>()
            val type = ReportTargetType.valueOf(route.targetType)
            ReportScreen(
                viewModel = viewModel { ReportViewModel(container.reportRepository, type, route.targetId) },
                targetTitle = route.targetTitle,
                onBack = { navController.popBackStack() },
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
                onReport = { title -> navController.navigate(ReportRoute(ReportTargetType.NEED.name, needId, title)) },
            )
        }
        composable<ClubDetailRoute> { entry ->
            val clubId = entry.toRoute<ClubDetailRoute>().clubId
            ClubDetailScreen(
                viewModel = viewModel { ClubDetailViewModel(clubId, container.clubRepository) },
                onBack = { navController.popBackStack() },
                onAddEvent = { navController.navigate(EventFormRoute(clubId = clubId)) },
                onEditClub = { navController.navigate(ClubFormRoute(clubId)) },
                onEditEvent = { eventId -> navController.navigate(EventFormRoute(clubId = clubId, eventId = eventId)) },
                onReportClub = { name -> navController.navigate(ReportRoute(ReportTargetType.CLUB.name, clubId, name)) },
                onReportEvent = { eventId, title ->
                    navController.navigate(ReportRoute(ReportTargetType.EVENT.name, eventId, title))
                },
            )
        }
        composable<ClubFormRoute> { entry ->
            val editClubId = entry.toRoute<ClubFormRoute>().clubId
            CreateClubScreen(
                viewModel = viewModel { CreateClubViewModel(container.clubRepository, editClubId) },
                onBack = { navController.popBackStack() },
                onCreated = { clubId ->
                    navController.navigate(ClubDetailRoute(clubId)) {
                        popUpTo(HomeRoute)
                    }
                },
            )
        }
        composable<EventFormRoute> { entry ->
            val route = entry.toRoute<EventFormRoute>()
            CreateEventScreen(
                viewModel = viewModel { CreateEventViewModel(container.clubRepository, route.clubId, route.eventId) },
                onBack = { navController.popBackStack() },
                onAddClub = {
                    navController.navigate(ClubFormRoute()) {
                        popUpTo(HomeRoute)
                    }
                },
                onCreated = { clubId ->
                    // Etkinliğin eklendiği kulübün detayına geç; form yığından çıkar.
                    navController.navigate(ClubDetailRoute(clubId)) {
                        popUpTo(HomeRoute)
                    }
                },
            )
        }
    }
}
