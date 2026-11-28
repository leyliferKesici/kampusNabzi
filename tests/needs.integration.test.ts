/**
 * /api/v1/needs uçtan uca entegrasyon testleri (Supertest + gerçek test SQLite DB).
 * Android parite: HomeViewModelTest, CreateNeedViewModelTest, NeedDetailViewModelTest, PiiGuard.
 */
import { describe, expect, it } from "vitest";
import request from "supertest";
import { prisma } from "../src/db/prisma";
import { hashClientToken } from "../src/utils/crypto";
import type { NeedDto, NeedListResponse } from "../src/types/need.dto";
import {
  NEED_DTO_KEYS,
  PII_MESSAGE,
  SEED_IDS,
  TOKEN_A,
  TOKEN_B,
  app,
  createNeed,
  validDraft,
} from "./helpers";

const NEEDS = "/api/v1/needs";

function expectSortedLikeHome(items: NeedDto[]): void {
  const firstResolved = items.findIndex((n) => n.status === "RESOLVED");
  if (firstResolved >= 0) {
    expect(items.slice(firstResolved).every((n) => n.status === "RESOLVED")).toBe(true);
  }
  const unresolved = firstResolved >= 0 ? items.slice(0, firstResolved) : items;
  const resolved = firstResolved >= 0 ? items.slice(firstResolved) : [];
  for (const group of [unresolved, resolved]) {
    for (let i = 1; i < group.length; i++) {
      expect(group[i - 1]!.createdAtMillis).toBeGreaterThanOrEqual(group[i]!.createdAtMillis);
    }
  }
}

function expectErrorEnvelope(body: unknown, code: string): void {
  const err = (body as { error?: { code?: unknown; message?: unknown } }).error;
  expect(err).toBeDefined();
  expect(err!.code).toBe(code);
  expect(typeof err!.message).toBe("string");
}

