package bilecik.kampusnabzi.data.fake

import bilecik.kampusnabzi.data.model.ClubEvent
import java.time.Instant
import java.time.LocalTime
import java.time.ZoneId

/**
 * Sunum ve deneme için örnek etkinlikler. Kulüpler gerçek, etkinlikler örnektir.
 * Tarihler bugüne göre hesaplanır ki etkinlikler hep "yaklaşan" görünsün.
 * İki etkinlik onay bekler; yönetici panelinde görünürler.
 */
object SampleEvents {

    fun create(
        nowMillis: Long = System.currentTimeMillis(),
        zone: ZoneId = ZoneId.systemDefault(),
    ): List<ClubEvent> {
        val today = Instant.ofEpochMilli(nowMillis).atZone(zone).toLocalDate()
        fun at(daysLater: Long, hour: Int, minute: Int = 0): Long =
            today.plusDays(daysLater).atTime(LocalTime.of(hour, minute)).atZone(zone).toInstant().toEpochMilli()

        return listOf(
            ClubEvent(
                id = "ornek-android-atolyesi",
                clubId = "bilgisayar-ve-teknoloji",
                title = "Kotlin ile Android'e giriş atölyesi",
                description = "Hiç kod yazmamış olanlar için ilk Android uygulamasını birlikte yapıyoruz. Bilgisayarını getirmen yeterli.",
                location = "Mühendislik Fakültesi",
                startsAtMillis = at(daysLater = 3, hour = 14),
                attendeeCount = 18,
                isAttending = false,
            ),
            ClubEvent(
                id = "ornek-acik-prova",
                clubId = "tiyatro-ve-sahne-sanatlari",
                title = "Yıl sonu oyunu: açık prova",
                description = "Dönem sonu sahnelenecek oyunun provasını izlemeye ve sahne arkasını görmeye herkesi bekliyoruz.",
                location = "Rektörlük",
                startsAtMillis = at(daysLater = 5, hour = 18, minute = 30),
                attendeeCount = 9,
                isAttending = false,
            ),
            ClubEvent(
                id = "ornek-doga-yuruyusu",
                clubId = "dogada-yasam-ve-kampcilik",
                title = "Kampüs çevresi doğa yürüyüşü",
                description = "Yaklaşık iki saatlik kolay bir parkur. Rahat ayakkabı ve su almayı unutma.",
                location = "Kampüs Otobüs Durağı",
                startsAtMillis = at(daysLater = 6, hour = 10),
                attendeeCount = 24,
                isAttending = false,
            ),
            ClubEvent(
                id = "ornek-ilk-yardim",
                clubId = "bseu-anda-arama-kurtarma-ve-ilkyardim",
                title = "Temel ilk yardım bilgilendirmesi",
                description = "Kanama, yanık ve bayılma durumlarında ilk yapılması gerekenleri uygulamalı olarak anlatıyoruz.",
                location = "Mediko-Sosyal Merkezi",
                startsAtMillis = at(daysLater = 8, hour = 13, minute = 30),
                attendeeCount = 31,
                isAttending = false,
            ),
            // Onay bekleyenler
            ClubEvent(
                id = "ornek-film-gecesi",
                clubId = "anime-ve-japon-kulturu",
                title = "Anime film gecesi",
                description = "Birlikte film izleyip ardından sohbet edeceğiz. Atıştırmalıklar bizden.",
                location = "Merkez Kütüphane",
                startsAtMillis = at(daysLater = 4, hour = 19),
                attendeeCount = 7,
                isAttending = false,
                isVerified = false,
            ),
            ClubEvent(
                id = "ornek-borsa-yarismasi",
                clubId = "finansal-okuryazarlik-ve-borsa",
                title = "Sanal borsa yarışması",
                description = "Sanal bakiyeyle bir hafta boyunca yatırım yapılan, gerçek para kullanılmayan bir yarışma.",
                location = "İktisadi ve İdari Bilimler Fakültesi",
                startsAtMillis = at(daysLater = 10, hour = 15),
                attendeeCount = 5,
                isAttending = false,
                isVerified = false,
            ),
        )
    }
}
