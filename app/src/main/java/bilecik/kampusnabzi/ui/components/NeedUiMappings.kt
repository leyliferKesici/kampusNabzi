package bilecik.kampusnabzi.ui.components

import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import bilecik.kampusnabzi.R
import bilecik.kampusnabzi.data.model.Need
import bilecik.kampusnabzi.data.model.NeedCategory
import bilecik.kampusnabzi.data.model.NeedStatus
import bilecik.kampusnabzi.ui.theme.ContainerColors
import bilecik.kampusnabzi.ui.theme.KampusTheme

// Modeller saf Kotlin kalsın diye ekrana ait bilgiler (metin, simge, renk) burada eşlenir.

@get:StringRes
val NeedCategory.labelRes: Int
    get() = when (this) {
        NeedCategory.ACADEMIC -> R.string.category_academic
        NeedCategory.HOUSING -> R.string.category_housing
        NeedCategory.TRANSPORT -> R.string.category_transport
        NeedCategory.FOOD -> R.string.category_food
        NeedCategory.SUPPLIES -> R.string.category_supplies
        NeedCategory.CAMPUS_ISSUE -> R.string.category_campus_issue
        NeedCategory.TEAM_SEARCH -> R.string.category_team_search
        NeedCategory.OTHER -> R.string.category_other
    }

val NeedCategory.emoji: String
    get() = when (this) {
        NeedCategory.ACADEMIC -> "📚"
        NeedCategory.HOUSING -> "🏠"
        NeedCategory.TRANSPORT -> "🚌"
        NeedCategory.FOOD -> "🍽️"
        NeedCategory.SUPPLIES -> "🎒"
        NeedCategory.CAMPUS_ISSUE -> "⚠️"
        NeedCategory.TEAM_SEARCH -> "🤝"
        NeedCategory.OTHER -> "💬"
    }

@get:StringRes
val NeedStatus.labelRes: Int
    get() = when (this) {
        NeedStatus.OPEN -> R.string.status_open
        NeedStatus.IN_PROGRESS -> R.string.status_in_progress
        NeedStatus.RESOLVED -> R.string.status_resolved
    }

/** "Ekip arıyorum" ilanlarında destek yerine katılım dili kullanılır. */
val Need.usesJoinWording: Boolean
    get() = category == NeedCategory.TEAM_SEARCH

val NeedStatus.colors: ContainerColors
    @Composable @ReadOnlyComposable
    get() = when (this) {
        NeedStatus.OPEN -> KampusTheme.statusColors.open
        NeedStatus.IN_PROGRESS -> KampusTheme.statusColors.inProgress
        NeedStatus.RESOLVED -> KampusTheme.statusColors.resolved
    }
