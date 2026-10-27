# Kampüsün Nabzı

Bilecik Şeyh Edebali Üniversitesi öğrencileri için bir dayanışma uygulaması. Öğrenciler ihtiyaçlarını paylaşır, diğer öğrenciler bu ihtiyaçlara destek verir ve çözüm süreci herkesin gözü önünde takip edilir.

Android uygulaması `frontend` dalında, backend (Node.js + Express) `backend` dalında geliştirilir. Bu README Android uygulamasını anlatır.

## İçindekiler
- [Özellikler](#özellikler)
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

İlk sürüm (v1) üç ekrandan oluşur:

| Ekran | İçerik |
|---|---|
| **Ana sayfa** | İhtiyaç kartları, kategoriye göre filtre, durumlara göre özet ("Kampüsün nabzı"), aşağı çekerek yenileme |
| **İhtiyaç oluşturma** | Başlık, açıklama ve kategori; uzunluk doğrulaması ve kişisel veri uyarısı |
| **İhtiyaç detayı** | Katılım sayısı, destek ver / geri al, çözüm süreci adımları; paylaşan kişi durumu güncelleyebilir |

**Kategoriler:** Akademik, Barınma, Ulaşım, Yemek, Malzeme, Kampüs sorunu, Ekip arıyorum, Diğer

**Çözüm durumları:** Açık → Çözüm sürecinde → Çözüldü

> Backend hazır olana kadar uygulama **örnek verilerle** çalışır. Veriler bellekte tutulur ve uygulama kapanınca sıfırlanır.

## Teknolojiler

| Alan | Kullanılan |
|---|---|
| Dil | Kotlin 2.4 |
| Arayüz | Jetpack Compose, Material 3 |
| Mimari | MVVM (ViewModel + StateFlow) |
| Gezinme | Navigation Compose (type-safe rotalar) |
| Ağ | Retrofit *(eklenecek, bkz. [Backend entegrasyonu](#backend-entegrasyonu))* |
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
│  ├─ model/                  Need, NeedDraft, NeedCategory, NeedStatus
│  ├─ repository/             NeedRepository (arayüz)
│  └─ fake/                   FakeNeedRepository, SampleNeeds (örnek veriler)
└─ ui/
   ├─ theme/                  Renkler, tipografi, şekiller, durum renkleri
   ├─ navigation/             Rotalar ve AppNavHost
   ├─ components/             Yeniden kullanılabilir bileşenler
   └─ feature/
      ├─ home/                HomeScreen, HomeViewModel
      ├─ create/              CreateNeedScreen, CreateNeedViewModel
      └─ detail/              NeedDetailScreen, NeedDetailViewModel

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
| `KampusTopBar` | Ortak üst çubuk |
| `LoadingState`, `MessageState`, `ErrorState` | Yükleniyor, boş liste ve hata görünümleri |

Her bileşenin bir `@Preview`'ı vardır. Android Studio'da dosyayı açıp **Split** görünümüne geçerek uygulamayı çalıştırmadan görebilirsin.

## Mimari

```
Compose ekranı  →  ViewModel (StateFlow<UiState>)  →  NeedRepository (arayüz)
                                                        ├─ FakeNeedRepository    (şu an)
                                                        └─ RemoteNeedRepository  (backend hazır olunca)
```

- **Ekranlar ikiye ayrılır.** `XxxScreen` ViewModel'e bağlanır, `XxxContent` yalnızca durum (state) alır. Ön izlemeler `XxxContent` üzerinden çalışır.
- **ViewModel'ler yalnızca `NeedRepository` arayüzünü bilir.** Veri kaynağı değiştiğinde ViewModel'ler ve ekranlar değişmez.
- **Modeller (`data/model`) saf Kotlin'dir.** İçlerinde Android sınıfı kullanılmaz. Ekrana ait metin, emoji ve renk eşlemeleri `ui/components/NeedUiMappings.kt` içindedir. Bu ayrım ileride iOS'a (Kotlin Multiplatform) geçişi kolaylaştırmak için bilinçli olarak yapıldı.
- **Bağımlılık enjeksiyonu için kütüphane kullanılmaz.** Basit bir `AppContainer` yeterlidir.
- **Ekranlardaki tüm metinler** `res/values/strings.xml` içindedir.

## Backend entegrasyonu

Backend hazır olduğunda yapılacaklar:
1. `data/remote/` altına Retrofit arayüzü (`NeedApi`), DTO'lar ve DTO ↔ model dönüştürücüleri eklenecek.
2. `NeedRepository`'yi uygulayan bir `RemoteNeedRepository` yazılacak.
3. `di/AppContainer.kt` içindeki tek satır `FakeNeedRepository()` yerine `RemoteNeedRepository(...)` olacak.

Endpoint ve JSON formatlarını tanımlayan **API sözleşmesi** (`docs/api-contract.md`) hazırlanıyor. Backend tarafı bu sözleşmeye göre geliştirilecek.

Uygulamanın backend'den beklediği işlemler `NeedRepository` arayüzünde tanımlıdır:

| İşlem | Açıklama |
|---|---|
| İhtiyaçları listele | Tüm ihtiyaçlar |
| İhtiyaç getir | Tek bir ihtiyaç |
| İhtiyaç oluştur | Başlık, açıklama, kategori |
| Destek ver / geri al | Aynı kişi bir ihtiyaca yalnızca bir kez destek verebilir |
| Durum güncelle | Yalnızca ihtiyacı paylaşan kişi |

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

## Gizlilik ilkeleri

Uygulama **mümkün olan en az kişisel veriyle** çalışacak şekilde tasarlanmıştır:
- Ad, öğrenci numarası, e-posta veya telefon **istenmez**.
- İhtiyaçlar anonim paylaşılır. Model yalnızca "bu ihtiyaç benim mi?" bilgisini tutar, paylaşanın kim olduğunu tutmaz.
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
- [x] Veri katmanı ve örnek verilerle çalışan repository
- [x] Ana sayfa, ihtiyaç oluşturma ve detay ekranları
- [x] ViewModel birim testleri
- [ ] API sözleşmesi ve Retrofit katmanı
- [ ] "Ekip arıyorum" kategorisi için "Katıl" akışı
- [ ] Uygulama ikonu
- [ ] Uygunsuz içerik için "Bildir" butonu
- [ ] Kampüs haritası
- [ ] Topluluk ve etkinlik takvimi
- [ ] Pomodoro ve birlikte çalışan öğrenci sayısı (anonim, toplu)
