/**
 * "Bildir" (içerik şikâyeti) senaryoları:
 * - POST /needs|clubs|events/:id/report → 204 (ilk ve tekrar), idempotent (tek kayıt, sebep güncellenir)
 * - 401 / 400 / 404 hataları, reason dışı alanların (ör. `note`) saklanmaması
 * - Öğrenci yanıtlarında bildirim bilgisinin görünmemesi
 * - GET /admin/reports sıralama/sayım/reasons/title, yetim bildirimlerin listelenmemesi, 401
 * - DELETE /admin/reports/:targetType/:targetId → 204 (idempotent), geçersiz tür 400
 * - İçerik silinince (sahip / admin; kulüp → etkinlik cascade) bildirimlerin silinmesi
 * - DB'de clientHash = HMAC (ham token yok)
 */
import request from "supertest";
import { describe, expect, it } from "vitest";
import { prisma } from "../src/db/prisma";
import { hashClientToken } from "../src/utils/crypto";
import { ADMIN_KEY, TOKEN_A, TOKEN_B, app, createClubAs, createEventAs, createNeed } from "./helpers";

const API = "/api/v1";
const ADMIN = `${API}/admin`;
const TOKEN_C = "test-client-token-cccccccccccccccc";

type Json = Record<string, unknown>;
type TargetType = "NEED" | "CLUB" | "EVENT";

const PATH_OF: Record<TargetType, string> = { NEED: "needs", CLUB: "clubs", EVENT: "events" };
const NOT_FOUND_OF: Record<TargetType, string> = {
  NEED: "NEED_NOT_FOUND",
  CLUB: "CLUB_NOT_FOUND",
  EVENT: "EVENT_NOT_FOUND",
};

function report(type: TargetType, id: string, token: string | undefined, body: Json = { reason: "SPAM" }) {
  const req = request(app()).post(`${API}/${PATH_OF[type]}/${id}/report`);
  return token ? req.set("X-Client-Token", token).send(body) : req.send(body);
}

async function reportOk(type: TargetType, id: string, token: string, reason = "SPAM"): Promise<void> {
  const res = await report(type, id, token, { reason });
  expect(res.status, JSON.stringify(res.body)).toBe(204);
}

async function adminList(): Promise<Json[]> {
  const res = await request(app()).get(`${ADMIN}/reports`).set("X-Admin-Key", ADMIN_KEY);
  expect(res.status).toBe(200);
  expect(Array.isArray(res.body.items)).toBe(true);
  return res.body.items as Json[];
}

function countRows(type: TargetType, id: string): Promise<number> {
  return prisma.report.count({ where: { targetType: type, targetId: id } });
}

const tick = (): Promise<void> => new Promise((r) => setTimeout(r, 15));

/** Bir kulüp + etkinlik + ihtiyaç kurar (hepsi TOKEN_A'ya ait). */
async function setupTargets(): Promise<Record<TargetType, string>> {
  const club = await createClubAs(TOKEN_A);
  const event = await createEventAs(TOKEN_A, club.id);
  const need = await createNeed(TOKEN_A);
  return { NEED: need.id, CLUB: club.id, EVENT: event.id };
}

