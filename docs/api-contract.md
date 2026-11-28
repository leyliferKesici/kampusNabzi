# Kampüsün Nabzı — REST API Sözleşmesi (v1)

Bu belge Android (`bilecik.kampusnabzi`) ve Node.js backend ekiplerinin ortak sözleşmesidir.
Kod karşılıkları: `src/schemas/*.schema.ts` (Zod istek şemaları), `src/types/*.dto.ts` (yanıt tipleri).
Android referansları: `data/model/Need.kt` (`Need`, `NeedDraft`), `NeedCategory.kt`, `NeedStatus.kt`, `data/repository/NeedRepository.kt`.

> Endpoint adresleri, JSON anahtarları, HTTP durum kodları veya hata formatı Android ekibinin onayı olmadan değiştirilemez. Her değişiklikte bu dosya ve Kotlin DTO'ları birlikte güncellenir.

---

## 1. Genel Kurallar

- Temel önek: `/api/v1`
- Gövde formatı: `Content-Type: application/json; charset=utf-8`
- JSON anahtarları **camelCase** ve Kotlin alan adlarıyla birebir aynıdır.
- Zaman damgaları **`createdAtMillis: number` / `startsAtMillis: number`** (Unix epoch milisaniye, Kotlin `Long`). ISO tarih dizesi kullanılmaz.
- Enum değerleri **büyük harfli string**tir; Kotlin enum `name` değerleriyle aynıdır.
- Bilinmeyen istek alanları sessizce yok sayılır (Zod varsayılan `strip`).
- **İstek sınırı (rate limit):** `ip + HMAC(X-Client-Token)` anahtarıyla uygulanır (kampüs NAT Wi-Fi paylaşımını korur). Varsayılan pencerede (60 sn) okuma 300, yazma 60 istektir.

### 1.1. Başlıklar

| Başlık | Okuma (`GET`) | Yazma (`POST`/`PATCH`/`DELETE`) | Açıklama |
| :--- | :--- | :--- | :--- |
| `X-Client-Token` | Opsiyonel (önerilir) | **Zorunlu** (admin uçları hariç) | İstemcinin ürettiği anonim anahtar, `trim()` sonrası 16–128 karakter (ör. 73 karakterlik UUID-UUID). Sunucuda yalnızca `HMAC-SHA256(SERVER_PEPPER, token)` özeti kullanılır; ham değer asla saklanmaz/loglanmaz. |
| `X-Admin-Key` | Admin uçlarında **Zorunlu** | Admin uçlarında **Zorunlu** | Yönetici onay uç noktaları (`/api/v1/admin/*`) için gizli anahtar (`ADMIN_API_KEY`). Sabit zamanlı karşılaştırılır. |
| `Content-Type` | — | `application/json` (gövdeli isteklerde) | |

- Okumada `X-Client-Token` yok veya geçersizse hata dönmez; `isMine`, `isSupportedByMe` ve `isAttending` her zaman `false` olur.
- Yazmada `X-Client-Token` yok veya 16–128 aralığı dışındaysa `401 CLIENT_TOKEN_REQUIRED` döner.

### 1.2. Enum'lar

| Enum | Değerler (Kotlin sırası) |
| :--- | :--- |
| `NeedCategory` | `ACADEMIC`, `HOUSING`, `TRANSPORT`, `FOOD`, `SUPPLIES`, `CAMPUS_ISSUE`, `TEAM_SEARCH`, `OTHER` |
| `NeedStatus` | `OPEN`, `IN_PROGRESS`, `RESOLVED` |
| `ClubCategory` | `TECHNOLOGY`, `SCIENCE`, `ARTS`, `CULTURE`, `SPORTS`, `SOCIAL` |
| `ClubLinkType` | `INSTAGRAM`, `WHATSAPP` |

Listede olmayan veya küçük harfli değer (`academic`) → `400 VALIDATION_ERROR`.

### 1.3. Kayıt Kimliği (`:id`)

