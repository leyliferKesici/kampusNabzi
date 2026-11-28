/**
 * v2 senaryoları: seed kulüpleri (106), kulüp/etkinlik düzenleme-silme sahipliği,
 * düzenleme sonrası isVerified=false, cascade silme, GET /events?clubId, katılım toggle,
 * yönetici oturumu ve yönetici silme uçları, yanıtlarda ownerHash/clientHash sızmaması.
 */
import fs from "node:fs";
import path from "node:path";
import request from "supertest";
import { describe, expect, it } from "vitest";
import { SEED_CLUBS, seedDatabase } from "../prisma/seed";
import { prisma } from "../src/db/prisma";
import { hashClientToken } from "../src/utils/crypto";
import {
  ADMIN_KEY,
  TOKEN_A,
  TOKEN_B,
  app,
  createClubAs,
  createEventAs,
  createNeed,
  futureMillis,
  validClubDraft,
} from "./helpers";

const CLUBS = "/api/v1/clubs";
const EVENTS = "/api/v1/events";
const NEEDS = "/api/v1/needs";
const ADMIN = "/api/v1/admin";

interface SeedClubJson {
  id: string;
  name: string;
  description: string;
  category: string;
  foundedTerm: string;
}

const SEED_JSON: SeedClubJson[] = JSON.parse(
  fs.readFileSync(path.resolve(__dirname, "../prisma/data/kulupler.json"), "utf8"),
) as SeedClubJson[];

type Json = Record<string, unknown>;

const updatedDraft = {
  name: "BŞEÜ Yazılım ve Yapay Zeka",
  description: "Yapay zeka, makine öğrenmesi ve yazılım projeleri üzerine haftalık buluşmalar yapan kulüp.",
  category: "SCIENCE",
  memberCount: null,
  links: [{ type: "WHATSAPP", url: "https://whatsapp.com/channel/0029VaAbCdEf1234" }],
};

const eventUpdate = {
  title: "Compose İleri Seviye",
  description: "Jetpack Compose ile animasyon ve performans üzerine ileri seviye atölye.",
  location: "Teknopark Salon 2",
};

function expectNoHashLeak(body: unknown, ...tokens: string[]): void {
  const text = JSON.stringify(body);
  expect(text).not.toContain("ownerHash");
  expect(text).not.toContain("clientHash");
  for (const token of tokens) {
    expect(text).not.toContain(hashClientToken(token));
    expect(text).not.toContain(token);
  }
}

async function verifyClubAsAdmin(id: string): Promise<void> {
  const res = await request(app()).patch(`${ADMIN}/clubs/${id}/verify`).set("X-Admin-Key", ADMIN_KEY).send({});
  expect(res.status).toBe(200);
  expect(res.body.isVerified).toBe(true);
}

async function verifyEventAsAdmin(id: string): Promise<void> {
  const res = await request(app()).patch(`${ADMIN}/events/${id}/verify`).set("X-Admin-Key", ADMIN_KEY).send({});
  expect(res.status).toBe(200);
  expect(res.body.isVerified).toBe(true);
}

