import type { Request } from "express";
import request from "supertest";
import { describe, expect, it } from "vitest";
import { prisma } from "../src/db/prisma";
import { rateLimitKeyGenerator } from "../src/middlewares/rateLimit";
import type { AdminPendingResponse } from "../src/types/admin.dto";
import type { ClubDto, ClubListResponse } from "../src/types/club.dto";
import type { EventDto, EventListResponse } from "../src/types/event.dto";
import { hashClientToken } from "../src/utils/crypto";
import { TOKEN_A, TOKEN_B, app } from "./helpers";

const CLUBS = "/api/v1/clubs";
const EVENTS = "/api/v1/events";
const ADMIN = "/api/v1/admin";
const ADMIN_KEY =
  process.env["ADMIN_KEY"] ?? process.env["ADMIN_API_KEY"] ?? "test-admin-key-0123456789-abcdefghijklmnopqrstuvwxyz";

const validClub = {
  name: "BŞEÜ Yazılım Topluluğu",
  description: "Kampüste yazılım geliştirme, açık kaynak ve hackathon etkinlikleri düzenleyen kulüp.",
  category: "TECHNOLOGY",
  memberCount: 42,
  links: [
    { type: "INSTAGRAM", url: "https://instagram.com/bseu_yazilim" },
    { type: "WHATSAPP", url: "https://chat.whatsapp.com/AbCdEf123456" },
  ],
};

function futureMillis(offsetHours = 24): number {
  return Date.now() + offsetHours * 60 * 60 * 1000;
}

async function createClub(token = TOKEN_A, override: Record<string, unknown> = {}): Promise<ClubDto> {
  const res = await request(app())
    .post(CLUBS)
    .set("X-Client-Token", token)
    .send({ ...validClub, ...override });
  if (res.status !== 201) {
    throw new Error(`createClub failed: ${res.status} ${JSON.stringify(res.body)}`);
  }
  return res.body as ClubDto;
}