describe("GET /api/v1/needs (HomeViewModelTest paritesi)", () => {
  it("9 seed kaydını OPEN/IN_PROGRESS üstte, RESOLVED altta, gruplar createdAtMillis DESC döner", async () => {
    const res = await request(app()).get(NEEDS);
    expect(res.status).toBe(200);
    const body = res.body as NeedListResponse;
    expect(body.items).toHaveLength(9);
    expect(body.items.map((n) => n.id).sort()).toEqual([...SEED_IDS].sort());
    expectSortedLikeHome(body.items);
    expect(body.items.slice(-2).map((n) => n.status)).toEqual(["RESOLVED", "RESOLVED"]);
    expect(body.pulse).toEqual({ openCount: 5, inProgressCount: 2, resolvedCount: 2 });
  });

  it("NeedDto yalnızca sözleşme alanlarını içerir; createdAtMillis number, token yoksa isMine/isSupportedByMe false", async () => {
    const res = await request(app()).get(NEEDS);
    for (const need of (res.body as NeedListResponse).items) {
      expect(Object.keys(need).sort()).toEqual(NEED_DTO_KEYS);
      expect(typeof need.createdAtMillis).toBe("number");
      expect(Number.isInteger(need.createdAtMillis)).toBe(true);
      expect(need.isMine).toBe(false);
      expect(need.isSupportedByMe).toBe(false);
    }
  });

  it("seed kaydı SampleNeeds ile aynı başlık/kategori/durum/destek sayısını taşır", async () => {
    const res = await request(app()).get(`${NEEDS}/kutuphane-24-saat`);
    expect(res.status).toBe(200);
    expect(res.body).toMatchObject({
      id: "kutuphane-24-saat",
      title: "Kütüphane sınav haftasında 24 saat açık olsun",
      category: "ACADEMIC",
      status: "OPEN",
      supportCount: 128,
    });
  });

  it("?category=ACADEMIC listeyi filtreler ama pulse genel toplamı korur", async () => {
    const res = await request(app()).get(NEEDS).query({ category: "ACADEMIC" });
    expect(res.status).toBe(200);
    const body = res.body as NeedListResponse;
    expect(body.items).toHaveLength(2);
    expect(body.items.every((n) => n.category === "ACADEMIC")).toBe(true);
    expect(body.pulse).toEqual({ openCount: 5, inProgressCount: 2, resolvedCount: 2 });
  });

  it("?status=RESOLVED filtreler, pulse yine filtreden bağımsızdır", async () => {
    const res = await request(app()).get(NEEDS).query({ status: "RESOLVED" });
    expect(res.status).toBe(200);
    const body = res.body as NeedListResponse;
    expect(body.items.map((n) => n.id).sort()).toEqual(["mama-istasyonu", "vejetaryen-menu"]);
    expect(body.pulse).toEqual({ openCount: 5, inProgressCount: 2, resolvedCount: 2 });
  });

  it("?limit=&offset= ile sayfalanır, pulse yine tüm ihtiyaçları korur", async () => {
    const page1 = await request(app()).get(NEEDS).query({ limit: 3, offset: 0 });
    expect(page1.status).toBe(200);
    const body1 = page1.body as NeedListResponse;
    expect(body1.items).toHaveLength(3);
    expect(body1.pulse).toEqual({ openCount: 5, inProgressCount: 2, resolvedCount: 2 });

    const page2 = await request(app()).get(NEEDS).query({ limit: 3, offset: 3 });
    expect(page2.status).toBe(200);
    const body2 = page2.body as NeedListResponse;
    expect(body2.items).toHaveLength(3);
    expect(body2.items.map((n) => n.id)).not.toEqual(body1.items.map((n) => n.id));
  });

  it("geçersiz / küçük harfli kategori, status veya sayfalama → 400 VALIDATION_ERROR", async () => {
    for (const query of [
      { category: "academic" },
      { category: "SPORTS" },
      { status: "DONE" },
      { limit: 0 },
      { limit: 101 },
      { offset: -1 },
    ]) {
      const res = await request(app()).get(NEEDS).query(query);
      expect(res.status).toBe(400);
      expectErrorEnvelope(res.body, "VALIDATION_ERROR");
    }
  });

  it("tanımsız route → 404 ROUTE_NOT_FOUND", async () => {
    const res = await request(app()).get("/api/v1/olmayan-yol");
    expect(res.status).toBe(404);
    expectErrorEnvelope(res.body, "ROUTE_NOT_FOUND");
  });
});

describe("GET /api/v1/needs/:id (NeedDetailViewModelTest paritesi)", () => {
  it("var olan kayıt → 200 NeedDto", async () => {
    const res = await request(app()).get(`${NEEDS}/aksam-servisi`).set("X-Client-Token", TOKEN_A);
    expect(res.status).toBe(200);
    expect(res.body).toMatchObject({ id: "aksam-servisi", status: "IN_PROGRESS", isMine: false });
  });

  it("biçimi doğru ama olmayan id → 404 NEED_NOT_FOUND (details yok)", async () => {
    const res = await request(app()).get(`${NEEDS}/olmayan-id`);
    expect(res.status).toBe(404);
    expectErrorEnvelope(res.body, "NEED_NOT_FOUND");
    expect(res.body.error.details).toBeUndefined();
  });

  it("biçimsiz id → 400 VALIDATION_ERROR", async () => {
    const res = await request(app()).get(`${NEEDS}/${encodeURIComponent("bad id!")}`);
    expect(res.status).toBe(400);
    expectErrorEnvelope(res.body, "VALIDATION_ERROR");
  });
});