describe("Seed kulüpleri (prisma/data/kulupler.json → 106 kulüp)", () => {
  it("SEED_CLUBS ve kulupler.json 106 kayıt içerir", () => {
    expect(SEED_JSON).toHaveLength(106);
    expect(SEED_CLUBS).toHaveLength(106);
  });

  it("GET /clubs 106 seed kulübü döner: isVerified=true, isMine=false, memberCount=null, foundedTerm dolu", async () => {
    for (const token of [undefined, TOKEN_A]) {
      const req = request(app()).get(CLUBS);
      const res = token ? await req.set("X-Client-Token", token) : await req;
      expect(res.status).toBe(200);
      const items = res.body.items as Json[];
      expect(items).toHaveLength(106);
      expect(items.map((c) => c["id"]).sort()).toEqual(SEED_JSON.map((c) => c.id).sort());
      for (const club of items) {
        expect(club["isVerified"]).toBe(true);
        expect(club["isMine"]).toBe(false);
        expect(club["memberCount"]).toBeNull();
        expect(typeof club["foundedTerm"]).toBe("string");
        expect((club["foundedTerm"] as string).length).toBeGreaterThan(0);
        expect(Array.isArray(club["links"])).toBe(true);
      }
      expectNoHashLeak(res.body);
    }
  });

  it("GET /clubs/:id seed kulübünü dosyadaki değerlerle döner; 500+ karakterlik açıklama kırpılmaz", async () => {
    const akut = SEED_JSON.find((c) => c.id === "akut")!;
    const res = await request(app()).get(`${CLUBS}/akut`).set("X-Client-Token", TOKEN_A);
    expect(res.status).toBe(200);
    expect(res.body).toMatchObject({
      id: "akut",
      name: akut.name,
      description: akut.description,
      category: akut.category,
      foundedTerm: akut.foundedTerm,
      memberCount: null,
      isVerified: true,
      isMine: false,
    });

    const long = SEED_JSON.find((c) => c.description.length > 500);
    expect(long).toBeDefined();
    const longRes = await request(app()).get(`${CLUBS}/${long!.id}`);
    expect(longRes.status).toBe(200);
    expect(longRes.body.description).toBe(long!.description);
  });

  it("seed kulübünün veritabanında sahibi yok (ownerHash=null)", async () => {
    const row = await prisma.club.findUnique({ where: { id: "akut" } });
    expect(row).not.toBeNull();
    expect(row!.ownerHash).toBeNull();
    expect(row!.isVerified).toBe(true);
  });

  it("seed kulübünü hiçbir istemci düzenleyemez/silemez veya etkinlik ekleyemez (403)", async () => {
    const patch = await request(app())
      .patch(`${CLUBS}/akut`)
      .set("X-Client-Token", TOKEN_A)
      .send(validClubDraft);
    expect(patch.status).toBe(403);
    expect(patch.body.error.code).toBe("FORBIDDEN_NOT_OWNER");

    const del = await request(app()).delete(`${CLUBS}/akut`).set("X-Client-Token", TOKEN_A);
    expect(del.status).toBe(403);
    expect(del.body.error.code).toBe("FORBIDDEN_NOT_OWNER");

    const ev = await request(app()).post(EVENTS).set("X-Client-Token", TOKEN_A).send({
      clubId: "akut",
      title: "Deprem Tatbikatı",
      description: "Kampüs genelinde deprem tatbikatı ve ilk yardım eğitimi.",
      location: "Merkez Kampüs",
      startsAtMillis: futureMillis(24),
    });
    expect(ev.status).toBe(403);
    expect(ev.body.error.code).toBe("FORBIDDEN_NOT_OWNER");

    const after = await request(app()).get(`${CLUBS}/akut`);
    expect(after.status).toBe(200);
    expect(after.body.isVerified).toBe(true);
  });

  it("seedDatabase tekrar çalışınca idempotenttir ve kullanıcı kulüplerine dokunmaz", async () => {
    const mine = await createClubAs(TOKEN_A);
    await seedDatabase(prisma);
    expect(await prisma.club.count()).toBe(107);
    const res = await request(app()).get(`${CLUBS}/${mine.id}`).set("X-Client-Token", TOKEN_A);
    expect(res.status).toBe(200);
    expect(res.body).toMatchObject({ isMine: true, isVerified: false, name: validClubDraft.name });
  });

  it("?category filtresi seed kulüplerini de kapsar", async () => {
    const res = await request(app()).get(CLUBS).query({ category: "SPORTS" });
    expect(res.status).toBe(200);
    const items = res.body.items as Json[];
    const expected = SEED_JSON.filter((c) => c.category === "SPORTS").length;
    expect(items).toHaveLength(expected);
    expect(items.every((c) => c["category"] === "SPORTS")).toBe(true);
  });
});