describe("Kulüpler (/api/v1/clubs)", () => {
  it("POST /clubs token zorunlu (401), geçerli kulübü isVerified=false ve isMine=true oluşturur (201)", async () => {
    const noToken = await request(app()).post(CLUBS).send(validClub);
    expect(noToken.status).toBe(401);
    expect(noToken.body.error.code).toBe("CLIENT_TOKEN_REQUIRED");

    const res = await request(app()).post(CLUBS).set("X-Client-Token", TOKEN_A).send(validClub);
    expect(res.status).toBe(201);
    const club = res.body as ClubDto;
    expect(club).toMatchObject({
      name: validClub.name,
      description: validClub.description,
      category: "TECHNOLOGY",
      memberCount: 42,
      isVerified: false,
      isMine: true,
    });
    expect(club.links).toHaveLength(2);
    expect(club.links[0]!.url).toBe("https://instagram.com/bseu_yazilim");
    expect((club as unknown as Record<string, unknown>)["ownerHash"]).toBeUndefined();

    const row = await prisma.club.findUnique({ where: { id: club.id } });
    expect(row?.ownerHash).toBe(hashClientToken(TOKEN_A));
  });

  it("link doğrulaması: http, wa.me, 0 veya 6 link → 400 VALIDATION_ERROR", async () => {
    const badInputs = [
      { links: [] },
      {
        links: Array.from({ length: 6 }, (_, i) => ({
          type: "INSTAGRAM",
          url: `https://instagram.com/club${i}`,
        })),
      },
      { links: [{ type: "INSTAGRAM", url: "http://instagram.com/bseu" }] },
      { links: [{ type: "WHATSAPP", url: "https://wa.me/905321234567" }] },
      { links: [{ type: "WHATSAPP", url: "https://whatsapp.com/channel/ok" }] }, // kısa kod (<10)
      { links: [{ type: "WHATSAPP", url: "https://chat.whatsapp.com/AbCd_123456" }] }, // _ kabul edilmez
    ];

    for (const override of badInputs) {
      const res = await request(app())
        .post(CLUBS)
        .set("X-Client-Token", TOKEN_A)
        .send({ ...validClub, ...override });
      expect(res.status).toBe(400);
      expect(res.body.error.code).toBe("VALIDATION_ERROR");
    }
  });

  it("piiGuard kulüp adı ve açıklamasında PII yakalar (422)", async () => {
    const phoneInName = await request(app())
      .post(CLUBS)
      .set("X-Client-Token", TOKEN_A)
      .send({ ...validClub, name: "Kulüp 0532 123 45 67" });
    expect(phoneInName.status).toBe(422);
    expect(phoneInName.body.error.code).toBe("PII_DETECTED");

    const emailInDesc = await request(app())
      .post(CLUBS)
      .set("X-Client-Token", TOKEN_A)
      .send({ ...validClub, description: "İletişim için baskan@gmail.com adresine mail atabilirsiniz." });
    expect(emailInDesc.status).toBe(422);
    expect(emailInDesc.body.error.code).toBe("PII_DETECTED");
  });

  it("GET /clubs ve GET /clubs/:id sahiplik, filtre ve sayfalama döner", async () => {
    const c1 = await createClub(TOKEN_A, { category: "TECHNOLOGY", name: "Teknoloji Kulübü" });
    const c2 = await createClub(TOKEN_B, { category: "SPORTS", name: "Dağcılık Kulübü" });

    const listA = await request(app()).get(CLUBS).set("X-Client-Token", TOKEN_A);
    expect(listA.status).toBe(200);
    const items = (listA.body as ClubListResponse).items;
    // 106 seed kulübü + 2 kullanıcı kulübü; yeni eklenenler en üstte (createdAtMillis DESC)
    expect(items).toHaveLength(108);
    expect(items.slice(0, 2).map((c) => c.id).sort()).toEqual([c1.id, c2.id].sort());
    expect(items.find((c) => c.id === c1.id)?.isMine).toBe(true);
    expect(items.find((c) => c.id === c2.id)?.isMine).toBe(false);

    const filtered = await request(app()).get(CLUBS).query({ category: "SPORTS" });
    const sports = (filtered.body as ClubListResponse).items;
    expect(sports.map((c) => c.id)).toContain(c2.id);
    expect(sports.map((c) => c.id)).not.toContain(c1.id);
    expect(sports.every((c) => c.category === "SPORTS")).toBe(true);

    const paged = await request(app()).get(CLUBS).query({ limit: 1, offset: 1 });
    expect((paged.body as ClubListResponse).items).toHaveLength(1);

    const detail = await request(app()).get(`${CLUBS}/${c1.id}`).set("X-Client-Token", TOKEN_B);
    expect(detail.status).toBe(200);
    expect(detail.body).toMatchObject({ id: c1.id, isVerified: false, isMine: false });

    const missing = await request(app()).get(`${CLUBS}/olmayan-kulup`);
    expect(missing.status).toBe(404);
    expect(missing.body.error.code).toBe("CLUB_NOT_FOUND");
  });
});

