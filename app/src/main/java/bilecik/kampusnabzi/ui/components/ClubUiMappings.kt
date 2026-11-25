package bilecik.kampusnabzi.ui.components

import androidx.annotation.StringRes
import bilecik.kampusnabzi.R
import bilecik.kampusnabzi.data.model.ClubCategory
import bilecik.kampusnabzi.data.model.ClubLinkType
import bilecik.kampusnabzi.data.model.PlaceType

@get:StringRes
val ClubCategory.labelRes: Int
    get() = when (this) {
        ClubCategory.TECHNOLOGY -> R.string.club_category_technology
        ClubCategory.SCIENCE -> R.string.club_category_science
        ClubCategory.ARTS -> R.string.club_category_arts
        ClubCategory.CULTURE -> R.string.club_category_culture
        ClubCategory.SPORTS -> R.string.club_category_sports
        ClubCategory.SOCIAL -> R.string.club_category_social
    }

val ClubCategory.emoji: String
    get() = when (this) {
        ClubCategory.TECHNOLOGY -> "💻"
        ClubCategory.SCIENCE -> "🔬"
        ClubCategory.ARTS -> "📷"
        ClubCategory.CULTURE -> "🎭"
        ClubCategory.SPORTS -> "⛰️"
        ClubCategory.SOCIAL -> "🤝"
    }

@get:StringRes
val ClubLinkType.labelRes: Int
    get() = when (this) {
        ClubLinkType.INSTAGRAM -> R.string.club_link_type_instagram
        ClubLinkType.WHATSAPP -> R.string.club_link_type_whatsapp
    }

val ClubLinkType.emoji: String
    get() = when (this) {
        ClubLinkType.INSTAGRAM -> "📷"
        ClubLinkType.WHATSAPP -> "💬"
    }

@get:StringRes
val ClubLinkType.invalidMessageRes: Int
    get() = when (this) {
        ClubLinkType.INSTAGRAM -> R.string.club_link_invalid_instagram
        ClubLinkType.WHATSAPP -> R.string.club_link_invalid_whatsapp
    }

val PlaceType.emoji: String
    get() = when (this) {
        PlaceType.LIBRARY -> "📚"
        PlaceType.FOOD -> "🍽️"
        PlaceType.FACULTY -> "🏛️"
        PlaceType.ADMINISTRATION -> "🏢"
        PlaceType.SPORTS -> "🏀"
        PlaceType.HEALTH -> "🩺"
        PlaceType.TRANSPORT -> "🚌"
    }