describe("POST /clubs memberCount ve yanıt biçimi", () => {
  it("memberCount null veya gönderilmezse null döner (uydurma sayı yok)", async () => {
    const explicitNull = await createClubAs(TOKEN_A, { memberCount: null, name: "Satranç Kulübü" });
    expect(explicitNull["memberCount"]).toBeNull();

    const { memberCount: _omit, ...withoutCount } = validClubDraft;
    void _omit;
    const res = await request(app())
      .post(CLUBS)
      .set("X-Client-Token", TOKEN_A)
      .send({ ...withoutCount, name: "Fotoğrafçılık Kulübü" });
    expect(res.status).toBe(201);
    expect(res.body.memberCount).toBeNull();
    expect(res.body.foundedTerm).toBeNull();
    expectNoHashLeak(res.body, TOKEN_A);
  });

  it("kulüp yanıtı sözleşme alanlarını taşır, links [{type,url}]", async () => {
    const club = await createClubAs(TOKEN_A);
    for (const key of ["id", "name", "description", "category", "memberCount", "foundedTerm", "links", "isVerified", "isMine"]) {
      expect(club).toHaveProperty(key);
    }
    for (const link of club["links"] as Json[]) {
      expect(typeof link["type"]).toBe("string");
      expect(typeof link["url"]).toBe("string");
    }
  });
});