describe("Etkinlikler (/api/v1/events) ve Katılım", () => {
  it("yalnızca kulüp sahibi etkinlik ekleyebilir (başkası 403, geçmiş tarih 400, PII 422)", async () => {
    const club = await createClub(TOKEN_A);

    const notOwner = await request(app())
      .post(EVENTS)
      .set("X-Client-Token", TOKEN_B)
      .send({
        clubId: club.id,
        title: "Yetkisiz Etkinlik",
        description: "Başka bir kullanıcının etkinlik ekleme denemesi.",
        location: "C Blok Amfi 1",
        startsAtMillis: futureMillis(48),
      });
    expect(notOwner.status).toBe(403);
    expect(notOwner.body.error.code).toBe("FORBIDDEN_NOT_OWNER");

    const pastDate = await request(app())
      .post(EVENTS)
      .set("X-Client-Token", TOKEN_A)
      .send({
        clubId: club.id,
        title: "Geçmiş Etkinlik",
        description: "Geçmiş bir tarihe etkinlik açılmaya çalışılıyor.",
        location: "C Blok Amfi 1",
        startsAtMillis: Date.now() - 60_000,
      });
    expect(pastDate.status).toBe(400);
    expect(pastDate.body.error.code).toBe("VALIDATION_ERROR");

    const piiLocation = await request(app())
      .post(EVENTS)
      .set("X-Client-Token", TOKEN_A)
      .send({
        clubId: club.id,
        title: "Tanışma Toplantısı",
        description: "Yeni dönem tanışma etkinliğine herkes davetlidir.",
        location: "İletişim 05321234567",
        startsAtMillis: futureMillis(24),
      });
    expect(piiLocation.status).toBe(422);
    expect(piiLocation.body.error.code).toBe("PII_DETECTED");

    const ok = await request(app())
      .post(EVENTS)
      .set("X-Client-Token", TOKEN_A)
      .send({
        clubId: club.id,
        title: "Kotlin Atölyesi",
        description: "Android uygulama geliştirme temelleri ve Jetpack Compose atölyesi.",
        location: "Mühendislik Konferans Salonu",
        startsAtMillis: futureMillis(24),
      });
    expect(ok.status).toBe(201);
    expect(ok.body).toMatchObject({
      clubId: club.id,
      clubName: club.name,
      isVerified: false,
      isMine: true,
      attendeeCount: 0,
      isAttending: false,
    });
  });

  it("GET /events yalnızca yaklaşan etkinlikleri startsAtMillis ASC sıralar", async () => {
    const club = await createClub(TOKEN_A);
    const later = futureMillis(72);
    const sooner = futureMillis(12);

    await prisma.event.create({
      data: {
        id: "past-event-1",
        clubId: club.id,
        title: "Geçmiş Etkinlik",
        description: "Bu etkinlik geçmişte kaldı ve listelenmemeli.",
        location: "Ana Salon",
        startsAtMillis: BigInt(Date.now() - 10_000),
        isVerified: true,
        createdAtMillis: BigInt(Date.now() - 20_000),
      },
    });

    await request(app()).post(EVENTS).set("X-Client-Token", TOKEN_A).send({
      clubId: club.id,
      title: "Sonraki Etkinlik",
      description: "Üç gün sonraki etkinlik açıklaması burada yer alıyor.",
      location: "Salon B",
      startsAtMillis: later,
    });
    await request(app()).post(EVENTS).set("X-Client-Token", TOKEN_A).send({
      clubId: club.id,
      title: "Yakın Etkinlik",
      description: "On iki saat sonraki etkinlik açıklaması burada yer alıyor.",
      location: "Salon A",
      startsAtMillis: sooner,
    });

    const list = await request(app()).get(EVENTS);
    expect(list.status).toBe(200);
    const items = (list.body as EventListResponse).items;
    expect(items).toHaveLength(2);
    expect(items.map((e) => e.title)).toEqual(["Yakın Etkinlik", "Sonraki Etkinlik"]);
  });

  it("POST /events/:id/attendance toggle, DELETE idempotent çalışır", async () => {
    const club = await createClub(TOKEN_A);
    const evRes = await request(app())
      .post(EVENTS)
      .set("X-Client-Token", TOKEN_A)
      .send({
        clubId: club.id,
        title: "Hackathon Buluşması",
        description: "Takım kurma ve fikir paylaşımı için ön buluşma etkinliği.",
        location: "Teknopark Salonu",
        startsAtMillis: futureMillis(36),
      });
    const event = evRes.body as EventDto;

    const join1 = await request(app())
      .post(`${EVENTS}/${event.id}/attendance`)
      .set("X-Client-Token", TOKEN_B);
    expect(join1.status).toBe(200);
    expect(join1.body).toMatchObject({ attendeeCount: 1, isAttending: true });

    // İkinci POST toggle → geri alır; tekrar POST → yeniden katılır
    const toggleOff = await request(app())
      .post(`${EVENTS}/${event.id}/attendance`)
      .set("X-Client-Token", TOKEN_B);
    expect(toggleOff.body).toMatchObject({ attendeeCount: 0, isAttending: false });
    const rejoin = await request(app())
      .post(`${EVENTS}/${event.id}/attendance`)
      .set("X-Client-Token", TOKEN_B);
    expect(rejoin.body).toMatchObject({ attendeeCount: 1, isAttending: true });

    const leave = await request(app())
      .delete(`${EVENTS}/${event.id}/attendance`)
      .set("X-Client-Token", TOKEN_B);
    expect(leave.status).toBe(200);
    expect(leave.body).toMatchObject({ attendeeCount: 0, isAttending: false });

    const leaveRepeat = await request(app())
      .delete(`${EVENTS}/${event.id}/attendance`)
      .set("X-Client-Token", TOKEN_B);
    expect(leaveRepeat.body).toMatchObject({ attendeeCount: 0, isAttending: false });
  });
});

