# Kampüsün Nabzı — Backend

Kampüsün Nabzı Android uygulamasının REST API'si. İhtiyaçları, destekleri, kulüpleri, etkinlikleri, katılımları, içerik bildirimlerini ve yönetici işlemlerini sunar. Hesap yoktur; istemci yalnızca anonim bir anahtarla tanınır.

> Projenin tanıtımı, ekran özellikleri ve yol haritası [ana README](https://github.com/leyliferKesici/kampusNabzi)'dedir (`main` dalı). Bu dosya yalnızca backend'i anlatır.

**Teknolojiler:** Node.js 20+, TypeScript, Express 5, Prisma (geliştirmede SQLite, yayında PostgreSQL), Zod, Helmet, express-rate-limit, Vitest + Supertest.

## İçindekiler
- [Kurulum](#kurulum)
- [Scriptler](#scriptler)
- [Ortam değişkenleri](#ortam-değişkenleri)
- [Klasör yapısı](#klasör-yapısı)
- [Uç noktalar](#uç-noktalar)
- [Testler](#testler)
- [Zero-PII ilkeleri](#zero-pii-ilkeleri)

## Kurulum

```bash
git clone -b backend https://github.com/leyliferKesici/kampusNabzi.git kampusNabzi-backend
cd kampusNabzi-backend
npm install
cp .env.example .env
```

`.env` içinde iki değeri değiştir; ikisi de **en az 32 karakter** olmalı:
- `SERVER_PEPPER`: anonim anahtarları özetleyen gizli değer. Üretmek için:
  `node -e "console.log(require('crypto').randomBytes(48).toString('hex'))"`
- `ADMIN_KEY`: yönetici uçlarının anahtarı (`X-Admin-Key`). Ayarlanmazsa yönetici uçları `401` döner.

```bash
npm run db:generate   # Prisma istemcisini üretir
npm run db:push       # Şemayı veritabanına uygular (SQLite: prisma/dev.db)
npm run db:seed       # 106 resmi kulübü ve 9 örnek ihtiyacı yükler (tekrar çalıştırılabilir)
npm run dev           # http://localhost:3000/api/v1
```

Kontrol: `http://localhost:3000/api/v1/health` → `{"status":"ok","db":"up"}`.

Android uygulamasını bu sunucuya bağlamak için [ana README'nin Kurulum bölümüne](https://github.com/leyliferKesici/kampusNabzi#kurulum) bak.

## Scriptler

| Komut | Ne yapar |
|---|---|
| `npm run dev` | Geliştirme sunucusu, dosya değişince yeniden başlar (`tsx watch`) |
| `npm run build` | TypeScript'i `dist/`'e derler |
| `npm start` | Derlenmiş sürümü çalıştırır (`node dist/index.js`) |
| `npm run typecheck` | Tip denetimi (çıktı üretmez) |
| `npm run lint` | ESLint |
| `npm test` | Tüm testleri bir kez çalıştırır (Vitest) |
| `npm run test:watch` | Testleri izleme modunda çalıştırır |
| `npm run db:generate` | Prisma istemcisini üretir |
| `npm run db:push` | Şemayı migration olmadan veritabanına uygular |
| `npm run db:migrate` | Migration oluşturup uygular (`prisma migrate dev`) |
| `npm run db:seed` | Seed verisini yükler (`prisma/seed.ts`) |

## Ortam değişkenleri

Tam liste ve açıklamalar [`.env.example`](.env.example) dosyasında.

| Değişken | `.env.example` değeri | Not |
|---|---|---|
| `PORT` | `3000` | |
| `DATABASE_URL` | `file:./dev.db` | Yayında PostgreSQL URL'si |
| `SERVER_PEPPER` | sahte değer | **Zorunlu**, en az 32 karakter; mutlaka değiştir |
| `ADMIN_KEY` | sahte değer | En az 32 karakter; eski ad `ADMIN_API_KEY` de okunur |
| `CORS_ORIGIN` | `*` | Virgülle ayrılmış origin listesi |
| `RATE_LIMIT_WINDOW_MS` / `RATE_LIMIT_MAX` / `RATE_LIMIT_WRITE_MAX` | `60000` / `300` / `60` | Genel istek sınırı |
| `ADMIN_RATE_LIMIT_WINDOW_MS` / `ADMIN_RATE_LIMIT_MAX` | `900000` / `5` | Başarısız yönetici denemesi sınırı (`ip + HMAC(X-Client-Token)` başına; token yoksa `ip:anon`) |
| `ADMIN_IP_RATE_LIMIT_MAX` | `50` | Geniş emniyet katmanı: aynı pencerede IP başına başarısız yönetici denemesi (token döndürmeye karşı) |
| `REPORT_RATE_LIMIT_WINDOW_MS` / `REPORT_RATE_LIMIT_MAX` | `3600000` / `10` | `POST /reports` sınırı: istemci başına saatte 10 bildirim (testte kapalı) |

## Klasör yapısı

```text
prisma/
  schema.prisma        Veri modeli
  seed.ts              Seed (Android SampleNeeds + 106 kulüp)
  data/kulupler.json   Resmi kulüp listesi
src/
  index.ts, app.ts     Sunucu ve Express uygulaması
  config/              Ortam değişkenleri (Zod ile doğrulanır)
  routes/              URL → middleware zinciri → controller
  middlewares/         clientIdentity, adminAuth, validate, piiGuard, rateLimit, errorHandler
  controllers/         req/res; iş mantığı yok
  services/            İş kuralları (sahiplik, toggle, onay, bildirim)
  repositories/        Prisma sorguları ve transaction'lar
  schemas/             Zod istek şemaları
  types/               Yanıt DTO'ları
  utils/               HMAC, PII filtresi, link doğrulama, sahiplik
  errors/              AppError
tests/                 Vitest + Supertest entegrasyon ve birim testleri
docs/api-contract.md   Android ile ortak API sözleşmesi
```

İstek akışı tek yönlüdür: `routes → middlewares → controllers → services → repositories → veritabanı`. Hatalar merkezi `errorHandler`'da `{ "error": { "code", "message", "details?" } }` biçimine çevrilir.

## Uç noktalar

Önek `/api/v1`. Ayrıntılar, örnek istek/yanıtlar, hata kodları ve Kotlin karşılıkları için **[docs/api-contract.md](docs/api-contract.md)**.

| Alan | Uçlar | Yetki |
|---|---|---|
| İhtiyaçlar | `GET /needs`, `GET /needs/:id`, `POST /needs`, `POST`·`DELETE /needs/:id/support`, `PATCH /needs/:id/status` | Okuma: token opsiyonel · yazma: `X-Client-Token`; durum yalnızca sahip |
| Kulüpler | `GET /clubs`, `GET /clubs/:id`, `POST /clubs`, `PATCH`·`DELETE /clubs/:id` | Düzenleme/silme yalnızca sahip |
| Etkinlikler | `GET /events`, `GET /events/:id`, `POST /events`, `PATCH`·`DELETE /events/:id`, `POST`·`DELETE /events/:id/attendance` | Ekleme/düzenleme/silme yalnızca kulüp sahibi |
| Bildir | `POST /reports` | `X-Client-Token`; gövde `{ targetType, targetId?, reason, description }`, `201 { id, createdAtMillis }` |
| Yönetici | `POST /admin/session`, `GET /admin/pending`, `PATCH /admin/clubs\|events/:id/verify`, `DELETE /admin/needs\|clubs\|events/:id`, `GET /admin/reports`, `PATCH /admin/reports/:id/resolve` | `X-Admin-Key` |
| Sağlık | `GET /health` | — |

- `POST .../support` ve `POST .../attendance` **toggle**'dır; kesin geri alma için `DELETE` (idempotent).
- Uygulamadan eklenen veya düzenlenen kulüp/etkinlik yönetici onaylayana kadar `isVerified: false` döner.
- Bildir: `targetType` = `NEED`/`CLUB`/`EVENT` (sebep `INAPPROPRIATE`, `PERSONAL_INFO`, `MISLEADING`, `SPAM`, `OTHER`) veya `APP` (sebep `BUG`, `OTHER`; `targetId` yok). `description` 10–300 karakter, PII taranır. Kendi içeriği → `403 CANNOT_REPORT_OWN`; aynı içerik için açık bildirim varken → `409 ALREADY_REPORTED`.
- Bildirim içeriği gizlemez. Yönetici `GET /admin/reports` ile açık bildirimleri görür (bildiren/yazar yalnızca `#A7F3K2` gibi geri döndürülemez takma kodlarla); `PATCH /admin/reports/:id/resolve` ile çözer ya da içeriği kaldırır. Yönetici silmesi içeriğin açık bildirimlerini `RESOLVED` yapar; sahibin kendi silmesi bildirimlere dokunmaz. Bildirimler hiç silinmez.
- Yönetici uçlarında iki katmanlı kaba kuvvet koruması vardır: `adminIpLimiter` (IP) → `adminLimiter` (IP + token özeti); yalnızca başarısız denemeler sayılır.

## Testler

```bash
npm run typecheck
npm run lint
npm test
```

- Testler mock kullanmaz; gerçek Prisma şeması üzerinde ayrı bir SQLite veritabanında (`prisma/test.db`) koşar ve her testten önce temizlenir. Test ortam değişkenleri `vitest.config.ts`'te tanımlıdır, `.env` gerekmez.
- HTTP testleri Supertest ile doğrudan Express uygulamasına `X-Client-Token` / `X-Admin-Key` başlıklarıyla istek atar.
- Kapsam: uç noktalar, Zod sınırları (Android ile aynı), PII filtresi, sahiplik (`403`), toggle tutarlılığı, link doğrulama, yönetici yetkisi ve kaba kuvvet sınırı, bildirimler, veritabanında ham token bulunmaması.

## Zero-PII ilkeleri

- Ad, e-posta, öğrenci numarası, telefon **istenmez ve saklanmaz**.
- `X-Client-Token` sunucuya girdiği anda `HMAC-SHA256(SERVER_PEPPER, token)` ile özetlenir; veritabanında yalnızca bu özet (`ownerHash` / `clientHash`) durur. Ham token loglanmaz, saklanmaz, yanıtta dönmez.
- İhtiyaç, kulüp ve etkinlik metinlerinde Türk GSM numarası, e-posta veya 9–11 haneli sayı (TCKN / öğrenci no) varsa istek `422 PII_DETECTED` ile reddedilir.
- Kulüp linklerinde yalnızca `https` Instagram profili ve WhatsApp grup/kanal linki kabul edilir; telefon numarası taşıyan `wa.me` linkleri reddedilir.
- Bildirimler serbest metin taşımaz, yalnızca sabit bir sebep kodu (`SPAM`, `OFFENSIVE`, `PERSONAL_INFO`, `MISLEADING`, `OTHER`). Bildirimler öğrenci yanıtlarında görünmez.
- Yanıtlarda `ownerHash` / `clientHash` asla dönmez. Yönetici anahtarı sabit zamanlı karşılaştırılır ve loglanmaz.
- Kulüp seed verisinde danışman/başkan adları gibi kişisel bilgi bulunmaz.
