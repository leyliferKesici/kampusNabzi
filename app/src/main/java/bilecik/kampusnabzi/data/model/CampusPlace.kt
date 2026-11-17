package bilecik.kampusnabzi.data.model

/**
 * Kampüsteki önemli bir yer. Koordinat yerine [mapQuery] tutulur: harita uygulaması
 * bu metni arayarak yeri bulur. Doğrulanmış koordinatlar eklenince değiştirilebilir.
 */
data class CampusPlace(
    val id: String,
    val name: String,
    val description: String,
    val type: PlaceType,
    val mapQuery: String,
)

enum class PlaceType {
    LIBRARY,
    FOOD,
    FACULTY,
    ADMINISTRATION,
    SPORTS,
    HEALTH,
    TRANSPORT,
}
