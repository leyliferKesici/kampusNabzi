package bilecik.kampusnabzi.data.fake

import bilecik.kampusnabzi.data.model.Club
import bilecik.kampusnabzi.data.model.ClubCategory
import bilecik.kampusnabzi.data.model.ClubEvent
import java.time.LocalDate
import java.time.ZoneId

/**
 * Ekranları beslemek için örnek kulüpler ve etkinlikler. Adlar geneldir;
 * üniversitenin gerçek kulüp listesi backend'den gelecek.
 */
object SampleClubs {

    val clubs: List<Club> = listOf(
        Club(
            id = "bilisim",
            name = "Bilişim Kulübü",
            description = "Yazılım, mobil uygulama ve yapay zekâ üzerine atölyeler, hackathon'lar ve " +
                "sektörden konuk konuşmacılarla söyleşiler düzenliyoruz.",
            category = ClubCategory.TECHNOLOGY,
            memberCount = 214,
        ),
        Club(
            id = "robotik",
            name = "Robotik ve Otomasyon Kulübü",
            description = "Robot yarışmalarına takım olarak hazırlanıyor, Arduino ve gömülü sistem " +
                "eğitimleri veriyoruz.",
            category = ClubCategory.SCIENCE,
            memberCount = 87,
        ),
        Club(
            id = "fotografcilik",
            name = "Fotoğrafçılık Kulübü",
            description = "Kampüs ve şehir içi foto yürüyüşleri, temel fotoğraf eğitimleri ve " +
                "dönem sonu sergisi.",
            category = ClubCategory.ARTS,
            memberCount = 132,
        ),
        Club(
            id = "tiyatro",
            name = "Tiyatro Kulübü",
            description = "Her dönem bir oyun sahneliyoruz. Oyunculuk, dekor ve ışık ekiplerine " +
                "herkesi bekliyoruz.",
            category = ClubCategory.CULTURE,
            memberCount = 64,
        ),
        Club(
            id = "doga-sporlari",
            name = "Dağcılık ve Doğa Sporları Kulübü",
            description = "Hafta sonu doğa yürüyüşleri, kamp ve tırmanış etkinlikleri. Ekipman " +
                "desteği kulüpten.",
            category = ClubCategory.SPORTS,
            memberCount = 158,
        ),
        Club(
            id = "toplum-gonulluleri",
            name = "Toplum Gönüllüleri Kulübü",
            description = "Çocuklara yönelik eğitim çalışmaları, bağış kampanyaları ve sokak " +
                "hayvanları için gönüllü projeler yürütüyoruz.",
            category = ClubCategory.SOCIAL,
            memberCount = 176,
        ),
    )

    fun createEvents(today: LocalDate = LocalDate.now(), zone: ZoneId = ZoneId.systemDefault()): List<ClubEvent> {
        fun at(daysFromToday: Long, hour: Int, minute: Int = 0): Long =
            today.plusDays(daysFromToday).atTime(hour, minute).atZone(zone).toInstant().toEpochMilli()

        return listOf(
            ClubEvent(
                id = "kotlin-atolyesi",
                clubId = "bilisim",
                title = "Kotlin ile Android'e giriş atölyesi",
                description = "Bilgisayarını getir, ilk Android uygulamanı birlikte yazalım.",
                location = "Mühendislik Fakültesi, Bilgisayar Lab. 2",
                startsAtMillis = at(1, 17, 30),
                attendeeCount = 38,
                isAttending = true,
            ),
            ClubEvent(
                id = "foto-yuruyusu",
                clubId = "fotografcilik",
                title = "Gün batımı foto yürüyüşü",
                description = "Kampüsten başlayıp şehir merkezine uzanan bir rota. Telefon kamerası yeterli.",
                location = "Kampüs ana giriş",
                startsAtMillis = at(2, 16),
                attendeeCount = 21,
                isAttending = false,
            ),
            ClubEvent(
                id = "gonullu-kitap",
                clubId = "toplum-gonulluleri",
                title = "Köy okulları için kitap toplama",
                description = "Okumadığın kitapları getir, köy okullarına birlikte gönderelim.",
                location = "Merkez Kütüphane girişi",
                startsAtMillis = at(3, 12),
                attendeeCount = 45,
                isAttending = false,
            ),
            ClubEvent(
                id = "robot-yarismasi",
                clubId = "robotik",
                title = "Çizgi izleyen robot yarışması hazırlık toplantısı",
                description = "Bahar dönemi yarışması için takımlar kuruluyor.",
                location = "Mühendislik Fakültesi, Elektronik Lab.",
                startsAtMillis = at(4, 18),
                attendeeCount = 17,
                isAttending = false,
            ),
            ClubEvent(
                id = "tiyatro-secmeleri",
                clubId = "tiyatro",
                title = "Dönem oyunu seçmeleri",
                description = "Deneyim şart değil. Kısa bir monolog hazırlaman yeterli.",
                location = "Kültür Merkezi, Küçük Salon",
                startsAtMillis = at(6, 15),
                attendeeCount = 29,
                isAttending = false,
            ),
            ClubEvent(
                id = "doga-yuruyusu",
                clubId = "doga-sporlari",
                title = "Hafta sonu doğa yürüyüşü",
                description = "Orta zorlukta 12 km'lik parkur. Servis kulüpten.",
                location = "Kampüs otobüs durağı",
                startsAtMillis = at(8, 8, 30),
                attendeeCount = 52,
                isAttending = false,
            ),
            ClubEvent(
                id = "hackathon",
                clubId = "bilisim",
                title = "Kampüs Hackathon'u",
                description = "24 saatte kampüs sorunlarına çözüm üreten uygulamalar geliştiriyoruz.",
                location = "Merkez Kütüphane, Konferans Salonu",
                startsAtMillis = at(12, 10),
                attendeeCount = 96,
                isAttending = false,
            ),
        )
    }
}
