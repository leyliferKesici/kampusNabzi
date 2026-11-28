/**
 * "Bildir" v2 senaryoları (report-spec-v2):
 * - POST /reports: 4 hedef türü, reason×targetType, description 10–300 (trim), PII 422,
 *   APP'de targetId yasak, 404'ler, CANNOT_REPORT_OWN 403, ALREADY_REPORTED 409 (APP'de yok),
 *   çözülen bildirimden sonra tekrar bildirim, 201 { id, createdAtMillis }, 401, kontrol sırası
 * - GET /admin/reports: yalnız OPEN, en yeni önce, ReportDto alan kümesi, takma kodlar,
 *   tüm durumları sayan sayaçlar, resmi içerik / APP / silinmiş içerik kuralları, ham hash yok
 * - PATCH /admin/reports/:id/resolve: 204 / 404 REPORT_NOT_FOUND / idempotent
 * - Admin DELETE need/club/event → açık bildirimler RESOLVED (silinmez); sahip DELETE'i dokunmaz
 */
import request from "supertest";
import { describe, expect, it } from "vitest";
import { prisma } from "../src/db/prisma";
import { hashClientToken } from "../src/utils/crypto";
import { pseudonymCode } from "../src/utils/pseudonym";
import {
  ADMIN_KEY,
  PII_MESSAGE,
  TOKEN_A,
  TOKEN_B,
  app,
  createClubAs,
  createEventAs,
  createNeed,
  expectedPseudonym,
} from "./helpers";

const API = "/api/v1";
const ADMIN = `${API}/admin`;
const TOKEN_C = "test-client-token-cccccccccccccccc";

const HASH_A = hashClientToken(TOKEN_A);
const HASH_B = hashClientToken(TOKEN_B);
const HASH_C = hashClientToken(TOKEN_C);

const ALREADY_REPORTED_MESSAGE = "Bu içeriği zaten bildirdin; yönetici inceleyecek.";
const CANNOT_REPORT_OWN_MESSAGE = "Kendi paylaşımını bildiremezsin.";
const REPORT_NOT_FOUND_MESSAGE = "Bildirim bulunamadı.";

const CONTENT_REASONS = ["INAPPROPRIATE", "PERSONAL_INFO", "MISLEADING", "SPAM", "OTHER"] as const;
const APP_REASONS = ["BUG", "OTHER"] as const;

const REPORT_DTO_KEYS = [
  "authorCode",
  "authorReportedCount",
  "createdAtMillis",
  "description",
  "id",
  "reason",
  "reporterCode",
  "reporterReportCount",
  "targetId",
  "targetTitle",
  "targetType",
].sort();

type Json = Record<string, unknown>;
type ContentType = "NEED" | "CLUB" | "EVENT";
const CONTENT_TYPES: ContentType[] = ["NEED", "CLUB", "EVENT"];
const NOT_FOUND_OF: Record<ContentType, string> = {
  NEED: "NEED_NOT_FOUND",
  CLUB: "CLUB_NOT_FOUND",
  EVENT: "EVENT_NOT_FOUND",
};

const DESC = "Bu içerik kampüs kurallarına aykırı görünüyor.";

function body(targetType: string, targetId: string | null | undefined, extra: Json = {}): Json {
  const b: Json = { targetType, reason: targetType === "APP" ? "BUG" : "SPAM", description: DESC, ...extra };
  if (targetId !== undefined) b["targetId"] = targetId;
  return b;
}

function post(token: string | undefined, payload: Json) {
  const req = request(app()).post(`${API}/reports`);
  return token ? req.set("X-Client-Token", token).send(payload) : req.send(payload);
}

const tick = (): Promise<void> => new Promise((r) => setTimeout(r, 15));

async function postOk(token: string, payload: Json): Promise<{ id: string; createdAtMillis: number }> {
  const res = await post(token, payload);
  expect(res.status, JSON.stringify(res.body)).toBe(201);
  await tick();
  return res.body as { id: string; createdAtMillis: number };
}

async function adminList(): Promise<Json[]> {
  const res = await request(app()).get(`${ADMIN}/reports`).set("X-Admin-Key", ADMIN_KEY);
  expect(res.status, JSON.stringify(res.body)).toBe(200);
  expect(Object.keys(res.body as Json)).toEqual(["items"]);
  expect(Array.isArray(res.body.items)).toBe(true);
  return res.body.items as Json[];
}