describe("POST /:type/:id/report (öğrenci)", () => {
  it("3 hedef türü için ilk bildirim 204 ve boş gövde döner; DB'ye tek kayıt yazılır", async () => {
    const ids = await setupTargets();
    for (const type of ["NEED", "CLUB", "EVENT"] as const) {
      const res = await report(type, ids[type], TOKEN_B, { reason: "OFFENSIVE" });
      expect(res.status, `${type}: ${JSON.stringify(res.body)}`).toBe(204);
      expect(res.text).toBe("");
      const rows = await prisma.report.findMany({ where: { targetType: type, targetId: ids[type] } });
      expect(rows).toHaveLength(1);
      expect(rows[0]!.reason).toBe("OFFENSIVE");
      expect(typeof rows[0]!.createdAtMillis).toBe("bigint");
    }
  });

  it("seed içerikleri (ihtiyaç ve kulüp) bildirilebilir", async () => {
    await reportOk("NEED", "kutuphane-24-saat", TOKEN_A);
    await reportOk("CLUB", "akut", TOKEN_A);
    expect(await countRows("NEED", "kutuphane-24-saat")).toBe(1);
    expect(await countRows("CLUB", "akut")).toBe(1);
  });

  it("tüm 5 sebep kabul edilir", async () => {
    const tokens = Array.from({ length: 5 }, (_, i) => `reason-client-token-${i}-xxxxxxxx`);
    const reasons = ["SPAM", "OFFENSIVE", "PERSONAL_INFO", "MISLEADING", "OTHER"];
    for (let i = 0; i < reasons.length; i++) {
      await reportOk("NEED", "aksam-servisi", tokens[i]!, reasons[i]);
    }
    expect(await countRows("NEED", "aksam-servisi")).toBe(5);
  });

  it("tekrar bildirim idempotent: yine 204, tek kayıt kalır, sebep güncellenir", async () => {
    const ids = await setupTargets();
    for (const type of ["NEED", "CLUB", "EVENT"] as const) {
      await reportOk(type, ids[type], TOKEN_B, "SPAM");
      await reportOk(type, ids[type], TOKEN_B, "MISLEADING");
      await reportOk(type, ids[type], TOKEN_B, "MISLEADING");
      const rows = await prisma.report.findMany({ where: { targetType: type, targetId: ids[type] } });
      expect(rows).toHaveLength(1);
      expect(rows[0]!.reason).toBe("MISLEADING");
    }
  });

  it("kendi içeriğini bildirmek serbesttir", async () => {
    const ids = await setupTargets();
    for (const type of ["NEED", "CLUB", "EVENT"] as const) {
      await reportOk(type, ids[type], TOKEN_A);
    }
  });

  it("eşzamanlı aynı istemci bildirimleri tek kayıt bırakır", async () => {
    const results = await Promise.all(
      Array.from({ length: 5 }, () => report("NEED", "sokak-lambalari", TOKEN_B, { reason: "SPAM" })),
    );
    for (const r of results) expect(r.status).toBe(204);
    expect(await countRows("NEED", "sokak-lambalari")).toBe(1);
  });

  it("token yoksa 401 CLIENT_TOKEN_REQUIRED; kayıt yazılmaz", async () => {
    const ids = await setupTargets();
    for (const type of ["NEED", "CLUB", "EVENT"] as const) {
      const res = await report(type, ids[type], undefined);
      expect(res.status).toBe(401);
      expect(res.body.error.code).toBe("CLIENT_TOKEN_REQUIRED");
      expect(await countRows(type, ids[type])).toBe(0);
    }
  });

  it("geçersiz / eksik / küçük harfli reason → 400 VALIDATION_ERROR", async () => {
    const ids = await setupTargets();
    const bodies: Json[] = [{}, { reason: "spam" }, { reason: "HATE" }, { reason: "" }, { reason: 1 }, { reason: null }];
    for (const type of ["NEED", "CLUB", "EVENT"] as const) {
      for (const body of bodies) {
        const res = await report(type, ids[type], TOKEN_B, body);
        expect(res.status, `${type} ${JSON.stringify(body)}`).toBe(400);
        expect(res.body.error.code).toBe("VALIDATION_ERROR");
      }
      expect(await countRows(type, ids[type])).toBe(0);
    }
  });

  it("geçersiz kimlik biçimi → 400 VALIDATION_ERROR", async () => {
    const res = await report("NEED", "bad id!", TOKEN_B);
    expect(res.status).toBe(400);
    expect(res.body.error.code).toBe("VALIDATION_ERROR");
  });

  it("hedef yoksa 404 (NEED_NOT_FOUND / CLUB_NOT_FOUND / EVENT_NOT_FOUND); kayıt yazılmaz", async () => {
    for (const type of ["NEED", "CLUB", "EVENT"] as const) {
      const res = await report(type, "olmayan-icerik", TOKEN_B);
      expect(res.status).toBe(404);
      expect(res.body.error.code).toBe(NOT_FOUND_OF[type]);
    }
    expect(await prisma.report.count()).toBe(0);
  });

  it("reason dışındaki alanlar (note, description, clientHash) saklanmaz ve yanıtta görünmez", async () => {
    const note = "Bu içeriği yazan kişi Ahmet Yılmaz 05321234567";
    const res = await report("NEED", "ev-arkadasi", TOKEN_B, {
      reason: "PERSONAL_INFO",
      note,
      description: note,
      clientHash: "sahte-hash",
      targetType: "CLUB",
    });
    expect([204, 400]).toContain(res.status);
    if (res.status === 204) {
      const rows = await prisma.report.findMany({ where: { targetId: "ev-arkadasi" } });
      expect(rows).toHaveLength(1);
      const row = rows[0]!;
      expect(row.targetType).toBe("NEED");
      expect(row.reason).toBe("PERSONAL_INFO");
      expect(row.clientHash).toBe(hashClientToken(TOKEN_B));
      expect(Object.keys(row).sort()).toEqual(
        ["clientHash", "createdAtMillis", "id", "reason", "targetId", "targetType"].sort(),
      );
      const dump = JSON.stringify(row, (_k, v: unknown) => (typeof v === "bigint" ? v.toString() : v));
      expect(dump).not.toContain("Ahmet");
      expect(dump).not.toContain("05321234567");
    } else {
      expect(await prisma.report.count()).toBe(0);
    }
  });
});