- Yeni kayıtlar UUID v4 alır (`"3f2c...-..."`).
- Seed kayıtları Android `SampleNeeds.kt` slug kimliklerini korur (`kutuphane-24-saat`, `aksam-servisi`, ...).
- Kabul edilen biçim: `^[A-Za-z0-9_-]{1,64}$`. Biçim dışı → `400 VALIDATION_ERROR`; biçim geçerli ama kayıt yok → `404 *_NOT_FOUND`.

---

## 2. Veri Modelleri

### 2.1. `NeedDto` (Kotlin `Need`)

```json
{
  "id": "kutuphane-24-saat",
  "title": "Kütüphane sınav haftasında 24 saat açık olsun",
  "description": "Vize ve final haftalarında kütüphane 22.00'de kapanıyor. Yurtta sessiz çalışma alanı yetersiz. Sınav dönemlerinde en azından bir katın 24 saat açık kalmasını istiyoruz.",
  "category": "ACADEMIC",
  "status": "OPEN",
  "supportCount": 128,
  "isSupportedByMe": false,
  "isMine": false,
  "createdAtMillis": 1763220000000
}
```

| Alan | JSON tipi | Kural |
| :--- | :--- | :--- |
| `id` | string | UUID v4 veya seed slug |
| `title` | string | Trim edilmiş, 5–80 karakter |
| `description` | string | Trim edilmiş, 10–500 karakter |
| `category` | string (enum) | `NeedCategory` |
| `status` | string (enum) | `NeedStatus`; yeni kayıtta `OPEN` |
| `supportCount` | integer | `>= 0`; yeni kayıtta `1` |
| `isSupportedByMe` | boolean | İsteği yapan istemci destek verdiyse `true` |
| `isMine` | boolean | İsteği yapan istemci oluşturduysa `true` |
| `createdAtMillis` | integer | Unix epoch ms (Prisma `BigInt` → `Number()`) |

Yanıtta **asla** `ownerHash`, `clientHash`, `updatedAtMillis` veya `supports` alanı bulunmaz.

### 2.2. `PulseSummaryDto`

```json
{ "openCount": 5, "inProgressCount": 2, "resolvedCount": 2 }
```

Kategori/durum filtresinden **bağımsız**, tüm ihtiyaçların durum dağılımıdır.

### 2.3. `NeedListResponse`

```json
{ "items": [ /* NeedDto[] */ ], "pulse": { /* PulseSummaryDto */ } }
```

### 2.4. `ClubDto` & `ClubListResponse`

```json
{
  "id": "9f2a1c40-...",
  "name": "BŞEÜ Yazılım Topluluğu",
  "description": "Kampüste yazılım geliştirme, açık kaynak ve hackathon etkinlikleri düzenleyen öğrenci kulübü.",
  "category": "TECHNOLOGY",
  "memberCount": 45,
  "isVerified": false,
  "isMine": true,
  "createdAtMillis": 1763480000000,
  "links": [
    { "id": "a1b2...", "type": "INSTAGRAM", "url": "https://www.instagram.com/bseuyazilim" },
    { "id": "c3d4...", "type": "WHATSAPP", "url": "https://chat.whatsapp.com/AbCdEf123456" }
  ]
}
```

`GET /api/v1/clubs` yanıtı: `{ "items": [ /* ClubDto[] */ ] }`. Yanıtta asla `ownerHash` dönülmez.

### 2.5. `EventDto` & `EventListResponse`

```json
{
  "id": "e1f2a3b4-...",
  "clubId": "9f2a1c40-...",
  "clubName": "BŞEÜ Yazılım Topluluğu",
  "title": "Kotlin Multiplatform Atölyesi",
  "description": "Temelden ileri seviyeye Android ve ortak iş mantığı geliştirme atölyesi.",
  "location": "Mühendislik Fakültesi Konferans Salonu",
  "startsAtMillis": 1795600000000,
  "attendeeCount": 12,
  "isAttending": true,
  "isVerified": false,
  "isMine": true,
  "createdAtMillis": 1763480100000
}
```

`GET /api/v1/events` yanıtı: `{ "items": [ /* EventDto[] */ ] }`. `isMine`, etkinliğin ait olduğu kulübün sahibine göre hesaplanır.

### 2.6. `AdminPendingResponse`