describe("PATCH/DELETE /api/v1/clubs/:id (sahiplik)", () => {
  it("sahip tam taslakla günceller: alanlar değişir, linkler komple değişir, isVerified=false olur", async () => {
    const club = await createClubAs(TOKEN_A);
    await verifyClubAsAdmin(club.id);

    const res = await request(app()).patch(`${CLUBS}/${club.id}`).set("X-Client-Token", TOKEN_A).send(updatedDraft);
    expect(res.status).toBe(200);
    expect(res.body).toMatchObject({
      id: club.id,
      name: updatedDraft.name,
      description: updatedDraft.description,
      category: "SCIENCE",
      memberCount: null,
      isVerified: false,
      isMine: true,
    });
    const links = res.body.links as Json[];
    expect(links).toHaveLength(1);
    expect(links[0]!["type"]).toBe("WHATSAPP");
    expect(String(links[0]!["url"])).toContain("whatsapp.com/channel/0029VaAbCdEf1234");
    expectNoHashLeak(res.body, TOKEN_A);

    expect(await prisma.clubLink.count({ where: { clubId: club.id } })).toBe(1);

    const pending = await request(app()).get(`${ADMIN}/pending`).set("X-Admin-Key", ADMIN_KEY);
    expect((pending.body.clubs as Json[]).map((c) => c["id"])).toContain(club.id);

    const detail = await request(app()).get(`${CLUBS}/${club.id}`).set("X-Client-Token", TOKEN_B);
    expect(detail.body).toMatchObject({ name: updatedDraft.name, isVerified: false, isMine: false });
  });

  it("sahip olmayan → 403, token yok → 401, olmayan kulüp → 404; kulüp değişmez", async () => {
    const club = await createClubAs(TOKEN_A);

    const notOwner = await request(app()).patch(`${CLUBS}/${club.id}`).set("X-Client-Token", TOKEN_B).send(updatedDraft);
    expect(notOwner.status).toBe(403);
    expect(notOwner.body.error.code).toBe("FORBIDDEN_NOT_OWNER");

    const notOwnerDel = await request(app()).delete(`${CLUBS}/${club.id}`).set("X-Client-Token", TOKEN_B);
    expect(notOwnerDel.status).toBe(403);
    expect(notOwnerDel.body.error.code).toBe("FORBIDDEN_NOT_OWNER");

    const noToken = await request(app()).patch(`${CLUBS}/${club.id}`).send(updatedDraft);
    expect(noToken.status).toBe(401);
    expect(noToken.body.error.code).toBe("CLIENT_TOKEN_REQUIRED");
    const noTokenDel = await request(app()).delete(`${CLUBS}/${club.id}`);
    expect(noTokenDel.status).toBe(401);

    const missing = await request(app()).patch(`${CLUBS}/olmayan-kulup`).set("X-Client-Token", TOKEN_A).send(updatedDraft);
    expect(missing.status).toBe(404);
    expect(missing.body.error.code).toBe("CLUB_NOT_FOUND");
    const missingDel = await request(app()).delete(`${CLUBS}/olmayan-kulup`).set("X-Client-Token", TOKEN_A);
    expect(missingDel.status).toBe(404);
    expect(missingDel.body.error.code).toBe("CLUB_NOT_FOUND");

    const after = await request(app()).get(`${CLUBS}/${club.id}`);
    expect(after.body.name).toBe(validClubDraft.name);
  });

  it("PATCH gövde doğrulaması (400) ve PII (422)", async () => {
    const club = await createClubAs(TOKEN_A);
    for (const override of [
      { name: "ab" },
      { description: "kısa açıklama" },
      { category: "MUSIC" },
      { links: [] },
      { links: [{ type: "WHATSAPP", url: "https://wa.me/905321234567" }] },
    ]) {
      const res = await request(app())
        .patch(`${CLUBS}/${club.id}`)
        .set("X-Client-Token", TOKEN_A)
        .send({ ...updatedDraft, ...override });
      expect(res.status).toBe(400);
      expect(res.body.error.code).toBe("VALIDATION_ERROR");
    }

    const pii = await request(app())
      .patch(`${CLUBS}/${club.id}`)
      .set("X-Client-Token", TOKEN_A)
      .send({ ...updatedDraft, description: "Başkan ile iletişim için 0532 123 45 67 numarasını arayın lütfen." });
    expect(pii.status).toBe(422);
    expect(pii.body.error.code).toBe("PII_DETECTED");
  });

  it("sahip siler → 204; kulüp 404 olur, etkinlikleri ve katılımları cascade silinir", async () => {
    const club = await createClubAs(TOKEN_A);
    const ev1 = await createEventAs(TOKEN_A, club.id);
    const ev2 = await createEventAs(TOKEN_A, club.id, { title: "İkinci Etkinlik", startsAtMillis: futureMillis(48) });
    await request(app()).post(`${EVENTS}/${ev1.id}/attendance`).set("X-Client-Token", TOKEN_B);

    const del = await request(app()).delete(`${CLUBS}/${club.id}`).set("X-Client-Token", TOKEN_A);
    expect(del.status).toBe(204);
    expect(del.text).toBe("");

    const gone = await request(app()).get(`${CLUBS}/${club.id}`);
    expect(gone.status).toBe(404);
    expect(gone.body.error.code).toBe("CLUB_NOT_FOUND");

    for (const id of [ev1.id, ev2.id]) {
      const evRes = await request(app()).get(`${EVENTS}/${id}`);
      expect(evRes.status).toBe(404);
      expect(evRes.body.error.code).toBe("EVENT_NOT_FOUND");
    }
    expect(await prisma.event.count({ where: { clubId: club.id } })).toBe(0);
    expect(await prisma.clubLink.count({ where: { clubId: club.id } })).toBe(0);
    expect(await prisma.eventAttendance.count({ where: { eventId: ev1.id } })).toBe(0);

    const again = await request(app()).delete(`${CLUBS}/${club.id}`).set("X-Client-Token", TOKEN_A);
    expect(again.status).toBe(404);
  });
});