describe("POST /api/v1/needs (CreateNeedViewModelTest paritesi)", () => {
  it("201: supportCount=1, isMine=true, isSupportedByMe=true, status=OPEN, alanlar trim edilmiş", async () => {
    const res = await request(app())
      .post(NEEDS)
      .set("X-Client-Token", TOKEN_A)
      .send({ ...validDraft, title: `  ${validDraft.title}  `, description: `\n${validDraft.description} ` });
    expect(res.status).toBe(201);
    const need = res.body as NeedDto;
    expect(Object.keys(need).sort()).toEqual(NEED_DTO_KEYS);
    expect(need).toMatchObject({
      title: validDraft.title,
      description: validDraft.description,
      category: "ACADEMIC",
      status: "OPEN",
      supportCount: 1,
      isMine: true,
      isSupportedByMe: true,
    });
    expect(typeof need.createdAtMillis).toBe("number");
    expect(Math.abs(Date.now() - need.createdAtMillis)).toBeLessThan(60_000);
  });

  it("oluşturulan kayıt listede en üstte; pulse.openCount 6 olur; başka token için isMine=false", async () => {
    const created = await createNeed(TOKEN_A);

    const mine = await request(app()).get(NEEDS).set("X-Client-Token", TOKEN_A);
    const list = mine.body as NeedListResponse;
    expect(list.items).toHaveLength(10);
    expect(list.items[0]!.id).toBe(created.id);
    expect(list.items[0]!.isMine).toBe(true);
    expect(list.items[0]!.isSupportedByMe).toBe(true);
    expect(list.pulse).toEqual({ openCount: 6, inProgressCount: 2, resolvedCount: 2 });

    const other = await request(app()).get(`${NEEDS}/${created.id}`).set("X-Client-Token", TOKEN_B);
    expect(other.status).toBe(200);
    expect(other.body).toMatchObject({ isMine: false, isSupportedByMe: false, supportCount: 1 });
  });

  it("Zero-PII: veritabanında ham token değil, yalnızca HMAC özeti saklanır", async () => {
    const created = await createNeed(TOKEN_A);
    const row = await prisma.need.findUnique({ where: { id: created.id } });
    expect(row).not.toBeNull();
    expect(row!.ownerHash).toBe(hashClientToken(TOKEN_A));
    expect(row!.ownerHash).not.toContain(TOKEN_A);
    const supports = await prisma.needSupport.findMany({ where: { needId: created.id } });
    expect(supports).toHaveLength(1);
    expect(supports[0]!.clientHash).toBe(hashClientToken(TOKEN_A));
  });

  it("token yok veya 16 karakterden kısa → 401 CLIENT_TOKEN_REQUIRED", async () => {
    const noToken = await request(app()).post(NEEDS).send(validDraft);
    expect(noToken.status).toBe(401);
    expectErrorEnvelope(noToken.body, "CLIENT_TOKEN_REQUIRED");

    const shortToken = await request(app()).post(NEEDS).set("X-Client-Token", "kisa-token").send(validDraft);
    expect(shortToken.status).toBe(401);
    expectErrorEnvelope(shortToken.body, "CLIENT_TOKEN_REQUIRED");

    const tooLong = await request(app()).post(NEEDS).set("X-Client-Token", "x".repeat(129)).send(validDraft);
    expect(tooLong.status).toBe(401);
  });

  it("token kontrolü PII kontrolünden önce gelir (token yok + PII → 401)", async () => {
    const res = await request(app())
      .post(NEEDS)
      .send({ ...validDraft, description: "Bana 0532 123 45 67 numarasından ulaşın lütfen." });
    expect(res.status).toBe(401);
  });

  it.each([
    ["başlık 4 karakter", { title: "Kısa" }, "title"],
    ["başlık trim sonrası 4 karakter", { title: "   Kısa   " }, "title"],
    ["başlık 81 karakter", { title: "a".repeat(81) }, "title"],
    ["açıklama 9 karakter", { description: "a".repeat(9) }, "description"],
    ["açıklama 501 karakter", { description: "a".repeat(501) }, "description"],
    ["geçersiz kategori", { category: "SPORTS" }, "category"],
    ["küçük harfli kategori", { category: "academic" }, "category"],
    ["başlık eksik", { title: undefined }, "title"],
  ])("%s → 400 VALIDATION_ERROR (details[].field)", async (_label, override, field) => {
    const res = await request(app())
      .post(NEEDS)
      .set("X-Client-Token", TOKEN_A)
      .send({ ...validDraft, ...override });
    expect(res.status).toBe(400);
    expectErrorEnvelope(res.body, "VALIDATION_ERROR");
    const details = res.body.error.details as { field: string; message: string }[];
    expect(Array.isArray(details)).toBe(true);
    expect(details.some((d) => d.field === field)).toBe(true);
  });

  it("sınır değerler (başlık 5 ve 80, açıklama 10 ve 500) kabul edilir", async () => {
    for (const body of [
      { ...validDraft, title: "a".repeat(5), description: "b".repeat(10) },
      { ...validDraft, title: "a".repeat(80), description: "b".repeat(500) },
    ]) {
      const res = await request(app()).post(NEEDS).set("X-Client-Token", TOKEN_A).send(body);
      expect(res.status).toBe(201);
    }
  });

  it("geçersiz form kayıt oluşturmaz (submit_withInvalidForm_doesNothing)", async () => {
    await request(app()).post(NEEDS).set("X-Client-Token", TOKEN_A).send({ ...validDraft, title: "Kısa" });
    const res = await request(app()).get(NEEDS);
    expect(res.body.items).toHaveLength(9);
  });
});

