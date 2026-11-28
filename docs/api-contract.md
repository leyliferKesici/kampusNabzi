# Kampüsün Nabzı — REST API Sözleşmesi (v1)

Bu belge Android (`bilecik.kampusnabzi`) ve Node.js backend ekiplerinin ortak sözleşmesidir.
Kod karşılıkları: `src/schemas/*.schema.ts` (Zod istek şemaları), `src/types/*.dto.ts` (yanıt tipleri).
Android referansları (`frontend` dalı): `data/model/Need.kt` (`Need`, `NeedDraft`), `NeedCategory.kt`, `NeedStatus.kt`, `data/model/Club.kt` (`Club`, `ClubLink`, `ClubDraft`, `ClubEvent`, `EventDraft`), `data/remote/NeedApi.kt`, `data/remote/dto/NeedDtos.kt`, `data/repository/NeedRepository.kt`, `ClubRepository.kt`, `AdminRepository.kt`.

**Bu belge Android'in bağlanacağı tek kaynaktır.** Android Retrofit istemcisi `Json { ignoreUnknownKeys = true }` kullanır; bu yüzden backend'in döndürdüğü ek alanlar (`createdAtMillis`, `clubName`, link `id` vb.) Android'i bozmaz.

> Endpoint adresleri, JSON anahtarları, HTTP durum kodları veya hata formatı Android ekibinin onayı olmadan değiştirilemez. Her değişiklikte bu dosya ve Kotlin DTO'ları birlikte güncellenir.

---

## 1. Genel Kurallar

- Temel önek: `/api/v1`
- Gövde formatı: `Content-Type: application/json; charset=utf-8`
- JSON anahtarları **camelCase** ve Kotlin alan adlarıyla birebir aynıdır.
- Zaman damgaları **`createdAtMillis: number` / `startsAtMillis: number`** (Unix epoch milisaniye, Kotlin `Long`). ISO tarih dizesi kullanılmaz.
- Enum değerleri **büyük harfli string**tir; Kotlin enum `name` değerleriyle aynıdır.
- Bilinmeyen istek alanları sessizce yok sayılır (Zod varsayılan `strip`).
- **İstek sınırı (rate limit):** `ip + HMAC(X-Client-Token)` anahtarıyla uygulanır (kampüs NAT Wi-Fi paylaşımını korur). Varsayılan pencerede (60 sn) okuma 300, yazma 60 istektir. `POST /api/v1/reports` ayrıca istemci başına saatte 10 bildirimle sınırlıdır (bkz. 3.9.2); admin uçlarının kaba kuvvet koruması için bkz. 3.8.

### 1.1. Başlıklar

| Başlık | Okuma (`GET`) | Yazma (`POST`/`PATCH`/`DELETE`) | Açıklama |
| :--- | :--- | :--- | :--- |
| `X-Client-Token` | Opsiyonel (önerilir) | **Zorunlu** (admin uçları hariç) | İstemcinin ürettiği anonim anahtar, `trim()` sonrası 16–128 karakter (ör. 73 karakterlik UUID-UUID). Sunucuda yalnızca `HMAC-SHA256(SERVER_PEPPER, token)` özeti kullanılır; ham değer asla saklanmaz/loglanmaz. |
| `X-Admin-Key` | Admin uçlarında **Zorunlu** | Admin uçlarında **Zorunlu** | Yönetici uç noktaları (`/api/v1/admin/*`) için gizli anahtar (sunucu env: `ADMIN_KEY`; yoksa `ADMIN_API_KEY`). Sabit zamanlı karşılaştırılır; loglanmaz. |
| `Content-Type` | — | `application/json` (gövdeli isteklerde) | |