function resolve(id: string, key: string | null = ADMIN_KEY) {
  const req = request(app()).patch(`${ADMIN}/reports/${id}/resolve`);
  return key ? req.set("X-Admin-Key", key) : req;
}

async function statusOf(id: string): Promise<string> {
  const row = await prisma.report.findUnique({ where: { id } });
  expect(row).not.toBeNull();
  return row!.status;
}

/** TOKEN_A'ya ait kulüp + etkinlik + ihtiyaç. */
async function setupTargets(): Promise<Record<ContentType, string> & { clubName: string; eventTitle: string; needTitle: string }> {
  const club = await createClubAs(TOKEN_A);
  const event = await createEventAs(TOKEN_A, club.id);
  const need = await createNeed(TOKEN_A);
  return {
    NEED: need.id,
    CLUB: club.id,
    EVENT: event.id,
    clubName: club["name"] as string,
    eventTitle: event["title"] as string,
    needTitle: need.title,
  };
}

function expectNoSecrets(payload: unknown): void {
  const dump = JSON.stringify(payload);
  for (const secret of [TOKEN_A, TOKEN_B, TOKEN_C, HASH_A, HASH_B, HASH_C, ADMIN_KEY]) {
    expect(dump).not.toContain(secret);
  }
  expect(dump).not.toMatch(/[0-9a-f]{64}/);
  for (const key of ["reporterHash", "authorHash", "clientHash", "ownerHash"]) {
    expect(dump).not.toContain(key);
  }
}

// ---------------------------------------------------------------------------
describe("POST /reports — başarı", () => {
  it("4 hedef türü için 201 { id, createdAtMillis } (tam alan kümesi); DB satırı doğru", async () => {
    const ids = await setupTargets();
    const cases: Array<[string, string | null]> = [
      ["NEED", ids.NEED],
      ["CLUB", ids.CLUB],
      ["EVENT", ids.EVENT],
      ["APP", null],
    ];
    for (const [type, targetId] of cases) {
      const before = Date.now();
      const res = await post(TOKEN_B, body(type, type === "APP" ? undefined : targetId));
      expect(res.status, `${type}: ${JSON.stringify(res.body)}`).toBe(201);
      expect(Object.keys(res.body as Json).sort()).toEqual(["createdAtMillis", "id"]);
      expect(typeof res.body.id).toBe("string");
      expect(res.body.id.length).toBeGreaterThan(0);
      expect(Number.isInteger(res.body.createdAtMillis)).toBe(true);
      expect(res.body.createdAtMillis).toBeGreaterThanOrEqual(before);
      expect(res.body.createdAtMillis).toBeLessThanOrEqual(Date.now());
      expectNoSecrets(res.body);

      const row = await prisma.report.findUnique({ where: { id: res.body.id as string } });
      expect(row).not.toBeNull();
      expect(row!.targetType).toBe(type);
      expect(row!.targetId).toBe(targetId);
      expect(row!.status).toBe("OPEN");
      expect(row!.reporterHash).toBe(HASH_B);
      expect(row!.authorHash).toBe(type === "APP" ? null : HASH_A);
      expect(row!.resolvedAtMillis).toBeNull();
      expect(Number(row!.createdAtMillis)).toBe(res.body.createdAtMillis);
    }
  });

  it("APP: targetId null olarak gönderilebilir", async () => {
    const res = await post(TOKEN_B, body("APP", null));
    expect(res.status, JSON.stringify(res.body)).toBe(201);
  });

  it("resmi (sahipsiz) seed kulübü bildirilebilir; authorHash null. Seed ihtiyacının authorHash'i ownerHash kopyası", async () => {
    const club = await postOk(TOKEN_B, body("CLUB", "akut"));
    expect((await prisma.report.findUnique({ where: { id: club.id } }))!.authorHash).toBeNull();

    const need = await postOk(TOKEN_B, body("NEED", "aksam-servisi"));
    const owner = await prisma.need.findUnique({ where: { id: "aksam-servisi" } });
    expect((await prisma.report.findUnique({ where: { id: need.id } }))!.authorHash).toBe(owner!.ownerHash);
  });

  it("içerik türleri 5 sebebin hepsini, APP BUG/OTHER'ı kabul eder", async () => {
    for (let i = 0; i < CONTENT_REASONS.length; i++) {
      await postOk(`reason-client-token-${i}-xxxxxxxx`, body("NEED", "aksam-servisi", { reason: CONTENT_REASONS[i] }));
    }
    for (const reason of APP_REASONS) {
      await postOk(TOKEN_B, body("APP", undefined, { reason }));
    }
  });

  it("description trim sonrası 10 ve 300 karakter kabul edilir", async () => {
    await postOk(TOKEN_B, body("APP", undefined, { description: "a".repeat(10) }));
    await postOk(TOKEN_B, body("APP", undefined, { description: `   ${"b".repeat(10)}   ` }));
    await postOk(TOKEN_B, body("APP", undefined, { description: "c".repeat(300) }));
  });
});

