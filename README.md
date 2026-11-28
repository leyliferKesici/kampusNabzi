# Kampüsün Nabzı — Backend

Bilecik Şeyh Edebali Üniversitesi öğrencileri için geliştirilen Kampüsün Nabzı uygulamasının REST API'si. Android uygulamasının kullandığı bütün veriyi sunar:

- **İhtiyaçlar:** Paylaşma, destek verme / geri alma ve çözüm süreci.
- **Kulüpler ve etkinlikler:** Üniversitenin 106 aktif kulübü, uygulamadan eklenen kulüpler, etkinlikler ve katılım.
- **Yönetici ve Bildir:** İçerik onayı, kaldırma ve kullanıcı bildirimleri.

Hesap yoktur; istemci yalnızca anonim bir anahtarla tanınır ve hiçbir kişisel veri saklanmaz.

Android uygulaması `frontend` dalında, backend `backend` dalında geliştirilir. Projenin tanıtımı [ana README](https://github.com/leyliferKesici/kampusNabzi)'dedir (`main`). Bu README backend'i anlatır.

## 30 saniyede backend

> Backend, Node.js ve Express ile yazılmış, TypeScript ile tip güvenli bir REST API. Her istek tek yönlü bir zincirden geçiyor: rota, güvenlik ve doğrulama katmanları, iş kuralları ve veritabanı. En önemli ilkemiz gizlilik: kullanıcının anonim anahtarını sunucuya girdiği anda tek yönlü özetliyoruz, ham hâlini hiçbir yere yazmıyoruz; paylaşılan metinlerde telefon, e-posta veya kimlik numarası varsa isteği reddediyoruz. Kampüste herkes aynı Wi-Fi'dan çıktığı için istek sınırlarını kişi bazında tutuyoruz. Android ile aramızdaki tek kaynak `docs/api-contract.md` sözleşmesi ve 179 otomatik testle her uç noktanın bu sözleşmeye uyduğunu sürekli kontrol ediyoruz.

## İçindekiler
- [30 saniyede backend](#30-saniyede-backend)
- [Özellikler](#özellikler)
- [Tasarım kararları](#tasarım-kararları)
- [Teknolojiler](#teknolojiler)
- [Kurulum](#kurulum)
- [Proje yapısı](#proje-yapısı)
- [Mimari](#mimari)
- [Android entegrasyonu](#android-entegrasyonu)
- [Testler](#testler)
- [Gizlilik ilkeleri](#gizlilik-ilkeleri)
- [Katkı ve dal kuralları](#katkı-ve-dal-kuralları)
- [Yol haritası](#yol-haritası)

## Özellikler

Tüm uçların öneki `/api/v1`'dir. İstek ve yanıt örnekleri, hata kodları ve Kotlin karşılıkları **[docs/api-contract.md](docs/api-contract.md)** dosyasındadır.

### İhtiyaçlar
| Uç | İşlem |
|---|---|
| `GET /needs` | Liste ve "Kampüsün nabzı" özeti (açık / süren / çözülen sayıları). `?category=` ve `?status=` filtreleri; özet her zaman tüm ihtiyaçları sayar |
| `GET /needs/:id` | Tek ihtiyaç |
| `POST /needs` | Paylaşma: başlık (5–80), açıklama (10–500), kategori. Paylaşan otomatik olarak ilk destekçidir |
| `POST /needs/:id/support` | Destek ver / geri al (aç-kapa). `DELETE` ile kesin geri alma |
| `PATCH /needs/:id/status` | Durum güncelleme: yalnızca paylaşan kişi |

- **Sıralama:** Çözülmemiş ihtiyaçlar üstte, çözülenler altta; her grup en yeniden eskiye.
- **Kategoriler:** `ACADEMIC`, `HOUSING`, `TRANSPORT`, `FOOD`, `SUPPLIES`, `CAMPUS_ISSUE`, `TEAM_SEARCH`, `OTHER`
- **Durumlar:** `OPEN` → `IN_PROGRESS` → `RESOLVED`

### Kulüpler ve etkinlikler
| Uç | İşlem |
|---|---|
| `GET /clubs`, `GET /clubs/:id` | Kulüp listesi ve detayı (linkler, onay durumu, "benim mi?") |
| `POST /clubs` | Kulüp ekleme: ad (3–60), amaç (20–500), kategori, 1–5 erişim linki |
| `PATCH` / `DELETE /clubs/:id` | Düzenleme / silme: yalnızca ekleyen kişi. Silinince etkinlikleri de silinir |
| `GET /events` | Yaklaşan etkinlikler, tarihe göre sıralı. `?clubId=` filtresi |
| `POST /events` | Etkinlik ekleme: yalnızca kulübün sahibi. Geçmiş tarih reddedilir |
| `PATCH` / `DELETE /events/:id` | Düzenleme / silme: yalnızca kulübün sahibi |
| `POST /events/:id/attendance` | Katılım bildir / geri al (aç-kapa). `DELETE` ile kesin geri alma |

- **106 resmi kulüp** seed ile yüklenir: onaylı ve sahipsizdir; uygulamadan değiştirilemez, yalnızca yönetici kaldırabilir.
- **Erişim linkleri:** Yalnızca `https`. Instagram profili (`instagram.com/<kullanıcıadı>`) ve WhatsApp grup / kanal linki. `wa.me` linkleri telefon numarası içerdiği için reddedilir; linkin `?...` kısmı kaydedilmez.
- **Onay:** Uygulamadan eklenen veya düzenlenen kulüp ve etkinlikler, yönetici onaylayana kadar `isVerified: false` döner.

### Yönetici
| Uç | İşlem |
|---|---|
| `POST /admin/session` | Anahtar doğrulama (doğru: `200`, yanlış: `401`) |
| `GET /admin/pending` | Onay bekleyen kulüp ve etkinlikler |
| `PATCH /admin/clubs/:id/verify`, `/admin/events/:id/verify` | Onaylama |
| `DELETE /admin/needs/:id`, `/admin/clubs/:id`, `/admin/events/:id` | İçerik kaldırma; içeriğin açık bildirimleri de kapanır |
| `GET /admin/reports` | Açık bildirimler |
| `PATCH /admin/reports/:id/resolve` | Bildirimi kapatma ("Yok say" / "Çözüldü") |

- **Anahtar:** `.env`'deki `ADMIN_KEY`, `X-Admin-Key` başlığıyla gönderilir. Sabit zamanlı karşılaştırılır, loglanmaz.
- **Kaba kuvvet koruması:** Yanlış anahtar denemeleri iki katmanda sayılır: kişi başına (IP + anonim anahtar) 15 dakikada 5, IP başına 50. Doğru anahtarla yapılan istekler sayılmaz.

### Bildir
| Uç | İşlem |
|---|---|
| `POST /reports` | İhtiyaç, kulüp, etkinlik veya uygulama hatası bildirme. `201 { id, createdAtMillis }` |

- **Nedenler:** İçerik için `INAPPROPRIATE`, `PERSONAL_INFO`, `MISLEADING`, `SPAM`, `OTHER`; uygulama hatası (`APP`) için `BUG`, `OTHER`.
- **Açıklama:** 10–300 karakter, kişisel veri filtresinden geçer.
- **Kurallar:** Kendi içeriğini bildirmek `403 CANNOT_REPORT_OWN`; aynı içerik için açık bildirimin varken tekrar bildirmek `409 ALREADY_REPORTED`. Kişi başına saatte en fazla 10 bildirim.
- **Yöneticide:** Bildiren ve paylaşan gerçek kimlikle değil, `#A7F3K2` gibi takma kodla ve toplam bildirim sayılarıyla görünür. Aynı kişi her zaman aynı kodu alır, koddan kişiye geri dönülemez.
- **Saklama:** Bildirimler silinmez, kapatılır. Yönetici içeriği kaldırınca bildirimleri kapanır; sahibi kendi içeriğini silerse bildirimler açık kalır ve yönetici bunu görür.

### Sağlık
- `GET /health` → `{"status":"ok","db":"up"}`

## Tasarım kararları

| Karar | Neden |
|---|---|
| **Hesap yok, anonim anahtar** | Kişisel veri saklamadan "benim mi?", "destek verdim mi?" sorularını cevaplamak için. Anahtarın yalnızca tek yönlü özeti tutulur. |
| **Destek ve katılım aç-kapa** | Android'in "Destek ver / geri al" butonuyla birebir uyum. Aynı anda gelen isteklerde tutarlılık veritabanı işlemi ve tekil kısıtla korunur. |
| **Yönetici onayı** | Uygulamadan eklenen içerik "Doğrulanmamış" etiketiyle görünür; resmi kulüpler baştan onaylıdır. |
| **Bildirimde takma kod** | Yönetici tekrar eden kötüye kullanımı görebilsin, ama kimin olduğunu bilmesin. |
| **Kişi bazında istek sınırı** | Kampüste herkes aynı IP'den çıktığı için sınır IP + anonim anahtar üzerinden tutulur. |
| **Tek sözleşme** | Android ile aradaki tek kaynak `docs/api-contract.md`. Yeni uç önce oraya yazılır, sonra koda geçer. |

## Teknolojiler

| Alan | Kullanılan |
|---|---|
| Dil | TypeScript (strict), Node.js 20+ |
| Sunucu | Express 5 |
| Veritabanı | Prisma ORM · SQLite (geliştirme), PostgreSQL (yayın) |
| Doğrulama | Zod |
| Güvenlik | Helmet, express-rate-limit, HMAC-SHA256 ile anonim kimlik, kişisel veri filtresi |
| Test | Vitest, Supertest |
| Kod kalitesi | ESLint, `tsc --noEmit` |

## Kurulum

### Gereksinimler
- [Node.js](https://nodejs.org/) 20 veya üstü
- [Git](https://git-scm.com/)

### Adımlar
```bash
git clone -b backend https://github.com/leyliferKesici/kampusNabzi.git kampusNabzi-backend
cd kampusNabzi-backend
npm install
cp .env.example .env
```

`.env` içinde iki değeri değiştir; ikisi de **en az 32 karakter** olmalı:
- `SERVER_PEPPER`: Anonim anahtarları özetleyen gizli değer. Üretmek için:
  `node -e "console.log(require('crypto').randomBytes(48).toString('hex'))"`
- `ADMIN_KEY`: Yönetici anahtarı. Ayarlanmazsa yönetici uçları `401` döner.

```bash
npm run db:generate   # Prisma istemcisini üretir
npm run db:push       # Şemayı veritabanına uygular (SQLite: prisma/dev.db)
npm run db:seed       # 106 resmi kulübü ve 9 örnek ihtiyacı yükler (tekrar çalıştırılabilir)
npm run dev           # http://localhost:3000/api/v1
```

Kontrol: tarayıcıda `http://localhost:3000/api/v1/health` → `{"status":"ok","db":"up"}`. Ana adres (`/`) bir sayfa değildir, `404` dönmesi normaldir.

Android uygulamasını bu sunucuya bağlamak için `frontend` dalındaki [README'nin "Backend'e bağlanma" bölümüne](https://github.com/leyliferKesici/kampusNabzi/blob/frontend/README.md#backende-bağlanma) bak.

### Ortam değişkenleri

Tam liste ve açıklamalar [`.env.example`](.env.example) dosyasında.

| Değişken | Varsayılan | Not |
|---|---|---|
| `PORT` | `3000` | |
| `DATABASE_URL` | `file:./dev.db` | Yayında PostgreSQL adresi |
| `SERVER_PEPPER` | sahte değer | **Zorunlu**, en az 32 karakter |
| `ADMIN_KEY` | sahte değer | En az 32 karakter; eski ad `ADMIN_API_KEY` de okunur |
| `CORS_ORIGIN` | `*` | Virgülle ayrılmış origin listesi |
| `RATE_LIMIT_WINDOW_MS` / `RATE_LIMIT_MAX` / `RATE_LIMIT_WRITE_MAX` | `60000` / `300` / `60` | Genel okuma / yazma sınırı |
| `ADMIN_RATE_LIMIT_WINDOW_MS` / `ADMIN_RATE_LIMIT_MAX` | `900000` / `5` | Kişi başına yanlış yönetici anahtarı denemesi |
| `ADMIN_IP_RATE_LIMIT_MAX` | `50` | IP başına yanlış yönetici anahtarı denemesi (aynı pencere) |
| `REPORT_RATE_LIMIT_WINDOW_MS` / `REPORT_RATE_LIMIT_MAX` | `3600000` / `10` | Kişi başına saatlik bildirim sınırı |

### Komutlar

| Komut | Ne yapar |
|---|---|
| `npm run dev` | Geliştirme sunucusu; dosya değişince yeniden başlar |
| `npm run build` / `npm start` | Derleme (`dist/`) ve derlenmiş sürümü çalıştırma |
| `npm run typecheck` | Tip denetimi |
| `npm run lint` | ESLint |
| `npm test` / `npm run test:watch` | Testler (bir kez / izleme modu) |
| `npm run db:generate` | Prisma istemcisini üretir |
| `npm run db:push` | Şemayı migration olmadan uygular |
| `npm run db:migrate` | Migration oluşturup uygular |
| `npm run db:seed` | Seed verisini yükler |

## Proje yapısı

```
kampusNabzi-backend/
├─ prisma/
│  ├─ schema.prisma          Veri modeli: Need, NeedSupport, Club, ClubLink, Event, EventAttendance, Report
│  ├─ seed.ts                9 örnek ihtiyaç (Android SampleNeeds ile aynı) + 106 kulüp
│  └─ data/kulupler.json     Resmi kulüp listesi (frontend docs/kulupler.json kopyası)
├─ src/
│  ├─ index.ts, app.ts       Sunucu ve Express uygulaması (createApp)
│  ├─ config/                Ortam değişkenleri (Zod ile doğrulanır)
│  ├─ routes/                Adres → middleware zinciri → controller
│  ├─ middlewares/           clientIdentity, adminAuth, validate, piiGuard, rateLimit, errorHandler
│  ├─ controllers/           İstek / yanıt; iş mantığı yok
│  ├─ services/              İş kuralları: sahiplik, aç-kapa, onay, bildirim
│  ├─ repositories/          Prisma sorguları ve veritabanı işlemleri
│  ├─ schemas/               Zod istek şemaları
│  ├─ types/                 Yanıt DTO'ları
│  ├─ utils/                 HMAC, kişisel veri filtresi, link doğrulama, takma kod, sahiplik
│  └─ errors/                AppError ve hata kodları
├─ tests/                    Vitest + Supertest testleri
└─ docs/api-contract.md      Android ile ortak API sözleşmesi
```

## Mimari

```
İstek → Route → Middleware'ler → Controller → Service → Repository → Veritabanı
                (istek sınırı, kimlik, doğrulama, kişisel veri filtresi)
```

- **Controller'larda veritabanı çağrısı yoktur.** Controller yalnızca isteği alır, servisi çağırır ve yanıtı döner.
- **İş kuralları servislerdedir** ("bu içerik bu kişinin mi?", "destek verilmiş mi?", "bildirebilir mi?"). Servisler Express'ten bağımsızdır.
- **Tutarlılık gerektiren işlemler** (destek, katılım, oluşturma, silme ve bildirimlerin kapanması) tek bir veritabanı işleminde yapılır.
- **Hatalar** merkezi `errorHandler`'da tek biçime çevrilir: `{ "error": { "code", "message", "details?" } }`. Mesajlar Türkçedir ve Android bunları kullanıcıya aynen gösterir.
- **Testler** `createApp()` ile uygulamanın kendisini başlatır; sunucu açmaya gerek yoktur.

## Android entegrasyonu

Uç noktaların ve JSON biçimlerinin asıl kaynağı **[docs/api-contract.md](docs/api-contract.md)** dosyasıdır. Android'deki DTO'lar (`data/remote/dto/`) bu sözleşmeyle birebir aynı tutulur. API'de bir değişiklik gerekiyorsa önce sözleşme güncellenir.

| Durum | Bölüm |
|---|---|
| ✅ Bağlı | İhtiyaçlar: listeleme, detay, oluşturma, destek aç-kapa, durum güncelleme (`NeedApi`) |
| ✅ Bağlı | Kulüpler ve etkinlikler: listeleme, ekleme, düzenleme, silme, katılım aç-kapa (`ClubApi`) |
| ✅ Bağlı | Yönetici: giriş, onay, kaldırma, bildirimler (`AdminApi`) |
| ✅ Bağlı | Bildir: `POST /reports` (`ReportApi`) |

### Anonim istemci anahtarı

Android uygulaması ilk açılışta rastgele bir anahtar üretir (iki UUID, 73 karakter) ve her isteğe `X-Client-Token` başlığıyla ekler. Sunucu bunu `HMAC-SHA256(SERVER_PEPPER, anahtar)` ile özetler; veritabanında yalnızca özet durur. Okuma uçlarında anahtar isteğe bağlıdır, yazma uçlarında zorunludur (`401 CLIENT_TOKEN_REQUIRED`).

### Hata kodları

| HTTP | Kod | Ne zaman |
|---|---|---|
| 400 | `VALIDATION_ERROR` | Geçersiz alan, uzunluk, kategori, link, geçmiş tarih |
| 401 | `CLIENT_TOKEN_REQUIRED` / `ADMIN_AUTH_REQUIRED` | Anonim anahtar ya da yönetici anahtarı yok / yanlış |
| 403 | `FORBIDDEN_NOT_OWNER` / `CANNOT_REPORT_OWN` | Başkasının içeriğini değiştirme / kendi içeriğini bildirme |
| 404 | `NEED_NOT_FOUND`, `CLUB_NOT_FOUND`, `EVENT_NOT_FOUND`, `REPORT_NOT_FOUND`, `ROUTE_NOT_FOUND` | Kayıt veya adres yok |
| 409 | `ALREADY_REPORTED` | Aynı içerik için açık bildirim var |
| 422 | `PII_DETECTED` | Metinde telefon, e-posta veya kimlik / öğrenci numarası |
| 429 | `RATE_LIMITED` | İstek sınırı aşıldı |
| 500 | `INTERNAL_ERROR` | Beklenmeyen hata (ayrıntı istemciye sızdırılmaz) |

## Testler

```bash
npm run typecheck
npm run lint
npm test
```

Testler sahte (mock) veritabanı kullanmaz. Gerçek Prisma şeması üzerinde ayrı bir SQLite veritabanında (`prisma/test.db`) koşar ve her testten önce veritabanı sıfırlanıp yeniden seed edilir. Test ortam değişkenleri `vitest.config.ts`'te tanımlıdır, `.env` gerekmez.

| Test dosyası | Test | Neyi kontrol eder? |
|---|:-:|---|
| `needs.integration.test.ts` | 46 | İhtiyaç uçları: listeleme, filtre, sıralama, özet, oluşturma, destek aç-kapa, durum, sahiplik, kişisel veri |
| `reports.integration.test.ts` | 37 | Bildir: hedef türleri, neden ile tür uyumu, açıklama, kendi içeriği, tekrar bildirme, takma kodlar, yönetici listesi ve kapatma |
| `v2.clubs.events.admin.integration.test.ts` | 26 | 106 resmi kulüp, kulüp ve etkinlikte sahiplik, düzenleme / silme, katılım, yönetici girişi ve silme, gizli özetlerin dönmemesi |
| `piiGuard.test.ts` | 22 | Telefon, e-posta, kimlik / öğrenci numarası tespiti ve yanlış alarm vermemesi |
| `linkValidator.test.ts` | 13 | Instagram ve WhatsApp link kuralları (Android ile aynı), `wa.me` reddi |
| `pseudonym.test.ts` | 11 | Takma kodun biçimi, her seferinde aynı olması, geri çevrilememesi |
| `clubs.events.admin.integration.test.ts` | 10 | Kulüp, etkinlik ve yönetici uçlarının temel akışları |
| `rateLimitKeys.test.ts` | 6 | İstek sınırının IP + anonim anahtar özetiyle tutulması |
| `crypto.test.ts` | 4 | Anonim anahtarın tek yönlü özeti (HMAC-SHA256) |
| `env.test.ts` | 4 | Ortam değişkenleri ve gizli değerlerin sızmaması |

Toplam 179 test. Android tarafının testleri ve gerçek sunucuyla yapılan uçtan uca testler `frontend` dalındaki [README'nin Testler bölümünde](https://github.com/leyliferKesici/kampusNabzi/blob/frontend/README.md#testler) anlatılır.

## Gizlilik ilkeleri

Backend **mümkün olan en az kişisel veriyle** çalışacak şekilde tasarlanmıştır:
- Ad, öğrenci numarası, e-posta veya telefon **istenmez ve saklanmaz**.
- Anonim anahtar sunucuya girdiği anda tek yönlü özetlenir. Ham hâli loglanmaz, saklanmaz, hiçbir yanıtta dönmez; özetler de yanıtlarda dönmez.
- İhtiyaç, kulüp, etkinlik ve bildirim metinlerinde Türk GSM numarası, e-posta veya 9–11 haneli sayı varsa istek `422` ile reddedilir.
- Kulüp linklerinde telefon numarası taşıyan `wa.me` linkleri kabul edilmez; linkin `?...` kısmı kaydedilmez.
- Yönetici bildirenleri ve paylaşanları yalnızca geri döndürülemez takma kodlarla görür.
- Kulüp verisinde danışman ve başkan adları gibi kişisel bilgiler bilerek yer almaz.
- Yeni bir özellik kişisel veri gerektiriyorsa bu ekipçe ve KVKK açısından değerlendirilir.

## Katkı ve dal kuralları

| Dal | Sorumlu | İçerik |
|---|---|---|
| `frontend` | Android ekibi | Android uygulaması |
| `backend` | Backend ekibi | Node.js + Express API |
| `main` | Ortak | Projenin tanıtımı |

- **`main` dalına doğrudan commit atılmaz.** Kod `frontend` ve `backend` dallarında kalır.
- **API değişikliği** gerekiyorsa önce `docs/api-contract.md` güncellenir, sonra iki taraf koda geçer.
- **PR açmadan veya push etmeden önce** üç kontrolün geçtiğinden emin ol:
  ```bash
  npm run typecheck && npm run lint && npm test
  ```
- **Birleştirirken "Create a merge commit"** kullanılır; "Squash and merge" kullanılmaz.
- **Commit'lerde** GitHub'ın gizli e-posta adresi (`...@users.noreply.github.com`) kullanılır.
- **`.env` ve veritabanı dosyaları** (`*.db`) Git'e eklenmez.

## Yol haritası

- [x] Proje iskeleti, katmanlı mimari, merkezi hata yönetimi
- [x] Anonim kimlik (HMAC-SHA256) ve kişisel veri filtresi
- [x] İhtiyaç uçları: listeleme, özet, oluşturma, destek, durum
- [x] Kişi bazında istek sınırı
- [x] Kulüp ve etkinlik uçları, link doğrulama
- [x] Kulüp ve etkinlik düzenleme / silme
- [x] Üniversitenin 106 aktif kulübünün seed'i
- [x] Yönetici: giriş, onay, kaldırma, kaba kuvvet koruması
- [x] Bildir: içerik ve uygulama hatası bildirimi, takma kodlar, yöneticide bildirimler
- [x] Otomatik testler (179)
- [ ] İnternette (HTTPS) yayın ve PostgreSQL'e geçiş
- [ ] Okul e-postasıyla, kimlik saklamadan bir kerelik öğrenci doğrulaması
- [ ] Pomodoro için canlı "birlikte çalışan öğrenci sayısı" altyapısı

### İşaretlenmeyenler neden yapılmadı?

| Madde | Neden | Ne gerekiyor |
|---|---|---|
| **Yayın ve PostgreSQL** | Geliştirme ve testler SQLite ile yapılıyor; sunucu ve alan adı henüz seçilmedi. | Barındırma seçimi, HTTPS sertifikası, PostgreSQL veritabanı ve migration'lar. |
| **Öğrenci doğrulaması** | Kişisel veri saklamadan nasıl yapılacağı ekipçe ve KVKK açısından değerlendirilmeli. | E-posta gönderim altyapısı ve yalnızca "doğrulandı" bilgisini tutan bir tasarım. |
| **Canlı çalışan sayısı** | Ekip kararıyla ertelendi; anlık sayaç için gerçek zamanlı bağlantı gerekiyor. | WebSocket veya benzeri bir altyapı ve anonim, toplu sayım tasarımı. |