describe("PATCH/DELETE /api/v1/events/:id (kulüp sahibi)", () => {
  it("kulüp sahibi günceller → isVerified=false; clubId gövdede gelse de değişmez", async () => {
    const club = await createClubAs(TOKEN_A);
    const otherClub = await createClubAs(TOKEN_A, { name: "Diğer Kulüp" });
    const event = await createEventAs(TOKEN_A, club.id);
    await verifyEventAsAdmin(event.id);
    const startsAtMillis = futureMillis(96);

    const res = await request(app())
      .patch(`${EVENTS}/${event.id}`)
      .set("X-Client-Token", TOKEN_A)
      .send({ ...eventUpdate, startsAtMillis, clubId: otherClub.id });
    expect(res.status).toBe(200);
    expect(res.body).toMatchObject({
      id: event.id,
      clubId: club.id,
      ...eventUpdate,
      startsAtMillis,
      isVerified: false,
    });
    expectNoHashLeak(res.body, TOKEN_A);

    const row = await prisma.event.findUnique({ where: { id: event.id } });
    expect(row!.clubId).toBe(club.id);
    expect(row!.isVerified).toBe(false);

    const pending = await request(app()).get(`${ADMIN}/pending`).set("X-Admin-Key", ADMIN_KEY);
    expect((pending.body.events as Json[]).map((e) => e["id"])).toContain(event.id);
  });

  it("başkası → 403, token yok → 401, olmayan → 404, geçmiş tarih → 400, PII → 422", async () => {
    const club = await createClubAs(TOKEN_A);
    const event = await createEventAs(TOKEN_A, club.id);
    const body = { ...eventUpdate, startsAtMillis: futureMillis(48) };

    const notOwner = await request(app()).patch(`${EVENTS}/${event.id}`).set("X-Client-Token", TOKEN_B).send(body);
    expect(notOwner.status).toBe(403);
    expect(notOwner.body.error.code).toBe("FORBIDDEN_NOT_OWNER");

    const noToken = await request(app()).patch(`${EVENTS}/${event.id}`).send(body);
    expect(noToken.status).toBe(401);

    const missing = await request(app()).patch(`${EVENTS}/olmayan-etkinlik`).set("X-Client-Token", TOKEN_A).send(body);
    expect(missing.status).toBe(404);
    expect(missing.body.error.code).toBe("EVENT_NOT_FOUND");

    const past = await request(app())
      .patch(`${EVENTS}/${event.id}`)
      .set("X-Client-Token", TOKEN_A)
      .send({ ...body, startsAtMillis: Date.now() - 60_000 });
    expect(past.status).toBe(400);
    expect(past.body.error.code).toBe("VALIDATION_ERROR");

    const pii = await request(app())
      .patch(`${EVENTS}/${event.id}`)
      .set("X-Client-Token", TOKEN_A)
      .send({ ...body, location: "Bilgi: kulup.baskani@gmail.com" });
    expect(pii.status).toBe(422);
    expect(pii.body.error.code).toBe("PII_DETECTED");

    const after = await request(app()).get(`${EVENTS}/${event.id}`);
    expect(after.body.title).toBe(event["title"]);
  });

  it("DELETE: başkası 403, sahip 204, sonra 404; katılım kayıtları da silinir", async () => {
    const club = await createClubAs(TOKEN_A);
    const event = await createEventAs(TOKEN_A, club.id);
    await request(app()).post(`${EVENTS}/${event.id}/attendance`).set("X-Client-Token", TOKEN_B);

    const notOwner = await request(app()).delete(`${EVENTS}/${event.id}`).set("X-Client-Token", TOKEN_B);
    expect(notOwner.status).toBe(403);
    expect(notOwner.body.error.code).toBe("FORBIDDEN_NOT_OWNER");

    const del = await request(app()).delete(`${EVENTS}/${event.id}`).set("X-Client-Token", TOKEN_A);
    expect(del.status).toBe(204);

    const gone = await request(app()).get(`${EVENTS}/${event.id}`);
    expect(gone.status).toBe(404);
    expect(await prisma.eventAttendance.count({ where: { eventId: event.id } })).toBe(0);

    const club2 = await request(app()).get(`${CLUBS}/${club.id}`);
    expect(club2.status).toBe(200);

    const again = await request(app()).delete(`${EVENTS}/${event.id}`).set("X-Client-Token", TOKEN_A);
    expect(again.status).toBe(404);
  });
});

