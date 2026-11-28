# Kampüsün Nabzı

Bilecik Şeyh Edebali Üniversitesi öğrencileri için bir dayanışma platformu. Öğrenciler ihtiyaçlarını paylaşır, diğer öğrenciler bu ihtiyaçlara destek verir ve çözüm süreci herkesin gözü önünde takip edilir.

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

| Ekran | İçerik |
|---|---|
| **Ana sayfa** | İhtiyaç kartları, kategori filtresi, durumlara göre özet |
| **İhtiyaç oluşturma** | Başlık, açıklama, kategori |
| **İhtiyaç detayı** | Katılım (destek) sayısı, destek ver / geri al, çözüm durumu |

- **Kategoriler:** Akademik, Barınma, Ulaşım, Yemek, Malzeme, Kampüs sorunu, Ekip arıyorum, Diğer
- **Çözüm durumları:** Açık → Çözüm sürecinde → Çözüldü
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
- [x] Ana sayfa: liste, kategori filtresi, aşağı çekerek yenileme
- [x] İhtiyaç oluşturma: doğrulamalı form, kişisel veri uyarısı
- [x] İhtiyaç detayı: destek ver/geri al, çözüm süreci; paylaşan kişi durumu güncelleyebilir
- [x] ViewModel ve repository birim testleri (13 test)
- [x] Android README'si

### ⏳ Yapılacaklar
**Backend bağlantısı** (backend'in ilk endpoint'leri hazır olunca):
- [ ] Retrofit ve kotlinx-serialization bağımlılıklarını eklemek
- [ ] `data/remote/`: `NeedApi`, DTO'lar, DTO ↔ model dönüştürücüleri
- [ ] `RemoteNeedRepository` ve `AppContainer`'da fake yerine onu kullanmak
- [ ] İlk açılışta anonim cihaz kimliği (UUID) üretip saklamak ve her isteğe `X-Device-Id` başlığıyla eklemek
- [ ] `INTERNET` iznini eklemek; yerel testte HTTP'ye izin veren ağ ayarını yalnızca debug sürümüne koymak
- [ ] API adresini derleme türüne göre ayarlamak (debug: yerel, release: sunucu)
- [ ] 400/403/404 ve bağlantı hatalarını kullanıcıya anlaşılır göstermek

**Arayüz:**
- [ ] "Ekip arıyorum" kategorisinde "Destek ver" yerine "Katıl" butonu
- [ ] Uygulama ikonu
- [ ] Uygunsuz içerik için "Bildir" butonu (backend'deki bildir endpoint'iyle birlikte)
- [ ] Emülatörde ve gerçek cihazda görsel kontrol (koyu tema, küçük ekran)

---

## Backend (Node.js + Express)

**Dal:** `backend`

