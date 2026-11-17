# Kampüsün Nabzı

Bilecik Şeyh Edebali Üniversitesi öğrencileri için bir kampüs dayanışma ve topluluk platformu:

- **İhtiyaçlar:** Öğrenciler ihtiyaçlarını ve kampüste yaşanan sorunları paylaşır, diğer öğrenciler destek verir ve çözüm süreci herkesin gözü önünde takip edilir.
- **Kulüpler:** Öğrenci kulüpleri ve yaklaşan etkinlikleri; etkinliklere katılım bildirilir.
- **Harita:** Kampüsteki önemli yerler; dokununca telefondaki harita uygulamasında açılır.

Proje iki parçadan oluşur:
- **Android uygulaması:** Kotlin, Jetpack Compose
- **Backend:** Node.js, Express

Bu README ekibin ortak yol haritasıdır. Kim neyi yapıyor, ne bitti, sırada ne var ve iki tarafın nasıl konuşacağı burada yazar.

## İçindekiler
- [Ekip ve dallar](#ekip-ve-dallar)
- [İlk sürümün kapsamı](#ilk-sürümün-kapsamı)
- [Frontend (Android)](#frontend-android)
- [Backend (Node.js + Express)](#backend-nodejs--express)
- [API sözleşmesi (v1)](#api-sözleşmesi-v1)
- [Gizlilik ilkeleri](#gizlilik-ilkeleri)
- [Ekipçe karar verilecekler](#ekipçe-karar-verilecekler)
- [Sonraki sürümler](#sonraki-sürümler)

## Ekip ve dallar

| Dal | Sorumlu | İçerik |
|---|---|---|
| `frontend` | Android geliştirici | Android uygulaması ([ayrıntılı README](https://github.com/leyliferKesici/kampusNabzi/blob/frontend/README.md)) |
| `backend` | Backend geliştirici | Node.js + Express API |
| `main` | Ortak | Birleştirilmiş, çalışan sürüm |

**Kurallar:**
- **`main`'e doğrudan commit atılmaz.** Herkes kendi dalında çalışır, hazır olan değişiklikler Pull Request ile `main`'e alınır.
- **Birleştirirken "Create a merge commit"** seçeneği kullanılır. Dal birleştirmeden sonra silinmez, aynı dalda çalışmaya devam edilir.
- **API'de bir değişiklik gerekiyorsa** önce bu README'deki [API sözleşmesi](#api-sözleşmesi-v1) güncellenir, sonra kod yazılır. İki taraf da sözleşmeye göre çalışır.
- **Commit'lerde** GitHub'ın gizli e-posta adresi (`...@users.noreply.github.com`) kullanılır. *Settings → Emails → "Keep my email addresses private"*

## İlk sürümün kapsamı

Ana ekranın üstünde üç sekme vardır: **İhtiyaçlar · Kulüpler · Harita**.

| Bölüm | Ekranlar |
|---|---|
| **İhtiyaçlar** | İhtiyaç listesi (kategori filtresi, durum özeti), ihtiyaç oluşturma, ihtiyaç detayı (destek ver / geri al, çözüm durumu) |
| **Kulüpler** | Yaklaşan etkinlikler ve kulüp listesi, kulüp detayı, etkinliğe katılım bildirme |
| **Harita** | Önemli yerlerin listesi; dokununca harita uygulamasında açılır |

- **İhtiyaç kategorileri:** Akademik, Barınma, Ulaşım, Yemek, Malzeme, Kampüs sorunu, Ekip arıyorum, Diğer
- **Çözüm durumları:** Açık → Çözüm sürecinde → Çözüldü
- **Kulüp kategorileri:** Teknoloji, Bilim, Sanat, Kültür, Spor, Sosyal sorumluluk
- **Tasarım:** Üniversitenin kurumsal bordosu (`#A70E13`) ve beyaz; uygulama ikonunda nabız çizgisi ve "BŞEÜ"
- **Kullanıcı hesabı yok.** Uygulama anonim çalışır, ayrıntılar için bkz. [Gizlilik ilkeleri](#gizlilik-ilkeleri).

---

## Frontend (Android)

**Dal:** `frontend`

**Teknolojiler:** Kotlin, Jetpack Compose, Material 3, MVVM, Navigation Compose, Retrofit, Gradle Kotlin DSL

Kurulum, klasör yapısı ve mimari ayrıntıları `frontend` dalındaki [README](https://github.com/leyliferKesici/kampusNabzi/blob/frontend/README.md)'de anlatılıyor.

### ✅ Yapılanlar
- [x] Proje iskeleti: Gradle Kotlin DSL, version catalog, Material 3 tema (açık/koyu), gezinme
- [x] Veri katmanı: `Need` modeli, `NeedRepository` arayüzü
- [x] Backend hazır olana kadar örnek verilerle çalışan `FakeNeedRepository`
- [x] Yeniden kullanılabilir bileşenler: ihtiyaç kartı, durum rozeti, kategori çipi, destek butonu, çözüm süreci adımları, nabız özeti, yükleniyor/hata/boş görünümleri
- [x] İhtiyaç listesi: kategori filtresi, aşağı çekerek yenileme
- [x] İhtiyaç oluşturma: doğrulamalı form, kişisel veri uyarısı
- [x] İhtiyaç detayı: destek ver/geri al, çözüm süreci; paylaşan kişi durumu güncelleyebilir
- [x] Üst sekmeler: İhtiyaçlar, Kulüpler, Harita
- [x] Kulüpler: yaklaşan etkinlikler, kulüp listesi, kulüp detayı, etkinliğe katılım (`ClubRepository`, örnek verilerle)
- [x] Harita: önemli yerlerin listesi, harita uygulamasında açma (ek kütüphane yok)
- [x] Bordo-beyaz tasarım, kategori renkleri, koyu tema
- [x] Uygulama ikonu: nabız çizgisi ve "BŞEÜ"
- [x] ViewModel ve repository birim testleri (16 test)
- [x] Android README'si

### ⏳ Yapılacaklar
**Backend bağlantısı** (backend'in ilk endpoint'leri hazır olunca):
- [ ] Retrofit ve kotlinx-serialization bağımlılıklarını eklemek
- [ ] `data/remote/`: `NeedApi`, `ClubApi`, DTO'lar, DTO ↔ model dönüştürücüleri
- [ ] `RemoteNeedRepository`, `RemoteClubRepository` ve `AppContainer`'da fake yerine bunları kullanmak
- [ ] İlk açılışta anonim cihaz kimliği (UUID) üretip saklamak ve her isteğe `X-Device-Id` başlığıyla eklemek
- [ ] `INTERNET` iznini eklemek; yerel testte HTTP'ye izin veren ağ ayarını yalnızca debug sürümüne koymak
- [ ] API adresini derleme türüne göre ayarlamak (debug: yerel, release: sunucu)
- [ ] 400/403/404 ve bağlantı hatalarını kullanıcıya anlaşılır göstermek

**İçerik:**
- [ ] Kulüp adlarını ve kampüs yer listesini gerçek bilgilerle doğrulamak (şu an örnek)

**Arayüz:**
- [ ] "Ekip arıyorum" kategorisinde "Destek ver" yerine "Katıl" butonu
- [ ] Uygunsuz içerik için "Bildir" butonu (backend'deki bildir endpoint'iyle birlikte)
- [ ] Kampüs içi yol tarifi: Google Haritalar'da olmayan yürüyüş yollarıyla kendi kampüs haritamız
- [ ] Gerçek cihazda görsel kontrol (koyu tema, küçük ekran)

---

## Backend (Node.js + Express)

**Dal:** `backend`

Android uygulaması şu an örnek verilerle çalışıyor. Backend, aşağıdaki [API sözleşmesine](#api-sözleşmesi-v1) uyduğu anda uygulama tek satırlık bir değişiklikle gerçek API'ye bağlanacak.

### ⏳ Yapılacaklar (öncelik sırasıyla)

**1. Proje kurulumu**
- [ ] Express projesini `backend` dalında oluşturmak
- [ ] Ortam değişkenleri (`PORT`, veritabanı bağlantısı vb.) için `.env` dosyası. `.env` depoya eklenmez, yerine `.env.example` eklenir.
- [ ] `GET /api/v1/health` endpoint'i, sunucunun ayakta olduğunu kontrol etmek için
- [ ] Backend için kısa bir README: nasıl kurulur ve çalıştırılır

**2. Veritabanı**
- [ ] Veritabanını seçmek (bkz. [Ekipçe karar verilecekler](#ekipçe-karar-verilecekler))
- [ ] `needs`, `supports`, `clubs`, `events` ve `attendances` tablolarını/koleksiyonlarını oluşturmak (bkz. [Veri modeli önerisi](#veri-modeli-önerisi))
- [ ] Test için örnek veri (seed). Android'deki örnek ihtiyaçlar, kulüpler ve etkinliklerle aynı olursa karşılaştırma kolaylaşır.

**3. Temel endpoint'ler (ilk teslim)**
- [ ] `GET /api/v1/needs`
- [ ] `GET /api/v1/needs/:id`
- [ ] `POST /api/v1/needs`

Bu üçü hazır olunca Android ekibine haber ver; liste, detay ve oluşturma ekranları bağlanabilir.

**4. Destek ve durum**
- [ ] `POST /api/v1/needs/:id/support` ve `DELETE /api/v1/needs/:id/support`
- [ ] `PATCH /api/v1/needs/:id/status`, yalnızca ihtiyacı paylaşan cihaz için

**5. Kulüpler ve etkinlikler**
- [ ] `GET /api/v1/clubs` ve `GET /api/v1/clubs/:id`
- [ ] `GET /api/v1/events`: yaklaşan etkinlikler, tarihe göre sıralı
- [ ] `POST /api/v1/events/:id/attendance` ve `DELETE /api/v1/events/:id/attendance`
- [ ] Kulüp ve etkinlik bilgilerini kimin gireceğine karar vermek (bkz. [Ekipçe karar verilecekler](#ekipçe-karar-verilecekler))

**6. Güvenlik ve sağlamlık**
- [ ] `X-Device-Id` başlığını zorunlu kılan ve UUID biçimini kontrol eden bir middleware
- [ ] Gelen veriyi doğrulama (uzunluklar, kategori ve durum değerleri) ve standart hata biçimi
- [ ] İstek sınırlama (rate limit): örneğin bir cihaz saatte en fazla 5 ihtiyaç paylaşabilsin
- [ ] Hata loglarına kişisel veri ve cihaz kimliği yazmamak

**7. Yayına alma**
- [ ] Telefonlardan erişilebilen bir sunucuya HTTPS ile yayınlamak
- [ ] Yayın adresini Android ekibiyle paylaşmak

**8. Sonraki sürüm için**
- [ ] `POST /api/v1/needs/:id/report`: uygunsuz içerik bildirimi
- [ ] Bildirilen içerikler için basit bir moderasyon yöntemi

### Veri modeli önerisi

Bu bir öneri; tablo ve alan adları backend'in tercihine bırakılmıştır. Önemli olan, API'nin döndüğü JSON'un sözleşmeye uymasıdır.

**needs**
| Alan | Tür | Not |
|---|---|---|
| `id` | string / UUID | |
| `title` | string | 5–80 karakter |
| `description` | string | 10–500 karakter |
| `category` | enum | Bkz. [Sabit değerler](#sabit-değerler) |
| `status` | enum | Varsayılan `OPEN` |
| `owner_device_id` | string | **API'de asla dönülmez** |
| `created_at` | timestamp | |

**supports**
| Alan | Tür | Not |
|---|---|---|
| `need_id` | → needs.id | |
| `device_id` | string | **API'de asla dönülmez** |
| `created_at` | timestamp | |

`(need_id, device_id)` çifti benzersiz olmalı; bir cihaz bir ihtiyaca yalnızca bir kez destek verebilir. `supportCount` bu tablodan sayılır.

**clubs**
| Alan | Tür | Not |
|---|---|---|
| `id` | string | |
| `name` | string | |
| `description` | string | |
| `category` | enum | Bkz. [Sabit değerler](#sabit-değerler) |
| `member_count` | int | |

**events**
| Alan | Tür | Not |
|---|---|---|
| `id` | string / UUID | |
| `club_id` | → clubs.id | |
| `title` | string | |
| `description` | string | |
| `location` | string | Ör. "Merkez Kütüphane, Konferans Salonu" |
| `starts_at` | timestamp | |

**attendances**
| Alan | Tür | Not |
|---|---|---|
| `event_id` | → events.id | |
| `device_id` | string | **API'de asla dönülmez** |
| `created_at` | timestamp | |

`(event_id, device_id)` çifti benzersiz olmalı. `attendeeCount` bu tablodan sayılır.

### Android emülatörüyle yerel test
- Emülatör, bilgisayardaki `localhost`'a **`http://10.0.2.2:<PORT>`** adresinden ulaşır.
- Gerçek telefonla test için telefon ve bilgisayar aynı Wi-Fi ağında olmalı ve bilgisayarın yerel IP adresi kullanılmalı.

---

## API sözleşmesi (v1)

İki tarafın da uyduğu ortak tanım. **Değişiklik gerekirse önce burası güncellenir.**

### Genel
- **Temel adres:** `/api/v1`
- **Veri biçimi:** JSON, UTF-8
- **Tarihler:** ISO 8601, UTC (`2026-10-28T09:30:00Z`)
- **Her istekte** `X-Device-Id: <uuid>` başlığı gönderilir. Bu kimlik uygulama ilk açıldığında rastgele üretilir ve kişiyle ilişkilendirilmez.

### Sabit değerler
| Alan | Değerler |
|---|---|
| `category` (ihtiyaç) | `ACADEMIC`, `HOUSING`, `TRANSPORT`, `FOOD`, `SUPPLIES`, `CAMPUS_ISSUE`, `TEAM_SEARCH`, `OTHER` |
| `status` | `OPEN`, `IN_PROGRESS`, `RESOLVED` |
| `category` (kulüp) | `TECHNOLOGY`, `SCIENCE`, `ARTS`, `CULTURE`, `SPORTS`, `SOCIAL` |

### Need nesnesi
```json
{
  "id": "b3f1c2a0-...",
  "title": "Kütüphane sınav haftasında 24 saat açık olsun",
  "description": "Vize ve final haftalarında kütüphane 22.00'de kapanıyor...",
  "category": "ACADEMIC",
  "status": "OPEN",
  "supportCount": 128,
  "isSupportedByMe": false,
  "isMine": false,
  "createdAt": "2026-10-26T14:05:00Z"
}
```
`isSupportedByMe` ve `isMine` alanlarını backend, isteği yapan cihazın `X-Device-Id` değerine bakarak hesaplar. Cihaz kimlikleri hiçbir yanıtta yer almaz.

### Club nesnesi
```json
{
  "id": "bilisim",
  "name": "Bilişim Kulübü",
  "description": "Yazılım, mobil uygulama ve yapay zekâ üzerine atölyeler...",
  "category": "TECHNOLOGY",
  "memberCount": 214
}
```

### Event nesnesi
```json
{
  "id": "kotlin-atolyesi",
  "clubId": "bilisim",
  "title": "Kotlin ile Android'e giriş atölyesi",
  "description": "Bilgisayarını getir, ilk Android uygulamanı birlikte yazalım.",
  "location": "Mühendislik Fakültesi, Bilgisayar Lab. 2",
  "startsAt": "2026-11-18T14:30:00Z",
  "attendeeCount": 38,
  "isAttending": true
}
```
`isAttending` alanı da isteği yapan cihaza göre hesaplanır.

### Endpoint'ler

| Metot | Yol | Gövde | Başarılı yanıt | Açıklama |
|---|---|---|---|---|
| `GET` | `/health` | – | `200` `{"status":"ok"}` | Sunucu kontrolü |
| `GET` | `/needs` | – | `200` `Need[]` | Tüm ihtiyaçlar, en yeni önce |
| `GET` | `/needs/:id` | – | `200` `Need` | Tek ihtiyaç |
| `POST` | `/needs` | `{ "title", "description", "category" }` | `201` `Need` | Paylaşan otomatik olarak ilk destekçi olur (`supportCount: 1`, `isMine: true`) |
| `POST` | `/needs/:id/support` | – | `200` `Need` | Destek ver. Zaten verilmişse hata vermez, aynı sonucu döner. |
| `DELETE` | `/needs/:id/support` | – | `200` `Need` | Desteği geri al. Zaten yoksa hata vermez. |
| `PATCH` | `/needs/:id/status` | `{ "status": "IN_PROGRESS" }` | `200` `Need` | Yalnızca paylaşan cihaz |
| `GET` | `/clubs` | – | `200` `Club[]` | Tüm kulüpler, ada göre sıralı |
| `GET` | `/clubs/:id` | – | `200` `Club` | Tek kulüp |
| `GET` | `/events` | – | `200` `Event[]` | Yaklaşan etkinlikler, tarihe göre sıralı. İsteğe bağlı `?clubId=` filtresi |
| `POST` | `/events/:id/attendance` | – | `200` `Event` | Katılım bildir. Zaten bildirilmişse hata vermez. |
| `DELETE` | `/events/:id/attendance` | – | `200` `Event` | Katılımı geri al. Zaten yoksa hata vermez. |

### Doğrulama kuralları
| Alan | Kural |
|---|---|
| `title` | Baştaki ve sondaki boşluklar silinir; 5–80 karakter |
| `description` | Baştaki ve sondaki boşluklar silinir; 10–500 karakter |
| `category` | Sabit değerlerden biri |
| `status` | Sabit değerlerden biri |

### Hata biçimi
```json
{
  "error": {
    "code": "VALIDATION_ERROR",
    "message": "Başlık en az 5 karakter olmalı."
  }
}
```

| HTTP | `code` | Ne zaman |
|---|---|---|
| `400` | `VALIDATION_ERROR` | Gövde kurallara uymuyor |
| `400` | `MISSING_DEVICE_ID` | `X-Device-Id` yok veya geçersiz |
| `403` | `NOT_OWNER` | Başkasının ihtiyacının durumu değiştirilmeye çalışılıyor |
| `404` | `NOT_FOUND` | İhtiyaç, kulüp veya etkinlik yok |
| `429` | `RATE_LIMITED` | Çok fazla istek |
| `500` | `INTERNAL_ERROR` | Beklenmeyen hata. Ayrıntı kullanıcıya gösterilmez. |

---

## Gizlilik ilkeleri

Uygulama **mümkün olan en az kişisel veriyle** çalışır. Bu ilke iki taraf için de geçerlidir.

- Ad, öğrenci numarası, e-posta veya telefon **istenmez ve saklanmaz**.
- Paylaşımlar anonimdir. Sahiplik, destek ve etkinlik katılımı bilgisi yalnızca rastgele üretilmiş cihaz kimliğiyle tutulur.
- Cihaz kimlikleri **hiçbir API yanıtında dönülmez** ve loglara yazılmaz.
- IP adresi gibi teknik veriler yalnızca güvenlik (istek sınırlama) için, gerekli süre kadar tutulur.
- Kişisel veri gerektiren her yeni özellik ekipçe ve **KVKK** açısından değerlendirilir.

## Ekipçe karar verilecekler

| Konu | Seçenekler / not |
|---|---|
| **Veritabanı** | PostgreSQL, MongoDB veya başlangıç için SQLite. Backend geliştiricisinin tercihi. |
| **Sunucu** | Öğrenci dostu ücretsiz/ucuz barındırma seçenekleri araştırılacak. HTTPS şart. |
| **Katılım ile destek** | Şu an aynı kavram: destek veren kişi sayısı = katılım sayısı. Ayrılması istenirse sözleşmeye yeni alan eklenir. |
| **Moderasyon** | Anonim paylaşım kötüye kullanılabilir. "Bildir" butonu ve bildirimlerin kim tarafından inceleneceği belirlenmeli. |
| **Kimlik doğrulama** | v1'de yok. İleride `@ogrenci.bilecik.edu.tr` e-postasıyla doğrulama düşünülebilir. |
| **Durumu kim değiştirir?** | Şu an yalnızca paylaşan kişi. Topluluk ya da yönetici onayı istenirse sözleşme güncellenir. |
| **Kulüp ve etkinlik bilgilerini kim girer?** | Kulüp yöneticileri mi, bir yönetici paneli mi, yoksa üniversitenin sitesinden mi alınacak? Karar verilince sözleşmeye ekleme/düzenleme endpoint'leri eklenir. |
| **Kampüs yer listesi** | Şu an uygulamanın içinde ve örnek. Gerçek bina adları ve konumları doğrulanmalı. |

## Sonraki sürümler

| Özellik | Gerektirdikleri |
|---|---|
| "Ekip arıyorum" için "Katıl" akışı | Android tarafı küçük bir değişiklik |
| Kampüs içi yol tarifi | Google Haritalar'da olmayan yürüyüş yollarıyla kendi kampüs çizimimiz ve rota hesaplama. Bina adları ve yollar kampüsü bilen biri tarafından belirlenmeli. |
| Etkinlik takvimi görünümü | Kulüp etkinliklerini aylık takvimde göstermek; mevcut etkinlik endpoint'leri yeterli |
| Pomodoro ve birlikte çalışan öğrenci sayısı | Pomodoro sayacı cihazda çalışır. Canlı ve anonim sayaç için backend'de gerçek zamanlı altyapı gerekir. Bölüm bilgisi isteğe bağlı olmalı. |
| iOS sürümü | Android tarafında Kotlin Multiplatform'a geçiş; Mac gerekir |
