package bilecik.kampusnabzi.ui.navigation

import kotlinx.serialization.Serializable

@Serializable
data object HomeRoute

@Serializable
data object CreateNeedRoute

@Serializable
data class NeedDetailRoute(val needId: String)