```json
{ "clubs": [ /* ClubDto[] */ ], "events": [ /* EventDto[] */ ] }
```

### 2.7. `ErrorResponse`

```json
{
  "error": {
    "code": "VALIDATION_ERROR",
    "message": "İstek doğrulanamadı.",
    "details": [
      { "field": "title", "message": "Başlık en az 5 karakter olmalıdır." }
    ]
  }
}
```

`details` yalnızca `VALIDATION_ERROR`'da bulunur; diğer hatalarda alan hiç gönderilmez (opsiyonel).

---

## 3. Endpoint'ler

| # | Metod | Yol | Yetki | Açıklama / Karşılık | Başarı |
| :-: | :--- | :--- | :--- | :--- | :--- |
| 1 | `GET` | `/api/v1/needs` | `X-Client-Token` opsiyonel | İhtiyaçları listele (`observeNeeds()` + `refresh()`) | `200` `NeedListResponse` |
| 2 | `GET` | `/api/v1/needs/:id` | `X-Client-Token` opsiyonel | Tek ihtiyaç (`observeNeed(id)`) | `200` `NeedDto` |
| 3 | `POST` | `/api/v1/needs` | `X-Client-Token` zorunlu | İhtiyaç oluştur (`createNeed(draft)`) | `201` `NeedDto` |
| 4 | `POST` | `/api/v1/needs/:id/support` | `X-Client-Token` zorunlu | Destek ver (idempotent) | `200` `NeedDto` |
| 5 | `DELETE` | `/api/v1/needs/:id/support` | `X-Client-Token` zorunlu | Desteği geri al (idempotent) | `200` `NeedDto` |
| 6 | `PATCH` | `/api/v1/needs/:id/status` | `X-Client-Token` zorunlu | Durum güncelle (`updateStatus(id, status)`) | `200` `NeedDto` |
| 7 | `GET` | `/api/v1/clubs` | `X-Client-Token` opsiyonel | Kulüpleri listele | `200` `ClubListResponse` |
| 8 | `GET` | `/api/v1/clubs/:id` | `X-Client-Token` opsiyonel | Tek kulüp detayı | `200` `ClubDto` |
| 9 | `POST` | `/api/v1/clubs` | `X-Client-Token` zorunlu | Yeni kulüp oluştur (`isVerified=false`) | `201` `ClubDto` |
| 10 | `GET` | `/api/v1/events` | `X-Client-Token` opsiyonel | Yaklaşan etkinlikler (`startsAtMillis ASC`) | `200` `EventListResponse` |
| 11 | `GET` | `/api/v1/events/:id` | `X-Client-Token` opsiyonel | Tek etkinlik detayı | `200` `EventDto` |
| 12 | `POST` | `/api/v1/events` | `X-Client-Token` zorunlu | Kulüp sahibi yeni etkinlik ekler (`isVerified=false`) | `201` `EventDto` |
| 13 | `POST` | `/api/v1/events/:id/attendance` | `X-Client-Token` zorunlu | Katılım bildir (idempotent) | `200` `EventDto` |
| 14 | `DELETE` | `/api/v1/events/:id/attendance` | `X-Client-Token` zorunlu | Katılımı geri al (idempotent) | `200` `EventDto` |
| 15 | `GET` | `/api/v1/admin/pending` | `X-Admin-Key` zorunlu | Onay bekleyen kulüp ve etkinlikler | `200` `AdminPendingResponse` |
| 16 | `PATCH` | `/api/v1/admin/clubs/:id/verify` | `X-Admin-Key` zorunlu | Kulübü onayla / onayını kaldır | `200` `ClubDto` |
| 17 | `PATCH` | `/api/v1/admin/events/:id/verify` | `X-Admin-Key` zorunlu | Etkinliği onayla / onayını kaldır | `200` `EventDto` |
| — | `GET` | `/api/v1/health` | — | Sağlık kontrolü | `200` `{ "status": "ok", "db": "up" }` |

### 3.1. İhtiyaçları Listele — `GET /api/v1/needs`

**Sorgu parametreleri** (Zod: `listNeedsQuery`)