describe("Zero-PII: DB'de yalnızca HMAC clientHash", () => {
  it("clientHash = HMAC-SHA256(SERVER_PEPPER, token); ham token hiçbir sütunda yok", async () => {
    const ids = await setupTargets();
    await reportOk("NEED", ids.NEED, TOKEN_B);
    await reportOk("CLUB", ids.CLUB, TOKEN_C);
    const rows = await prisma.report.findMany();
    expect(rows).toHaveLength(2);
    const byTarget = new Map(rows.map((r) => [r.targetType, r]));
    expect(byTarget.get("NEED")!.clientHash).toBe(hashClientToken(TOKEN_B));
    expect(byTarget.get("CLUB")!.clientHash).toBe(hashClientToken(TOKEN_C));
    for (const r of rows) {
      expect(r.clientHash).toMatch(/^[0-9a-f]{64}$/);
      const dump = JSON.stringify(r, (_k, v: unknown) => (typeof v === "bigint" ? v.toString() : v));
      expect(dump).not.toContain(TOKEN_B);
      expect(dump).not.toContain(TOKEN_C);
    }
  });
});

describe("Öğrenci yanıtlarında bildirim bilgisi yok", () => {
  it("liste/detay yanıtları report/reason/reportCount alanı taşımaz ve bildirim öncesiyle aynıdır", async () => {
    const ids = await setupTargets();
    const urls = [
      `${API}/needs`,
      `${API}/needs/${ids.NEED}`,
      `${API}/clubs`,
      `${API}/clubs/${ids.CLUB}`,
      `${API}/events`,
      `${API}/events/${ids.EVENT}`,
    ];
    const fetchAll = (token: string) =>
      Promise.all(urls.map((u) => request(app()).get(u).set("X-Client-Token", token)));

    const beforeA = await fetchAll(TOKEN_A);
    const beforeB = await fetchAll(TOKEN_B);

    for (const type of ["NEED", "CLUB", "EVENT"] as const) {
      await reportOk(type, ids[type], TOKEN_B, "OFFENSIVE");
      await reportOk(type, ids[type], TOKEN_C, "SPAM");
    }

    const afterA = await fetchAll(TOKEN_A);
    const afterB = await fetchAll(TOKEN_B);
    for (let i = 0; i < urls.length; i++) {
      for (const [before, after] of [
        [beforeA[i]!, afterA[i]!],
        [beforeB[i]!, afterB[i]!],
      ] as const) {
        expect(after.status, urls[i]).toBe(200);
        expect(after.body, urls[i]).toEqual(before.body);
        const text = JSON.stringify(after.body).toLowerCase();
        expect(text).not.toContain("report");
        expect(text).not.toContain("reason");
        expect(text).not.toContain("offensive");
        expect(text).not.toContain("clienthash");
      }
    }
  });
});