// ---------------------------------------------------------------------------
describe("POST /reports — doğrulama (400)", () => {
  async function expect400(payload: Json, token = TOKEN_B): Promise<void> {
    const res = await post(token, payload);
    expect(res.status, `${JSON.stringify(payload).slice(0, 120)} → ${JSON.stringify(res.body)}`).toBe(400);
    expect(res.body.error.code).toBe("VALIDATION_ERROR");
  }

  it("uyumsuz reason×targetType kombinasyonları 400", async () => {
    const ids = await setupTargets();
    for (const type of CONTENT_TYPES) {
      await expect400(body(type, ids[type], { reason: "BUG" }));
    }
    for (const reason of ["INAPPROPRIATE", "PERSONAL_INFO", "MISLEADING", "SPAM"]) {
      await expect400(body("APP", undefined, { reason }));
    }
    expect(await prisma.report.count()).toBe(0);
  });

  it("geçersiz / eksik reason ve targetType 400", async () => {
    const ids = await setupTargets();
    for (const reason of ["spam", "OFFENSIVE", "", 1, null]) {
      await expect400(body("NEED", ids.NEED, { reason }));
    }
    const noReason = body("NEED", ids.NEED);
    delete noReason["reason"];
    await expect400(noReason);
    for (const targetType of ["need", "USER", "", null, 3]) {
      await expect400({ targetType, targetId: ids.NEED, reason: "SPAM", description: DESC });
    }
    await expect400({ targetId: ids.NEED, reason: "SPAM", description: DESC });
    expect(await prisma.report.count()).toBe(0);
  });

  it("description: 9 / boşluk-dolgulu 9 / 301 / eksik / string değil → 400", async () => {
    for (const description of ["a".repeat(9), `    ${"a".repeat(9)}    `, "d".repeat(301), "", "          ", 12345678901, null]) {
      await expect400(body("APP", undefined, { description }));
      await expect400(body("NEED", "aksam-servisi", { description }));
    }
    const noDesc = body("APP", undefined);
    delete noDesc["description"];
    await expect400(noDesc);
    expect(await prisma.report.count()).toBe(0);
  });

  it("APP'de targetId gelirse 400", async () => {
    for (const targetId of ["aksam-servisi", "x", ""]) {
      await expect400(body("APP", targetId));
    }
    expect(await prisma.report.count()).toBe(0);
  });

  it("içerik türlerinde targetId eksik / null / geçersiz biçim → 400", async () => {
    for (const type of CONTENT_TYPES) {
      await expect400(body(type, undefined));
      await expect400(body(type, null));
      await expect400(body(type, "bad id!"));
      await expect400(body(type, "a".repeat(65)));
    }
    expect(await prisma.report.count()).toBe(0);
  });
});

