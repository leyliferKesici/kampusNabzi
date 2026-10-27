package bilecik.kampusnabzi.data.fake

import bilecik.kampusnabzi.data.model.Need
import bilecik.kampusnabzi.data.model.NeedCategory
import bilecik.kampusnabzi.data.model.NeedStatus

/** Ekranları ve ön izlemeleri beslemek için örnek veriler. */
object SampleNeeds {

    private const val HOUR = 60 * 60 * 1000L
    private const val DAY = 24 * HOUR

    fun create(now: Long = System.currentTimeMillis()): List<Need> = listOf(
        Need(
            id = "kutuphane-24-saat",
            title = "Kütüphane sınav haftasında 24 saat açık olsun",
            description = "Vize ve final haftalarında kütüphane 22.00'de kapanıyor. Yurtta sessiz " +
                "çalışma alanı yetersiz. Sınav dönemlerinde en azından bir katın 24 saat açık " +
                "kalmasını istiyoruz.",
            category = NeedCategory.ACADEMIC,
            status = NeedStatus.OPEN,
            supportCount = 128,
            isSupportedByMe = false,
            isMine = false,
            createdAtMillis = now - 2 * DAY,
        ),
        Need(
            id = "aksam-servisi",
            title = "Akşam servis seferleri artırılsın",
            description = "18.00'den sonra şehir merkezine giden servisler çok seyrek. Akşam " +
                "dersinden çıkan öğrenciler 40 dakikaya kadar bekliyor.",
            category = NeedCategory.TRANSPORT,
            status = NeedStatus.IN_PROGRESS,
            supportCount = 47,
            isSupportedByMe = true,
            isMine = false,
            createdAtMillis = now - 5 * DAY,
        ),
        Need(
            id = "sokak-lambalari",
            title = "Mühendislik binası yolundaki lambalar yanmıyor",
            description = "Yurtlardan mühendislik fakültesine giden yürüyüş yolunda üç sokak " +
                "lambası bir haftadır yanmıyor. Akşam saatlerinde yol çok karanlık.",
            category = NeedCategory.CAMPUS_ISSUE,
            status = NeedStatus.IN_PROGRESS,
            supportCount = 54,
            isSupportedByMe = false,
            isMine = false,
            createdAtMillis = now - 7 * HOUR,
        ),
        Need(
            id = "tasarimci-araniyor",
            title = "Mobil uygulama yarışması için tasarımcı arıyoruz",
            description = "Bahar dönemindeki mobil uygulama yarışmasına iki yazılımcıyla " +
                "katılıyoruz. Arayüz tasarımıyla ilgilenen bir ekip arkadaşı arıyoruz. Bölüm fark etmez.",
            category = NeedCategory.TEAM_SEARCH,
            status = NeedStatus.OPEN,
            supportCount = 5,
            isSupportedByMe = true,
            isMine = true,
            createdAtMillis = now - 3 * HOUR,
        ),
        Need(
            id = "diferansiyel-calisma-grubu",
            title = "Diferansiyel denklemler için çalışma grubu",
            description = "Final öncesi haftada iki gün birlikte soru çözmek isteyen arkadaşlarla " +
                "bir çalışma grubu kurmak istiyorum.",
            category = NeedCategory.ACADEMIC,
            status = NeedStatus.OPEN,
            supportCount = 12,
            isSupportedByMe = false,
            isMine = false,
            createdAtMillis = now - 1 * DAY,
        ),
        Need(
            id = "teknik-cizim-seti",
            title = "İkinci el teknik çizim seti",
            description = "Birinci sınıf teknik resim dersi için kullanılmış bir çizim seti " +
                "arıyorum. Dönem sonunda geri verebilirim.",
            category = NeedCategory.SUPPLIES,
            status = NeedStatus.OPEN,
            supportCount = 3,
            isSupportedByMe = false,
            isMine = false,
            createdAtMillis = now - 30 * 60 * 1000L,
        ),
        Need(
            id = "ev-arkadasi",
            title = "Merkeze yakın ev için ev arkadaşı",
            description = "Şehir merkezinde iki odalı bir evde kalıyorum, ikinci odaya ev " +
                "arkadaşı arıyorum. Detayları uygulama içinden konuşabiliriz.",
            category = NeedCategory.HOUSING,
            status = NeedStatus.OPEN,
            supportCount = 8,
            isSupportedByMe = false,
            isMine = false,
            createdAtMillis = now - 3 * DAY,
        ),
        Need(
            id = "vejetaryen-menu",
            title = "Yemekhanede vejetaryen menü seçeneği",
            description = "Her öğünde en az bir vejetaryen ana yemek seçeneği olmasını istiyoruz.",
            category = NeedCategory.FOOD,
            status = NeedStatus.RESOLVED,
            supportCount = 36,
            isSupportedByMe = true,
            isMine = false,
            createdAtMillis = now - 20 * DAY,
        ),
        Need(
            id = "mama-istasyonu",
            title = "Kampüse sokak hayvanları için mama istasyonları",
            description = "Kampüsteki kedi ve köpekler için kalıcı mama ve su istasyonları kurulsun. " +
                "Gönüllü öğrenciler doldurma işini üstlenebilir.",
            category = NeedCategory.OTHER,
            status = NeedStatus.RESOLVED,
            supportCount = 61,
            isSupportedByMe = false,
            isMine = false,
            createdAtMillis = now - 14 * DAY,
        ),
    )
}