Android uygulaması şu an örnek verilerle çalışıyor. Backend, aşağıdaki [API sözleşmesine](#api-sözleşmesi-v1) uyduğu anda uygulama tek satırlık bir değişiklikle gerçek API'ye bağlanacak.


### 🚀 Backend Hızlı Başlangıç

Backend TypeScript + Express + Prisma (SQLite) ile kurulmuştur ve **69 entegrasyon/birim testinden (%100 yeşil)** geçmiştir.

```bash
# 1. Bağımlılıkları yükle
npm install

# 2. Prisma istemcisini üret, veritabanı şemasını uygula ve seed verilerini (SampleNeeds) yükle
npm run db:generate
npm run db:push
npm run db:seed

# 3. Geliştirme sunucusunu başlat (http://localhost:3000/api/v1)
npm run dev

# 4. Testleri çalıştır (69/69 passed)
npm test
```

### ⏳ Yapılacaklar (öncelik sırasıyla)

**1. Proje kurulumu**
- [x] Express projesini `backend` dalında oluşturmak
- [x] Ortam değişkenleri (`PORT`, veritabanı bağlantısı vb.) için `.env` dosyası. `.env` depoya eklenmez, yerine `.env.example` eklenir.
- [x] `GET /api/v1/health` endpoint'i, sunucunun ayakta olduğunu kontrol etmek için
- [x] Backend için kısa bir README: nasıl kurulur ve çalıştırılır (aşağıda)

**2. Veritabanı**
- [x] Veritabanını seçmek (SQLite + Prisma ORM)
- [x] `needs` ve `supports` tablolarını/koleksiyonlarını oluşturmak
- [x] Test için örnek veri (seed: Android SampleNeeds.kt ile birebir eşleşen 8 ihtiyaç)

**3. Temel endpoint'ler (ilk teslim)**
- [x] `GET /api/v1/needs`
- [x] `GET /api/v1/needs/:id`
- [x] `POST /api/v1/needs`

*Bu üçü hazır; liste, detay ve oluşturma ekranları doğrudan bağlanabilir.*

**4. Destek ve durum**
- [x] `POST /api/v1/needs/:id/support` ve `DELETE /api/v1/needs/:id/support` (atomik toggle)
- [x] `PATCH /api/v1/needs/:id/status`, yalnızca ihtiyacı paylaşan cihaz için (sahiplik doğrulamalı)

**5. Güvenlik ve sağlamlık**
- [x] `X-Device-Id` başlığını zorunlu kılan ve UUID biçimini kontrol eden bir middleware
- [x] Gelen veriyi doğrulama (Zod ile DTO doğrulaması ve standart RFC-7807 hata biçimi)
- [x] İstek sınırlama (rate limit: cihaz başına ihtiyaç oluşturma ve genel hız sınırı)
- [x] Hata loglarına kişisel veri ve cihaz kimliği yazmamak (Zero-PII & KVKK koruması)

**6. Yayına alma**
- [ ] Telefonlardan erişilebilen bir sunucuya HTTPS ile yayınlamak
- [ ] Yayın adresini Android ekibiyle paylaşmak

**7. Sonraki sürüm için**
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
| `category` | `ACADEMIC`, `HOUSING`, `TRANSPORT`, `FOOD`, `SUPPLIES`, `CAMPUS_ISSUE`, `TEAM_SEARCH`, `OTHER` |
| `status` | `OPEN`, `IN_PROGRESS`, `RESOLVED` |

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
| `404` | `NOT_FOUND` | İhtiyaç yok |
| `429` | `RATE_LIMITED` | Çok fazla istek |
| `500` | `INTERNAL_ERROR` | Beklenmeyen hata. Ayrıntı kullanıcıya gösterilmez. |

---

## Gizlilik ilkeleri

Uygulama **mümkün olan en az kişisel veriyle** çalışır. Bu ilke iki taraf için de geçerlidir.

- Ad, öğrenci numarası, e-posta veya telefon **istenmez ve saklanmaz**.
- Paylaşımlar anonimdir. Sahiplik ve destek bilgisi yalnızca rastgele üretilmiş cihaz kimliğiyle tutulur.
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

## Sonraki sürümler

| Özellik | Gerektirdikleri |
|---|---|
| "Ekip arıyorum" için "Katıl" akışı | Android tarafı küçük bir değişiklik |
| Kampüs haritası | Statik harita görseli veya harita uygulamasına bağlantı. Ek bağımlılık gerektirmeyen bir çözüm tercih edilecek. |
| Topluluk ve etkinlik takvimi | Etkinlikleri kimin gireceğine karar verilmeli; backend'de etkinlik endpoint'leri |
| Pomodoro ve birlikte çalışan öğrenci sayısı | Pomodoro sayacı cihazda çalışır. Canlı ve anonim sayaç için backend'de gerçek zamanlı altyapı gerekir. Bölüm bilgisi isteğe bağlı olmalı. |
| iOS sürümü | Android tarafında Kotlin Multiplatform'a geçiş; Mac gerekir |