describe("PII filtresi → 422 PII_DETECTED (PiiGuard paritesi)", () => {
  it.each([
    ["telefon (05xx)", { description: "Bana 0532 123 45 67 numarasından ulaşabilirsiniz." }],
    ["telefon (+90)", { title: "Ara: +90 532 123 45 67" }],
    ["telefon (bitişik)", { description: "Whatsapp 5321234567 yazın arkadaşlar." }],
    ["e-posta", { description: "Detaylar için ogrenci.adi@bilecik.edu.tr adresine yazın." }],
    ["TCKN (11 hane)", { description: "Kimlik numaram 12345678901 kayıt için gerekli." }],
    ["öğrenci no (9 hane)", { title: "Öğrenci no 221234567 kart" }],
  ])("%s → 422", async (_label, override) => {
    const res = await request(app())
      .post(NEEDS)
      .set("X-Client-Token", TOKEN_A)
      .send({ ...validDraft, ...override });
    expect(res.status).toBe(422);
    expectErrorEnvelope(res.body, "PII_DETECTED");
    expect(res.body.error.message).toBe(PII_MESSAGE);
    expect(res.body.error.details).toBeUndefined();
  });

  it("PII içeren istek kayıt oluşturmaz", async () => {
    await request(app())
      .post(NEEDS)
      .set("X-Client-Token", TOKEN_A)
      .send({ ...validDraft, description: "Mail at: test.kisi@gmail.com lütfen." });
    const res = await request(app()).get(NEEDS);
    expect(res.body.items).toHaveLength(9);
  });

  it("PII olmayan sayılar (saat, yıl, kısa sayı) yanlış-pozitif üretmez → 201", async () => {
    const res = await request(app())
      .post(NEEDS)
      .set("X-Client-Token", TOKEN_A)
      .send({
        ...validDraft,
        description: "2025-2026 döneminde kütüphane 22.00'de kapanıyor, 3. kattaki 40 masa yetmiyor.",
      });
    expect(res.status).toBe(201);
  });
});