describe("GET /api/v1/events?clubId", () => {
  it("yalnızca o kulübün yaklaşan etkinliklerini startsAtMillis ASC döner", async () => {
    const clubA = await createClubAs(TOKEN_A, { name: "Kulüp Alfa" });
    const clubB = await createClubAs(TOKEN_B, { name: "Kulüp Beta" });
    await createEventAs(TOKEN_A, clubA.id, { title: "Alfa Sonra", startsAtMillis: futureMillis(72) });
    await createEventAs(TOKEN_A, clubA.id, { title: "Alfa Önce", startsAtMillis: futureMillis(12) });
    await createEventAs(TOKEN_B, clubB.id, { title: "Beta Etkinliği", startsAtMillis: futureMillis(6) });

    const res = await request(app()).get(EVENTS).query({ clubId: clubA.id });
    expect(res.status).toBe(200);
    const items = res.body.items as Json[];
    expect(items.map((e) => e["title"])).toEqual(["Alfa Önce", "Alfa Sonra"]);
    expect(items.every((e) => e["clubId"] === clubA.id)).toBe(true);

    const all = await request(app()).get(EVENTS);
    expect((all.body.items as Json[]).map((e) => e["title"])).toEqual(["Beta Etkinliği", "Alfa Önce", "Alfa Sonra"]);

    const unknown = await request(app()).get(EVENTS).query({ clubId: "olmayan-kulup" });
    expect(unknown.status).toBe(200);
    expect(unknown.body.items).toEqual([]);

    const bad = await request(app()).get(EVENTS).query({ clubId: "bad id!" });
    expect(bad.status).toBe(400);
    expect(bad.body.error.code).toBe("VALIDATION_ERROR");
  });

  it("etkinlik yanıtında Android ClubEvent alanları var, hash yok", async () => {
    const club = await createClubAs(TOKEN_A);
    const event = await createEventAs(TOKEN_A, club.id);
    await request(app()).post(`${EVENTS}/${event.id}/attendance`).set("X-Client-Token", TOKEN_B);
    const res = await request(app()).get(`${EVENTS}/${event.id}`).set("X-Client-Token", TOKEN_B);
    for (const key of ["id", "clubId", "title", "description", "location", "startsAtMillis", "attendeeCount", "isAttending", "isVerified"]) {
      expect(res.body).toHaveProperty(key);
    }
    expect(typeof res.body.startsAtMillis).toBe("number");
    expectNoHashLeak(res.body, TOKEN_A, TOKEN_B);
  });
});

describe("POST /events/:id/attendance TOGGLE, DELETE idempotent geri al", () => {
  it("POST ekler, ikinci POST geri alır; DELETE idempotent", async () => {
    const club = await createClubAs(TOKEN_A);
    const event = await createEventAs(TOKEN_A, club.id);
    const url = `${EVENTS}/${event.id}/attendance`;

    const join = await request(app()).post(url).set("X-Client-Token", TOKEN_B);
    expect(join.status).toBe(200);
    expect(join.body).toMatchObject({ attendeeCount: 1, isAttending: true });

    const toggleOff = await request(app()).post(url).set("X-Client-Token", TOKEN_B);
    expect(toggleOff.status).toBe(200);
    expect(toggleOff.body).toMatchObject({ attendeeCount: 0, isAttending: false });

    const delNoop = await request(app()).delete(url).set("X-Client-Token", TOKEN_B);
    expect(delNoop.status).toBe(200);
    expect(delNoop.body).toMatchObject({ attendeeCount: 0, isAttending: false });

    await request(app()).post(url).set("X-Client-Token", TOKEN_B);
    const a = await request(app()).post(url).set("X-Client-Token", TOKEN_A);
    expect(a.body).toMatchObject({ attendeeCount: 2, isAttending: true });

    const del = await request(app()).delete(url).set("X-Client-Token", TOKEN_B);
    expect(del.body).toMatchObject({ attendeeCount: 1, isAttending: false });
    const delAgain = await request(app()).delete(url).set("X-Client-Token", TOKEN_B);
    expect(delAgain.body).toMatchObject({ attendeeCount: 1, isAttending: false });

    const aView = await request(app()).get(`${EVENTS}/${event.id}`).set("X-Client-Token", TOKEN_A);
    expect(aView.body).toMatchObject({ attendeeCount: 1, isAttending: true });
  });

  it("token yok → 401, olmayan etkinlik → 404", async () => {
    const noToken = await request(app()).post(`${EVENTS}/olmayan/attendance`);
    expect(noToken.status).toBe(401);
    const missing = await request(app()).post(`${EVENTS}/olmayan/attendance`).set("X-Client-Token", TOKEN_A);
    expect(missing.status).toBe(404);
    expect(missing.body.error.code).toBe("EVENT_NOT_FOUND");
  });

  it("eşzamanlı toggle istekleri sayacı tutarlı bırakır (attendeeCount == satır sayısı)", async () => {
    const club = await createClubAs(TOKEN_A);
    const event = await createEventAs(TOKEN_A, club.id);
    const url = `${EVENTS}/${event.id}/attendance`;

    const sameClient = await Promise.all(
      Array.from({ length: 5 }, () => request(app()).post(url).set("X-Client-Token", TOKEN_B)),
    );
    for (const r of sameClient) expect(r.status).toBe(200);
    const rowsB = await prisma.eventAttendance.count({
      where: { eventId: event.id, clientHash: hashClientToken(TOKEN_B) },
    });
    expect(rowsB).toBe(1); // 5 tek sayı → net sonuç: katılıyor
    const viewB = await request(app()).get(`${EVENTS}/${event.id}`).set("X-Client-Token", TOKEN_B);
    expect(viewB.body).toMatchObject({ attendeeCount: 1, isAttending: true });

    const tokens = Array.from({ length: 6 }, (_, i) => `concurrent-attendee-token-${i}-xxxxxxxx`);
    const many = await Promise.all(tokens.map((t) => request(app()).post(url).set("X-Client-Token", t)));
    for (const r of many) expect(r.status).toBe(200);
    const total = await prisma.eventAttendance.count({ where: { eventId: event.id } });
    expect(total).toBe(7);
    const view = await request(app()).get(`${EVENTS}/${event.id}`);
    expect(view.body.attendeeCount).toBe(7);
  });
});

