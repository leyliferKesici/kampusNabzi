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
| **🔐 Yönetici paneli** | Gizli girişle açılır. Onay bekleyen kulüp ve etkinlikleri **onaylama** veya **kaldırma**. Uygunsuz ihtiyaç paylaşımlarını kaldırma. |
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

**Harita**
- **🗺️ Harita** sekmesinde bir yere dokun. Telefondaki harita uygulaması o yeri gösterir.

### Yönetici olarak

1. Ana ekranın üstündeki **"Kampüsün Nabzı"** yazısına **uzun bas**.
2. Yönetici anahtarını gir ve **Giriş yap**'a bas.
   - Backend'e bağlıyken: `.env` dosyasındaki `ADMIN_KEY`.
   - Örnek verilerle çalışırken deneme anahtarı: `demo-admin`.
3. Panelde üç bölüm var:
   - **Onay bekleyen kulüpler:** Onayla / Kaldır.
   - **Onay bekleyen etkinlikler:** Onayla / Kaldır.
   - **İhtiyaç paylaşımları:** Uygunsuz olanı kaldır.
4. Her kaldırmadan önce onay sorulur. İşin bitince sağ üstteki **Çıkış**'a bas.

---

## Testler

| Bölüm | Çalıştırma | Kapsam |
|---|---|---|
| **Android** | `./gradlew testDebugUnitTest` | 63 birim testi: ViewModel'ler, örnek ve backend repository'leri, form doğrulamaları, sahiplik kuralları, yönetici işlemleri, takvim, sözleşmedeki örnek JSON'ların okunması |
| **Backend** | `npm test` | 125 test: uç noktalar, doğrulama, kişisel veri filtresi, sahiplik, yönetici yetkisi, istek sınırları |

Ayrıca gerçek backend'e karşı **çok kullanıcılı uçtan uca test** yapıldı (35/35 kontrol geçti). Bu testte üç anonim öğrenci ve bir yönetici taklit edildi ve şunlar doğrulandı:
- Görünürlük ve sahiplik engeli
- Katılım sayılarının tutarlılığı
- Kişisel veri ve link filtreleri
- Yönetici onayı ve kaldırma
- Kaba kuvvet koruması

Sunucuya ulaşılamadığında uygulamanın çökmeden hata ekranı ve "Tekrar dene" gösterdiği de denendi.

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
- [x] İhtiyaçların, kulüplerin, etkinliklerin ve yönetici işlemlerinin backend'e bağlanması
- [x] Kurumsal bordo tasarım ve uygulama ikonu
- [x] Android ve backend otomatik testleri

**Sırada**
- [ ] Uygunsuz içerik için **"Bildir"** butonu. Backend'de bildirim uç noktası gerekiyor.
- [ ] Backend'in internette (HTTPS) yayınlanması ve yayın sürümü APK.
- [ ] Kampüs yer listesinin gerçek bina bilgileriyle doğrulanması.
- [ ] Kimlik saklamadan, okul e-postasıyla bir kerelik **öğrenci doğrulaması**.
- [ ] Kampüs haritası ve kampüs içi yol tarifi.
- [ ] Pomodoro ve birlikte çalışan öğrenci sayısı (anonim, toplu).

Her maddenin nedeni ve gerektirdikleri [Android README'nin yol haritası](https://github.com/leyliferKesici/kampusNabzi/blob/frontend/README.md#yol-haritası) bölümünde yazılıdır.

---

## Ekip çalışması

| Alan | Sorumluluk |
|---|---|
| **Android (frontend)** | Arayüz, mimari, backend bağlantısı, Android testleri |
| **Backend** | REST API, veritabanı, güvenlik, backend testleri |

**Kurallar**
- `main` dalına doğrudan kod eklenmez. Kod `frontend` ve `backend` dallarında kalır.
- API'de bir değişiklik gerekiyorsa önce [API sözleşmesi](https://github.com/leyliferKesici/kampusNabzi/blob/backend/docs/api-contract.md) güncellenir, sonra iki taraf koda geçer.
- Her değişiklikten sonra derleme ve testler çalıştırılır.
- Commit'lerde GitHub'ın gizli e-posta adresi (`...@users.noreply.github.com`) kullanılır.