describe("GET /admin/reports", () => {
  it("anahtar yok/yanlış → 401 ADMIN_AUTH_REQUIRED", async () => {
    const none = await request(app()).get(`${ADMIN}/reports`);
    expect(none.status).toBe(401);
    expect(none.body.error.code).toBe("ADMIN_AUTH_REQUIRED");
    const wrong = await request(app()).get(`${ADMIN}/reports`).set("X-Admin-Key", "x".repeat(48));
    expect(wrong.status).toBe(401);
    expect(wrong.body.error.code).toBe("ADMIN_AUTH_REQUIRED");
  });

  it("bildirim yoksa boş liste döner", async () => {
    expect(await adminList()).toEqual([]);
  });

  it("reportCount DESC, eşitlikte lastReportedAtMillis DESC; reasons sayımı ve title doğru", async () => {
    const ids = await setupTargets();
    const clubName = (await request(app()).get(`${API}/clubs/${ids.CLUB}`)).body.name as string;
    const needTitle = (await request(app()).get(`${API}/needs/${ids.NEED}`)).body.title as string;
    const eventTitle = (await request(app()).get(`${API}/events/${ids.EVENT}`)).body.title as string;

    // NEED: 3 bildirim (SPAM x2, OFFENSIVE x1)
    await reportOk("NEED", ids.NEED, TOKEN_A, "SPAM");
    await reportOk("NEED", ids.NEED, TOKEN_B, "SPAM");
    await reportOk("NEED", ids.NEED, TOKEN_C, "OFFENSIVE");
    await tick();
    // CLUB: 2 bildirim (önce)
    await reportOk("CLUB", ids.CLUB, TOKEN_A, "MISLEADING");
    await reportOk("CLUB", ids.CLUB, TOKEN_B, "OTHER");
    await tick();
    // EVENT: 2 bildirim (sonra → eşitlikte üstte)
    const beforeEvent = Date.now();
    await reportOk("EVENT", ids.EVENT, TOKEN_A, "PERSONAL_INFO");
    await tick();
    await reportOk("EVENT", ids.EVENT, TOKEN_B, "PERSONAL_INFO");
    const afterEvent = Date.now();
    await tick();
    // Seed kulübü: 1 bildirim
    await reportOk("CLUB", "akut", TOKEN_C, "SPAM");

    const items = await adminList();
    expect(items.map((i) => `${i["targetType"]}:${i["targetId"]}`)).toEqual([
      `NEED:${ids.NEED}`,
      `EVENT:${ids.EVENT}`,
      `CLUB:${ids.CLUB}`,
      "CLUB:akut",
    ]);

    const [need, event, club] = items as [Json, Json, Json, Json];
    expect(need).toMatchObject({
      targetType: "NEED",
      targetId: ids.NEED,
      title: needTitle,
      reportCount: 3,
      reasons: { SPAM: 2, OFFENSIVE: 1 },
    });
    expect(event).toMatchObject({
      targetType: "EVENT",
      title: eventTitle,
      reportCount: 2,
      reasons: { PERSONAL_INFO: 2 },
    });
    expect(club).toMatchObject({
      targetType: "CLUB",
      title: clubName,
      reportCount: 2,
      reasons: { MISLEADING: 1, OTHER: 1 },
    });

    for (const item of items) {
      expect(Object.keys(item).sort()).toEqual(
        ["lastReportedAtMillis", "reasons", "reportCount", "targetId", "targetType", "title"].sort(),
      );
      expect(typeof item["lastReportedAtMillis"]).toBe("number");
      expect(Number.isInteger(item["lastReportedAtMillis"])).toBe(true);
      const reasons = item["reasons"] as Record<string, number>;
      const sum = Object.values(reasons).reduce((a, b) => a + b, 0);
      expect(sum).toBe(item["reportCount"]);
      // Sayısı 0 olan sebep anahtarları varsa 0 olmalı; olmayan sebep yer almamalı
      for (const key of Object.keys(reasons)) {
        expect(["SPAM", "OFFENSIVE", "PERSONAL_INFO", "MISLEADING", "OTHER"]).toContain(key);
      }
    }
    const lastEvent = event["lastReportedAtMillis"] as number;
    expect(lastEvent).toBeGreaterThanOrEqual(beforeEvent);
    expect(lastEvent).toBeLessThanOrEqual(afterEvent);
    expect(lastEvent).toBeGreaterThan(club["lastReportedAtMillis"] as number);

    // Yanıtta hash/token sızıntısı yok
    const text = JSON.stringify(items);
    expect(text).not.toContain("clientHash");
    expect(text).not.toContain("ownerHash");
    for (const t of [TOKEN_A, TOKEN_B, TOKEN_C]) {
      expect(text).not.toContain(t);
      expect(text).not.toContain(hashClientToken(t));
    }
  });

  it("tekrar bildirim sayıyı artırmaz, reasons güncel sebebi yansıtır", async () => {
    await reportOk("NEED", "vejetaryen-menu", TOKEN_B, "SPAM");
    await reportOk("NEED", "vejetaryen-menu", TOKEN_B, "OFFENSIVE");
    const items = await adminList();
    expect(items).toHaveLength(1);
    expect(items[0]).toMatchObject({ targetId: "vejetaryen-menu", reportCount: 1 });
    const reasons = items[0]!["reasons"] as Record<string, number>;
    expect(reasons["OFFENSIVE"]).toBe(1);
    expect(reasons["SPAM"] ?? 0).toBe(0);
  });

  it("hedefi artık olmayan (yetim) bildirimler listelenmez", async () => {
    await reportOk("NEED", "mama-istasyonu", TOKEN_B);
    // Hedef silme temizliğini atlayıp doğrudan yetim kayıt üret
    await prisma.report.create({
      data: {
        targetType: "EVENT",
        targetId: "silinmis-etkinlik",
        clientHash: hashClientToken(TOKEN_C),
        reason: "SPAM",
        createdAtMillis: BigInt(Date.now()),
      },
    });
    const items = await adminList();
    expect(items.map((i) => i["targetId"])).toEqual(["mama-istasyonu"]);
  });
});

