# Kampüsün Nabzı

Bilecik Şeyh Edebali Üniversitesi öğrencileri için bir kampüs dayanışma ve topluluk uygulaması. Uygulama üç bölümden oluşur:

- **İhtiyaçlar:** Öğrenciler ihtiyaçlarını ve kampüste yaşanan sorunları paylaşır, diğer öğrenciler destek verir ve çözüm süreci herkesin gözü önünde takip edilir.
- **Kulüpler:** Öğrenci kulüplerini ve yaklaşan etkinliklerini görüp etkinliklere katılım bildirilir.
- **Harita:** Kampüsteki önemli yerler listelenir; dokununca telefondaki harita uygulamasında açılır.

Uygulama üniversitenin kurumsal bordo rengiyle tasarlandı ve kişisel veri toplamadan, anonim çalışır.

Android uygulaması `frontend` dalında, backend (Node.js + Express) `backend` dalında geliştirilir. Bu README Android uygulamasını anlatır.

## 30 saniyede proje

> Kampüsün Nabzı, öğrencilerin ihtiyaçlarını paylaşıp birbirine destek olduğu ve kulüp etkinliklerini takip ettiği bir uygulama. Android tarafında MVVM mimarisi kullandık: ekran yalnızca çiziyor, ViewModel işi yönetiyor, repository de verinin nereden geldiğini gizliyor. Bu sayede uygulama tek satır değişiklikle örnek veriden gerçek sunucuya geçebiliyor. En önemli ilkemiz gizlilik: hiçbir kişisel veri almıyoruz, kullanıcıyı yalnızca rastgele bir anonim anahtarla tanıyoruz ve kişisel bilgi içeren paylaşımları sunucu tarafında engelliyoruz. Renklerimiz üniversitenin kurumsal bordosundan geliyor ve 75 otomatik testle uygulamanın doğru çalıştığını sürekli kontrol ediyoruz.