describe("Yönetici oturumu ve silme uçları", () => {
  it("POST /admin/session doğru anahtarla 200 {ok:true}; eksik/yanlış anahtar 401", async () => {
    const ok = await request(app()).post(`${ADMIN}/session`).set("X-Admin-Key", ADMIN_KEY);
    expect(ok.status).toBe(200);
    expect(ok.body).toEqual({ ok: true });

    const none = await request(app()).post(`${ADMIN}/session`);
    expect(none.status).toBe(401);
    expect(none.body.error.code).toBe("ADMIN_AUTH_REQUIRED");

    const wrong = await request(app()).post(`${ADMIN}/session`).set("X-Admin-Key", "x".repeat(48));
    expect(wrong.status).toBe(401);
    expect(wrong.body.error.code).toBe("ADMIN_AUTH_REQUIRED");
    expect(JSON.stringify(wrong.body)).not.toContain(ADMIN_KEY);
  });

  it("DELETE /admin/clubs/:id → 204 (seed kulübü dahil, etkinlikleri cascade), yoksa 404", async () => {
    const club = await createClubAs(TOKEN_A);
    const event = await createEventAs(TOKEN_A, club.id);

    const noKey = await request(app()).delete(`${ADMIN}/clubs/${club.id}`);
    expect(noKey.status).toBe(401);

    const del = await request(app()).delete(`${ADMIN}/clubs/${club.id}`).set("X-Admin-Key", ADMIN_KEY);
    expect(del.status).toBe(204);
    expect((await request(app()).get(`${CLUBS}/${club.id}`)).status).toBe(404);
    expect((await request(app()).get(`${EVENTS}/${event.id}`)).status).toBe(404);

    const again = await request(app()).delete(`${ADMIN}/clubs/${club.id}`).set("X-Admin-Key", ADMIN_KEY);
    expect(again.status).toBe(404);
    expect(again.body.error.code).toBe("CLUB_NOT_FOUND");

    const seedDel = await request(app()).delete(`${ADMIN}/clubs/akut`).set("X-Admin-Key", ADMIN_KEY);
    expect(seedDel.status).toBe(204);
    const list = await request(app()).get(CLUBS);
    expect(list.body.items).toHaveLength(105);
  });

  it("DELETE /admin/events/:id → 204, yoksa 404 EVENT_NOT_FOUND", async () => {
    const club = await createClubAs(TOKEN_A);
    const event = await createEventAs(TOKEN_A, club.id);

    const noKey = await request(app()).delete(`${ADMIN}/events/${event.id}`).set("X-Admin-Key", "wrong");
    expect(noKey.status).toBe(401);

    const del = await request(app()).delete(`${ADMIN}/events/${event.id}`).set("X-Admin-Key", ADMIN_KEY);
    expect(del.status).toBe(204);
    expect((await request(app()).get(`${EVENTS}/${event.id}`)).status).toBe(404);
    expect((await request(app()).get(`${CLUBS}/${club.id}`)).status).toBe(200);

    const again = await request(app()).delete(`${ADMIN}/events/${event.id}`).set("X-Admin-Key", ADMIN_KEY);
    expect(again.status).toBe(404);
    expect(again.body.error.code).toBe("EVENT_NOT_FOUND");
  });

  it("DELETE /admin/needs/:id → 204 (seed ve kullanıcı ihtiyacı), yoksa 404 NEED_NOT_FOUND; pulse güncellenir", async () => {
    const need = await createNeed(TOKEN_A);
    const noKey = await request(app()).delete(`${ADMIN}/needs/${need.id}`);
    expect(noKey.status).toBe(401);

    const del = await request(app()).delete(`${ADMIN}/needs/${need.id}`).set("X-Admin-Key", ADMIN_KEY);
    expect(del.status).toBe(204);
    expect((await request(app()).get(`${NEEDS}/${need.id}`)).status).toBe(404);
    expect(await prisma.needSupport.count({ where: { needId: need.id } })).toBe(0);

    const seedDel = await request(app()).delete(`${ADMIN}/needs/mama-istasyonu`).set("X-Admin-Key", ADMIN_KEY);
    expect(seedDel.status).toBe(204);
    const list = await request(app()).get(NEEDS);
    expect(list.body.items).toHaveLength(8);
    expect(list.body.pulse).toEqual({ openCount: 5, inProgressCount: 2, resolvedCount: 1 });

    const again = await request(app()).delete(`${ADMIN}/needs/${need.id}`).set("X-Admin-Key", ADMIN_KEY);
    expect(again.status).toBe(404);
    expect(again.body.error.code).toBe("NEED_NOT_FOUND");
  });
});