describe("DELETE /admin/reports/:targetType/:targetId (reddet)", () => {
  it("204; o hedefin bildirimleri silinir, içerik kalır, diğer bildirimler korunur", async () => {
    const ids = await setupTargets();
    await reportOk("NEED", ids.NEED, TOKEN_B);
    await reportOk("NEED", ids.NEED, TOKEN_C);
    await reportOk("CLUB", ids.CLUB, TOKEN_B);

    const del = await request(app())
      .delete(`${ADMIN}/reports/NEED/${ids.NEED}`)
      .set("X-Admin-Key", ADMIN_KEY);
    expect(del.status).toBe(204);
    expect(del.text).toBe("");
    expect(await countRows("NEED", ids.NEED)).toBe(0);
    expect(await countRows("CLUB", ids.CLUB)).toBe(1);
    expect((await request(app()).get(`${API}/needs/${ids.NEED}`)).status).toBe(200);

    const items = await adminList();
    expect(items.map((i) => `${i["targetType"]}:${i["targetId"]}`)).toEqual([`CLUB:${ids.CLUB}`]);

    const delClub = await request(app())
      .delete(`${ADMIN}/reports/CLUB/${ids.CLUB}`)
      .set("X-Admin-Key", ADMIN_KEY);
    expect(delClub.status).toBe(204);
    expect(await adminList()).toEqual([]);
    expect((await request(app()).get(`${API}/clubs/${ids.CLUB}`)).status).toBe(200);
  });

  it("aynı id farklı türde ise yalnızca belirtilen tür silinir", async () => {
    // Aynı targetId'yi farklı türlerle doğrudan oluştur
    const now = BigInt(Date.now());
    await prisma.report.createMany({
      data: [
        { targetType: "NEED", targetId: "ortak-id", clientHash: hashClientToken(TOKEN_B), reason: "SPAM", createdAtMillis: now },
        { targetType: "EVENT", targetId: "ortak-id", clientHash: hashClientToken(TOKEN_B), reason: "SPAM", createdAtMillis: now },
      ],
    });
    const del = await request(app()).delete(`${ADMIN}/reports/EVENT/ortak-id`).set("X-Admin-Key", ADMIN_KEY);
    expect(del.status).toBe(204);
    expect(await countRows("NEED", "ortak-id")).toBe(1);
    expect(await countRows("EVENT", "ortak-id")).toBe(0);
  });

  it("hiç bildirim yoksa / hedef yoksa da 204 (idempotent)", async () => {
    const res = await request(app()).delete(`${ADMIN}/reports/NEED/kutuphane-24-saat`).set("X-Admin-Key", ADMIN_KEY);
    expect(res.status).toBe(204);
    const res2 = await request(app()).delete(`${ADMIN}/reports/CLUB/olmayan-kulup`).set("X-Admin-Key", ADMIN_KEY);
    expect(res2.status).toBe(204);
  });

  it("geçersiz targetType → 400 VALIDATION_ERROR", async () => {
    for (const type of ["need", "USER", "COMMENT"]) {
      const res = await request(app()).delete(`${ADMIN}/reports/${type}/kutuphane-24-saat`).set("X-Admin-Key", ADMIN_KEY);
      expect(res.status, type).toBe(400);
      expect(res.body.error.code).toBe("VALIDATION_ERROR");
    }
  });

  it("anahtar yok → 401; bildirimler silinmez", async () => {
    await reportOk("NEED", "kutuphane-24-saat", TOKEN_B);
    const res = await request(app()).delete(`${ADMIN}/reports/NEED/kutuphane-24-saat`);
    expect(res.status).toBe(401);
    expect(res.body.error.code).toBe("ADMIN_AUTH_REQUIRED");
    expect(await countRows("NEED", "kutuphane-24-saat")).toBe(1);
  });
});

