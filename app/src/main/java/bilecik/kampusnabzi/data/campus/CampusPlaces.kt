package bilecik.kampusnabzi.data.campus

import bilecik.kampusnabzi.data.model.CampusPlace
import bilecik.kampusnabzi.data.model.PlaceType

/**
 * Kampüsteki önemli yerler. Sık değişmediği için uygulamanın içinde tutulur.
 *
 * Yer adları ve açıklamalar doğrulanmalıdır: harita uygulaması [CampusPlace.mapQuery]
 * metnini arar, yanlış ad yanlış yere götürebilir.
 */
object CampusPlaces {

    private const val UNIVERSITY = "Bilecik Şeyh Edebali Üniversitesi"

    /** Kampüsün tamamını haritada açmak için. */
    const val CAMPUS_QUERY = UNIVERSITY

    val all: List<CampusPlace> = listOf(
        place("kutuphane", "Merkez Kütüphane", "Çalışma salonları ve kitap ödünç alma", PlaceType.LIBRARY),
        place("yemekhane", "Merkez Yemekhane", "Öğle ve akşam yemekleri", PlaceType.FOOD),
        place("muhendislik", "Mühendislik Fakültesi", "Derslikler ve laboratuvarlar", PlaceType.FACULTY),
        place("iibf", "İktisadi ve İdari Bilimler Fakültesi", "Derslikler ve akademik ofisler", PlaceType.FACULTY),
        place("rektorluk", "Rektörlük", "Öğrenci işleri ve idari birimler", PlaceType.ADMINISTRATION),
        place("spor-salonu", "Spor Salonu", "Kapalı spor alanları", PlaceType.SPORTS),
        place("saglik", "Mediko-Sosyal Merkezi", "Sağlık ve psikolojik danışmanlık", PlaceType.HEALTH),
        place("durak", "Kampüs Otobüs Durağı", "Şehir merkezine giden otobüsler", PlaceType.TRANSPORT),
    )

    private fun place(id: String, name: String, description: String, type: PlaceType) = CampusPlace(
        id = id,
        name = name,
        description = description,
        type = type,
        mapQuery = "$UNIVERSITY $name",
    )
}