describe("POST /api/v1/needs/:id/support TOGGLE & DELETE idempotent geri al", () => {
  it("POST ekler (+1), ikinci POST geri alır (-1); DELETE idempotent (NeedDetailViewModelTest.toggleSupport)", async () => {
    const before = (await request(app()).get(`${NEEDS}/kutuphane-24-saat`).set("X-Client-Token", TOKEN_A))
      .body as NeedDto;
    expect(before.isSupportedByMe).toBe(false);

    const firstPost = await request(app()).post(`${NEEDS}/kutuphane-24-saat/support`).set("X-Client-Token", TOKEN_A);
    expect(firstPost.status).toBe(200);
    expect(Object.keys(firstPost.body).sort()).toEqual(NEED_DTO_KEYS);
    expect(firstPost.body).toMatchObject({ supportCount: before.supportCount + 1, isSupportedByMe: true });

    // İkinci POST toggle: geri alır
    const secondPost = await request(app()).post(`${NEEDS}/kutuphane-24-saat/support`).set("X-Client-Token", TOKEN_A);
    expect(secondPost.status).toBe(200);
    expect(secondPost.body).toMatchObject({ supportCount: before.supportCount, isSupportedByMe: false });

    // Desteklenmemişken DELETE sayacı azaltmaz
    const noopDelete = await request(app())
      .delete(`${NEEDS}/kutuphane-24-saat/support`)
      .set("X-Client-Token", TOKEN_A);
    expect(noopDelete.status).toBe(200);
    expect(noopDelete.body).toMatchObject({ supportCount: before.supportCount, isSupportedByMe: false });

    const thirdPost = await request(app()).post(`${NEEDS}/kutuphane-24-saat/support`).set("X-Client-Token", TOKEN_A);
    expect(thirdPost.body).toMatchObject({ supportCount: before.supportCount + 1, isSupportedByMe: true });

    const firstDelete = await request(app())
      .delete(`${NEEDS}/kutuphane-24-saat/support`)
      .set("X-Client-Token", TOKEN_A);
    expect(firstDelete.status).toBe(200);
    expect(firstDelete.body).toMatchObject({ supportCount: before.supportCount, isSupportedByMe: false });

    // Tekrarlı DELETE sayacı azaltmaz
    const repeatDelete = await request(app())
      .delete(`${NEEDS}/kutuphane-24-saat/support`)
      .set("X-Client-Token", TOKEN_A);
    expect(repeatDelete.status).toBe(200);
    expect(repeatDelete.body).toMatchObject({ supportCount: before.supportCount, isSupportedByMe: false });
  });

  it("farklı X-Client-Token ilk kullanıcının durumunu bozmaz", async () => {
    const base = (await request(app()).get(`${NEEDS}/teknik-cizim-seti`)).body.supportCount as number;

    await request(app()).post(`${NEEDS}/teknik-cizim-seti/support`).set("X-Client-Token", TOKEN_A);
    const b = await request(app()).post(`${NEEDS}/teknik-cizim-seti/support`).set("X-Client-Token", TOKEN_B);
    expect(b.status).toBe(200);
    expect(b.body).toMatchObject({ supportCount: base + 2, isSupportedByMe: true });

    const bUndo = await request(app()).delete(`${NEEDS}/teknik-cizim-seti/support`).set("X-Client-Token", TOKEN_B);
    expect(bUndo.body).toMatchObject({ supportCount: base + 1, isSupportedByMe: false });

    const aView = await request(app()).get(`${NEEDS}/teknik-cizim-seti`).set("X-Client-Token", TOKEN_A);
    expect(aView.body).toMatchObject({ supportCount: base + 1, isSupportedByMe: true });
  });

  it("sahip kendi desteğini geri alabilir; supportCount negatife düşmez", async () => {
    const created = await createNeed(TOKEN_A);
    const undo = await request(app()).delete(`${NEEDS}/${created.id}/support`).set("X-Client-Token", TOKEN_A);
    expect(undo.body).toMatchObject({ supportCount: 0, isSupportedByMe: false, isMine: true });
    const undoAgain = await request(app()).delete(`${NEEDS}/${created.id}/support`).set("X-Client-Token", TOKEN_A);
    expect(undoAgain.body).toMatchObject({ supportCount: 0, isSupportedByMe: false });
    const redo = await request(app()).post(`${NEEDS}/${created.id}/support`).set("X-Client-Token", TOKEN_A);
    expect(redo.body).toMatchObject({ supportCount: 1, isSupportedByMe: true });
  });

  it("yeni ihtiyaçta sahibin POST'u toggle ile desteği geri alır; supportCount 0'ın altına inmez", async () => {
    const created = await createNeed(TOKEN_A);
    const off = await request(app()).post(`${NEEDS}/${created.id}/support`).set("X-Client-Token", TOKEN_A);
    expect(off.body).toMatchObject({ supportCount: 0, isSupportedByMe: false, isMine: true });
    const del = await request(app()).delete(`${NEEDS}/${created.id}/support`).set("X-Client-Token", TOKEN_A);
    expect(del.body).toMatchObject({ supportCount: 0, isSupportedByMe: false });
    const on = await request(app()).post(`${NEEDS}/${created.id}/support`).set("X-Client-Token", TOKEN_A);
    expect(on.body).toMatchObject({ supportCount: 1, isSupportedByMe: true });
  });

  it("farklı istemcilerden eşzamanlı POST'lar her biri +1 ekler", async () => {
    const base = (await request(app()).get(`${NEEDS}/ev-arkadasi`)).body.supportCount as number;
    const tokens = Array.from({ length: 6 }, (_, i) => `concurrent-support-token-${i}-xxxxxxxx`);
    const many = await Promise.all(
      tokens.map((t) => request(app()).post(`${NEEDS}/ev-arkadasi/support`).set("X-Client-Token", t)),
    );
    for (const r of many) expect(r.status).toBe(200);
    const final = (await request(app()).get(`${NEEDS}/ev-arkadasi`)).body as NeedDto;
    expect(final.supportCount).toBe(base + tokens.length);
    expect(await prisma.needSupport.count({ where: { needId: "ev-arkadasi" } })).toBe(tokens.length);
  });

  it("eşzamanlı aynı istemci toggle (5×POST) ve DELETE (4×) istekleri tutarlı sonuç verir", async () => {
    const base = (await request(app()).get(`${NEEDS}/ev-arkadasi`)).body.supportCount as number;
    const toggles = await Promise.all(
      Array.from({ length: 5 }, () =>
        request(app()).post(`${NEEDS}/ev-arkadasi/support`).set("X-Client-Token", TOKEN_A),
      ),
    );
    // 5 tek sayı → net sonuç: destekli
    for (const r of toggles) expect(r.status).toBe(200);
    const afterAdd = (await request(app()).get(`${NEEDS}/ev-arkadasi`).set("X-Client-Token", TOKEN_A))
      .body as NeedDto;
    const rowsAfterAdd = await prisma.needSupport.count({
      where: { needId: "ev-arkadasi", clientHash: hashClientToken(TOKEN_A) },
    });
    expect(rowsAfterAdd).toBe(1);
    expect(afterAdd.supportCount).toBe(base + 1);
    expect(afterAdd.isSupportedByMe).toBe(true);

    await Promise.all(
      Array.from({ length: 4 }, () =>
        request(app()).delete(`${NEEDS}/ev-arkadasi/support`).set("X-Client-Token", TOKEN_A),
      ),
    );
    const afterRemove = (await request(app()).get(`${NEEDS}/ev-arkadasi`).set("X-Client-Token", TOKEN_A))
      .body as NeedDto;
    const rowsAfterRemove = await prisma.needSupport.count({
      where: { needId: "ev-arkadasi", clientHash: hashClientToken(TOKEN_A) },
    });
    expect(rowsAfterRemove).toBe(0);
    expect(afterRemove.supportCount).toBe(base);
    expect(afterRemove.isSupportedByMe).toBe(false);
  });

  it("POST ve DELETE için token yok → 401, olmayan id → 404, biçimsiz id → 400", async () => {
    for (const method of ["post", "delete"] as const) {
      const noToken = await request(app())[method](`${NEEDS}/kutuphane-24-saat/support`);
      expect(noToken.status).toBe(401);
      expectErrorEnvelope(noToken.body, "CLIENT_TOKEN_REQUIRED");

      const missing = await request(app())[method](`${NEEDS}/olmayan-id/support`).set("X-Client-Token", TOKEN_A);
      expect(missing.status).toBe(404);
      expectErrorEnvelope(missing.body, "NEED_NOT_FOUND");

      const bad = await request(app())[method](`${NEEDS}/${encodeURIComponent("bad id!")}/support`).set(
        "X-Client-Token",
        TOKEN_A,
      );
      expect(bad.status).toBe(400);
      expectErrorEnvelope(bad.body, "VALIDATION_ERROR");
    }
  });
});