describe("Yönetici Onayı (/api/v1/admin/*)", () => {
  it("X-Admin-Key olmadan veya yanlış anahtarla 401 ADMIN_AUTH_REQUIRED döner", async () => {
    const noKey = await request(app()).get(`${ADMIN}/pending`);
    expect(noKey.status).toBe(401);
    expect(noKey.body.error.code).toBe("ADMIN_AUTH_REQUIRED");

    const badKey = await request(app())
      .patch(`${ADMIN}/clubs/nonexistent/verify`)
      .set("X-Admin-Key", "wrong-key");
    expect(badKey.status).toBe(401);
    expect(badKey.body.error.code).toBe("ADMIN_AUTH_REQUIRED");
  });

  it("pending listeler, kulüp ve etkinliği onaylar (verify)", async () => {
    const club = await createClub(TOKEN_A);
    const evRes = await request(app())
      .post(EVENTS)
      .set("X-Client-Token", TOKEN_A)
      .send({
        clubId: club.id,
        title: "Onay Bekleyen Etkinlik",
        description: "Yönetici onayı bekleyen örnek kampüs etkinliği.",
        location: "Merkez Amfi",
        startsAtMillis: futureMillis(24),
      });
    const event = evRes.body as EventDto;

    const pendingBefore = await request(app()).get(`${ADMIN}/pending`).set("X-Admin-Key", ADMIN_KEY);
    expect(pendingBefore.status).toBe(200);
    const bodyBefore = pendingBefore.body as AdminPendingResponse;
    expect(bodyBefore.clubs.map((c) => c.id)).toContain(club.id);
    expect(bodyBefore.events.map((e) => e.id)).toContain(event.id);

    const verifyClub = await request(app())
      .patch(`${ADMIN}/clubs/${club.id}/verify`)
      .set("X-Admin-Key", ADMIN_KEY)
      .send({});
    expect(verifyClub.status).toBe(200);
    expect(verifyClub.body.isVerified).toBe(true);

    const verifyEvent = await request(app())
      .patch(`${ADMIN}/events/${event.id}/verify`)
      .set("X-Admin-Key", ADMIN_KEY)
      .send({ isVerified: true });
    expect(verifyEvent.status).toBe(200);
    expect(verifyEvent.body.isVerified).toBe(true);

    const pendingAfter = await request(app()).get(`${ADMIN}/pending`).set("X-Admin-Key", ADMIN_KEY);
    const bodyAfter = pendingAfter.body as AdminPendingResponse;
    expect(bodyAfter.clubs).toHaveLength(0);
    expect(bodyAfter.events).toHaveLength(0);

    const missingClub = await request(app())
      .patch(`${ADMIN}/clubs/olmayan/verify`)
      .set("X-Admin-Key", ADMIN_KEY);
    expect(missingClub.status).toBe(404);
    expect(missingClub.body.error.code).toBe("CLUB_NOT_FOUND");
  });
});

describe("rateLimitKeyGenerator", () => {
  it("aynı IP altındaki farklı istemcileri ayırır ve ham tokenı anahtara yazmaz", () => {
    const reqA = { ip: "193.255.1.10", headers: { "x-client-token": TOKEN_A } } as unknown as Request;
    const reqB = { ip: "193.255.1.10", headers: { "x-client-token": TOKEN_B } } as unknown as Request;
    const reqAnon = { ip: "193.255.1.10", headers: {} } as unknown as Request;

    const keyA = rateLimitKeyGenerator(reqA);
    const keyB = rateLimitKeyGenerator(reqB);
    const keyAnon = rateLimitKeyGenerator(reqAnon);

    expect(keyA).not.toBe(keyB);
    expect(keyA).not.toContain(TOKEN_A);
    expect(keyA).toBe(`193.255.1.10:${hashClientToken(TOKEN_A)}`);
    expect(keyAnon).toBe("193.255.1.10:anon");
  });
});
