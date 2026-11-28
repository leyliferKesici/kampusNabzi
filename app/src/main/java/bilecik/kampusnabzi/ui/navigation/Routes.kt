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

/** Kulüp formu. [clubId] verilirse o kulüp düzenlenir, verilmezse yeni kulüp eklenir. */
@Serializable
data class ClubFormRoute(val clubId: String? = null)

/**
 * Etkinlik formu. [clubId] verilirse o kulüp seçili açılır; [eventId] verilirse o etkinlik düzenlenir.
 */
@Serializable
data class EventFormRoute(val clubId: String? = null, val eventId: String? = null)

/** Yönetici paneli; ana ekrandaki uygulama adına uzun basınca açılır. */
@Serializable
data object AdminRoute

/**
 * Bildirim formu. [targetType] `ReportTargetType` adıdır (NEED, CLUB, EVENT, APP);
 * uygulama hatasında [targetId] ve [targetTitle] `null` olur.
 */
@Serializable
data class ReportRoute(val targetType: String, val targetId: String? = null, val targetTitle: String? = null)