describe("İçerik silinince bildirimleri de silinir", () => {
  it("sahip etkinliği silince EVENT bildirimleri silinir", async () => {
    const ids = await setupTargets();
    await reportOk("EVENT", ids.EVENT, TOKEN_B);
    await reportOk("CLUB", ids.CLUB, TOKEN_B);
    const del = await request(app()).delete(`${API}/events/${ids.EVENT}`).set("X-Client-Token", TOKEN_A);
    expect(del.status).toBe(204);
    expect(await countRows("EVENT", ids.EVENT)).toBe(0);
    expect(await countRows("CLUB", ids.CLUB)).toBe(1);
  });

  it("sahip kulübü silince CLUB ve etkinliklerinin EVENT bildirimleri silinir", async () => {
    const ids = await setupTargets();
    const ev2 = await createEventAs(TOKEN_A, ids.CLUB, { title: "İkinci Etkinlik" });
    const otherClub = await createClubAs(TOKEN_B, { name: "Başka Kulüp" });
    const otherEvent = await createEventAs(TOKEN_B, otherClub.id);
    await reportOk("CLUB", ids.CLUB, TOKEN_B);
    await reportOk("EVENT", ids.EVENT, TOKEN_B);
    await reportOk("EVENT", ev2.id, TOKEN_C);
    await reportOk("NEED", ids.NEED, TOKEN_B);
    await reportOk("CLUB", otherClub.id, TOKEN_A);
    await reportOk("EVENT", otherEvent.id, TOKEN_A);

    const del = await request(app()).delete(`${API}/clubs/${ids.CLUB}`).set("X-Client-Token", TOKEN_A);
    expect(del.status).toBe(204);
    expect(await countRows("CLUB", ids.CLUB)).toBe(0);
    expect(await countRows("EVENT", ids.EVENT)).toBe(0);
    expect(await countRows("EVENT", ev2.id)).toBe(0);
    expect(await countRows("NEED", ids.NEED)).toBe(1);
    expect(await countRows("CLUB", otherClub.id)).toBe(1);
    expect(await countRows("EVENT", otherEvent.id)).toBe(1);
  });

  it("admin ihtiyacı silince NEED bildirimleri silinir", async () => {
    await reportOk("NEED", "kutuphane-24-saat", TOKEN_B);
    await reportOk("NEED", "kutuphane-24-saat", TOKEN_C);
    await reportOk("NEED", "aksam-servisi", TOKEN_B);
    const del = await request(app()).delete(`${ADMIN}/needs/kutuphane-24-saat`).set("X-Admin-Key", ADMIN_KEY);
    expect(del.status).toBe(204);
    expect(await countRows("NEED", "kutuphane-24-saat")).toBe(0);
    expect(await countRows("NEED", "aksam-servisi")).toBe(1);
  });

  it("admin etkinliği silince EVENT bildirimleri silinir", async () => {
    const ids = await setupTargets();
    await reportOk("EVENT", ids.EVENT, TOKEN_B);
    const del = await request(app()).delete(`${ADMIN}/events/${ids.EVENT}`).set("X-Admin-Key", ADMIN_KEY);
    expect(del.status).toBe(204);
    expect(await countRows("EVENT", ids.EVENT)).toBe(0);
  });

  it("admin kulübü silince (seed dahil) CLUB ve etkinliklerinin EVENT bildirimleri silinir", async () => {
    const ids = await setupTargets();
    await reportOk("CLUB", ids.CLUB, TOKEN_B);
    await reportOk("EVENT", ids.EVENT, TOKEN_B);
    await reportOk("CLUB", "akut", TOKEN_B);

    const del = await request(app()).delete(`${ADMIN}/clubs/${ids.CLUB}`).set("X-Admin-Key", ADMIN_KEY);
    expect(del.status).toBe(204);
    expect(await countRows("CLUB", ids.CLUB)).toBe(0);
    expect(await countRows("EVENT", ids.EVENT)).toBe(0);
    expect(await countRows("CLUB", "akut")).toBe(1);

    const seedDel = await request(app()).delete(`${ADMIN}/clubs/akut`).set("X-Admin-Key", ADMIN_KEY);
    expect(seedDel.status).toBe(204);
    expect(await countRows("CLUB", "akut")).toBe(0);
    expect(await adminList()).toEqual([]);
  });

  it("silinen içeriğe yeniden bildirim 404 döner", async () => {
    const ids = await setupTargets();
    await request(app()).delete(`${API}/events/${ids.EVENT}`).set("X-Client-Token", TOKEN_A);
    const res = await report("EVENT", ids.EVENT, TOKEN_B);
    expect(res.status).toBe(404);
    expect(res.body.error.code).toBe("EVENT_NOT_FOUND");
  });
});