| Parametre | Zorunlu | Değer |
| :--- | :--- | :--- |
| `category` | Hayır | `NeedCategory` |
| `status` | Hayır | `NeedStatus` |
| `limit` | Hayır | Tam sayı, 1–100 (yalnızca `items`'ı sayfalar) |
| `offset` | Hayır | Tam sayı, >= 0 |

**Sıralama:** `OPEN` ve `IN_PROGRESS` önce, `RESOLVED` sonda; her grup kendi içinde `createdAtMillis DESC` (`HomeViewModel` ile aynı).

```http
GET /api/v1/needs?category=SUPPLIES
X-Client-Token: c1a8e329-87c2-4a55-b441-5dfa14b0df14-2b7d...
```

```json
200 OK
{
  "items": [
    {
      "id": "teknik-cizim-seti",
      "title": "İkinci el teknik çizim seti",
      "description": "Birinci sınıf teknik resim dersi için kullanılmış bir çizim seti arıyorum. Dönem sonunda geri verebilirim.",
      "category": "SUPPLIES",
      "status": "OPEN",
      "supportCount": 3,
      "isSupportedByMe": false,
      "isMine": false,
      "createdAtMillis": 1763391000000
    }
  ],
  "pulse": { "openCount": 5, "inProgressCount": 2, "resolvedCount": 2 }
}
```

**Hatalar:** `400 VALIDATION_ERROR` (geçersiz `category`/`status`), `429 RATE_LIMITED`, `500 INTERNAL_ERROR`.

### 3.2. Tek İhtiyaç — `GET /api/v1/needs/:id`

```http
GET /api/v1/needs/kutuphane-24-saat
X-Client-Token: <opsiyonel>
```

`200 OK` → tek `NeedDto`.

```json
404 Not Found
{ "error": { "code": "NEED_NOT_FOUND", "message": "Bu ihtiyaç bulunamadı. Kaldırılmış olabilir." } }
```

**Hatalar:** `400 VALIDATION_ERROR` (biçimsiz id), `404 NEED_NOT_FOUND`, `429`, `500`.

### 3.3. Yeni İhtiyaç — `POST /api/v1/needs`

**Gövde** (Zod: `createNeedBody`, Kotlin `NeedDraft`)

```http
POST /api/v1/needs
X-Client-Token: c1a8e329-87c2-4a55-b441-5dfa14b0df14-2b7d...
Content-Type: application/json

{
  "title": "Hafta sonu kütüphane açık olsun",
  "description": "Sınav dönemi dışında da hafta sonları kütüphanenin çalışma salonu açık kalmalı.",
  "category": "ACADEMIC"
}
```

**Doğrulama sırası:** token (401) → Zod (400) → PII filtresi (422).

| Alan | Kural |
| :--- | :--- |
| `title` | `trim()` sonrası 5 ≤ uzunluk ≤ 80 |
| `description` | `trim()` sonrası 10 ≤ uzunluk ≤ 500 |
| `category` | `NeedCategory` |
| PII | Başlık+açıklamada TR telefon, e-posta, 9–11 haneli sayı (TCKN/öğrenci no) olamaz |

```json
201 Created
{
  "id": "6f1d1c2a-4b8e-4a7f-9c1d-2e3f4a5b6c7d",
  "title": "Hafta sonu kütüphane açık olsun",
  "description": "Sınav dönemi dışında da hafta sonları kütüphanenin çalışma salonu açık kalmalı.",
  "category": "ACADEMIC",
  "status": "OPEN",
  "supportCount": 1,
  "isSupportedByMe": true,
  "isMine": true,
  "createdAtMillis": 1763480000000
}
```

Kaydedilen `title`/`description` trim edilmiş haliyle döner (`FakeNeedRepository.createNeed` ile aynı).

```json
422 Unprocessable Entity
{
  "error": {
    "code": "PII_DETECTED",
    "message": "Kişisel bilgi paylaşma: Ad, öğrenci numarası, e-posta veya telefon yazmana gerek yok. İhtiyacın anonim olarak paylaşılır."
  }
}
```

**Hatalar:** `400 VALIDATION_ERROR`, `401 CLIENT_TOKEN_REQUIRED`, `422 PII_DETECTED`, `429`, `500`.

### 3.4. Destek Ver / Geri Al — `POST` ve `DELETE /api/v1/needs/:id/support`

Gövde yok. İki uç da **idempotent**tir (bağlantı kopup istek tekrarlanırsa durum bozulmaz):
- `POST /api/v1/needs/:id/support`: destek yoksa ekler (`supportCount + 1`, `isSupportedByMe: true`); zaten desteklenmişse sayacı artırmadan `200` döner.
- `DELETE /api/v1/needs/:id/support`: destek varsa geri alır (`supportCount - 1`, `isSupportedByMe: false`); zaten desteklenmemişse `200` döner. `supportCount` hiçbir zaman negatif olmaz. Sahip de kendi desteğini geri alabilir.

```http
POST /api/v1/needs/aksam-servisi/support
X-Client-Token: c1a8e329-87c2-4a55-b441-5dfa14b0df14-2b7d...
```

`200 OK` → güncellenmiş `NeedDto`.

**Hatalar:** `400 VALIDATION_ERROR` (biçimsiz id), `401 CLIENT_TOKEN_REQUIRED`, `404 NEED_NOT_FOUND`, `429`, `500`.

### 3.5. Durum Güncelle — `PATCH /api/v1/needs/:id/status`

**Gövde** (Zod: `updateStatusBody`, Kotlin `UpdateStatusRequest`)

```http
PATCH /api/v1/needs/kutuphane-24-saat/status
X-Client-Token: c1a8e329-87c2-4a55-b441-5dfa14b0df14-2b7d...
Content-Type: application/json

{ "status": "IN_PROGRESS" }
```

- Yalnızca sahip (`ownerHash === clientHash`) değiştirebilir.
- Sahip üç değerden herhangi birini seçebilir (Android `StatusSelector` tüm durumları sunar, geri alma dahil). Aynı durumu tekrar göndermek hata değildir; `200` döner.

`200 OK` → güncellenmiş `NeedDto`.

```json
403 Forbidden
{ "error": { "code": "FORBIDDEN_NOT_OWNER", "message": "Yalnızca ihtiyacın sahibi durumunu değiştirebilir." } }
```

**Hatalar:** `400 VALIDATION_ERROR`, `401 CLIENT_TOKEN_REQUIRED`, `403 FORBIDDEN_NOT_OWNER`, `404 NEED_NOT_FOUND`, `429`, `500`. Kontrol sırası: token → id/gövde doğrulama → varlık (404) → sahiplik (403).

### 3.6. Kulüpler — `GET /api/v1/clubs`, `GET /api/v1/clubs/:id`, `POST /api/v1/clubs`

- **`GET /api/v1/clubs`**: `?category=TECHNOLOGY&limit=20&offset=0` opsiyonel parametrelerini destekler; `createdAtMillis DESC` sıralıdır. Yanıt: `{ items: ClubDto[] }`.
- **`GET /api/v1/clubs/:id`**: Tek `ClubDto` döner. Yoksa `404 CLUB_NOT_FOUND`.
- **`POST /api/v1/clubs`**: `X-Client-Token` zorunlu. Doğrulama sırası: token (401) → Zod + link doğrulaması (400) → `piiGuard` (422). `isVerified` her zaman `false` kaydedilir.

| Alan | Kural |
| :--- | :--- |
| `name` | `trim()` sonrası 3–60 karakter; PII içeremez |
| `description` | `trim()` sonrası 20–500 karakter; PII içeremez |
| `category` | `ClubCategory` (`TECHNOLOGY`, `SCIENCE`, `ARTS`, `CULTURE`, `SPORTS`, `SOCIAL`) |
| `memberCount` | Tam sayı `1..100000` (opsiyonel, varsayılan `1`) |
| `links` | 1–5 adet `{ type, url }`. Yalnızca `https://`: Instagram (`instagram.com/<kullanıcıadı>`), WhatsApp (`chat.whatsapp.com/...` veya `whatsapp.com/channel/...`). `wa.me` ve `api.whatsapp.com` reddedilir. |

### 3.7. Etkinlikler ve Katılım — `/api/v1/events`

- **`GET /api/v1/events`**: Yalnızca yaklaşan etkinlikleri (`startsAtMillis >= now`) `startsAtMillis ASC` sırasıyla döner. Opsiyonel `?clubId=&limit=&offset=`.
- **`GET /api/v1/events/:id`**: Tek `EventDto`. Yoksa `404 EVENT_NOT_FOUND`.
- **`POST /api/v1/events`**: `X-Client-Token` zorunlu. Doğrulama: token (401) → Zod (400; `startsAtMillis <= now` ise 400) → `piiGuard` (`title`, `description`, `location` için 422) → kulüp varlığı (404 `CLUB_NOT_FOUND`) → kulüp sahipliği (403 `FORBIDDEN_NOT_OWNER`). `isVerified=false` kaydedilir.

| Alan | Kural |
| :--- | :--- |
| `clubId` | Geçerli kulüp kimliği |
| `title` | `trim()` sonrası 5–80 karakter; PII içeremez |
| `description` | `trim()` sonrası 10–500 karakter; PII içeremez |
| `location` | `trim()` sonrası 3–80 karakter; PII içeremez |
| `startsAtMillis` | Tam sayı Unix epoch ms; şu andan büyük olmalıdır |

- **`POST /api/v1/events/:id/attendance`** & **`DELETE /api/v1/events/:id/attendance`**: `X-Client-Token` zorunlu, gövde yok, idempotent. Güncel `EventDto` (`attendeeCount`, `isAttending`) döner.

### 3.8. Yönetici Onayı — `/api/v1/admin/*`

Tüm `/api/v1/admin/*` uç noktaları `X-Admin-Key` başlığı gerektirir (eksik/hatalı → `401 ADMIN_AUTH_REQUIRED`).

- **`GET /api/v1/admin/pending`**: `isVerified = false` olan kulüp ve etkinlikleri `{ clubs: ClubDto[], events: EventDto[] }` olarak döner.
- **`PATCH /api/v1/admin/clubs/:id/verify`**: Gövde `{ "isVerified": true }` (opsiyonel, varsayılan `true`). Güncellenmiş `ClubDto` döner (`404 CLUB_NOT_FOUND`).
- **`PATCH /api/v1/admin/events/:id/verify`**: Gövde `{ "isVerified": true }` (opsiyonel, varsayılan `true`). Güncellenmiş `EventDto` döner (`404 EVENT_NOT_FOUND`).

---

## 4. Hata Kodları

| HTTP | `code` | Ne zaman | Örnek `message` |
| :-: | :--- | :--- | :--- |
| 400 | `VALIDATION_ERROR` | Zod / link / tarih doğrulaması başarısız; bozuk JSON gövdesi | `İstek doğrulanamadı.` (+ `details`) |
| 401 | `CLIENT_TOKEN_REQUIRED` | Yazma isteğinde `X-Client-Token` yok / geçersiz | `İşlem için geçerli bir X-Client-Token başlığı gereklidir.` |
| 401 | `ADMIN_AUTH_REQUIRED` | Admin isteğinde `X-Admin-Key` yok / hatalı | `Yönetici işlemi için geçerli bir X-Admin-Key başlığı gereklidir.` |
| 403 | `FORBIDDEN_NOT_OWNER` | Sahip olmayan istemci durum güncelliyor veya etkinliği ekliyor | `Yalnızca ihtiyacın sahibi durumunu değiştirebilir.` |
| 404 | `NEED_NOT_FOUND` | `:id` ile ihtiyaç yok | `Bu ihtiyaç bulunamadı. Kaldırılmış olabilir.` |
| 404 | `CLUB_NOT_FOUND` | `:id` / `clubId` ile kulüp yok | `Bu kulüp bulunamadı. Kaldırılmış olabilir.` |
| 404 | `EVENT_NOT_FOUND` | `:id` ile etkinlik yok | `Bu etkinlik bulunamadı. Kaldırılmış olabilir.` |
| 404 | `ROUTE_NOT_FOUND` | Tanımsız yol | `İstenen uç nokta bulunamadı.` |
| 422 | `PII_DETECTED` | Metin alanlarında kişisel veri | (bkz. 3.3) |
| 429 | `RATE_LIMITED` | Hız sınırı aşıldı | `Çok fazla istek gönderdin. Lütfen biraz bekleyip tekrar dene.` |
| 500 | `INTERNAL_ERROR` | Beklenmeyen hata (stack trace istemciye gitmez) | `Beklenmeyen bir hata oluştu.` |

---

## 5. Kotlin ↔ Backend Karşılık Tablosu

| Kotlin (Android) | Backend Zod / TS | JSON |
| :--- | :--- | :--- |
| `data class Need` | `NeedDto` (`src/types/need.dto.ts`) | `NeedDto` nesnesi |
| `Need.id: String` | `id: string` | string |
| `Need.title: String` | `title: string` | string |
| `Need.description: String` | `description: string` | string |
| `Need.category: NeedCategory` | `category: NeedCategory` | enum string |
| `Need.status: NeedStatus` | `status: NeedStatus` | enum string |
| `Need.supportCount: Int` | `supportCount: number` | integer |
| `Need.isSupportedByMe: Boolean` | `isSupportedByMe: boolean` | boolean |
| `Need.isMine: Boolean` | `isMine: boolean` | boolean |
| `Need.createdAtMillis: Long` | `createdAtMillis: number` (Prisma `BigInt` → `Number`) | integer |
| `data class NeedDraft` | `createNeedBody` / `CreateNeedBody` | `{title, description, category}` |
| `NeedDraft.TITLE_MIN/MAX = 5/80` | `TITLE_MIN/TITLE_MAX` + `.trim().min(5).max(80)` | — |
| `NeedDraft.DESCRIPTION_MIN/MAX = 10/500` | `DESCRIPTION_MIN/MAX` + `.trim().min(10).max(500)` | — |
| `enum class NeedCategory` (8) | `NeedCategorySchema` / `NEED_CATEGORIES` | enum string |
| `enum class NeedStatus` (3) | `NeedStatusSchema` / `NEED_STATUSES` | enum string |
| `UpdateStatusRequest(status)` *(backend.md §7.1)* | `updateStatusBody` / `UpdateStatusBody` | `{status}` |
| `NeedsListResponse(items, pulse)` *(§7.1)* | `NeedListResponse` (alias `NeedsListResponse`) | `{items, pulse}` |
| `PulseDto` *(§7.1)* / `HomeViewModel` sayaçları | `PulseSummaryDto` | `{openCount, inProgressCount, resolvedCount}` |
| `NeedRepository.observeNeeds()` + `refresh()` | `GET /api/v1/needs` | |
| `NeedRepository.observeNeed(id)` (`null` ise) | `GET /api/v1/needs/:id` (`404` → `null`) | |
| `NeedRepository.createNeed(draft): Need` | `POST /api/v1/needs` → `201` | |
| `NeedRepository.toggleSupport(id): Unit` | `POST /api/v1/needs/:id/support` → `200 NeedDto` | |
| `NeedRepository.updateStatus(id, status): Unit` | `PATCH /api/v1/needs/:id/status` → `200 NeedDto` | |

### 5.1. Android entegrasyon notları

- `toggleSupport` ve `updateStatus` Kotlin'de `Unit` döner; backend güncel `NeedDto` döndürür. `RemoteNeedRepository` bu yanıtla yerel önbelleği güncelleyebilir veya yok sayabilir; sözleşmeyi bozmaz.
- `observeNeed(id)` `null` dönebildiği için `404 NEED_NOT_FOUND` Retrofit katmanında `null`'a çevrilmelidir.
- `isMine` / `isSupportedByMe` alanları Gson, Moshi ve kotlinx.serialization ile aynı adla serileşir. Jackson kullanılırsa `is` öneki düşeceği için `@JsonProperty("isMine")` gerekir.
- `CreateNeedViewModel` `take(80)`/`take(500)` sınırını trim'den **önce**, backend ise trim'den **sonra** uygular. Trim uzunluğu yalnızca kısaltabildiği için Android'den geçen her taslak backend'den de geçer.
