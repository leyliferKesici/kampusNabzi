package bilecik.kampusnabzi.ui.components

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import bilecik.kampusnabzi.data.model.ClubCategory
import bilecik.kampusnabzi.data.model.NeedCategory

// Kategori renkleri bilerek bordodan uzak seçildi ki ana renkle karışmasın.
private val Indigo = Color(0xFF3949AB)
private val Cyan = Color(0xFF00838F)
private val Green = Color(0xFF2E7D32)
private val Orange = Color(0xFFEF6C00)
private val Brown = Color(0xFF6D4C41)
private val Pink = Color(0xFFD81B60)
private val Purple = Color(0xFF8E24AA)
private val BlueGrey = Color(0xFF546E7A)

val NeedCategory.color: Color
    get() = when (this) {
        NeedCategory.ACADEMIC -> Indigo
        NeedCategory.HOUSING -> Cyan
        NeedCategory.TRANSPORT -> Green
        NeedCategory.FOOD -> Orange
        NeedCategory.SUPPLIES -> Brown
        NeedCategory.CAMPUS_ISSUE -> Pink
        NeedCategory.TEAM_SEARCH -> Purple
        NeedCategory.OTHER -> BlueGrey
    }

val ClubCategory.color: Color
    get() = when (this) {
        ClubCategory.TECHNOLOGY -> Indigo
        ClubCategory.SCIENCE -> Cyan
        ClubCategory.ARTS -> Pink
        ClubCategory.CULTURE -> Purple
        ClubCategory.SPORTS -> Green
        ClubCategory.SOCIAL -> Orange
    }

/** Kategori rengini yazı olarak kullanırken koyu temada okunur olması için açar. */
@Composable
@ReadOnlyComposable
fun Color.readableOnSurface(): Color =
    if (MaterialTheme.colorScheme.surface.luminance() < 0.5f) lerp(this, Color.White, 0.45f) else this
