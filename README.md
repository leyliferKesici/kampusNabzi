# Kampüsün Nabzı

**Bilecik Şeyh Edebali Üniversitesi** öğrencilerinin ihtiyaçlarını paylaştığı, birbirine destek olduğu ve kulüp etkinliklerini takip ettiği anonim kampüs uygulaması.

> Yarışma teması: **Topluluk • Toplum • Toplanmak**
>
> 📱 Platform: Android · 🔒 Hesap yok, kişisel veri yok · 🚧 Proje geliştirme aşamasındadır

---

## İçindekiler
- [Tanıtım videosu](#tanıtım-videosu)
- [Kod nerede?](#kod-nerede)
- [Projenin amacı](#projenin-amacı)
- [Uygulamada neler var?](#uygulamada-neler-var)
- [Çalışma mantığı](#çalışma-mantığı)
- [Kullanılan teknolojiler](#kullanılan-teknolojiler)
- [Kurulum](#kurulum)
- [Kullanım](#kullanım)
- [Testler](#testler)
- [Gizlilik ilkeleri](#gizlilik-ilkeleri)
- [Mevcut durum ve yol haritası](#mevcut-durum-ve-yol-haritası)
- [Ekip çalışması](#ekip-çalışması)

---

## Tanıtım videosu

<!-- Video bağlantısını aşağıdaki VIDEO_BAGLANTISI yazan yere yapıştır (ör. https://youtu.be/...). -->
**▶ [Tanıtım videosunu izle](VIDEO_BAGLANTISI)**

**Videoda neler var?**

| Bölüm | İçerik |
|---|---|
| **1. Sorun ve amaç** | Kampüsteki talepler neden dağınık kalıyor, Kampüsün Nabzı bunu nasıl topluyor? |
| **2. İhtiyaç paylaşma** | Anonim ihtiyaç paylaşma, kişisel bilgi uyarısı, kategori seçimi |
| **3. Destek ve çözüm süreci** | Destek verme, "Kampüsün nabzı" özet kartı, ihtiyacın Açık → Çözüm sürecinde → Çözüldü olarak güncellenmesi |
| **4. Kulüpler ve etkinlikler** | 106 resmi kulüp, kulüp detayı ve erişim linkleri, etkinliklerin Liste ve Takvim görünümü, etkinliğe katılım |
| **5. Kulüp ve etkinlik ekleme** | Kulüp ekleme (güvenli link kontrolü), etkinlik ekleme, "Doğrulanmamış" etiketi |
| **6. Yönetici paneli** | Gizli giriş, onay bekleyen kulüp ve etkinlikleri onaylama, uygunsuz içeriği kaldırma |
| **7. Gizlilik ve mimari** | Hesapsız anonim anahtar, kişisel veri filtresi, MVVM mimarisi ve backend bağlantısı |

---

## Kod nerede?

Bu dal (`main`) yalnızca projenin tanıtımını içerir. Kod, iki ayrı dalda geliştirilir:

| Dal | İçerik | Ayrıntılı belge |
|---|---|---|
| [`frontend`](https://github.com/leyliferKesici/kampusNabzi/tree/frontend) | Android uygulaması (Kotlin, Jetpack Compose) | [Android README](https://github.com/leyliferKesici/kampusNabzi/blob/frontend/README.md) |
| [`backend`](https://github.com/leyliferKesici/kampusNabzi/tree/backend) | REST API (Node.js, Express, Prisma) | [Backend README](https://github.com/leyliferKesici/kampusNabzi/blob/backend/README.md) · [API sözleşmesi](https://github.com/leyliferKesici/kampusNabzi/blob/backend/docs/api-contract.md) |

---

## Projenin amacı

**Sorun:** Kampüste öğrencilerin ortak sorunları ve ihtiyaçları dağınık kalıyor. "Kütüphane sınav haftasında geç saate kadar açık olsun", "akşam servisi yetersiz", "proje için tasarımcı arıyorum" gibi talepler WhatsApp gruplarında kayboluyor. Kaç kişinin aynı şeyi istediği görünmüyor. Çözülüp çözülmediği de takip edilemiyor. Kulüp etkinlikleri de farklı Instagram hesaplarına dağılmış durumda. Ayrıca birçok öğrenci adıyla yazmaktan çekindiği için sorunlar hiç dile getirilmiyor.

**Çözüm:** Kampüsün Nabzı, bu talepleri tek bir yerde toplar:

- Öğrenci ihtiyacını **anonim olarak** paylaşır. Diğer öğrenciler **destek vererek** ihtiyacın ne kadar yaygın olduğunu gösterir.
- İhtiyacın **çözüm süreci** (Açık → Çözüm sürecinde → Çözüldü) herkese açık takip edilir.
- Üniversitenin **106 aktif kulübü** ve yaklaşan **etkinlikleri** tek listede ve takvimde görünür. Öğrenci tek dokunuşla katılımını bildirir.
- Uygulamadan eklenen kulüp ve etkinlikler, **yönetici onayından** geçene kadar "Doğrulanmamış" etiketiyle gösterilir.

**Temayla ilişkisi:** Uygulama öğrencileri ortak sorunlar etrafında **topluluk** olarak bir araya getirir. Kampüs **toplumunun** sesini görünür kılar. Kulüp etkinlikleriyle de **toplanmayı** kolaylaştırır.

---

## Uygulamada neler var?

Ana ekranın üstünde üç sekme vardır: **💬 İhtiyaçlar · 🎭 Kulüpler · 🗺️ Harita**.

| Bölüm | Özellikler |
|---|---|
| **💬 İhtiyaçlar** | İhtiyaç paylaşma (başlık, açıklama, kategori). Destek verme / geri alma. Çözüm süreci takibi. Kategori filtresi. Açık, süren ve çözülen ihtiyaçları gösteren "Kampüsün nabzı" özet kartı. "Ekip arıyorum" ilanlarında "Destek ver" yerine **"Katıl"** yazar. |
| **🎭 Kulüpler** | Üniversitenin 106 aktif kulübü (ad, kuruluş amacı, kuruluş dönemi). Yaklaşan etkinlikler **Liste** veya aylık **Takvim** görünümünde. Etkinliğe katılım. Kulüp ekleme (ad, amaç, kategori, Instagram/WhatsApp linkleri) ve etkinlik ekleme (ad, tarih-saat, açıklama, yer). Kendi eklediğin kulüp ve etkinlikleri düzenleme ve silme. |
| **🚩 Bildir** | Başkasının ihtiyacını, kulübünü veya etkinliğini **neden + açıklama** ile bildirme. Ana ekrandaki menüden **uygulama hatası** bildirme. Bildirim anonimdir. |
| **🔐 Yönetici paneli** | Gizli girişle açılır. Kullanıcı **bildirimlerini** inceleme (paylaşan ve bildiren anonim takma kodla), içeriği kaldırma veya yok sayma. Onay bekleyen kulüp ve etkinlikleri **onaylama** veya **kaldırma**. Uygunsuz ihtiyaç paylaşımlarını kaldırma. |
| **🗺️ Harita** | Kampüsteki önemli yerlerin listesi. Bir yere dokununca telefondaki harita uygulamasında açılır. |

**Tasarım:** Üniversitenin resmi logosundan alınan kurumsal bordo (`#A70E13`) ve beyaz kullanılır. Her kategorinin kendi rengi vardır. Uygulama ikonunda nabız çizgisi ve "BŞEÜ" yazısı bulunur.

---

## Çalışma mantığı

### Genel yapı

Uygulama iki parçadan oluşur: öğrencinin telefonundaki **Android uygulaması** ve verileri saklayan **backend** (sunucu). İkisi, `backend` dalındaki [API sözleşmesinde](https://github.com/leyliferKesici/kampusNabzi/blob/backend/docs/api-contract.md) tanımlı REST uç noktalarıyla JSON üzerinden konuşur.

```mermaid
flowchart LR
    subgraph Telefon["📱 Android uygulaması"]
        E[Ekranlar<br/>Jetpack Compose] --> VM[ViewModel]
        VM --> R[Repository]
    end
    R -- "HTTPS + JSON<br/>X-Client-Token" --> API
    subgraph Sunucu["🖥️ Backend"]
        API[Express REST API] --> G[Doğrulama ve<br/>kişisel veri filtresi]
        G --> DB[(Veritabanı<br/>Prisma)]
    end
```

**Android tarafında MVVM mimarisi** kullanılır:
- **Ekran** yalnızca çizer ve kullanıcının dokunuşlarını ViewModel'e iletir.
- **ViewModel** ekranın o anki durumunu hazırlar ve kararları verir.
- **Repository** verinin nereden geldiğini gizler. Aynı arayüzün iki uygulaması vardır: örnek verilerle telefonda çalışan sürüm ve backend'e bağlanan sürüm. Böylece uygulama, tek bir ayarla örnek veriden gerçek sunucuya geçer. Ekranlarda hiçbir değişiklik gerekmez.

Veri değiştiğinde (örneğin biri destek verdiğinde) ekran kendiliğinden güncellenir. Bunu Kotlin Flow sağlar.

### Hesap olmadan kimlik: anonim anahtar

Uygulama kullanıcıdan ad, e-posta veya şifre istemez. Bunun yerine:

1. Uygulama ilk açıldığında telefonda **rastgele bir anahtar** üretir (iki UUID) ve saklar.
2. Bu anahtar her isteğe `X-Client-Token` başlığıyla eklenir.
3. Sunucu anahtarın kendisini değil, yalnızca **tek yönlü özetini** (HMAC-SHA256) saklar.
4. "Bu ihtiyaç benim mi?", "Destek verdim mi?", "Etkinliğe katılıyor muyum?" gibi bilgiler bu özetle hesaplanır.

Sonuç: Sunucu kimin ne paylaştığını bilmez. Yalnızca "bu istek, bu içeriği oluşturan telefondan mı geliyor?" sorusunu cevaplayabilir.

### Örnek akış: bir ihtiyaç paylaşılıp destek alıyor

```mermaid
sequenceDiagram
    actor A as Öğrenci A
    actor B as Öğrenci B
    participant S as Backend
    A->>S: POST /needs (başlık, açıklama, kategori)
    S->>S: Kişisel veri var mı? (telefon, e-posta, kimlik no)
    S-->>A: 201 · İhtiyaç oluşturuldu (isMine: true)
    B->>S: GET /needs
    S-->>B: Liste (isMine: false)
    B->>S: POST /needs/:id/support
    S-->>B: Destek sayısı +1
    A->>S: PATCH /needs/:id/status (Çözüm sürecinde)
    S-->>A: Yalnızca sahibi değiştirebilir ✓
```

### Kurallar

| Kural | Nasıl uygulanır |
|---|---|
| **Sahiplik** | Bir ihtiyacın durumunu, bir kulübü ve kulübün etkinliklerini yalnızca onu ekleyen telefon değiştirebilir. Başkası denerse sunucu `403` döner, uygulamada düzenle/sil butonları zaten görünmez. |
| **Yönetici onayı** | Uygulamadan eklenen veya düzenlenen kulüp ve etkinlikler "Doğrulanmamış" etiketiyle görünür. Yönetici onaylayınca etiket kalkar. Üniversitenin resmi kulüpleri baştan onaylıdır. |
| **Kişisel veri filtresi** | Paylaşılan metinde telefon numarası, e-posta veya kimlik/öğrenci numarası varsa sunucu paylaşımı reddeder (`422`) ve uygulama uyarı gösterir. |
| **Güvenli linkler** | Kulüp linklerinde yalnızca `https` Instagram profilleri ile WhatsApp grup ve kanal linkleri kabul edilir. Kişisel telefon numarası içeren `wa.me` linkleri reddedilir. |
| **Kötüye kullanım sınırı** | Sunucu, aynı kaynaktan gelen aşırı istekleri sınırlar. Yönetici anahtarına art arda yanlış denemeler geçici olarak engellenir. |
| **Bildirim ve takma kod** | Öğrenciler uygunsuz içeriği bildirir. Yönetici, paylaşanı ve bildireni gerçek kimlikle değil, anonim anahtardan türetilen sabit bir takma kodla görür (ör. `#A7F3K2`). Kimlik öğrenilemez ama "bu kişinin içerikleri kaç kez bildirildi" veya "bu kişi kaç bildirim yaptı" görülebilir. Kendi içeriğini ve aynı içeriği ikinci kez bildirmek engellenir. |

### Yönetici

Yönetici paneline, ana ekrandaki **"Kampüsün Nabzı"** yazısına uzun basılarak girilir; öğrenciler bu girişi görmez. Yönetici anahtarı uygulamanın içine yazılmaz. Yönetici anahtarı kendisi girer ve anahtar telefona kaydedilmez. Anahtarı sunucu doğrular (`X-Admin-Key`).

---

## Kullanılan teknolojiler

| Alan | Teknoloji |
|---|---|
| **Android dili ve arayüz** | Kotlin, Jetpack Compose, Material 3 |
| **Android mimarisi** | MVVM (ViewModel, Kotlin Coroutines ve Flow), repository deseni |
| **Ekranlar arası geçiş** | Navigation Compose (tip güvenli rotalar) |
| **Sunucuyla iletişim** | Retrofit, kotlinx.serialization (JSON) |
| **Android derleme** | Gradle Kotlin DSL, version catalog · minSdk 26 (Android 8.0), targetSdk 37 |
| **Backend** | Node.js (20+), TypeScript, Express |
| **Veritabanı** | Prisma ORM · SQLite (geliştirme), PostgreSQL (yayın) |
| **Doğrulama ve güvenlik** | Zod, Helmet, express-rate-limit, kişisel veri filtresi, HMAC ile anonim kimlik |
| **Test** | JUnit, kotlinx-coroutines-test (Android) · Vitest (backend) |

Bilerek eklenmeyenler: Android'de bağımlılık enjeksiyonu kütüphanesi (Hilt), yerel veritabanı (Room), harita ve resim kütüphaneleri. Uygulama küçük tutuldu; her kütüphane gerçekten ihtiyaç olduğu için var.

---

## Kurulum

Uygulama iki şekilde çalıştırılabilir:

- **A) Yalnızca Android, örnek verilerle:** En hızlı yol. Sunucu gerekmez, bütün ekranlar örnek verilerle çalışır.
- **B) Android + backend:** Veriler gerçek sunucudan gelir.

### Gerekenler

| Araç | Ne için |
|---|---|
| [Android Studio](https://developer.android.com/studio) (güncel sürüm) | Android uygulamasını açmak ve çalıştırmak. Gerekli JDK içinde gelir. |
| Android 8.0 veya üstü telefon ya da Android Studio emülatörü | Uygulamayı çalıştırmak |
| [Node.js](https://nodejs.org/) 20 veya üstü | Yalnızca B seçeneği için, backend'i çalıştırmak |
| [Git](https://git-scm.com/) | Depoyu indirmek |

### A) Android uygulamasını örnek verilerle çalıştırma

1. Depoyu indirip `frontend` dalına geç:
   ```bash
   git clone https://github.com/leyliferKesici/kampusNabzi.git
   cd kampusNabzi
   git checkout frontend
   ```
2. Android Studio'da **File → Open** ile `kampusNabzi` klasörünü aç.
3. Android Studio Gradle eşitlemesini (sync) kendiliğinden yapar. İlk açılışta birkaç dakika sürebilir.
4. Üstteki cihaz listesinden bir emülatör veya USB ile bağlı telefonu seç ve **Run ▶** butonuna bas.

> Komut satırından derlemek için: `./gradlew assembleDebug` (Windows'ta `gradlew.bat assembleDebug`).

### B) Backend'i çalıştırıp uygulamayı bağlama

**1. Backend'i başlat** (ayrı bir klasörde):

```bash
git clone -b backend https://github.com/leyliferKesici/kampusNabzi.git kampusNabzi-backend
cd kampusNabzi-backend
npm install
cp .env.example .env
```

`.env` dosyasında iki değeri değiştir. İkisi de **en az 32 karakter** olmalı:
- `SERVER_PEPPER`: Anonim anahtarların özetlenmesinde kullanılan gizli değer. Rastgele üretmek için:
  `node -e "console.log(require('crypto').randomBytes(48).toString('hex'))"`
- `ADMIN_KEY`: Yönetici paneline giriş anahtarı.

```bash
npm run db:generate   # Prisma istemcisini üretir
npm run db:push       # Veritabanı tablolarını oluşturur (SQLite)
npm run db:seed       # 106 resmi kulübü ve örnek ihtiyaçları yükler
npm run dev           # Sunucuyu başlatır: http://localhost:3000/api/v1
```

Çalıştığını kontrol etmek için tarayıcıda `http://localhost:3000/api/v1/health` adresini aç: `{"status":"ok","db":"up"}` görmelisin.

**2. Android uygulamasını sunucuya bağla.** Android projesinin kök klasöründeki `local.properties` dosyasına şu satırı ekle:

```properties
api.baseUrl=http://localhost:3000/
```

**3. Emülatörün veya USB ile bağlı telefonun bilgisayardaki sunucuya ulaşmasını sağla:**

```bash
adb reverse tcp:3000 tcp:3000
```

**4.** Uygulamayı Android Studio'dan yeniden çalıştır. `local.properties` derleme sırasında okunur.

> **Notlar**
> - `local.properties` Git'e eklenmez. Satır yoksa uygulama örnek verilerle çalışır.
> - **Neden `adb reverse`?** Android 17, uygulamaların izinsiz olarak yerel ağ adreslerine (`10.0.2.2`, `192.168.x.x`) bağlanmasını engeller. `adb reverse` ile `localhost` üzerinden bağlanmak bu kurala takılmaz. İnternette yayınlanan (HTTPS) bir sunucu bu kuraldan etkilenmez.
> - Şifresiz HTTP izni yalnızca debug sürümünde ve yalnızca `localhost` / `10.0.2.2` için vardır. Yayın sürümü yalnızca HTTPS kullanır.

---

## Kullanım

### Öğrenci olarak

**İhtiyaç paylaşmak ve destek vermek**
1. **💬 İhtiyaçlar** sekmesinde sağ alttaki **"İhtiyaç paylaş"** butonuna dokun.
2. Başlık (5–80 karakter), açıklama (10–500 karakter) ve kategori seç, **Paylaş**'a bas. Ad, numara veya e-posta yazma; yazarsan uygulama uyarır.
3. Listede bir ihtiyaca dokunarak detayını aç. **"Destek ver"** ile desteğini bildir, tekrar basarak geri al.
4. Kendi paylaştığın ihtiyacın durumunu detay ekranından **Açık → Çözüm sürecinde → Çözüldü** olarak güncelle.
5. Üstteki kategori çipleriyle listeyi filtrele, aşağı çekerek yenile.

**Kulüpler ve etkinlikler**
1. **🎭 Kulüpler** sekmesinde yaklaşan etkinlikleri **Liste** veya **Takvim** olarak gör. Takvimde bir güne dokununca o günün etkinlikleri listelenir.
2. Bir etkinlikte **"Katılacağım"** butonuyla katılımını bildir.
3. Bir kulübe dokunarak amacını, kuruluş dönemini, erişim linklerini ve etkinliklerini gör.
4. **Ekle** butonundan **Kulüp ekle** veya **Etkinlik ekle**'yi seç:
   - Kulüp: ad, genel amaç, kategori ve en az bir Instagram veya WhatsApp grup/kanal linki.
   - Etkinlik: kulüp (yalnızca senin eklediğin kulüpler), etkinlik adı, tarih ve saat, açıklama, yer.
5. Eklediğin kulüp ve etkinlikleri kulüp detayındaki **⋮** menüsünden veya etkinlik kartındaki **Düzenle / Sil** butonlarıyla yönet. Eklediklerin yönetici onaylayana kadar "Doğrulanmamış" etiketiyle görünür.

**Bildir**
1. Başkasının ihtiyacında sağ üstteki **Bildir**'e, kulüpte **⋮ → Bildir**'e veya etkinlik kartındaki **Bildir**'e dokun.
2. Bir neden seç (Uygunsuz / hakaret, Kişisel bilgi içeriyor, Yanıltıcı / sahte, Spam / tekrar, Diğer) ve kısa bir açıklama yaz (10–300 karakter).
3. **Gönder**'e bas. Uygulamada bir hata görürsen ana ekranın sağ üstündeki **⋮ → Hata bildir**'i kullan.

**Harita**
- **🗺️ Harita** sekmesinde bir yere dokun. Telefondaki harita uygulaması o yeri gösterir.

### Yönetici olarak

1. Ana ekranın üstündeki **"Kampüsün Nabzı"** yazısına **uzun bas**.
2. Yönetici anahtarını gir ve **Giriş yap**'a bas.
   - Backend'e bağlıyken: `.env` dosyasındaki `ADMIN_KEY`.
   - Örnek verilerle çalışırken deneme anahtarı: `demo-admin`.
3. Panelde dört bölüm var:
   - **Bildirimler:** Neden, açıklama, bildirilen içerik; paylaşan ve bildiren takma koduyla. **İçeriği kaldır** veya **Yok say** (uygulama hatasında **Çözüldü**).
   - **Onay bekleyen kulüpler:** Onayla / Kaldır.
   - **Onay bekleyen etkinlikler:** Onayla / Kaldır.
   - **İhtiyaç paylaşımları:** Uygunsuz olanı kaldır.
4. Her kaldırmadan önce onay sorulur. İşin bitince sağ üstteki **Çıkış**'a bas.

---

## Testler

Projede toplam **254 otomatik test** var: Android'de 75, backend'de 179. Hepsi geçiyor. Bunlara ek olarak Android ve backend birlikte, gerçek sunucuyla **uçtan uca** test edildi.

### Android (75 test)

Çalıştırma: `./gradlew testDebugUnitTest`. Testler telefon veya emülatör gerektirmez, bilgisayarda çalışır.

| Test sınıfı | Test | Neyi kontrol eder? |
|---|:-:|---|
| `HomeViewModelTest` | 2 | İhtiyaç listesinin sıralanması, kategori filtresi, özet karttaki sayılar |
| `CreateNeedViewModelTest` | 4 | İhtiyaç formunun doğrulanması, uzunluk sınırları, gönderim, sunucu hatasının gösterilmesi |
| `NeedDetailViewModelTest` | 3 | Destek ver / geri al, başkasının ihtiyacının durumunu değiştirme engeli, bulunamayan kayıt |
| `FakeNeedRepositoryTest` | 4 | Örnek verilerle destek, oluşturma ve sahiplik kuralları |
| `ClubsViewModelTest` | 3 | Yalnızca yaklaşan etkinliklerin tarih sırasıyla gösterilmesi, etkinliğin kulüple eşleşmesi, katılım |
| `CreateClubViewModelTest` | 4 | Link kontrolü (`wa.me` ve `http` reddi), form doğrulaması, en fazla 5 link, yeni kulübün "Doğrulanmamış" olması |
| `CreateEventViewModelTest` | 5 | Yalnızca kendi kulübüne etkinlik ekleme, geçmiş tarih engeli, etkinlik oluşturma, kampüs yeri önerileri |
| `EditDeleteClubTest` | 5 | Düzenleme formunun dolu açılması, kulüp silinince etkinliklerinin de silinmesi, başkasının kulübünü düzenleme / silme engeli |
| `MonthCalendarTest` | 3 | Takvimde günlerin doğru haftanın gününe düşmesi, ay başı ve sonu boşlukları |
| `AdminViewModelTest` | 8 | Yanlış anahtarla giriş engeli, doğru anahtarla giriş, onay bekleyenlerin listelenmesi, onaylama ve kaldırma, girişsiz işlem engeli, çıkış |
| `ReportTest` | 10 | Bildirim nedenleri ve form doğrulaması, bildirimin yöneticide takma kodlar ve sayılarla görünmesi, tekrar bildirme ve kendi içeriğini bildirme engeli, Yok say ve İçeriği kaldır, backend isteği |
| `RemoteNeedRepositoryTest` | 9 | Backend'den gelen ihtiyaç yanıtlarının işlenmesi, kişisel bilgi hatası (`422`), bulunamayan kayıt, sözleşmedeki örnek JSON'un okunması, anonim anahtar uzunluğu |
| `RemoteClubRepositoryTest` | 8 | Backend kulüp ve etkinlik yanıtları, başkasının kulübünde `403`'ün doğru hataya çevrilmesi, silinen kulübün etkinliklerinin de gitmesi, katılım, sözleşmedeki örnek JSON'lar |
| `RemoteAdminRepositoryTest` | 7 | Backend yönetici girişi (yanlış anahtar `401`, çok fazla deneme `429`), onay ve kaldırmadan sonra listelerin güncellenmesi, bildirimlerin yüklenmesi ve kapatılması |

### Backend (179 test)

Çalıştırma: `npm test` (Vitest). Testler geçici bir test veritabanı üzerinde çalışır.

| Test dosyası | Test | Neyi kontrol eder? |
|---|:-:|---|
| `needs.integration.test.ts` | 46 | İhtiyaç uç noktaları: listeleme, filtreleme, sıralama, oluşturma, destek aç / kapa, durum güncelleme, sahiplik, hata biçimi, istek sınırı |
| `reports.integration.test.ts` | 37 | Bildir: dört hedef türü, neden ile tür uyumu, açıklama uzunluğu, kişisel bilgi (`422`), olmayan içerik (`404`), kendi içeriği (`403`), tekrar bildirme (`409`), yönetici listesi ve çözme |
| `v2.clubs.events.admin.integration.test.ts` | 26 | 106 resmi kulübün yüklenmesi, kulüp ve etkinlikte sahiplik, katılım aç / kapa, yönetici girişi ve silme, yanıtlarda gizli kimlik özetlerinin hiç dönmemesi |
| `piiGuard.test.ts` | 22 | Metinlerde telefon numarası, e-posta ve kimlik / öğrenci numarası tespiti |
| `linkValidator.test.ts` | 13 | Instagram ve WhatsApp link kuralları, `wa.me` reddi, Android ile aynı örnekler |
| `pseudonym.test.ts` | 11 | Takma kodun biçimi (`#` + 6 karakter), her seferinde aynı kodun üretilmesi, koddan kimliğe geri dönülememesi |
| `clubs.events.admin.integration.test.ts` | 10 | Kulüp, etkinlik ve yönetici uç noktalarının temel akışları |
| `rateLimitKeys.test.ts` | 6 | İstek sınırının IP ve anonim anahtarla birlikte tutulması (kampüste aynı ağı paylaşan öğrenciler birbirini kilitlemez), ham anahtarın sayaçta görünmemesi |
| `crypto.test.ts` | 4 | Anonim anahtarın tek yönlü özeti (HMAC-SHA256), ham anahtarın hiçbir yerde görünmemesi |
| `env.test.ts` | 4 | Ortam değişkenleri: yönetici anahtarının en az 32 karakter olması, hata mesajlarında gizli değer sızmaması |

### Uçtan uca testler (Android + gerçek backend)

Otomatik testler sahte bir sunucuyla çalışır. Bunlara ek olarak `backend` dalındaki sunucu bilgisayarda geçici bir veritabanıyla çalıştırıldı ve uygulamanın gönderdiği isteklerin **aynısı** (aynı yol, `X-Client-Token` / `X-Admin-Key` başlıkları ve JSON gövdeleri) birden çok anonim kullanıcı taklit edilerek gönderildi.

| Test | Sonuç |
|---|---|
| **Çok kullanıcılı test** (üç anonim öğrenci + yönetici) | ✅ 35/35 kontrol |
| **Bildir testi** | ✅ 32/32 kontrol |
| **Sunucuya ulaşılamayınca** uygulamanın davranışı | ✅ Çökme yok |
| **Emülatörde elle deneme** | ✅ |

**1. Çok kullanıcılı test: 35/35.** Üç anonim öğrenci (A, B, C) ve bir yönetici:
- Açılışta herkes aynı listeyi görüyor (106 kulüp, ihtiyaçlar ve özet sayılar); JSON'da Android'in beklediği bütün alanlar var.
- A'nın eklediği kulübü B ve C görüyor ama düzenleyemiyor veya silemiyor (`403`); resmi kulüpleri kimse değiştiremiyor; token olmadan yazma yapılamıyor (`401`).
- Telefon numaralı açıklama (`422`) ve `wa.me` linki (`400`) reddediliyor.
- B, A'nın kulübüne etkinlik ekleyemiyor; geçmiş tarih reddediliyor. B ve C katılınca sayı herkeste 2, B vazgeçince 1; düzenlemede katılım korunuyor.
- Farklı öğrencilerin destekleri doğru sayılıyor; "destek verdim" bilgisi kişiye özel.
- Yönetici: yanlış anahtar `401`, doğru anahtar giriş; onaylanan kulüp herkeste onaylı; sahibi düzenleyince onay sıfırlanıyor; kaldırılan ihtiyaç ve etkinlik herkesten gidiyor; kulüp silinince etkinlikleri de gidiyor.
- Art arda yanlış yönetici anahtarı denemeleri `429` ile engelleniyor.

**2. Bildir testi: 32/32.**
- İhtiyaç, kulüp, etkinlik ve uygulama hatası bildirimi `201` dönüyor; yanıt Android'in beklediği alanlarla aynı.
- Aynı içeriği tekrar bildirmek `409` ("Bu içeriği zaten bildirdin…"), kendi içeriğini bildirmek `403` dönüyor; bu Türkçe mesajlar uygulamada aynen gösteriliyor.
- Uygulama hatası `targetId: null` ile kabul ediliyor; uyumsuz neden (uygulama + spam) `400`, telefon numaralı açıklama `422`, olmayan içerik `404`, token'sız istek `401`.
- Yönetici listesindeki her bildirim Android'in beklediği alanlara sahip ve en yeni önce sıralı. Takma kodlar `#` + 6 karakter; etkinliğin paylaşanı kulüp sahibiyle aynı kodu taşıyor; resmi kulüpte paylaşan yok; bildirim sayıları doğru.
- Yanıtlarda ham kimlik özeti yok; öğrencilerin gördüğü yanıtlarda bildirim bilgisi yok.
- Yok say / Çözüldü `204` (tekrar basınca da `204`); içerik kaldırılınca bildirimi listeden düşüyor; sahibi kulübü silince bildirim açık kalıyor ve başlık boş geliyor (uygulama bu durumda yalnızca "Yok say" gösteriyor); olmayan bildirim `404`, yanlış anahtar `401`.

**3. Sunucuya ulaşılamayınca.** Emülatörde sunucu kapatıldı: uygulama çökmeden "Bir şeyler ters gitti" ekranı ve **Tekrar dene** butonu gösterdi; sunucu açılıp butona basılınca veriler yüklendi.

**4. Emülatörde elle deneme.** İhtiyaç, kulüp, etkinlik, takvim, yönetici paneli ve Bildir akışları denendi.

> **Test sırasında öğrenilen:** Android 17, uygulamaların izinsiz olarak yerel ağ adreslerine (`10.0.2.2`, `192.168.x.x`) bağlanmasını engelliyor. Bu yüzden yerel testte `adb reverse` ile `localhost` kullanılıyor (bkz. [Kurulum](#kurulum)). İnternetteki HTTPS sunucu bu kuraldan etkilenmez.

---

## Gizlilik ilkeleri

- Ad, e-posta, öğrenci numarası veya telefon **istenmez ve saklanmaz**.
- Kullanıcı yalnızca rastgele bir anonim anahtarla tanınır. Sunucu bu anahtarın yalnızca tek yönlü özetini saklar.
- Paylaşılan metinlerde kişisel veri varsa sunucu paylaşımı reddeder.
- Kulüp verisinde danışman ve başkan adları gibi kişisel bilgiler bilerek yer almaz.
- Yönetici anahtarı uygulamaya gömülmez ve telefona kaydedilmez.
- Kişisel veri gerektiren her yeni özellik ekipçe ve KVKK açısından değerlendirilir.

---

## Mevcut durum ve yol haritası

**Tamamlandı**
- [x] İhtiyaç paylaşma, destek verme ve çözüm süreci
- [x] Üniversitenin 106 aktif kulübü
- [x] Kulüp ve etkinlik ekleme, düzenleme, silme
- [x] Etkinlik takvimi ve katılım
- [x] "Ekip arıyorum" için "Katıl" akışı
- [x] Yönetici paneli: kulüp ve etkinlik onayı, içerik kaldırma
- [x] "Bildir" butonu ve yöneticide bildirimler (anonim takma kodla), backend'e bağlı
- [x] İhtiyaçların, kulüplerin, etkinliklerin, yönetici işlemlerinin ve bildirimlerin backend'e bağlanması
- [x] Kurumsal bordo tasarım ve uygulama ikonu
- [x] Android (75) ve backend (179) otomatik testleri, çok kullanıcılı (35/35) ve Bildir (32/32) uçtan uca testleri

**Sırada**
- [ ] Backend'in internette (HTTPS) yayınlanması ve yayın sürümü APK.
- [ ] Kampüs yer listesinin gerçek bina bilgileriyle doğrulanması.
- [ ] Kimlik saklamadan, okul e-postasıyla bir kerelik **öğrenci doğrulaması**.
- [ ] Kampüs haritası ve kampüs içi yol tarifi.
- [ ] Pomodoro ve birlikte çalışan öğrenci sayısı (anonim, toplu).
- [ ] Kontenjanlı etkinlikler için **anonim bilet kodu**. "Katılacağım" butonu bugün bir kayıt değil, ilgi göstergesi: kulüp kaç kişinin geleceğini bilir, kimin geleceğini bilmez. İsim listesi gereken etkinliklerde öğrenci şimdilik kulübün kendi kanalından kayıt oluyor. Planımız, katılan öğrenciye `#K4PQ2M` gibi bir kod gösterip kapıda bu kodu kontrol etmek: kontenjan ve yoklama yapılabilir, isim gerekmez.

Her maddenin nedeni ve gerektirdikleri [Android README'nin yol haritası](https://github.com/leyliferKesici/kampusNabzi/blob/frontend/README.md#yol-haritası) bölümünde yazılıdır.

---

## Ekip çalışması

| Alan | Kişi | Sorumluluk |
|---|---|---|
| **Android (frontend)** | Leylifer Kesici | Arayüz, mimari, backend bağlantısı, Android testleri |
| **Backend** | Mustafa Güngör | REST API, veritabanı, güvenlik, backend testleri |

**Kurallar**
- `main` dalına doğrudan kod eklenmez. Kod `frontend` ve `backend` dallarında kalır.
- API'de bir değişiklik gerekiyorsa önce [API sözleşmesi](https://github.com/leyliferKesici/kampusNabzi/blob/backend/docs/api-contract.md) güncellenir, sonra iki taraf koda geçer.
- Her değişiklikten sonra derleme ve testler çalıştırılır.
- Commit'lerde GitHub'ın gizli e-posta adresi (`...@users.noreply.github.com`) kullanılır.