// ---------------------------------------------------------------------------
describe("POST /reports — PII, 404, 403, 409, 401 ve kontrol sırası", () => {
  it("description'da telefon / e-posta / TCKN → 422 PII_DETECTED; kayıt yazılmaz", async () => {
    const piiTexts = [
      "Bu ilanı veren kişiye 0532 123 45 67 numarasından ulaşılıyor.",
      "Sahibi ahmet.yilmaz@ogrenci.bilecik.edu.tr adresini paylaşmış.",
      "İlanda öğrenci numarası 12345678901 açıkça yazıyor burada.",
    ];
    for (const description of piiTexts) {
      for (const payload of [body("NEED", "aksam-servisi", { description }), body("APP", undefined, { description })]) {
        const res = await post(TOKEN_B, payload);
        expect(res.status, description).toBe(422);
        expect(res.body.error.code).toBe("PII_DETECTED");
        expect(res.body.error.message).toBe(PII_MESSAGE);
        expect(JSON.stringify(res.body)).not.toContain("12345678901");
      }
    }
    expect(await prisma.report.count()).toBe(0);
  });

  it("içerik yoksa 404 NEED_NOT_FOUND / CLUB_NOT_FOUND / EVENT_NOT_FOUND", async () => {
    for (const type of CONTENT_TYPES) {
      const res = await post(TOKEN_B, body(type, "olmayan-icerik"));
      expect(res.status).toBe(404);
      expect(res.body.error.code).toBe(NOT_FOUND_OF[type]);
    }
    expect(await prisma.report.count()).toBe(0);
  });

  it("kendi içeriği → 403 CANNOT_REPORT_OWN (etkinlik için kulüp sahibi)", async () => {
    const ids = await setupTargets();
    for (const type of CONTENT_TYPES) {
      const res = await post(TOKEN_A, body(type, ids[type]));
      expect(res.status, type).toBe(403);
      expect(res.body.error.code).toBe("CANNOT_REPORT_OWN");
      expect(res.body.error.message).toBe(CANNOT_REPORT_OWN_MESSAGE);
    }
    expect(await prisma.report.count()).toBe(0);
  });

  it("aynı kişi aynı içerik için açık bildirim varken → 409 ALREADY_REPORTED (mesaj birebir)", async () => {
    const ids = await setupTargets();
    for (const type of CONTENT_TYPES) {
      await postOk(TOKEN_B, body(type, ids[type]));
      const res = await post(TOKEN_B, body(type, ids[type], { reason: "MISLEADING", description: "Farklı bir açıklama metni burada." }));
      expect(res.status, type).toBe(409);
      expect(res.body.error.code).toBe("ALREADY_REPORTED");
      expect(res.body.error.message).toBe(ALREADY_REPORTED_MESSAGE);
      // Başka bir istemci aynı içeriği bildirebilir.
      await postOk(TOKEN_C, body(type, ids[type]));
      expect(await prisma.report.count({ where: { targetType: type, targetId: ids[type] } })).toBe(2);
    }
  });

  it("aynı id farklı türde: 409 yalnızca aynı (targetType, targetId) için", async () => {
    await postOk(TOKEN_B, body("NEED", "aksam-servisi"));
    await postOk(TOKEN_B, body("NEED", "sokak-lambalari"));
    await postOk(TOKEN_B, body("CLUB", "akut"));
  });

  it("eşzamanlı aynı bildirimler tek OPEN kayıt bırakır (diğerleri 409)", async () => {
    const results = await Promise.all(
      Array.from({ length: 5 }, () => post(TOKEN_B, body("NEED", "sokak-lambalari"))),
    );
    const statuses = results.map((r) => r.status).sort();
    expect(statuses.filter((s) => s === 201)).toHaveLength(1);
    expect(statuses.filter((s) => s === 409)).toHaveLength(4);
    expect(await prisma.report.count({ where: { targetId: "sokak-lambalari", status: "OPEN" } })).toBe(1);
  });

  it("RESOLVED olduktan sonra aynı kişi tekrar bildirebilir", async () => {
    const first = await postOk(TOKEN_B, body("NEED", "aksam-servisi"));
    expect((await post(TOKEN_B, body("NEED", "aksam-servisi"))).status).toBe(409);
    expect((await resolve(first.id)).status).toBe(204);
    const second = await postOk(TOKEN_B, body("NEED", "aksam-servisi"));
    expect(second.id).not.toBe(first.id);
    const rows = await prisma.report.findMany({ where: { targetId: "aksam-servisi", reporterHash: HASH_B } });
    expect(rows.map((r) => r.status).sort()).toEqual(["OPEN", "RESOLVED"]);
  });

  it("APP için 409 yoktur: aynı kişi tekrar tekrar bildirebilir", async () => {
    for (let i = 0; i < 3; i++) await postOk(TOKEN_B, body("APP", undefined));
    expect(await prisma.report.count({ where: { targetType: "APP" } })).toBe(3);
  });

  it("token yok / geçersiz token → 401 CLIENT_TOKEN_REQUIRED", async () => {
    for (const token of [undefined, "kisa"]) {
      const res = await post(token, body("NEED", "aksam-servisi"));
      expect(res.status).toBe(401);
      expect(res.body.error.code).toBe("CLIENT_TOKEN_REQUIRED");
    }
    expect(await prisma.report.count()).toBe(0);
  });

  it("kontrol sırası: 401 → 400 → 422 → 404 → 403 → 409", async () => {
    const ids = await setupTargets();
    // 401 > 400
    expect((await post(undefined, { targetType: "BAD" })).status).toBe(401);
    // 400 > 422 (kısa ve PII içeren açıklama)
    expect((await post(TOKEN_B, body("NEED", "aksam-servisi", { description: "a@b.co" }))).status).toBe(400);
    // 400 > 404 (geçersiz sebep + olmayan içerik)
    expect((await post(TOKEN_B, body("NEED", "olmayan-icerik", { reason: "BUG" }))).status).toBe(400);
    // 422 > 404
    const pii = await post(TOKEN_B, body("NEED", "olmayan-icerik", { description: "Bana 05321234567 numarasından yazın." }));
    expect(pii.status).toBe(422);
    // 422 > 403
    const piiOwn = await post(TOKEN_A, body("NEED", ids.NEED, { description: "Bana 05321234567 numarasından yazın." }));
    expect(piiOwn.status).toBe(422);
  });

  it("v1 uçları kaldırıldı (POST /needs/:id/report)", async () => {
    const res = await request(app())
      .post(`${API}/needs/aksam-servisi/report`)
      .set("X-Client-Token", TOKEN_B)
      .send({ reason: "SPAM" });
    expect(res.status).toBe(404);
    expect(await prisma.report.count()).toBe(0);
  });
});