describe("Zero-PII: yanıtlarda ownerHash/clientHash yok", () => {
  it("kulüp, etkinlik, ihtiyaç ve admin yanıtları hash/token sızdırmaz", async () => {
    const club = await createClubAs(TOKEN_A);
    const event = await createEventAs(TOKEN_A, club.id);
    await request(app()).post(`${EVENTS}/${event.id}/attendance`).set("X-Client-Token", TOKEN_B);
    const need = await createNeed(TOKEN_A);
    await request(app()).post(`${NEEDS}/${need.id}/support`).set("X-Client-Token", TOKEN_B);

    const responses = await Promise.all([
      request(app()).get(CLUBS).set("X-Client-Token", TOKEN_A),
      request(app()).get(`${CLUBS}/${club.id}`).set("X-Client-Token", TOKEN_A),
      request(app()).get(EVENTS).set("X-Client-Token", TOKEN_B),
      request(app()).get(`${EVENTS}/${event.id}`).set("X-Client-Token", TOKEN_B),
      request(app()).get(NEEDS).set("X-Client-Token", TOKEN_A),
      request(app()).get(`${NEEDS}/${need.id}`).set("X-Client-Token", TOKEN_B),
      request(app()).get(`${ADMIN}/pending`).set("X-Admin-Key", ADMIN_KEY),
    ]);
    for (const res of responses) {
      expect(res.status).toBe(200);
      expectNoHashLeak(res.body, TOKEN_A, TOKEN_B);
    }
  });
});