## İçindekiler
- [30 saniyede proje](#30-saniyede-proje)
- [Özellikler](#özellikler)
- [Tasarım](#tasarım)
- [Teknolojiler](#teknolojiler)
- [Kurulum](#kurulum)
- [Proje yapısı](#proje-yapısı)
- [Mimari](#mimari)
- [Backend entegrasyonu](#backend-entegrasyonu)
- [Testler](#testler)
- [Gizlilik ilkeleri](#gizlilik-ilkeleri)
- [Katkı ve dal kuralları](#katkı-ve-dal-kuralları)
- [Yol haritası](#yol-haritası)

## Özellikler

Ana ekranın üstünde üç sekme vardır: **💬 İhtiyaçlar · 🎭 Kulüpler · 🗺️ Harita**. Sekmelere dokunarak ya da ekranı sağa-sola kaydırarak geçilir.

### İhtiyaçlar
| Ekran | İçerik |
|---|---|
| **İhtiyaç listesi** | İhtiyaç kartları, kategoriye göre filtre, durumlara göre özet ("Kampüsün nabzı"), aşağı çekerek yenileme |
| **İhtiyaç oluşturma** | Başlık, açıklama ve kategori; uzunluk doğrulaması ve kişisel veri uyarısı |
| **İhtiyaç detayı** | Katılım sayısı, destek ver / geri al, çözüm süreci adımları; paylaşan kişi durumu güncelleyebilir |

- **Kategoriler:** Akademik, Barınma, Ulaşım, Yemek, Malzeme, Kampüs sorunu, Ekip arıyorum, Diğer
- **Çözüm durumları:** Açık → Çözüm sürecinde → Çözüldü
- **"Ekip arıyorum" ilanları:** "Destek ver" yerine **"Katıl" / "Katıldın"**, "destek" yerine **"katılımcı"** yazar. Arka planda aynı destek işlemi kullanılır.

### Kulüpler
| Ekran | İçerik |
|---|---|
| **Kulüpler sekmesi** | Yaklaşan etkinlikler **Liste** veya **Takvim** olarak (tarih, saat, yer, katılımcı sayısı, "Katılacağım" butonu), kulüp listesi ve **Ekle** menüsü (Kulüp ekle / Etkinlik ekle) |
| **Etkinlik takvimi** | Aylık takvim; etkinlik olan günlerde nokta, bugün çerçeveli. Bir güne dokununca o günün etkinlikleri listelenir |
| **Kulüp detayı** | Kulübün genel amacı, kuruluş dönemi, erişim linkleri ("Kulübe ulaş") ve yaklaşan etkinlikleri. Kulübü sen eklediysen "Etkinlik ekle", ⋮ menüsünde "Kulübü düzenle / sil" ve etkinlik kartlarında "Düzenle / Sil" |
| **Kulüp ekleme** | Kulüp adı (3–60), genel amacı (20–500), kategori (zorunlu), 1–5 erişim linki |
| **Etkinlik ekleme** | Kulüp, etkinlik adı (5–80), tarih ve saat, açıklama (10–500), yer / konum (3–80; yazarken kampüs yerlerinden öneriler) |

- **Kulüp kategorileri:** Teknoloji, Bilim, Sanat, Kültür, Spor, Sosyal sorumluluk
- **Erişim linkleri:** Yalnızca Instagram ve WhatsApp, yalnızca `https`. WhatsApp'ta yalnızca **grup** (`chat.whatsapp.com`) ve **kanal** linkleri kabul edilir; `wa.me` linkleri kişisel telefon numarası içerdiği için reddedilir.
- **Yetki:** Bir kulübe etkinlik eklemek, kulübü ya da etkinliklerini düzenlemek ve silmek yalnızca o kulübü bu cihazdan ekleyen kişiye açıktır. Bu kural veri katmanında da kontrol edilir.
- **Silme:** Silmeden önce onay sorulur. Kulüp silinince etkinlikleri de silinir.
- **Doğrulama:** Uygulamadan eklenen veya düzenlenen kulüp ve etkinlikler **"⚠ Doğrulanmamış"** etiketiyle görünür. Yönetici panelinden onaylanınca etiket kalkar.
- **Tarih:** Geçmiş bir tarih veya saat seçilemez.
- **Kulüp listesi:** Üniversitenin aktif 106 kulübü (ad, kuruluş amacı, kuruluş dönemi). Danışman ve başkan bilgileri kişisel veri olduğu için alınmadı. Üye sayısı bilinmediği için gösterilmez.
- **Örnek etkinlikler:** Sunum için 6 örnek etkinlik var (2'si onay bekliyor). Tarihler bugüne göre hesaplanır. Kulüpler gerçek, etkinlikler örnektir; yayına almadan önce kaldırılmalı.

### Yönetici paneli
- **Giriş:** Ana ekranın üstündeki **"Kampüsün Nabzı"** yazısına uzun basılınca açılır; öğrenciler bu girişi görmez.
- **Anahtar:** Yönetici anahtarı uygulamaya yazılmaz, yönetici girer. Cihaza kaydedilmez; uygulama kapanınca oturum kapanır. Backend'e bağlıyken anahtarı sunucu doğrular (`X-Admin-Key`); art arda yanlış denemeler sunucu tarafından geçici olarak engellenir. Örnek verilerle çalışırken deneme anahtarı `demo-admin`.
- **Bildirimler:** Kullanıcı bildirimleri neden, açıklama ve bildirilen içerikle listelenir. Paylaşan ve bildiren kişi gerçek kimlikle değil, anonim takma kodla gösterilir (ör. `Kullanıcı #A7F3K2 · içerikleri toplam 3 kez bildirildi`); aynı kod aynı kişidir. **İçeriği kaldır** veya **Yok say** (uygulama hatasında **Çözüldü**).
- **Onay bekleyen kulüpler ve etkinlikler:** Onayla / Kaldır. Onaylanan içerikte "Doğrulanmamış" etiketi kalkar.
- **İhtiyaç paylaşımları:** Uygunsuz paylaşım kaldırılabilir.
- Kaldırmadan önce onay sorulur; kulüp kaldırılınca etkinlikleri de silinir.

### Bildir
- **Nerede:** İhtiyaç detayında sağ üstte **Bildir**, kulüp detayında **⋮ → Bildir**, etkinlik kartlarında **Bildir**. Uygulama hataları ana ekrandaki **⋮ → Hata bildir** ile bildirilir.
- **Form:** Neden (Uygunsuz / hakaret, Kişisel bilgi içeriyor, Yanıltıcı / sahte, Spam / tekrar, Diğer; uygulama hatasında Uygulama hatası / Diğer) ve 10–300 karakter açıklama.
- **Kurallar:** Kendi paylaşımın bildirilemez; aynı içerik ikinci kez bildirilemez. Bildirim anonimdir; yönetici bildireni yalnızca takma kodla görür.

### Harita
- "Kampüsü haritada aç" butonu ve önemli yerlerin listesi: kütüphane, yemekhane, fakülteler, rektörlük, spor salonu, sağlık merkezi, otobüs durağı.
- Bir yere dokununca telefondaki harita uygulaması o yeri arar. Harita uygulaması yoksa tarayıcıda Google Haritalar açılır.
- Uygulamaya harita kütüphanesi eklenmedi.

> **İhtiyaçlar, kulüpler, etkinlikler ve yönetici işlemleri** backend'e bağlıdır (bkz. [Backend'e bağlanma](#backende-bağlanma)). Backend adresi ayarlanmamışsa uygulama hepsinde **örnek verilerle** çalışır; bu veriler bellekte tutulur ve uygulama kapanınca sıfırlanır.
>
> Kampüs yer listesi şimdilik örnektir; gerçek bilgilerle doğrulanmalıdır.

## Tasarım

| Öğe | Açıklama |
|---|---|
| **Ana renk** | Üniversitenin kurumsal bordosu `#A70E13`. Renk, [kurumsal kimlik sayfasındaki](https://bilecik.edu.tr/kurumsalkimlik) resmi logo dosyasından alındı. |
| **Zemin** | Beyaz; kartlar ve etiketler açık bordo tonlarında |
| **Üst kısım** | Bordo şerit, "Kampüsün Nabzı" başlığı ve beyaz sekmeler |
| **Öne çıkan kartlar** | Nabız ve harita başlık kartları koyu bordodan kırmızıya geçen renkte, beyaz yazılı |
| **Kategori renkleri** | Her kategorinin kendi rengi var. Kartların sol kenarında şerit, etiketler, kulüp avatarları ve etkinlik tarih kutuları bu renkte. Renkler bordoyla karışmasın diye ondan uzak seçildi. |
| **Koyu tema** | Aynı paletin koyu zemine uygun tonları |
| **Uygulama ikonu** | Bordo zemin üzerinde beyaz nabız çizgisi ve "BŞEÜ" yazısı. Vektör çizim olduğu için her boyutta net görünür; Android 13+ tema ikonunu destekler. |

Renkler `ui/theme/Color.kt`, kategori renkleri `ui/components/CategoryColors.kt` dosyasındadır. Paleti değiştirmek için yalnızca bu dosyaları düzenlemek yeterlidir.

## Teknolojiler

| Alan | Kullanılan |
|---|---|
| Dil | Kotlin 2.4 |
| Arayüz | Jetpack Compose, Material 3 |
| Mimari | MVVM (ViewModel + StateFlow) |
| Gezinme | Navigation Compose (type-safe rotalar) |
| Ağ | Retrofit 3, kotlinx-serialization |
| Derleme | Gradle Kotlin DSL, version catalog (`gradle/libs.versions.toml`) |
| Test | JUnit 4, kotlinx-coroutines-test |

**SDK:** minSdk 26 (Android 8.0), compileSdk / targetSdk 37

**Paket adı:** `bilecik.kampusnabzi`

## Kurulum

### Gereksinimler
- [Android Studio](https://developer.android.com/studio) (güncel kararlı sürüm)
- Android SDK: Android Studio'nun ilk açılış sihirbazı kurar.
- JDK: Ayrıca kurmaya gerek yok, Android Studio'nun kendi JDK'sı kullanılır.

Gradle'ı ayrıca kurmana gerek yok. Proje Gradle Wrapper ile gelir.

### Adımlar
1. Depoyu klonla:
   ```bash
   git clone https://github.com/leyliferKesici/kampusNabzi.git
   ```
2. Android Studio'da **File → Open** ile klonladığın klasörü aç.
3. Gradle senkronizasyonunun bitmesini bekle. İlk seferde bağımlılıklar indirildiği için birkaç dakika sürebilir.
4. Üstteki cihaz listesinden bir emülatör veya USB ile bağlı bir telefon seç ve **▶ Run**'a bas.

`local.properties` dosyası (SDK yolu) Android Studio tarafından otomatik oluşturulur ve depoya eklenmez.

### Komut satırından
```bash
./gradlew assembleDebug        # Debug APK üretir: app/build/outputs/apk/debug/
./gradlew testDebugUnitTest    # Birim testlerini çalıştırır
```
Windows'ta `./gradlew` yerine `gradlew.bat` kullan. Komut satırında `JAVA_HOME` olarak Android Studio'nun JDK'sını göster:
`C:\Program Files\Android\Android Studio\jbr`

## Proje yapısı

```
app/src/main/java/bilecik/kampusnabzi/
├─ KampusNabziApp.kt          Application sınıfı, AppContainer'ı tutar
├─ MainActivity.kt
├─ di/
│  └─ AppContainer.kt         Bağımlılıkların kurulduğu tek yer
├─ data/
│  ├─ model/                  Need, NeedCategory, NeedStatus, Club, ClubEvent, CampusPlace
│  ├─ repository/             NeedRepository, ClubRepository (arayüzler)
│  ├─ fake/                   FakeNeedRepository, FakeClubRepository, FakeAdminRepository ve örnek veriler (SampleClubs, SampleEvents, SampleNeeds)
│  ├─ remote/                 Backend bağlantısı: NeedApi, ClubApi, AdminApi, DTO'lar, Remote...Repository'ler, anonim istemci anahtarı
│  └─ campus/                 CampusPlaces (harita yer listesi)
└─ ui/
   ├─ theme/                  Bordo palet, tipografi, şekiller, durum ve üst şerit renkleri
   ├─ navigation/             Rotalar ve AppNavHost
   ├─ components/             Yeniden kullanılabilir bileşenler
   └─ feature/
      ├─ main/                MainTabsScreen (üst sekmeler)
      ├─ home/                HomeScreen, HomeViewModel (ihtiyaç listesi)
      ├─ create/              CreateNeedScreen, CreateNeedViewModel
      ├─ detail/              NeedDetailScreen, NeedDetailViewModel
      ├─ clubs/               Kulüpler, kulüp detayı, kulüp ekleme, etkinlik ekleme ekranları ve ViewModel'leri
      ├─ admin/               AdminScreen, AdminViewModel (yönetici paneli)
      └─ map/                 CampusMapScreen

app/src/main/res/
├─ drawable/                  İkonlar ve uygulama ikonunun katmanları
└─ mipmap-anydpi/             Uygulama ikonu tanımı

app/src/debug/                Yalnızca debug: yerel backend'e HTTP izni
app/src/test/                 ViewModel ve repository birim testleri
```

### Ortak bileşenler (`ui/components`)
| Bileşen | Görevi |
|---|---|
| `NeedCard` | Ana sayfadaki ihtiyaç kartı |
| `CategoryLabel`, `CategoryFilterChip` | Kategori etiketi ve seçilebilir çip |
| `StatusBadge` | Renkli durum rozeti |
| `StatusProgress` | Açık → Çözüm sürecinde → Çözüldü adımları |
| `SupportCount`, `SupportButton` | Destek sayacı ve destek ver / geri al butonu |
| `PulseHeader` | Ana sayfadaki atan kalpli özet kartı |
| `HeroCard` | Bordo renk geçişli, beyaz yazılı öne çıkan kart |
| `StripedCard` | Sol kenarında kategori renginde şerit olan kart |
| `ClubCard`, `ClubAvatar` | Kulüp kartı ve kulübün renkli emoji rozeti |
| `EventCard` | Tarih kutulu etkinlik kartı ve "Katılacağım" butonu |
| `KampusTopBar` | Ortak bordo üst çubuk |
| `LoadingState`, `MessageState`, `ErrorState` | Yükleniyor, boş liste ve hata görünümleri |
| `LimitedTextField` | Karakter sayaçlı, en az uzunluk uyarılı form alanı |
| `PrivacyNote` | Formlarda kişisel bilgi paylaşmama uyarısı |
| `UnverifiedBadge` | Yönetici onayı almamış kulüp ve etkinlikler için "Doğrulanmamış" etiketi |
| `MonthCalendar` | Pazartesiden başlayan aylık takvim; etkinlik günleri, bugün ve seçili gün işaretli |

Her bileşenin bir `@Preview`'ı vardır. Android Studio'da dosyayı açıp **Split** görünümüne geçerek uygulamayı çalıştırmadan görebilirsin.

## Mimari

```
Compose ekranı  →  ViewModel (StateFlow<UiState>)  →  NeedRepository / ClubRepository / AdminRepository (arayüzler)
                                                        ├─ Fake...Repository    (örnek veriler)
                                                        └─ Remote...Repository  (backend, Retrofit)
```

- **Ekranlar ikiye ayrılır.** `XxxScreen` ViewModel'e bağlanır, `XxxContent` yalnızca durum (state) alır. Ön izlemeler `XxxContent` üzerinden çalışır.
- **ViewModel'ler yalnızca repository arayüzlerini bilir.** Veri kaynağı değiştiğinde ViewModel'ler ve ekranlar değişmez.
- **Sekmeli ana ekran** (`MainTabsScreen`) yalnızca yerleşimden sorumludur; sekme içerikleri `AppNavHost` tarafından verilir.
- **Modeller (`data/model`) saf Kotlin'dir.** İçlerinde Android sınıfı kullanılmaz. Ekrana ait metin, emoji ve renk eşlemeleri `ui/components/` altındaki `NeedUiMappings.kt`, `ClubUiMappings.kt` ve `CategoryColors.kt` içindedir. Bu ayrım ileride iOS'a (Kotlin Multiplatform) geçişi kolaylaştırmak için bilinçli olarak yapıldı.
- **Bağımlılık enjeksiyonu için kütüphane kullanılmaz.** Basit bir `AppContainer` yeterlidir.
- **Ekranlardaki tüm metinler** `res/values/strings.xml` içindedir.

## Backend entegrasyonu

Endpoint ve JSON biçimlerinin asıl kaynağı `backend` dalındaki **`docs/api-contract.md`** dosyasıdır. Android tarafındaki DTO'lar (`data/remote/dto/NeedDtos.kt`, `ClubDtos.kt`) bu sözleşmeyle birebir aynı tutulur.

| Durum | Bölüm |
|---|---|
| ✅ Bağlı | İhtiyaçlar: listeleme, detay, oluşturma, destek ver / geri al, durum güncelleme |
| ✅ Bağlı | Kulüpler: listeleme, detay, ekleme, düzenleme, silme (`RemoteClubRepository`) |
| ✅ Bağlı | Etkinlikler: listeleme, ekleme, düzenleme, silme, katılım aç / kapa |
| ✅ Bağlı | Yönetici: anahtar doğrulama, kulüp / etkinlik onayı, kulüp / etkinlik / ihtiyaç kaldırma (`RemoteAdminRepository`, `X-Admin-Key`) |
| ✅ Bağlı | Bildirimler: `POST /api/v1/reports`, `GET /api/v1/admin/reports`, `PATCH /api/v1/admin/reports/:id/resolve` (`RemoteReportRepository`, `ReportDtos.kt`). Sözleşmeyle birebir aynı; gerçek sunucuyla 32/32 kontrol geçti |

- Başkasının kulübünü düzenleme gibi yetkisiz işlemlerde sunucunun `403` yanıtı, repository arayüzünün beklediği hataya çevrilir (sözleşme §5.3).
- Yönetici girişinde yanlış anahtar "Anahtar geçersiz", çok fazla deneme (`429`) ise sunucunun mesajıyla gösterilir.

### Backend'e bağlanma

1. Backend'i çalıştır (`backend` dalındaki README'de anlatılıyor; varsayılan port 3000).
2. Proje kökündeki `local.properties` dosyasına backend adresini ekle:
   ```properties
   api.baseUrl=http://localhost:3000/
   ```
   - **Emülatör:** `adb reverse tcp:3000 tcp:3000` komutunu çalıştır; emülatör bilgisayardaki sunucuya `localhost` üzerinden ulaşır.
   - **Neden `10.0.2.2` değil?** Android 17 (API 37), uygulamaların izinsiz olarak yerel ağ adreslerine (`10.x`, `192.168.x`) bağlanmasını engeller; `10.0.2.2` ile istekler zaman aşımına uğrar. `adb reverse` ile `localhost` bu kurala takılmaz. İnternetteki (HTTPS) bir sunucu bu kuraldan etkilenmez.
   - **Gerçek telefon:** Telefonu USB ile bağlayıp aynı `adb reverse` komutunu kullan. Wi-Fi üzerinden yerel IP ile bağlanmak Android 17'de yukarıdaki kural nedeniyle çalışmaz.
   - Satır yoksa veya boşsa uygulama örnek verilerle çalışır.
3. Uygulamayı yeniden derle (`local.properties` derleme sırasında okunur).

`local.properties` Git'e eklenmez; adres herkesin kendi bilgisayarına özeldir. Yayın sürümünde backend adresi **HTTPS** olmalıdır; şifresiz HTTP izni yalnızca debug sürümündedir.

### Anonim istemci anahtarı

Uygulama ilk açıldığında rastgele bir anahtar üretir (iki UUID) ve telefonda saklar. Bu anahtar her isteğe `X-Client-Token` başlığıyla eklenir. Backend anahtarın yalnızca tek yönlü özetini tutar; "bu ihtiyaç benim mi?" ve "destek verdim mi?" bilgileri bununla hesaplanır. Anahtar kişiyle ilişkilendirilmez; uygulama silinirse yenisi üretilir.

### Hata mesajları

Backend'in hata yanıtındaki Türkçe mesaj kullanıcıya gösterilir. Örneğin paylaşılan metinde telefon numarası veya e-posta varsa backend `422 PII_DETECTED` döner ve form bu uyarıyı gösterir.

### Uygulamanın backend'den beklediği işlemler

| Arayüz | İşlem | Açıklama |
|---|---|---|
| `NeedRepository` | İhtiyaçları listele / getir | Tüm ihtiyaçlar veya tek bir ihtiyaç |
| | İhtiyaç oluştur | Başlık, açıklama, kategori |
| | Destek ver / geri al | Aynı kişi bir ihtiyaca yalnızca bir kez destek verebilir |
| | Durum güncelle | Yalnızca ihtiyacı paylaşan kişi |
| `ClubRepository` | Kulüpleri listele / getir | Tüm kulüpler veya tek bir kulüp |
| | Etkinlikleri listele | Tüm kulüplerin etkinlikleri, tarihe göre sıralı |
| | Katılımı bildir / geri al | Aynı kişi bir etkinliğe yalnızca bir kez katılım bildirebilir |
| | Kulüp ekle | Ad, genel amaç, kategori, erişim linkleri; eklenen kulüp doğrulanmamış ve ekleyene ait |
| | Etkinlik ekle | Kulüp, ad, başlangıç zamanı, açıklama, yer; yalnızca kulübün sahibi ekleyebilir |

Kampüs yer listesi (`data/campus/CampusPlaces.kt`) sık değişmediği için uygulamanın içinde tutulur, backend'den gelmez.

## Testler

```bash
./gradlew testDebugUnitTest
```

| Test sınıfı | Kontrol ettikleri |
|---|---|
| `FakeNeedRepositoryTest` | Destek ver / geri al, oluşturma, sahiplik kontrolü |
| `HomeViewModelTest` | Sıralama, kategori filtresi, özet sayıları |
| `NeedDetailViewModelTest` | Destek, yetkisiz durum değişikliğinde hata, bulunamayan kayıt |
| `CreateNeedViewModelTest` | Alan doğrulama, uzunluk sınırı, gönderim |
| `ClubsViewModelTest` | Yalnızca yaklaşan etkinliklerin sıralı gösterilmesi, kulüple eşleştirme, katılım, kulüp detayı |
| `RemoteNeedRepositoryTest` | Backend yanıtlarının işlenmesi, kişisel bilgi hatası (422), bulunamayan kayıt, sözleşmedeki örnek JSON'un okunması, anahtar uzunluğu |
| `CreateClubViewModelTest` | Link kontrolü (wa.me ve http reddi), form doğrulaması, link sayısı sınırı, doğrulanmamış kulüp oluşturma |
| `CreateEventViewModelTest` | Yalnızca kendi kulüplerinin seçilebilmesi, geçmiş tarih engeli, etkinlik oluşturma, yer önerileri, başkasının kulübüne ekleme engeli |
| `EditDeleteClubTest` | Düzenleme formlarının dolu açılması ve kaydetme, kulüp silinince etkinliklerin de silinmesi, etkinlik silme, başkasının kulübünü düzenleme/silme engeli |
| `MonthCalendarTest` | Takvim ızgarası: günlerin doğru haftanın gününe düşmesi, ay başı ve sonu boşlukları |
| `RemoteClubRepositoryTest` | Kulüp ve etkinlik yanıtlarının işlenmesi, gönderilen taslağın kırpılması, başkasının kulübünde `403`'ün hataya çevrilmesi, silinen kulübün etkinliklerinin de gitmesi, katılım aç / kapa, sözleşmedeki örnek JSON'ların okunması |
| `RemoteAdminRepositoryTest` | Yanlış anahtar (`401`), doğru anahtar, çok fazla deneme (`429`) mesajı, onay ve kaldırmadan sonra listelerin güncellenmesi, girişsiz işlem engeli |
| `ReportTest` | Uygulama hatası ve içerik için neden seçenekleri, form doğrulaması, bildirimin yönetici panelinde takma kodlar ve sayılarla görünmesi, tekrar bildirme ve kendi içeriğini bildirme engeli, resmi kulüpte paylaşan olmaması, Yok say ve İçeriği kaldır, girişsiz panelde bildirimlerin gizli olması, backend isteği ve JSON okuma |
| `AdminViewModelTest` | Yanlış anahtarla giriş engeli, doğru anahtarla giriş, onay bekleyenlerin listelenmesi, kulüp / etkinlik onaylama ve kaldırma, ihtiyaç kaldırma, girişsiz işlem engeli, çıkış |

Toplam 75 test.

### Backend testleri (179 test)

Backend'in kendi testleri `backend` dalında; `npm test` ile çalışır, hepsi geçiyor. Projede toplam 254 otomatik test var.

| Test dosyası | Test | Neyi kontrol eder? |
|---|:-:|---|
| `needs.integration.test.ts` | 46 | İhtiyaç uç noktaları: listeleme, filtreleme, sıralama, oluşturma, destek, durum, sahiplik, istek sınırı |
| `reports.integration.test.ts` | 37 | Bildir: hedef türleri, neden ile tür uyumu, kişisel bilgi, kendi içeriği, tekrar bildirme, yönetici listesi ve çözme |
| `v2.clubs.events.admin.integration.test.ts` | 26 | 106 resmi kulüp, kulüp ve etkinlikte sahiplik, katılım, yönetici girişi ve silme, gizli özetlerin dönmemesi |
| `piiGuard.test.ts` | 22 | Telefon numarası, e-posta ve kimlik / öğrenci numarası tespiti |
| `linkValidator.test.ts` | 13 | Instagram ve WhatsApp link kuralları, `wa.me` reddi |
| `pseudonym.test.ts` | 11 | Takma kodun biçimi, her seferinde aynı olması, geri çevrilememesi |
| `clubs.events.admin.integration.test.ts` | 10 | Kulüp, etkinlik ve yönetici uç noktalarının temel akışları |
| `rateLimitKeys.test.ts` | 6 | İstek sınırının IP ve anonim anahtarla birlikte tutulması |
| `crypto.test.ts` | 4 | Anonim anahtarın tek yönlü özeti (HMAC-SHA256) |
| `env.test.ts` | 4 | Ortam değişkenleri ve gizli değerlerin sızmaması |

### Uçtan uca testler (gerçek backend ile)

Otomatik testler sahte bir sunucuyla çalışır. Bunlara ek olarak `backend` dalındaki sunucu bilgisayarda geçici bir veritabanıyla çalıştırıldı ve uygulamanın gönderdiği isteklerin **aynısı** (aynı yol, `X-Client-Token` / `X-Admin-Key` başlıkları ve JSON gövdeleri) birden çok anonim kullanıcı taklit edilerek gönderildi.

**1. Çok kullanıcılı test: 35/35 kontrol geçti.** Üç anonim öğrenci (A, B, C) ve bir yönetici:
- Açılışta herkes aynı listeyi görüyor (106 kulüp, ihtiyaçlar ve özet sayılar); JSON'da Android'in beklediği bütün alanlar var.
- A'nın eklediği kulübü B ve C görüyor ama düzenleyemiyor veya silemiyor (`403`); resmi kulüpleri kimse değiştiremiyor; token olmadan yazma yapılamıyor (`401`).
- Telefon numaralı açıklama (`422`) ve `wa.me` linki (`400`) reddediliyor.
- B, A'nın kulübüne etkinlik ekleyemiyor; geçmiş tarih reddediliyor. B ve C katılınca sayı herkeste 2, B vazgeçince 1; düzenlemede katılım korunuyor.
- Farklı öğrencilerin destekleri doğru sayılıyor; "destek verdim" bilgisi kişiye özel.
- Yönetici: yanlış anahtar `401`, doğru anahtar giriş; onaylanan kulüp herkeste onaylı; sahibi düzenleyince onay sıfırlanıyor; kaldırılan ihtiyaç ve etkinlik herkesten gidiyor; kulüp silinince etkinlikleri de gidiyor.
- Art arda yanlış yönetici anahtarı denemeleri `429` ile engelleniyor.

**2. Bildir testi: 32/32 kontrol geçti.**
- İhtiyaç, kulüp, etkinlik ve uygulama hatası bildirimi `201` dönüyor; yanıt Android'in `CreateReportResponse` alanlarıyla aynı.
- Aynı içeriği tekrar bildirmek `409 ALREADY_REPORTED` ("Bu içeriği zaten bildirdin…"), kendi içeriğini bildirmek `403 CANNOT_REPORT_OWN` dönüyor; bu Türkçe mesajlar uygulamada aynen gösteriliyor.
- Uygulama hatası Android'in gönderdiği gibi `targetId: null` ile kabul ediliyor; uyumsuz neden (uygulama + spam) `400`, telefon numaralı açıklama `422`, olmayan içerik `404`, token'sız istek `401`.
- Yönetici listesindeki her bildirim Android'in `ReportDto` alanlarına sahip ve en yeni önce sıralı. Takma kodlar `#` + 6 karakter; etkinliğin paylaşanı kulüp sahibiyle aynı kodu taşıyor; resmi kulüpte paylaşan yok; bildirim sayıları doğru.
- Yanıtlarda ham kimlik özeti yok; öğrencilerin gördüğü yanıtlarda bildirim bilgisi yok.
- Yok say / Çözüldü `204` (tekrar basınca da `204`); içerik kaldırılınca bildirimi listeden düşüyor; sahibi kulübü silince bildirim açık kalıyor ve başlık boş geliyor (uygulama bu durumda yalnızca "Yok say" gösteriyor); olmayan bildirim `404`, yanlış anahtar `401`.

**3. Sunucuya ulaşılamayınca.** Emülatörde sunucu kapatıldı: uygulama çökmeden İhtiyaçlar ve Kulüpler sekmelerinde "Bir şeyler ters gitti" ekranı ve **Tekrar dene** butonu gösterdi; sunucu açılıp butona basılınca veriler yüklendi.

**4. Emülatörde elle deneme.** İhtiyaç, kulüp, etkinlik, takvim, yönetici paneli ve Bildir akışları denendi.

> Test sırasında öğrenilen: Android 17, uygulamaların yerel ağ adreslerine (`10.0.2.2`) izinsiz bağlanmasını engelliyor. Yerel testte `adb reverse` ile `localhost` kullanılmalı (bkz. [Backend'e bağlanma](#backende-bağlanma)).

## Gizlilik ilkeleri

Uygulama **mümkün olan en az kişisel veriyle** çalışacak şekilde tasarlanmıştır:
- Ad, öğrenci numarası, e-posta veya telefon **istenmez**.
- İhtiyaçlar anonim paylaşılır. Model yalnızca "bu ihtiyaç benim mi?" bilgisini tutar, paylaşanın kim olduğunu tutmaz.
- Etkinlik katılımı da anonimdir; yalnızca katılımcı sayısı ve "katılıyor muyum?" bilgisi tutulur.
- Kulüp eklerken yalnızca kulübün ortak hesapları paylaşılır. Kişisel telefon numarası içeren WhatsApp (`wa.me`) linkleri kabul edilmez ve formda kişisel hesap paylaşmama uyarısı vardır.
- Oluşturma ekranında kullanıcı, açıklamaya kişisel bilgi yazmaması konusunda uyarılır.
- Yeni bir özellik eklerken kişisel veri gerekiyorsa bu ekipçe ve KVKK açısından değerlendirilmelidir.

## Katkı ve dal kuralları

Depoda `main` dışında iki çalışma dalı vardır:

| Dal | Sorumlu | İçerik |
|---|---|---|
| `frontend` | Android ekibi | Android uygulaması |
| `backend` | Backend ekibi | Node.js + Express API |

- **`main` dalına doğrudan commit atılmaz.** Her ekip kendi dalında çalışır ve hazır olan değişiklikleri Pull Request ile `main`'e birleştirir.
- **Android tarafında PR açmadan önce** derlemenin ve testlerin geçtiğinden emin ol:
  ```bash
  ./gradlew assembleDebug testDebugUnitTest
  ```
- **Birleştirirken "Create a merge commit"** seçeneği kullanılır. Dal birleştirmeden sonra silinmez, aynı dalda çalışmaya devam edilir. "Squash and merge" sonraki PR'larda çakışmaya yol açar.
- **Yeni bağımlılık** yalnızca gerçekten gerekiyorsa eklenir ve `gradle/libs.versions.toml` üzerinden tanımlanır.
- **Commit'lerde** GitHub'ın gizli e-posta adresini (`...@users.noreply.github.com`) kullanman önerilir.

## Yol haritası

- [x] Proje iskeleti, tema, gezinme
- [x] Veri katmanı ve örnek verilerle çalışan repository'ler
- [x] İhtiyaç listesi, oluşturma ve detay ekranları
- [x] Üst sekmeler: İhtiyaçlar, Kulüpler, Harita
- [x] Kulüpler, kulüp detayı ve etkinliğe katılım
- [x] Kampüs yer listesi ve harita uygulamasında açma
- [x] Bordo-beyaz tasarım ve kategori renkleri
- [x] Uygulama ikonu (BŞEÜ)
- [x] ViewModel birim testleri
- [x] Retrofit katmanı ve ihtiyaçların backend'e bağlanması
- [x] Kulüp ekleme (erişim linkleriyle) ve etkinlik ekleme
- [x] Eklenen kulüp ve etkinlikleri düzenleme / silme
- [x] "Ekip arıyorum" kategorisi için "Katıl" akışı
- [x] Etkinliklerin takvim görünümü
- [x] Üniversitenin gerçek kulüp listesi (106 aktif kulüp)
- [x] Yönetici paneli: kulüp / etkinlik onayı, içerik kaldırma (Android tarafı)
- [x] Örnek etkinlikler
- [x] Kulüp ve etkinliklerin backend'e bağlanması
- [x] Yönetici işlemlerinin backend'e bağlanması
- [ ] Kampüs yerlerini gerçek bilgilerle doğrulamak
- [x] "Bildir" butonu ve yöneticide bildirimler (Android tarafı)
- [x] Bildirimlerin backend'e bağlanması
- [ ] Kampüs haritası ve kampüs içi yol tarifi
- [ ] Pomodoro ve birlikte çalışan öğrenci sayısı (anonim, toplu)
- [ ] Kontenjanlı etkinlikler için anonim bilet kodu

### İşaretlenmeyenler neden yapılmadı?

| Madde | Neden | Ne gerekiyor |
|---|---|---|
| **Kampüs yerlerini doğrulamak** | Harita yer listesi tahminidir; yanlış bilgi öğrencileri yanlış yere götürebilir. | Bina adları ve konumları (kampüsü bilen birinden). |
| **Kampüs haritası ve yol tarifi** | Ekip kararıyla ertelendi. Ayrıca OpenStreetMap'te kampüs içi yaya yolu verisi çok eksik (yalnızca ~0,5 km kayıtlı) ve binaların çoğunun adı yok. | Harita teknolojisi seçimi (Google Maps için API anahtarı ve faturalandırma hesabı), bina adları ve eksik yürüyüş yollarının OpenStreetMap'e eklenmesi. |
| **Pomodoro ve birlikte çalışan öğrenci sayısı** | Ekip kararıyla şimdilik yapılmadı. "Seninle X kişi çalışıyor" sayacı için ayrıca backend'de gerçek zamanlı bir altyapı gerekiyor. | Pomodoro için yerleşim kararı; canlı sayaç için backend desteği. |
| **Anonim bilet kodu** | "Katılacağım" butonu bir kayıt değil, ilgi göstergesidir: kulüp kaç kişinin geleceğini bilir ama kimin geleceğini bilmez, çünkü kişisel veri tutulmaz. Kontenjanlı atölye, sertifikalı eğitim veya gezi gibi isim listesi gereken etkinliklerde öğrenci şimdilik kulübün kendi Instagram / WhatsApp kanalından kayıt olur. | Katılan öğrenciye `#K4PQ2M` gibi anonim bir bilet kodu gösterilmesi; kulüp sahibinin kod listesini görüp kapıda kontrol etmesi (isim gerekmez). Bildir'deki takma kod altyapısı kullanılabilir. Backend'de etkinlik kontenjanı ve bilet kodu uç noktaları gerekir. |