// ---------------------------------------------------------------------------
describe("GET /admin/reports", () => {
  it("yalnız OPEN, createdAtMillis DESC; ReportDto alan kümesi birebir", async () => {
    const ids = await setupTargets();
    const r1 = await postOk(TOKEN_B, body("NEED", ids.NEED));
    const r2 = await postOk(TOKEN_B, body("CLUB", ids.CLUB));
    const r3 = await postOk(TOKEN_C, body("EVENT", ids.EVENT));
    const r4 = await postOk(TOKEN_C, body("APP", undefined));
    expect((await resolve(r2.id)).status).toBe(204);

    const items = await adminList();
    expect(items.map((i) => i["id"])).toEqual([r4.id, r3.id, r1.id]);
    const millis = items.map((i) => i["createdAtMillis"] as number);
    expect([...millis].sort((a, b) => b - a)).toEqual(millis);
    for (const item of items) {
      expect(Object.keys(item).sort()).toEqual(REPORT_DTO_KEYS);
      expect(typeof item["id"]).toBe("string");
      expect(Number.isInteger(item["createdAtMillis"])).toBe(true);
      expect(Number.isInteger(item["reporterReportCount"])).toBe(true);
      expect(Number.isInteger(item["authorReportedCount"])).toBe(true);
    }
    expectNoSecrets(items);
  });

  it("DTO içeriği: targetTitle, reason, description, kodlar", async () => {
    const ids = await setupTargets();
    const n = await postOk(TOKEN_B, body("NEED", ids.NEED, { reason: "MISLEADING", description: "Yanıltıcı bilgi içeriyor bence." }));
    const c = await postOk(TOKEN_B, body("CLUB", ids.CLUB, { reason: "INAPPROPRIATE" }));
    const e = await postOk(TOKEN_B, body("EVENT", ids.EVENT, { reason: "OTHER" }));
    const a = await postOk(TOKEN_B, body("APP", undefined, { reason: "BUG", description: "Uygulama ana sayfada çöküyor." }));

    const byId = new Map((await adminList()).map((i) => [i["id"] as string, i]));
    const reporterCode = pseudonymCode(HASH_B);
    const authorCode = pseudonymCode(HASH_A);

    expect(byId.get(n.id)).toMatchObject({
      targetType: "NEED",
      targetId: ids.NEED,
      targetTitle: ids.needTitle,
      reason: "MISLEADING",
      description: "Yanıltıcı bilgi içeriyor bence.",
      reporterCode,
      authorCode,
      createdAtMillis: n.createdAtMillis,
    });
    expect(byId.get(c.id)).toMatchObject({ targetType: "CLUB", targetId: ids.CLUB, targetTitle: ids.clubName, reason: "INAPPROPRIATE", authorCode });
    expect(byId.get(e.id)).toMatchObject({ targetType: "EVENT", targetId: ids.EVENT, targetTitle: ids.eventTitle, reason: "OTHER", authorCode });
    expect(byId.get(a.id)).toMatchObject({
      targetType: "APP",
      targetId: null,
      targetTitle: null,
      reason: "BUG",
      description: "Uygulama ana sayfada çöküyor.",
      reporterCode,
      authorCode: null,
      authorReportedCount: 0,
    });
  });

  it("reporterCode / authorCode formülü: pseudonymCode ile ve bağımsız hesapla eşleşir", async () => {
    const ids = await setupTargets();
    await postOk(TOKEN_B, body("NEED", ids.NEED));
    await postOk(TOKEN_C, body("CLUB", ids.CLUB));
    for (const item of await adminList()) {
      expect(item["reporterCode"]).toMatch(/^#[A-Z2-7]{6}$/);
      expect(item["authorCode"]).toMatch(/^#[A-Z2-7]{6}$/);
      expect(item["authorCode"]).toBe(expectedPseudonym(HASH_A));
      expect(item["authorCode"]).toBe(pseudonymCode(HASH_A));
    }
    const codes = new Map((await adminList()).map((i) => [i["targetType"], i["reporterCode"]]));
    expect(codes.get("NEED")).toBe(expectedPseudonym(HASH_B));
    expect(codes.get("CLUB")).toBe(expectedPseudonym(HASH_C));
    expect(codes.get("NEED")).not.toBe(codes.get("CLUB"));
  });

  it("reporterReportCount ve authorReportedCount tüm durumları sayar", async () => {
    const ids = await setupTargets();
    // B: 3 bildirim (biri çözülecek) + 1 APP = 4
    const b1 = await postOk(TOKEN_B, body("NEED", ids.NEED));
    await postOk(TOKEN_B, body("CLUB", ids.CLUB));
    await postOk(TOKEN_B, body("EVENT", ids.EVENT));
    await postOk(TOKEN_B, body("APP", undefined));
    // C: A'nın içeriğine 1 bildirim (çözülecek) + resmi kulübe 1 bildirim
    const c1 = await postOk(TOKEN_C, body("NEED", ids.NEED));
    await postOk(TOKEN_C, body("CLUB", "akut"));
    expect((await resolve(b1.id)).status).toBe(204);
    expect((await resolve(c1.id)).status).toBe(204);

    const items = await adminList();
    expect(items).toHaveLength(4);
    for (const item of items) {
      if (item["reporterCode"] === pseudonymCode(HASH_B)) {
        expect(item["reporterReportCount"]).toBe(4);
      } else {
        expect(item["reporterCode"]).toBe(pseudonymCode(HASH_C));
        expect(item["reporterReportCount"]).toBe(2);
      }
      if (item["authorCode"] === pseudonymCode(HASH_A)) {
        // A hakkında: b1(RESOLVED), CLUB, EVENT, c1(RESOLVED) = 4
        expect(item["authorReportedCount"]).toBe(4);
      } else {
        expect(item["authorCode"]).toBeNull();
        expect(item["authorReportedCount"]).toBe(0);
      }
    }
  });

  it("resmi (sahipsiz) kulüp ve APP: authorCode null, authorReportedCount 0", async () => {
    await postOk(TOKEN_B, body("CLUB", "akut"));
    await postOk(TOKEN_C, body("CLUB", "akut"));
    await postOk(TOKEN_B, body("APP", undefined));
    const items = await adminList();
    expect(items).toHaveLength(3);
    for (const item of items) {
      expect(item["authorCode"]).toBeNull();
      expect(item["authorReportedCount"]).toBe(0);
    }
    const club = items.find((i) => i["targetType"] === "CLUB")!;
    const seedClub = await prisma.club.findUnique({ where: { id: "akut" } });
    expect(club["targetTitle"]).toBe(seedClub!.name);
  });

  it("sahip içeriğini silince bildirim açık kalır ve targetTitle null olur", async () => {
    const ids = await setupTargets();
    const e = await postOk(TOKEN_B, body("EVENT", ids.EVENT));
    const del = await request(app()).delete(`${API}/events/${ids.EVENT}`).set("X-Client-Token", TOKEN_A);
    expect(del.status).toBe(204);
    const item = (await adminList()).find((i) => i["id"] === e.id);
    expect(item).toBeDefined();
    expect(item!["targetTitle"]).toBeNull();
    expect(item!["targetId"]).toBe(ids.EVENT);
    expect(item!["authorCode"]).toBe(pseudonymCode(HASH_A));
  });

  it("bildirim yokken boş liste; anahtar yok / yanlış → 401 ADMIN_AUTH_REQUIRED", async () => {
    expect(await adminList()).toEqual([]);
    await postOk(TOKEN_B, body("NEED", "aksam-servisi"));
    const noKey = await request(app()).get(`${ADMIN}/reports`);
    expect(noKey.status).toBe(401);
    expect(noKey.body.error.code).toBe("ADMIN_AUTH_REQUIRED");
    const wrong = await request(app()).get(`${ADMIN}/reports`).set("X-Admin-Key", "yanlis-anahtar");
    expect(wrong.status).toBe(401);
    expect(JSON.stringify(wrong.body)).not.toContain("aksam-servisi");
  });
});

// ---------------------------------------------------------------------------
describe("PATCH /admin/reports/:id/resolve", () => {
  it("204 boş gövde; status RESOLVED, resolvedAtMillis dolu; idempotent", async () => {
    const r = await postOk(TOKEN_B, body("NEED", "aksam-servisi"));
    const before = Date.now();
    const res = await resolve(r.id);
    expect(res.status).toBe(204);
    expect(res.text).toBe("");
    const row = await prisma.report.findUnique({ where: { id: r.id } });
    expect(row!.status).toBe("RESOLVED");
    expect(row!.resolvedAtMillis).not.toBeNull();
    expect(Number(row!.resolvedAtMillis)).toBeGreaterThanOrEqual(before);

    const again = await resolve(r.id);
    expect(again.status).toBe(204);
    expect(await statusOf(r.id)).toBe("RESOLVED");
    expect(await adminList()).toEqual([]);
    expect(await prisma.report.count()).toBe(1);
  });

  it("olmayan bildirim → 404 REPORT_NOT_FOUND (Türkçe mesaj)", async () => {
    const res = await resolve("00000000-0000-4000-8000-000000000000");
    expect(res.status).toBe(404);
    expect(res.body.error.code).toBe("REPORT_NOT_FOUND");
    expect(res.body.error.message).toBe(REPORT_NOT_FOUND_MESSAGE);
  });

  it("anahtar yok → 401; durum değişmez", async () => {
    const r = await postOk(TOKEN_B, body("NEED", "aksam-servisi"));
    const res = await resolve(r.id, null);
    expect(res.status).toBe(401);
    expect(res.body.error.code).toBe("ADMIN_AUTH_REQUIRED");
    expect(await statusOf(r.id)).toBe("OPEN");
  });
});

// ---------------------------------------------------------------------------
describe("Admin silmeleri bildirimleri RESOLVED yapar (silmez); sahip silmesi dokunmaz", () => {
  it("admin ihtiyacı silince yalnız o ihtiyacın OPEN bildirimleri RESOLVED olur", async () => {
    const a = await postOk(TOKEN_B, body("NEED", "kutuphane-24-saat"));
    const b = await postOk(TOKEN_C, body("NEED", "kutuphane-24-saat"));
    const other = await postOk(TOKEN_B, body("NEED", "aksam-servisi"));
    const del = await request(app()).delete(`${ADMIN}/needs/kutuphane-24-saat`).set("X-Admin-Key", ADMIN_KEY);
    expect(del.status).toBe(204);
    expect(await statusOf(a.id)).toBe("RESOLVED");
    expect(await statusOf(b.id)).toBe("RESOLVED");
    expect(await statusOf(other.id)).toBe("OPEN");
    expect(await prisma.report.count()).toBe(3);
    const row = await prisma.report.findUnique({ where: { id: a.id } });
    expect(row!.resolvedAtMillis).not.toBeNull();
    expect((await adminList()).map((i) => i["id"])).toEqual([other.id]);
  });

  it("admin etkinliği silince EVENT bildirimleri RESOLVED; kulüp bildirimi açık kalır", async () => {
    const ids = await setupTargets();
    const e = await postOk(TOKEN_B, body("EVENT", ids.EVENT));
    const c = await postOk(TOKEN_B, body("CLUB", ids.CLUB));
    const del = await request(app()).delete(`${ADMIN}/events/${ids.EVENT}`).set("X-Admin-Key", ADMIN_KEY);
    expect(del.status).toBe(204);
    expect(await statusOf(e.id)).toBe("RESOLVED");
    expect(await statusOf(c.id)).toBe("OPEN");
  });

  it("admin kulübü silince kulübün ve etkinliklerinin bildirimleri RESOLVED; başka kulüp etkilenmez", async () => {
    const ids = await setupTargets();
    const ev2 = await createEventAs(TOKEN_A, ids.CLUB, { title: "İkinci Etkinlik" });
    const otherClub = await createClubAs(TOKEN_B, { name: "Başka Kulüp" });
    const otherEvent = await createEventAs(TOKEN_B, otherClub.id);

    const c = await postOk(TOKEN_B, body("CLUB", ids.CLUB));
    const e1 = await postOk(TOKEN_B, body("EVENT", ids.EVENT));
    const e2 = await postOk(TOKEN_C, body("EVENT", ev2.id));
    const n = await postOk(TOKEN_B, body("NEED", ids.NEED));
    const oc = await postOk(TOKEN_A, body("CLUB", otherClub.id));
    const oe = await postOk(TOKEN_A, body("EVENT", otherEvent.id));

    const del = await request(app()).delete(`${ADMIN}/clubs/${ids.CLUB}`).set("X-Admin-Key", ADMIN_KEY);
    expect(del.status).toBe(204);
    for (const r of [c, e1, e2]) expect(await statusOf(r.id)).toBe("RESOLVED");
    for (const r of [n, oc, oe]) expect(await statusOf(r.id)).toBe("OPEN");
    expect(await prisma.report.count()).toBe(6);
  });

  it("admin silmesinden sonra geçmiş korunur: authorReportedCount ve reporterReportCount çözülenleri de sayar", async () => {
    const ids = await setupTargets();
    await postOk(TOKEN_B, body("EVENT", ids.EVENT));
    await postOk(TOKEN_B, body("CLUB", ids.CLUB));
    expect((await request(app()).delete(`${ADMIN}/clubs/${ids.CLUB}`).set("X-Admin-Key", ADMIN_KEY)).status).toBe(204);
    const n = await postOk(TOKEN_B, body("NEED", ids.NEED));
    const items = await adminList();
    expect(items.map((i) => i["id"])).toEqual([n.id]);
    expect(items[0]!["authorReportedCount"]).toBe(3);
    expect(items[0]!["reporterReportCount"]).toBe(3);
  });

  it("sahip kulübünü silince kulüp ve etkinlik bildirimleri OPEN kalır, silinmez", async () => {
    const ids = await setupTargets();
    const c = await postOk(TOKEN_B, body("CLUB", ids.CLUB));
    const e = await postOk(TOKEN_C, body("EVENT", ids.EVENT));
    const del = await request(app()).delete(`${API}/clubs/${ids.CLUB}`).set("X-Client-Token", TOKEN_A);
    expect(del.status).toBe(204);
    expect(await statusOf(c.id)).toBe("OPEN");
    expect(await statusOf(e.id)).toBe("OPEN");
    const items = await adminList();
    expect(items.map((i) => i["id"]).sort()).toEqual([c.id, e.id].sort());
    for (const item of items) expect(item["targetTitle"]).toBeNull();
  });

  it("silinen içeriğe yeni bildirim 404 döner", async () => {
    const ids = await setupTargets();
    await request(app()).delete(`${API}/events/${ids.EVENT}`).set("X-Client-Token", TOKEN_A);
    const res = await post(TOKEN_B, body("EVENT", ids.EVENT));
    expect(res.status).toBe(404);
    expect(res.body.error.code).toBe("EVENT_NOT_FOUND");
  });
});
