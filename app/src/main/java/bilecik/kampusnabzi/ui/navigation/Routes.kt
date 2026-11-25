package bilecik.kampusnabzi.ui.navigation

import kotlinx.serialization.Serializable

/** Sekmeli ana ekran: İhtiyaçlar, Kulüpler, Harita. */
@Serializable
data object HomeRoute

@Serializable
data object CreateNeedRoute

@Serializable
data class NeedDetailRoute(val needId: String)

@Serializable
data class ClubDetailRoute(val clubId: String)

@Serializable
data object CreateClubRoute

/** [clubId] verilirse form o kulüp seçili açılır (kulüp detayından gelindiğinde). */
@Serializable
data class CreateEventRoute(val clubId: String? = null)