- Okumada `X-Client-Token` yok veya geçersizse hata dönmez; `isMine`, `isSupportedByMe` ve `isAttending` her zaman `false` olur.
- `204 No Content` yanıtlarında gövde yoktur (Retrofit'te dönüş tipi `Unit` / `Response<Unit>`).
- Yazmada `X-Client-Token` yok veya 16–128 aralığı dışındaysa `401 CLIENT_TOKEN_REQUIRED` döner.

### 1.2. Enum'lar

| Enum | Değerler (Kotlin sırası) |
| :--- | :--- |
| `NeedCategory` | `ACADEMIC`, `HOUSING`, `TRANSPORT`, `FOOD`, `SUPPLIES`, `CAMPUS_ISSUE`, `TEAM_SEARCH`, `OTHER` |
| `NeedStatus` | `OPEN`, `IN_PROGRESS`, `RESOLVED` |
| `ClubCategory` | `TECHNOLOGY`, `SCIENCE`, `ARTS`, `CULTURE`, `SPORTS`, `SOCIAL` |
| `ClubLinkType` | `INSTAGRAM`, `WHATSAPP` |
| `ReportTargetType` | `NEED`, `CLUB`, `EVENT`, `APP` |
| `ReportReason` | İçerik (`NEED`/`CLUB`/`EVENT`): `INAPPROPRIATE`, `PERSONAL_INFO`, `MISLEADING`, `SPAM`, `OTHER` · Uygulama (`APP`): `BUG`, `OTHER` (bkz. 3.9.2 kombinasyon tablosu) |

Listede olmayan veya küçük harfli değer (`academic`) → `400 VALIDATION_ERROR`.

### 1.3. Kayıt Kimliği (`:id`)

- Yeni kayıtlar UUID v4 alır (`"3f2c...-..."`).
- Seed kayıtları Android kimliklerini korur: ihtiyaçlar `SampleNeeds.kt` slug'ları (`kutuphane-24-saat`, `aksam-servisi`, ...), kulüpler `prisma/data/kulupler.json` (frontend `docs/kulupler.json` kopyası) `id`'leri.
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

### 2.4. `ClubDto` & `ClubListResponse` (Kotlin `Club`)

```json
{
  "id": "9f2a1c40-6d3e-4b1a-9c2f-1a2b3c4d5e6f",
  "name": "BŞEÜ Yazılım Topluluğu",
  "description": "Kampüste yazılım geliştirme, açık kaynak ve hackathon etkinlikleri düzenleyen öğrenci kulübü.",
  "category": "TECHNOLOGY",
  "memberCount": null,
  "foundedTerm": null,
  "links": [
    { "id": "a1b2c3d4-...", "type": "INSTAGRAM", "url": "https://instagram.com/bseuyazilim" },
    { "id": "c3d4e5f6-...", "type": "WHATSAPP", "url": "https://chat.whatsapp.com/AbCdEf123456" }
  ],
  "isVerified": false,
  "isMine": true,
  "createdAtMillis": 1763480000000
}
```

| Alan | JSON tipi | Kotlin | Kural |
| :--- | :--- | :--- | :--- |
| `id` | string | `String` | UUID v4 veya seed kimliği (`prisma/data/kulupler.json` (frontend `docs/kulupler.json` kopyası)) |
| `name` | string | `String` | Trim edilmiş, 3–60 (yalnızca API girdisinde doğrulanır) |
| `description` | string | `String` | Trim edilmiş, 20–500 (API girdisi). **Seed kulüplerinde 500'den uzun olabilir** — Android gösterirken sınır uygulamamalı. |
| `category` | string (enum) | `ClubCategory` | 6 değerden biri |
| `memberCount` | integer \| **null** | `Int?` | Bilinmiyorsa `null`. Seed kulüplerinde her zaman `null`. |
| `foundedTerm` | string \| **null** | `String?` | Kuruluş dönemi (ör. `"2024-2025 Güz"`). Seed kulüplerinde dolu, uygulamadan eklenenlerde `null`. |
| `links` | `ClubLinkDto[]` | `List<ClubLink>` | 0–5 adet (seed kulüplerinde boş olabilir) |
| `isVerified` | boolean | `Boolean` | Seed: `true`. Uygulamadan oluşturulan **ve düzenlenen** kulüp: `false` (yönetici onayına kadar). |
| `isMine` | boolean | `Boolean` | İsteği yapan istemci oluşturduysa `true`. Seed kulüplerinin sahibi yoktur → her zaman `false`. |
| `createdAtMillis` | integer | *(ek alan)* | Unix epoch ms. Android `ignoreUnknownKeys = true` ile yok sayar. |

`ClubLinkDto` = `{ id, type, url }` (Kotlin `ClubLink(type, url)`; `id` ek alandır, yok sayılabilir).

`GET /api/v1/clubs` yanıtı: `{ "items": [ /* ClubDto[] */ ] }`. Yanıtta **asla** `ownerHash` dönülmez.

### 2.5. `EventDto` & `EventListResponse` (Kotlin `ClubEvent`)

```json
{
  "id": "e1f2a3b4-5c6d-4e7f-8a9b-0c1d2e3f4a5b",
  "clubId": "9f2a1c40-6d3e-4b1a-9c2f-1a2b3c4d5e6f",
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

| Alan | JSON tipi | Kotlin | Kural |
| :--- | :--- | :--- | :--- |
| `id` | string | `String` | UUID v4 |
| `clubId` | string | `String` | Etkinliğin kulübü; düzenlemede değiştirilemez |
| `title` | string | `String` | Trim, 5–80 |
| `description` | string | `String` | Trim, 10–500 |
| `location` | string | `String` | Trim, 3–80 |
| `startsAtMillis` | integer | `Long` | Unix epoch ms |
| `attendeeCount` | integer | `Int` | `>= 0` |
| `isAttending` | boolean | `Boolean` | İsteği yapan istemci katılıyorsa `true` |
| `isVerified` | boolean | `Boolean` | Oluşturma ve düzenleme sonrası `false` |
| `clubName` | string | *(ek alan)* | Kulüp adı (liste kartı için kolaylık) |
| `isMine` | boolean | *(ek alan)* | İstemci etkinliğin kulübünün sahibiyse `true` (düzenle/sil butonu için kullanılabilir) |
| `createdAtMillis` | integer | *(ek alan)* | Unix epoch ms |

`GET /api/v1/events` yanıtı: `{ "items": [ /* EventDto[] */ ] }`. Yanıtta **asla** `clientHash` / `ownerHash` dönülmez.

### 2.6. `AdminPendingResponse` & `AdminSessionResponse`

```json
{ "clubs": [ /* ClubDto[] */ ], "events": [ /* EventDto[] */ ] }
```

```json
{ "ok": true }
```

### 2.7. Bildir modelleri: `ReportRequest`, `ReportCreatedResponse`, `ReportDto` & `ReportListResponse`

İstek gövdesi (`POST /api/v1/reports`):

```json
{ "targetType": "NEED", "targetId": "aksam-servisi", "reason": "SPAM", "description": "Aynı ilan farklı başlıklarla defalarca paylaşılmış." }
```

| Alan | JSON tipi | Kotlin | Kural |
| :--- | :--- | :--- | :--- |
| `targetType` | string (enum) | `ReportTargetType` | `NEED`, `CLUB`, `EVENT`, `APP` |
| `targetId` | string \| null | `String?` | İçerik türlerinde **zorunlu** (`^[A-Za-z0-9_-]{1,64}$`); `APP`'de **gönderilmemeli** veya `null` olmalı |
| `reason` | string (enum) | `ReportReason` | `targetType` ile uyumlu olmalı (bkz. 3.9.2) |
| `description` | string | `String` | `trim()` sonrası 10–300 karakter; kişisel veri içeremez (`422 PII_DETECTED`) |

Oluşturma yanıtı (`201 Created`):

```json
{ "id": "5b1e0c2a-7d4f-4e3a-9b8c-1f2e3d4c5b6a", "createdAtMillis": 1795600000000 }
```

Yönetici listesi (`GET /api/v1/admin/reports`) — `ReportListResponse = { "items": ReportDto[] }`:

```json
{
  "items": [
    {
      "id": "5b1e0c2a-7d4f-4e3a-9b8c-1f2e3d4c5b6a",
      "targetType": "NEED",
      "targetId": "aksam-servisi",
      "targetTitle": "Akşam servis seferleri artırılsın",
      "reason": "SPAM",
      "description": "Aynı ilan farklı başlıklarla defalarca paylaşılmış.",
      "reporterCode": "#K4PQ2M",
      "reporterReportCount": 3,
      "authorCode": "#A7F3K2",
      "authorReportedCount": 5,
      "createdAtMillis": 1795600000000
    }
  ]
}
```

| Alan | JSON tipi | Kotlin | Kural |
| :--- | :--- | :--- | :--- |
| `id` | string | `String` | Bildirim kimliği (UUID v4); `PATCH .../:id/resolve` için kullanılır |
| `targetType` | string (enum) | `ReportTargetType` | `NEED`, `CLUB`, `EVENT`, `APP` |
| `targetId` | string \| **null** | `String?` | `APP`'de `null` |
| `targetTitle` | string \| **null** | `String?` | `NEED` → `title`, `CLUB` → `name`, `EVENT` → `title`. İçerik silinmişse veya `APP` ise `null` |
| `reason` | string (enum) | `ReportReason` | |
| `description` | string | `String` | Bildirenin açıklaması (trim edilmiş) |
| `reporterCode` | string | `String` | Bildirenin takma kodu (bkz. 3.9.1), ör. `#K4PQ2M` |
| `reporterReportCount` | integer | `Int` | Bu bildirenin **toplam** bildirim sayısı (tüm durumlar, bu bildirim dahil; `>= 1`) |
| `authorCode` | string \| **null** | `String?` | İçerik sahibinin takma kodu. Sahipsiz/resmî içerik (seed) ve `APP`'de `null` |
| `authorReportedCount` | integer | `Int` | Bu yazar hakkındaki **toplam** bildirim sayısı (tüm durumlar); `authorCode` `null` ise `0` |
| `createdAtMillis` | integer | `Long` | Bildirim zamanı, Unix epoch ms |

Bildirimler **hiçbir öğrenci yanıtında** (`NeedDto`, `ClubDto`, `EventDto`) görünmez; bildirim sayısı da dönmez. Yalnızca yönetici görür. Yanıtlarda **asla** ham `clientHash` / `ownerHash` / `reporterHash` / `authorHash` bulunmaz — yalnızca geri döndürülemez takma kodlar.

### 2.8. `ErrorResponse`

```json
{
  "error": {
    "code": "VALIDATION_ERROR",
    "message": "Gönderilen bilgiler geçersiz.",
    "details": [
      { "field": "title", "message": "Başlık en az 5 karakter olmalıdır." }
    ]
  }
}
```

`details` yalnızca `VALIDATION_ERROR`'da bulunur; diğer hatalarda alan hiç gönderilmez (opsiyonel).

---

## 3. Endpoint'ler

| # | Metod | Yol | Yetki | Açıklama / Kotlin karşılığı | Başarı |
| :-: | :--- | :--- | :--- | :--- | :--- |
| 1 | `GET` | `/api/v1/needs` | Token opsiyonel | İhtiyaçları listele (`observeNeeds()` + `refresh()`) | `200` `NeedListResponse` |
| 2 | `GET` | `/api/v1/needs/:id` | Token opsiyonel | Tek ihtiyaç (`observeNeed(id)`) | `200` `NeedDto` |
| 3 | `POST` | `/api/v1/needs` | Token zorunlu | İhtiyaç oluştur (`createNeed(draft)`) | `201` `NeedDto` |
| 4 | `POST` | `/api/v1/needs/:id/support` | Token zorunlu | **TOGGLE**: destek yoksa ekler, varsa geri alır (`NeedApi.toggleSupport`) | `200` `NeedDto` |
| 5 | `DELETE` | `/api/v1/needs/:id/support` | Token zorunlu | Desteği geri al (idempotent) | `200` `NeedDto` |
| 6 | `PATCH` | `/api/v1/needs/:id/status` | Token zorunlu, sahip | Durum güncelle (`updateStatus`) | `200` `NeedDto` |
| 7 | `GET` | `/api/v1/clubs` | Token opsiyonel | Kulüpleri listele (`observeClubs()` + `refresh()`) | `200` `ClubListResponse` |
| 8 | `GET` | `/api/v1/clubs/:id` | Token opsiyonel | Tek kulüp (`observeClub(id)`; `404` → `null`) | `200` `ClubDto` |
| 9 | `POST` | `/api/v1/clubs` | Token zorunlu | Kulüp oluştur (`createClub(draft)`), `isVerified=false` | `201` `ClubDto` |
| 10 | `PATCH` | `/api/v1/clubs/:id` | Token zorunlu, sahip | Kulübü düzenle (`updateClub(id, draft)`), `isVerified=false` | `200` `ClubDto` |
| 11 | `DELETE` | `/api/v1/clubs/:id` | Token zorunlu, sahip | Kulübü ve tüm etkinliklerini sil (`deleteClub(id)`) | `204` (gövde yok) |
| 12 | `GET` | `/api/v1/events` | Token opsiyonel | Yaklaşan etkinlikler, `startsAtMillis ASC` (`observeEvents()`) | `200` `EventListResponse` |
| 13 | `GET` | `/api/v1/events/:id` | Token opsiyonel | Tek etkinlik | `200` `EventDto` |
| 14 | `POST` | `/api/v1/events` | Token zorunlu, kulüp sahibi | Etkinlik ekle (`createEvent(draft)`), `isVerified=false` | `201` `EventDto` |
| 15 | `PATCH` | `/api/v1/events/:id` | Token zorunlu, kulüp sahibi | Etkinliği düzenle (`updateEvent(id, draft)`), `isVerified=false` | `200` `EventDto` |
| 16 | `DELETE` | `/api/v1/events/:id` | Token zorunlu, kulüp sahibi | Etkinliği sil (`deleteEvent(id)`) | `204` (gövde yok) |
| 17 | `POST` | `/api/v1/events/:id/attendance` | Token zorunlu | **TOGGLE**: katılmıyorsa katılır, katılıyorsa geri alır (`toggleAttendance(eventId)`) | `200` `EventDto` |
| 18 | `DELETE` | `/api/v1/events/:id/attendance` | Token zorunlu | Katılımı geri al (idempotent) | `200` `EventDto` |
| 19 | `POST` | `/api/v1/admin/session` | `X-Admin-Key` | Anahtar doğrulama (`AdminRepository.signIn(key)`) | `200` `AdminSessionResponse` |
| 20 | `GET` | `/api/v1/admin/pending` | `X-Admin-Key` | Onay bekleyen kulüp ve etkinlikler | `200` `AdminPendingResponse` |
| 21 | `PATCH` | `/api/v1/admin/clubs/:id/verify` | `X-Admin-Key` | Kulübü onayla (`verifyClub(id)`) | `200` `ClubDto` |
| 22 | `PATCH` | `/api/v1/admin/events/:id/verify` | `X-Admin-Key` | Etkinliği onayla (`verifyEvent(id)`) | `200` `EventDto` |
| 23 | `DELETE` | `/api/v1/admin/clubs/:id` | `X-Admin-Key` | Kulübü ve etkinliklerini kaldır (`removeClub(id)`) | `204` |
| 24 | `DELETE` | `/api/v1/admin/events/:id` | `X-Admin-Key` | Etkinliği kaldır (`removeEvent(id)`) | `204` |
| 25 | `DELETE` | `/api/v1/admin/needs/:id` | `X-Admin-Key` | Uygunsuz ihtiyacı kaldır (`removeNeed(id)`) | `204` |
| 26 | `POST` | `/api/v1/reports` | Token zorunlu | İçerik (ihtiyaç/kulüp/etkinlik) veya uygulama bildir (`ReportApi.createReport`) | `201` `ReportCreatedResponse` |
| 27 | `GET` | `/api/v1/admin/reports` | `X-Admin-Key` | Açık bildirimler, en yeni önce (`AdminRepository.listReports()`) | `200` `ReportListResponse` |
| 28 | `PATCH` | `/api/v1/admin/reports/:id/resolve` | `X-Admin-Key` | Bildirimi çözüldü işaretle, içerik kalır (`AdminRepository.resolveReport(id)`) | `204` |
| — | `GET` | `/api/v1/health` | — | Sağlık kontrolü | `200` `{ "status": "ok", "db": "up" }` |

**Yazma uçlarında middleware sırası:** `writeLimiter → requireClientIdentity (401) → validate/Zod (400) → piiGuard (422) → servis (404 → 403)`. Bildir ucunda ayrı bir sınırlayıcı kullanılır: `reportLimiter (429) → requireClientIdentity (401) → validate (400) → piiGuard(description) (422) → servis (404 → 403 → 409)`.
**Admin uçlarında:** `adminIpLimiter (429) → adminLimiter (429) → requireAdminAuth (401) → validate (400) → servis (404)` (bkz. 3.8).

> **Toggle vs. geri al (özet):** `POST .../support` ve `POST .../attendance` **toggle**'dır — aynı istek iki kez gönderilirse durum eski haline döner. Ağ kesintisinde yeniden deneme yapacaksanız önce `GET` ile güncel `isSupportedByMe` / `isAttending` değerini kontrol edin ya da kesin "geri al" için `DELETE` kullanın; `DELETE` idempotenttir (kaç kez çağrılırsa çağrılsın sonuç "destek/katılım yok"tur).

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

### 3.4. Destek Toggle / Geri Al — `POST` ve `DELETE /api/v1/needs/:id/support`

Gövde yok. Kotlin: `NeedApi.toggleSupport(id): NeedDto` ("Destek yoksa ekler, varsa geri alır").

| Uç | Davranış | Önceki durum → Sonuç |
| :--- | :--- | :--- |
| `POST /api/v1/needs/:id/support` | **TOGGLE** | desteklenmemiş → `supportCount + 1`, `isSupportedByMe: true` · desteklenmiş → `supportCount - 1`, `isSupportedByMe: false` |
| `DELETE /api/v1/needs/:id/support` | **Idempotent geri al** | desteklenmiş → `supportCount - 1`, `isSupportedByMe: false` · desteklenmemiş → değişiklik yok, `200` |

- Toggle tek veritabanı transaction'ında çalışır; `@@unique([needId, clientHash])` + çakışmada yeniden deneme ile eşzamanlı isteklerde sayaç tutarlı kalır. `supportCount` asla negatif olmaz.
- Aynı `POST` iki kez gönderilirse ikinci istek ilkini **geri alır** (toggle'ın doğası). Kesin "geri al" gerekiyorsa `DELETE` kullanın.
- İhtiyaç sahibi oluşturduğu anda ilk destekçidir (`supportCount = 1`); kendi desteğini toggle/DELETE ile geri alabilir.

```http
POST /api/v1/needs/aksam-servisi/support
X-Client-Token: c1a8e329-87c2-4a55-b441-5dfa14b0df14-2b7d...
```

```json
200 OK
{ "id": "aksam-servisi", "...": "...", "supportCount": 42, "isSupportedByMe": true }
```

İkinci kez aynı `POST` → `200 OK`, `"supportCount": 41, "isSupportedByMe": false`.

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

### 3.6. Kulüpler — `/api/v1/clubs`

#### 3.6.1. `GET /api/v1/clubs`

Sorgu (Zod: `listClubsQuery`): `category` (`ClubCategory`, opsiyonel), `limit` (1–100), `offset` (>= 0). Sıralama `createdAtMillis DESC`.
Veritabanı 106 seed kulübüyle gelir (`prisma/data/kulupler.json` (frontend `docs/kulupler.json` kopyası), aynı `id`'ler): `isVerified: true`, `isMine: false`, `memberCount: null`, `foundedTerm` dolu, `links` boş olabilir.

`200 OK` → `{ "items": ClubDto[] }`. Hatalar: `400` (geçersiz kategori), `429`, `500`.

#### 3.6.2. `GET /api/v1/clubs/:id`

`200 OK` → `ClubDto`. Hatalar: `400` (biçimsiz id), `404 CLUB_NOT_FOUND` (Android'de `observeClub(id)` → `null`).

#### 3.6.3. `POST /api/v1/clubs` — Kotlin `ClubDraft`

Gövde (Zod: `createClubBody`):

```http
POST /api/v1/clubs
X-Client-Token: c1a8e329-87c2-4a55-b441-5dfa14b0df14-2b7d...
Content-Type: application/json

{
  "name": "BŞEÜ Yazılım Topluluğu",
  "description": "Kampüste yazılım geliştirme, açık kaynak ve hackathon etkinlikleri düzenleyen öğrenci kulübü.",
  "category": "TECHNOLOGY",
  "links": [
    { "type": "INSTAGRAM", "url": "https://instagram.com/bseuyazilim" },
    { "type": "WHATSAPP", "url": "https://chat.whatsapp.com/AbCdEf123456" }
  ]
}
```

| Alan | Zorunlu | Kural (Kotlin `ClubDraft.Companion`) |
| :--- | :-: | :--- |
| `name` | Evet | `trim()` sonrası 3–60 (`NAME_MIN/MAX`); PII içeremez |
| `description` | Evet | `trim()` sonrası 20–500 (`DESCRIPTION_MIN/MAX`); PII içeremez |
| `category` | Evet | `ClubCategory` |
| `links` | Evet | 1–5 adet `{ type, url }` (`LINKS_MIN/MAX`); bkz. 3.6.6 |
| `memberCount` | Hayır | Tam sayı 1–100000 **veya `null`**. Gönderilmezse `null` kaydedilir. (`ClubDraft`'ta yok; Android göndermek zorunda değil.) |

`201 Created` → `ClubDto` (`isVerified: false`, `isMine: true`, `foundedTerm: null`).
Hatalar: `400 VALIDATION_ERROR`, `401 CLIENT_TOKEN_REQUIRED`, `422 PII_DETECTED`, `429`, `500`.

#### 3.6.4. `PATCH /api/v1/clubs/:id` — Kotlin `updateClub(id, draft: ClubDraft)`

- Gövde (Zod: `updateClubBody` = `createClubBody`): **tam taslak** gönderilir (`name`, `description`, `category`, `links`, opsiyonel `memberCount`); kısmi güncelleme yoktur.
- `links` **komple değiştirilir** (eski linkler silinir, gönderilenler yazılır).
- `memberCount` gönderilmezse veya `null` ise `null` olur.
- Düzenleme sonrası `isVerified` her zaman `false` olur (yeniden yönetici onayı gerekir). `foundedTerm` değişmez.
- Yalnızca sahibi düzenleyebilir. Seed kulüplerinin sahibi yoktur → herkes için `403`.

`200 OK` → güncel `ClubDto`.
Kontrol sırası: `401` → `400` → `422` → `404 CLUB_NOT_FOUND` → `403 FORBIDDEN_NOT_OWNER`.

#### 3.6.5. `DELETE /api/v1/clubs/:id` — Kotlin `deleteClub(id)`

Gövde yok. Kulüp ve **tüm etkinlikleri (ve katılım kayıtları)** silinir. Kulübün ve etkinliklerinin bildirimlerine **dokunulmaz**: açık kalır, yönetici listesinde `targetTitle: null` ile görünür (bkz. 3.9). `204 No Content` (gövde yok).
Kontrol sırası: `401` → `400` → `404 CLUB_NOT_FOUND` → `403 FORBIDDEN_NOT_OWNER` (seed kulüpleri dahil).

#### 3.6.6. Link doğrulaması (Kotlin `ClubLinkType.accepts`)

Girdi `trim()` edilir ve aşağıdaki desenlerle **tam eşleşme** aranır (Android ile birebir aynı regex):

| `type` | Desen |
| :--- | :--- |
| `INSTAGRAM` | `https://(www\.)?instagram\.com/[A-Za-z0-9._]{1,30}/?(\?\S*)?` |
| `WHATSAPP` | `https://(chat\.whatsapp\.com/[A-Za-z0-9]{10,40}\|(www\.)?whatsapp\.com/channel/[A-Za-z0-9]{10,40})/?(\?\S*)?` |

- Kabul edilen adres **değiştirilmeden** (yalnızca trim) saklanır ve aynen geri döner.
- `wa.me/...` ve `api.whatsapp.com/...` kişisel telefon numarası içerdiği için özel mesajla reddedilir: `"Kişisel telefon numarası içerdiği için wa.me / api.whatsapp.com bağlantıları kabul edilmez. ..."`.
- `http://`, kullanıcı/parola içeren, `instagram.com/p/...` gibi gönderi linkleri ve başka alan adları reddedilir.
- Hata: `400 VALIDATION_ERROR`, `details[].field` = `links.<index>.url`.

### 3.7. Etkinlikler ve Katılım — `/api/v1/events`

#### 3.7.1. `GET /api/v1/events`

Sorgu (Zod: `listEventsQuery`): `clubId` (opsiyonel, kulüp kimliği biçimi), `limit` (1–100), `offset` (>= 0).
Yalnızca yaklaşan etkinlikler (`startsAtMillis >= now`), `startsAtMillis ASC`. `?clubId=` ile tek kulübün etkinlikleri (kulüp yoksa boş liste).

`200 OK` → `{ "items": EventDto[] }`.

#### 3.7.2. `GET /api/v1/events/:id`

`200 OK` → `EventDto`. `404 EVENT_NOT_FOUND`.

#### 3.7.3. `POST /api/v1/events` — Kotlin `EventDraft`

```http
POST /api/v1/events
X-Client-Token: c1a8e329-87c2-4a55-b441-5dfa14b0df14-2b7d...
Content-Type: application/json

{
  "clubId": "9f2a1c40-6d3e-4b1a-9c2f-1a2b3c4d5e6f",
  "title": "Kotlin Multiplatform Atölyesi",
  "startsAtMillis": 1795600000000,
  "description": "Temelden ileri seviyeye Android ve ortak iş mantığı geliştirme atölyesi.",
  "location": "Mühendislik Fakültesi Konferans Salonu"
}
```

| Alan | Kural (Kotlin `EventDraft.Companion`) |
| :--- | :--- |
| `clubId` | Kulüp kimliği biçimi `^[A-Za-z0-9_-]{1,64}$` |
| `title` | `trim()` sonrası 5–80; PII içeremez |
| `description` | `trim()` sonrası 10–500; PII içeremez |
| `location` | `trim()` sonrası 3–80; PII içeremez |
| `startsAtMillis` | Tam sayı Unix epoch ms; **şu andan büyük** olmalı (geçmiş → `400`) |

`201 Created` → `EventDto` (`isVerified: false`, `attendeeCount: 0`, `isAttending: false`).
Kontrol sırası: `401` → `400` → `422` → `404 CLUB_NOT_FOUND` → `403 FORBIDDEN_NOT_OWNER` (kulübün sahibi değil; seed kulüpleri dahil).

#### 3.7.4. `PATCH /api/v1/events/:id` — Kotlin `updateEvent(id, draft: EventDraft)`

- Gövde (Zod: `updateEventBody`): `title`, `description`, `location`, `startsAtMillis` (hepsi zorunlu, kurallar 3.7.3 ile aynı; geçmiş tarih → `400`).
- **`clubId` değiştirilemez**: gövdede gelirse sessizce yok sayılır (Android `EventDraft` ile tam taslağı olduğu gibi gönderebilir).
- Düzenleme sonrası `isVerified = false`. Katılım kayıtları korunur.

`200 OK` → güncel `EventDto`.
Kontrol sırası: `401` → `400` → `422` → `404 EVENT_NOT_FOUND` → `403 FORBIDDEN_NOT_OWNER` (etkinliğin kulübünün sahibi değil).

#### 3.7.5. `DELETE /api/v1/events/:id` — Kotlin `deleteEvent(id)`

`204 No Content`. Etkinliğin bildirimlerine dokunulmaz (açık kalır, yönetici `targetTitle: null` ile görür; bkz. 3.9). Kontrol sırası: `401` → `400` → `404 EVENT_NOT_FOUND` → `403 FORBIDDEN_NOT_OWNER`.

#### 3.7.6. Katılım Toggle / Geri Al — `POST` ve `DELETE /api/v1/events/:id/attendance`

Gövde yok. Kotlin: `ClubRepository.toggleAttendance(eventId)` ("Katılıyorsa katılımı geri alır, katılmıyorsa katılır").

| Uç | Davranış | Önceki durum → Sonuç |
| :--- | :--- | :--- |
| `POST /api/v1/events/:id/attendance` | **TOGGLE** | katılmıyor → `attendeeCount + 1`, `isAttending: true` · katılıyor → `attendeeCount - 1`, `isAttending: false` |
| `DELETE /api/v1/events/:id/attendance` | **Idempotent geri al** | katılıyor → `attendeeCount - 1`, `isAttending: false` · katılmıyor → değişiklik yok, `200` |

Tek transaction + `@@unique([eventId, clientHash])` + çakışmada yeniden deneme; `attendeeCount` asla negatif olmaz.
`200 OK` → güncel `EventDto`. Hatalar: `400`, `401`, `404 EVENT_NOT_FOUND`, `429`, `500`.

### 3.8. Yönetici — `/api/v1/admin/*`

- Tüm uçlar `X-Admin-Key` başlığı ister (sunucu env: `ADMIN_KEY`, geriye uyum için `ADMIN_API_KEY`). Eksik/hatalı → `401 ADMIN_AUTH_REQUIRED`. Anahtar sabit zamanlı karşılaştırılır, hiçbir log/hata çıktısına yazılmaz.
- **Kaba kuvvet koruması (iki katman):** Her admin ucunda sıra `adminIpLimiter → adminLimiter → requireAdminAuth`. İkisi de yalnızca **başarısız** (`401`) denemeleri sayar; başarılı istekler sayaca eklenmez. Aşılınca `429 RATE_LIMITED`.
  - `adminLimiter` (dar): anahtar `ip:HMAC(X-Client-Token)`; token yoksa `ip:anon`. Varsayılan 15 dk'da 5 (`ADMIN_RATE_LIMIT_MAX`, `ADMIN_RATE_LIMIT_WINDOW_MS`). Aynı kampüs NAT'ını paylaşan farklı cihazlar birbirini kilitlemez.
  - `adminIpLimiter` (geniş emniyet): anahtar yalnızca IP. Varsayılan aynı pencerede 50 (`ADMIN_IP_RATE_LIMIT_MAX`). Token döndürerek dar katmanı atlatan kaba kuvveti durdurur.
  - Ham `X-Client-Token` veya `X-Admin-Key` hiçbir sınırlayıcı anahtarına ya da loga girmez (token yalnızca HMAC özetiyle kullanılır).
- Android anahtarı uygulamaya gömmez; yönetici girer, yalnızca bellekte tutulur ve her admin isteğine `X-Admin-Key` olarak eklenir. `X-Client-Token` gerekmez.

#### 3.8.1. `POST /api/v1/admin/session` — Kotlin `AdminRepository.signIn(key): Boolean`

Gövde yok; yalnızca anahtarı doğrular (sunucu tarafında oturum/çerez oluşturulmaz).

```http
POST /api/v1/admin/session
X-Admin-Key: <yönetici anahtarı>
```

```json
200 OK
{ "ok": true }
```

```json
401 Unauthorized
{ "error": { "code": "ADMIN_AUTH_REQUIRED", "message": "Yönetici işlemi için geçerli bir X-Admin-Key başlığı gereklidir." } }
```

Android eşlemesi: `200` → `signIn` `true` döner; `401` → `false`; `429` → `false` + "çok fazla deneme" mesajı.

#### 3.8.2. Onay ve kaldırma uçları

- **`GET /api/v1/admin/pending`**: `isVerified = false` olan kulüp ve etkinlikler → `{ clubs: ClubDto[], events: EventDto[] }`.
- **`PATCH /api/v1/admin/clubs/:id/verify`** (`verifyClub`): Gövde `{ "isVerified": true }` (opsiyonel, varsayılan `true`). `200` `ClubDto`; `404 CLUB_NOT_FOUND`.
- **`PATCH /api/v1/admin/events/:id/verify`** (`verifyEvent`): Aynı gövde. `200` `EventDto`; `404 EVENT_NOT_FOUND`.
- **`DELETE /api/v1/admin/clubs/:id`** (`removeClub`): Kulüp + tüm etkinlikleri silinir (seed kulüpleri dahil). Aynı transaction'da kulübün **ve etkinliklerinin** `OPEN` bildirimleri `RESOLVED` yapılır (silinmez). `204`; yoksa `404 CLUB_NOT_FOUND`.
- **`DELETE /api/v1/admin/events/:id`** (`removeEvent`): Etkinlik silinir; `OPEN` bildirimleri aynı transaction'da `RESOLVED` olur. `204`; yoksa `404 EVENT_NOT_FOUND`.
- **`DELETE /api/v1/admin/needs/:id`** (`removeNeed`): İhtiyaç ve destek kayıtları silinir; `OPEN` bildirimleri aynı transaction'da `RESOLVED` olur. `204`; yoksa `404 NEED_NOT_FOUND`.
- Bildirim yönetimi (`GET /admin/reports`, `PATCH /admin/reports/:id/resolve`) için bkz. 3.9.

Biçimsiz `:id` → `400 VALIDATION_ERROR`.

### 3.9. Bildir (içerik ve uygulama şikâyeti)

Öğrenci uygunsuz bir ihtiyacı, kulübü veya etkinliği ya da uygulamadaki bir hatayı yöneticiye bildirir. Kurallar:

- **Tek uç:** Tüm bildirimler `POST /api/v1/reports` ile gönderilir; hedef gövdedeki `targetType` + `targetId` ile belirtilir. (Eski `POST /needs|clubs|events/:id/report` ve `DELETE /admin/reports/:targetType/:targetId` uçları **kaldırıldı**.)
- **Açıklama zorunlu, Zero-PII:** `description` (10–300) `piiGuard` ile taranır; telefon, e-posta, TCKN/öğrenci no → `422 PII_DETECTED`.
- **Kendi içeriği bildirilemez:** İçeriğin sahibi bildirirse `403 CANNOT_REPORT_OWN`.
- **Açık bildirim tekrarı yok:** Aynı istemcinin aynı içerik için `OPEN` bildirimi varken yenisi `409 ALREADY_REPORTED` alır. Bildirim çözüldükten (`RESOLVED`) sonra aynı istemci tekrar bildirebilir. `APP` bildirimlerinde bu kontrol yoktur; yalnızca hız sınırı uygulanır.
- **Otomatik gizleme yok:** Bildirim içeriği gizlemez veya değiştirmez; kararı yönetici verir.
- **Görünmezlik:** Bildirimler hiçbir öğrenci yanıtında görünmez (sayı da dönmez).
- **Kimlik:** Sunucu yalnızca `HMAC-SHA256(SERVER_PEPPER, X-Client-Token)` özetini (`reporterHash`) saklar; bildirim anında içeriğin `ownerHash`'i `authorHash` olarak kopyalanır (`EVENT` → kulübünün sahibi; seed/sahipsiz içerik ve `APP` → `null`). Yanıtlarda yalnızca takma kodlar döner.
- **Bildirimler asla silinmez** (yazar geçmişi `authorReportedCount` için korunur):
  - **Yönetici silmesi** (`DELETE /admin/needs|clubs|events/:id`): içeriğin `OPEN` bildirimleri aynı transaction'da `RESOLVED` olur; kulüp silinince etkinliklerinin bildirimleri de.
  - **Sahibin kendi silmesi** (`DELETE /clubs/:id`, `DELETE /events/:id`): bildirimlere dokunulmaz; `OPEN` kalır ve yönetici listesinde `targetTitle: null` ile görünür.

#### 3.9.1. Takma kod (pseudonym)

```text
code(hash) = "#" + base32(HMAC_SHA256(SERVER_PEPPER, "pseudonym:" + hash)).slice(0, 6).toUpperCase()
```

- `hash` = `reporterHash` veya `authorHash` (zaten `HMAC(SERVER_PEPPER, token)` özetleri).
- `base32` = RFC 4648 alfabesi `A–Z2–7`, padding yok. Sonuç: `#` + 6 karakter, ör. `#A7F3K2`.
- **Deterministik:** aynı istemci her bildirimde aynı kodu alır; yönetici aynı kişiyi tanıyabilir. **Geri döndürülemez:** koddan token veya hash elde edilemez.
- Aynı istemci hem bildiren hem yazar olarak aynı kodu taşır (ör. `#A7F3K2` başka bir bildirimde `reporterCode` olarak da görünebilir).
- Kod yeri: `src/utils/pseudonym.ts` → `pseudonymCode(hash)`.

#### 3.9.2. Bildir — `POST /api/v1/reports`

Zincir: `reportLimiter → requireClientIdentity → validate(body) → piiGuard(description) → controller`.

**Gövde** (Kotlin `ReportRequest`, bkz. 2.7)

| `targetType` | `targetId` | Geçerli `reason` | Hedef yoksa |
| :--- | :--- | :--- | :--- |
| `NEED` | Zorunlu | `INAPPROPRIATE`, `PERSONAL_INFO`, `MISLEADING`, `SPAM`, `OTHER` | `404 NEED_NOT_FOUND` |
| `CLUB` | Zorunlu | `INAPPROPRIATE`, `PERSONAL_INFO`, `MISLEADING`, `SPAM`, `OTHER` | `404 CLUB_NOT_FOUND` |
| `EVENT` | Zorunlu | `INAPPROPRIATE`, `PERSONAL_INFO`, `MISLEADING`, `SPAM`, `OTHER` | `404 EVENT_NOT_FOUND` |
| `APP` | **Gönderilmemeli** / `null` (dolu → `400`) | `BUG`, `OTHER` | — |

Uymayan kombinasyon (ör. `APP` + `SPAM`, `NEED` + `BUG`) → `400 VALIDATION_ERROR`. `description`: `trim()` sonrası 10–300 karakter.

```http
POST /api/v1/reports
X-Client-Token: c1a8e329-87c2-4a55-b441-5dfa14b0df14-2b7d...
Content-Type: application/json

{ "targetType": "NEED", "targetId": "aksam-servisi", "reason": "SPAM", "description": "Aynı ilan farklı başlıklarla defalarca paylaşılmış." }
```

```http
POST /api/v1/reports
X-Client-Token: c1a8e329-87c2-4a55-b441-5dfa14b0df14-2b7d...
Content-Type: application/json

{ "targetType": "APP", "reason": "BUG", "description": "Etkinlik listesi aşağı kaydırınca boş kalıyor." }
```

```json
201 Created
{ "id": "5b1e0c2a-7d4f-4e3a-9b8c-1f2e3d4c5b6a", "createdAtMillis": 1795600000000 }
```

```json
403 Forbidden
{ "error": { "code": "CANNOT_REPORT_OWN", "message": "Kendi paylaşımını bildiremezsin." } }
```

```json
409 Conflict
{ "error": { "code": "ALREADY_REPORTED", "message": "Bu içeriği zaten bildirdin; yönetici inceleyecek." } }
```

**Hatalar ve kontrol sırası:** `429 RATE_LIMITED` → `401 CLIENT_TOKEN_REQUIRED` → `400 VALIDATION_ERROR` (eksik/geçersiz alan, uyumsuz `reason`, `APP`'de dolu `targetId`, içerikte eksik/biçimsiz `targetId`, `description` 10–300 dışı) → `422 PII_DETECTED` → `404 NEED_NOT_FOUND` / `CLUB_NOT_FOUND` / `EVENT_NOT_FOUND` → `403 CANNOT_REPORT_OWN` → `409 ALREADY_REPORTED`. Ayrıca `500`.

- **Hız sınırı (`reportLimiter`):** istemci başına (anahtar `ip:HMAC(X-Client-Token)`, token yoksa IP) saatte 10 bildirim (`REPORT_RATE_LIMIT_WINDOW_MS=3600000`, `REPORT_RATE_LIMIT_MAX=10`). Aşılınca `429 RATE_LIMITED`. Test ortamında kapalıdır.
- "Açık bildirim var mı" kontrolü ve kayıt aynı transaction'da yapılır (eşzamanlı çift gönderimde tek kayıt oluşur).
- Tüm hata mesajları Türkçedir; Android `message`'ı aynen gösterebilir.

#### 3.9.3. Açık bildirimler — `GET /api/v1/admin/reports`

Zincir: `adminIpLimiter → adminLimiter → requireAdminAuth → controller`. Gövde ve sorgu parametresi yok.

```http
GET /api/v1/admin/reports
X-Admin-Key: <yönetici anahtarı>
```

```json
200 OK
{
  "items": [
    {
      "id": "5b1e0c2a-7d4f-4e3a-9b8c-1f2e3d4c5b6a",
      "targetType": "NEED",
      "targetId": "aksam-servisi",
      "targetTitle": "Akşam servis seferleri artırılsın",
      "reason": "SPAM",
      "description": "Aynı ilan farklı başlıklarla defalarca paylaşılmış.",
      "reporterCode": "#K4PQ2M",
      "reporterReportCount": 3,
      "authorCode": "#A7F3K2",
      "authorReportedCount": 5,
      "createdAtMillis": 1795600000000
    },
    {
      "id": "0d9c8b7a-6f5e-4d3c-8b2a-19f8e7d6c5b4",
      "targetType": "APP",
      "targetId": null,
      "targetTitle": null,
      "reason": "BUG",
      "description": "Etkinlik listesi aşağı kaydırınca boş kalıyor.",
      "reporterCode": "#Q2ZL7N",
      "reporterReportCount": 1,
      "authorCode": null,
      "authorReportedCount": 0,
      "createdAtMillis": 1795599000000
    }
  ]
}
```

- Bildirim başına bir satır (`ReportDto`, bkz. 2.7). Yalnızca `status = OPEN` olanlar; **sıralama `createdAtMillis DESC`**. Bildirim yoksa `{ "items": [] }`.
- İçerik sahibince silinmiş bildirimler de listelenir (`targetTitle: null`, `targetId` korunur).
- `reporterReportCount` / `authorReportedCount` **tüm durumlardaki** (OPEN + RESOLVED) bildirimleri sayar; toplu sorguyla hesaplanır.

**Hatalar:** `401 ADMIN_AUTH_REQUIRED`, `429 RATE_LIMITED`, `500`.

#### 3.9.4. Bildirimi çözüldü işaretle — `PATCH /api/v1/admin/reports/:id/resolve`

Zincir: `adminIpLimiter → adminLimiter → requireAdminAuth → validate(params) → controller`. Gövde yok.

Bildirimi `RESOLVED` yapar (`resolvedAtMillis = now`); **içerik yerinde kalır** (yönetici "sorun yok" / "ilgilenildi" dedi). Liste bir sonraki `GET`'te o bildirimi göstermez.

```http
PATCH /api/v1/admin/reports/5b1e0c2a-7d4f-4e3a-9b8c-1f2e3d4c5b6a/resolve
X-Admin-Key: <yönetici anahtarı>
```

```http
204 No Content
```

```json
404 Not Found
{ "error": { "code": "REPORT_NOT_FOUND", "message": "Bildirim bulunamadı." } }
```

- Zaten `RESOLVED` ise de `204` (idempotent).
- **İçeriği kaldırmak** için `DELETE /api/v1/admin/needs/:id`, `/admin/clubs/:id`, `/admin/events/:id` kullanılır; bunlar içeriğin açık bildirimlerini otomatik `RESOLVED` yapar (ayrıca `resolve` çağırmaya gerek yok).

**Hatalar:** `400 VALIDATION_ERROR` (biçimsiz `:id`), `401 ADMIN_AUTH_REQUIRED`, `404 REPORT_NOT_FOUND`, `429 RATE_LIMITED`, `500`.

---

## 4. Hata Kodları

| HTTP | `code` | Ne zaman | Örnek `message` |
| :-: | :--- | :--- | :--- |
| 400 | `VALIDATION_ERROR` | Zod / link / tarih doğrulaması başarısız (geçersiz veya `targetType` ile uyumsuz `reason`, `APP`'de dolu `targetId`, bildirim `description` 10–300 dışı dahil); bozuk JSON gövdesi | `Gönderilen bilgiler geçersiz.` (+ `details`) |
| 401 | `CLIENT_TOKEN_REQUIRED` | Yazma isteğinde `X-Client-Token` yok / geçersiz | `İşlem için geçerli bir X-Client-Token başlığı gereklidir.` |
| 401 | `ADMIN_AUTH_REQUIRED` | Admin isteğinde (`/admin/session` dahil) `X-Admin-Key` yok / hatalı | `Yönetici işlemi için geçerli bir X-Admin-Key başlığı gereklidir.` |
| 403 | `FORBIDDEN_NOT_OWNER` | Sahip olmayan istemci: ihtiyaç durumu güncelleme; kulüp düzenleme/silme; etkinlik ekleme/düzenleme/silme (sahipsiz seed kulüpleri dahil) | `Yalnızca ihtiyacın sahibi durumunu değiştirebilir.` (bağlama göre değişebilir; Android `code`'a bakmalı) |
| 403 | `CANNOT_REPORT_OWN` | `POST /reports`: istemci bildirilen içeriğin sahibi | `Kendi paylaşımını bildiremezsin.` |
| 404 | `NEED_NOT_FOUND` | `:id` ile ihtiyaç yok (admin silme ve bildir dahil) | `Bu ihtiyaç bulunamadı. Kaldırılmış olabilir.` |
| 404 | `CLUB_NOT_FOUND` | `:id` / `clubId` ile kulüp yok (bildir dahil) | `Bu kulüp bulunamadı. Kaldırılmış olabilir.` |
| 404 | `EVENT_NOT_FOUND` | `:id` ile etkinlik yok (bildir dahil) | `Bu etkinlik bulunamadı. Kaldırılmış olabilir.` |
| 404 | `REPORT_NOT_FOUND` | `PATCH /admin/reports/:id/resolve`: bildirim yok | `Bildirim bulunamadı.` |
| 404 | `ROUTE_NOT_FOUND` | Tanımsız yol | `İstenen uç nokta bulunamadı.` |
| 409 | `ALREADY_REPORTED` | `POST /reports`: aynı istemcinin aynı içerik için `OPEN` bildirimi var (`APP` hariç) | `Bu içeriği zaten bildirdin; yönetici inceleyecek.` |
| 422 | `PII_DETECTED` | Metin alanlarında (bildirim `description` dahil) kişisel veri | (bkz. 3.3) |
| 429 | `RATE_LIMITED` | Hız sınırı aşıldı (bildir: saatte 10'dan fazla bildirim; admin: çok fazla başarısız anahtar denemesi) | `Çok fazla istek gönderdin. Lütfen biraz bekleyip tekrar dene.` |
| 500 | `INTERNAL_ERROR` | Beklenmeyen hata (stack trace istemciye gitmez) | `Beklenmeyen bir hata oluştu. Lütfen daha sonra tekrar dene.` |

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
| `NeedApi.toggleSupport(id): NeedDto` / `NeedRepository.toggleSupport(id)` | `POST /api/v1/needs/:id/support` (TOGGLE) → `200 NeedDto` | |
| `NeedRepository.updateStatus(id, status): Unit` | `PATCH /api/v1/needs/:id/status` → `200 NeedDto` | |

### 5.1. Android entegrasyon notları

- `toggleSupport` ve `updateStatus` Kotlin'de `Unit` döner; backend güncel `NeedDto` döndürür. `RemoteNeedRepository` bu yanıtla yerel önbelleği güncelleyebilir veya yok sayabilir; sözleşmeyi bozmaz.
- `observeNeed(id)` `null` dönebildiği için `404 NEED_NOT_FOUND` Retrofit katmanında `null`'a çevrilmelidir.
- `isMine` / `isSupportedByMe` alanları Gson, Moshi ve kotlinx.serialization ile aynı adla serileşir. Jackson kullanılırsa `is` öneki düşeceği için `@JsonProperty("isMine")` gerekir.
- `CreateNeedViewModel` `take(80)`/`take(500)` sınırını trim'den **önce**, backend ise trim'den **sonra** uygular. Trim uzunluğu yalnızca kısaltabildiği için Android'den geçen her taslak backend'den de geçer.

### 5.2. Kulüp / Etkinlik / Yönetici karşılık tablosu

| Kotlin (Android) | Backend Zod / TS | Uç / JSON |
| :--- | :--- | :--- |
| `data class Club` | `ClubDto` (`src/types/club.dto.ts`) | `ClubDto` |
| `Club.memberCount: Int?` | `memberCount: number \| null` | integer \| null |
| `Club.foundedTerm: String?` | `foundedTerm: string \| null` | string \| null |
| `Club.links: List<ClubLink>` | `links: ClubLinkDto[]` (`{id, type, url}`) | dizi |
| `Club.isVerified` / `Club.isMine` | `isVerified` / `isMine` | boolean |
| `enum class ClubCategory` (6) | `ClubCategorySchema` / `CLUB_CATEGORIES` | enum string |
| `enum class ClubLinkType` (2) | `ClubLinkTypeSchema` / `CLUB_LINK_TYPES` | enum string |
| `ClubLinkType.accepts(url)` | `acceptsClubLink` / `validateClubLink` (`src/utils/linkValidator.ts`), `INSTAGRAM_LINK_PATTERN`, `WHATSAPP_LINK_PATTERN` | — |
| `data class ClubDraft` | `createClubBody` / `CreateClubBody`; `updateClubBody` / `UpdateClubBody` | `{name, description, category, links, memberCount?}` |
| `ClubDraft.NAME_MIN/MAX = 3/60` | `CLUB_NAME_MIN/MAX` | — |
| `ClubDraft.DESCRIPTION_MIN/MAX = 20/500` | `CLUB_DESCRIPTION_MIN/MAX` | — |
| `ClubDraft.LINKS_MIN/MAX = 1/5` | `CLUB_LINKS_MIN/MAX` | — |
| `data class ClubEvent` | `EventDto` (`src/types/event.dto.ts`) | `EventDto` |
| `data class EventDraft` | `createEventBody` / `CreateEventBody`; `updateEventBody` / `UpdateEventBody` (clubId'siz) | `{clubId, title, startsAtMillis, description, location}` |
| `EventDraft.TITLE/DESCRIPTION/LOCATION_MIN/MAX` | `EVENT_TITLE_*`, `EVENT_DESCRIPTION_*`, `EVENT_LOCATION_*` | — |
| `ClubRepository.observeClubs()` + `refresh()` | `GET /api/v1/clubs` | |
| `ClubRepository.observeClub(id)` | `GET /api/v1/clubs/:id` (`404` → `null`) | |
| `ClubRepository.observeEvents()` | `GET /api/v1/events` (opsiyonel `?clubId=`) | |
| `ClubRepository.toggleAttendance(eventId)` | `POST /api/v1/events/:id/attendance` (TOGGLE) → `200 EventDto` | |
| `ClubRepository.createClub(draft): Club` | `POST /api/v1/clubs` → `201 ClubDto` | |
| `ClubRepository.updateClub(id, draft): Club` | `PATCH /api/v1/clubs/:id` → `200 ClubDto` | |
| `ClubRepository.deleteClub(id)` | `DELETE /api/v1/clubs/:id` → `204` | |
| `ClubRepository.createEvent(draft): ClubEvent` | `POST /api/v1/events` → `201 EventDto` | |
| `ClubRepository.updateEvent(id, draft): ClubEvent` | `PATCH /api/v1/events/:id` → `200 EventDto` (`draft.clubId` yok sayılır) | |
| `ClubRepository.deleteEvent(id)` | `DELETE /api/v1/events/:id` → `204` | |
| `AdminRepository.signIn(key): Boolean` | `POST /api/v1/admin/session` → `200 {ok:true}` / `401` | `AdminSessionResponse` |
| `AdminRepository.verifyClub(id)` / `verifyEvent(id)` | `PATCH /api/v1/admin/clubs/:id/verify`, `PATCH /api/v1/admin/events/:id/verify` | |
| `AdminRepository.removeClub(id)` / `removeEvent(id)` / `removeNeed(id)` | `DELETE /api/v1/admin/clubs/:id`, `/admin/events/:id`, `/admin/needs/:id` → `204` | |

### 5.3. Kulüp/etkinlik entegrasyon notları

- Kotlin repository arayüzü yetkisiz düzenleme/silmede `IllegalStateException` bekler; Retrofit katmanı `403 FORBIDDEN_NOT_OWNER` (ve admin için `401 ADMIN_AUTH_REQUIRED`) yanıtını bu istisnaya çevirmelidir.
- Seed kulüplerinin açıklaması 500 karakteri aşabilir. Bir seed kulübü zaten düzenlenemez (sahibi yok → `403`), bu yüzden 500 sınırı Android'in düzenleme formunu etkilemez.
- `memberCount` `ClubDraft`'ta yoktur; Android bu alanı göndermezse backend `null` kaydeder. Düzenleme (`PATCH`) sırasında da gönderilmezse `null` olur.
- `EventDto.isMine` Android `ClubEvent`'te yoktur; düzenle/sil yetkisi Android'de `Club.isMine` üzerinden hesaplanabilir — ikisi de aynı kurala (kulüp sahibi) dayanır.

### 5.4. Bildir — Kotlin önerisi

JSON alan adları bağlayıcıdır ve Android DTO'larıyla birebir aynıdır (kotlinx.serialization, `ignoreUnknownKeys = true`). Sınıf adları öneridir.

```kotlin
@Serializable
enum class ReportTargetType { NEED, CLUB, EVENT, APP }

@Serializable
enum class ReportReason {
    INAPPROPRIATE, PERSONAL_INFO, MISLEADING, SPAM, OTHER,  // içerik (NEED/CLUB/EVENT)
    BUG,                                                    // yalnızca APP (APP: BUG | OTHER)
}

@Serializable
data class ReportRequest(
    val targetType: ReportTargetType,
    val targetId: String? = null,   // APP'de null (gönderilmez); içerikte zorunlu
    val reason: ReportReason,
    val description: String,        // trim sonrası 10–300, PII içeremez
)

@Serializable
data class ReportCreatedResponse(val id: String, val createdAtMillis: Long)

@Serializable
data class ReportDto(
    val id: String,
    val targetType: ReportTargetType,
    val targetId: String?,
    val targetTitle: String?,       // içerik silinmişse veya APP ise null
    val reason: ReportReason,
    val description: String,
    val reporterCode: String,       // "#A7F3K2"
    val reporterReportCount: Int,
    val authorCode: String?,        // sahipsiz içerik / APP → null
    val authorReportedCount: Int,   // authorCode null ise 0
    val createdAtMillis: Long,
)

@Serializable
data class ReportListResponse(val items: List<ReportDto>)
```

> `targetId: String? = null` için kotlinx.serialization varsayılan değeri yazmaz (`encodeDefaults = false`) → `APP` isteğinde alan hiç gönderilmez. `encodeDefaults = true` ise `"targetId": null` gider; ikisi de kabul edilir.

Retrofit imzaları (`X-Client-Token`'ı interceptor ekler; admin uçlarında `X-Admin-Key` mevcut admin akışındaki gibi eklenir):

```kotlin
interface ReportApi {
    @POST("api/v1/reports")
    suspend fun createReport(@Body body: ReportRequest): ReportCreatedResponse

    @GET("api/v1/admin/reports")
    suspend fun listReports(@Header("X-Admin-Key") adminKey: String): ReportListResponse

    @PATCH("api/v1/admin/reports/{id}/resolve")
    suspend fun resolveReport(
        @Header("X-Admin-Key") adminKey: String,
        @Path("id") id: String,
    ): Response<Unit>
}
```

Repository önerisi: `ReportRepository.report(targetType, targetId, reason, description)`, `AdminRepository.listReports(): List<ReportDto>` / `resolveReport(id)`. İçeriği kaldırmak için mevcut `removeNeed` / `removeClub` / `removeEvent` kullanılır (açık bildirimler otomatik çözülür).

| Kotlin (Android) | Backend Zod / TS | Uç / JSON |
| :--- | :--- | :--- |
| `enum class ReportTargetType` (4) | `src/schemas/report.schema.ts` | enum string |
| `enum class ReportReason` (6; `targetType`'a göre alt küme) | `src/schemas/report.schema.ts` (kombinasyon kontrolü) | enum string |
| `ReportRequest` | `src/schemas/report.schema.ts` (gövde şeması) | `{targetType, targetId?, reason, description}` |
| `ReportCreatedResponse` | `src/types/report.dto.ts` | `{id, createdAtMillis}` |
| `ReportDto` | `ReportDto` (`src/types/report.dto.ts`) | bkz. 2.7 |
| `ReportListResponse` | `src/types/report.dto.ts` | `{items}` |
| takma kod (`reporterCode`, `authorCode`) | `pseudonymCode(hash)` (`src/utils/pseudonym.ts`) | `"#XXXXXX"` |
| `ReportApi.createReport` | `POST /api/v1/reports` → `201` | |
| `AdminRepository.listReports()` | `GET /api/v1/admin/reports` → `200` | |
| `AdminRepository.resolveReport(id)` | `PATCH /api/v1/admin/reports/:id/resolve` → `204` | |

Notlar:

- Hata eşlemesi: `403 CANNOT_REPORT_OWN` ve `409 ALREADY_REPORTED` kullanıcı hatasıdır; `message` aynen gösterilebilir ("Kendi paylaşımını bildiremezsin." / "Bu içeriği zaten bildirdin; yönetici inceleyecek."). `409` başarı gibi ele alınabilir (bildirim zaten kayıtlı). `422 PII_DETECTED` → açıklama alanında uyarı. `429` → "Çok fazla bildirim gönderdin, biraz sonra tekrar dene". `404 *_NOT_FOUND` → "Bu içerik kaldırılmış olabilir" + liste yenile.
- Android kendi içeriğinde (`isMine == true`) Bildir butonunu gizleyebilir; sunucu yine de `403` ile korur.
- `resolveReport` `204` gövdesizdir; `response.isSuccessful` yeterlidir. Tekrar çağrı zararsızdır (idempotent).
- Yönetici ekranında `targetTitle == null && targetType != APP` → "İçerik silinmiş" etiketi gösterilebilir.