describe("PATCH /api/v1/needs/:id/status (sahiplik)", () => {
  it("sahip tüm durumlara geçebilir (geri dönüş dahil), aynı durum tekrar 200", async () => {
    const created = await createNeed(TOKEN_A);
    for (const status of ["IN_PROGRESS", "RESOLVED", "OPEN", "OPEN"] as const) {
      const res = await request(app())
        .patch(`${NEEDS}/${created.id}/status`)
        .set("X-Client-Token", TOKEN_A)
        .send({ status });
      expect(res.status).toBe(200);
      expect(res.body).toMatchObject({ id: created.id, status, isMine: true });
    }
  });

  it("durum değişikliği pulse'a yansır", async () => {
    const created = await createNeed(TOKEN_A);
    await request(app())
      .patch(`${NEEDS}/${created.id}/status`)
      .set("X-Client-Token", TOKEN_A)
      .send({ status: "RESOLVED" });
    const list = (await request(app()).get(NEEDS)).body as NeedListResponse;
    expect(list.pulse).toEqual({ openCount: 5, inProgressCount: 2, resolvedCount: 3 });
    expectSortedLikeHome(list.items);
  });

  it("başka token → 403 FORBIDDEN_NOT_OWNER ve durum değişmez", async () => {
    const created = await createNeed(TOKEN_A);
    const res = await request(app())
      .patch(`${NEEDS}/${created.id}/status`)
      .set("X-Client-Token", TOKEN_B)
      .send({ status: "RESOLVED" });
    expect(res.status).toBe(403);
    expectErrorEnvelope(res.body, "FORBIDDEN_NOT_OWNER");
    expect(res.body.error.details).toBeUndefined();

    const after = await request(app()).get(`${NEEDS}/${created.id}`);
    expect(after.body.status).toBe("OPEN");
  });

  it("seed kaydını hiçbir istemci güncelleyemez (updateStatus_onOthersNeed_showsError)", async () => {
    const res = await request(app())
      .patch(`${NEEDS}/kutuphane-24-saat/status`)
      .set("X-Client-Token", TOKEN_A)
      .send({ status: "RESOLVED" });
    expect(res.status).toBe(403);
    expectErrorEnvelope(res.body, "FORBIDDEN_NOT_OWNER");
    const after = await request(app()).get(`${NEEDS}/kutuphane-24-saat`);
    expect(after.body.status).toBe("OPEN");
  });

  it("token yok → 401, geçersiz status → 400, olmayan id → 404 (sahiplikten önce)", async () => {
    const created = await createNeed(TOKEN_A);

    const noToken = await request(app()).patch(`${NEEDS}/${created.id}/status`).send({ status: "RESOLVED" });
    expect(noToken.status).toBe(401);
    expectErrorEnvelope(noToken.body, "CLIENT_TOKEN_REQUIRED");

    for (const body of [{ status: "DONE" }, { status: "resolved" }, {}]) {
      const res = await request(app())
        .patch(`${NEEDS}/${created.id}/status`)
        .set("X-Client-Token", TOKEN_A)
        .send(body);
      expect(res.status).toBe(400);
      expectErrorEnvelope(res.body, "VALIDATION_ERROR");
    }

    const missing = await request(app())
      .patch(`${NEEDS}/olmayan-id/status`)
      .set("X-Client-Token", TOKEN_B)
      .send({ status: "RESOLVED" });
    expect(missing.status).toBe(404);
    expectErrorEnvelope(missing.body, "NEED_NOT_FOUND");
  });
});
