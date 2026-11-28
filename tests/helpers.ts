import { createHmac } from "node:crypto";
import request from "supertest";
import type { Express } from "express";
import { createApp } from "../src/app";
import type { NeedDto } from "../src/types/need.dto";

/** 16–128 karakter aralığında, birbirinden farklı anonim istemci anahtarları. */
export const TOKEN_A = "test-client-token-aaaaaaaaaaaaaaaa";
export const TOKEN_B = "test-client-token-bbbbbbbbbbbbbbbb";

export const SEED_IDS = [
  "kutuphane-24-saat",
  "aksam-servisi",
  "sokak-lambalari",
  "tasarimci-araniyor",
  "diferansiyel-calisma-grubu",
  "teknik-cizim-seti",
  "ev-arkadasi",
  "vejetaryen-menu",
  "mama-istasyonu",
] as const;

export const PII_MESSAGE =
  "Kişisel bilgi paylaşma: Ad, öğrenci numarası, e-posta veya telefon yazmana gerek yok. İhtiyacın anonim olarak paylaşılır.";

/** NeedDto'da bulunması gereken alanlar (Android `Need`). */
export const NEED_DTO_KEYS = [
  "category",
  "createdAtMillis",
  "description",
  "id",
  "isMine",
  "isSupportedByMe",
  "status",
  "supportCount",
  "title",
].sort();

let cachedApp: Express | undefined;
export function app(): Express {
  cachedApp ??= createApp();
  return cachedApp;
}

export const validDraft = {
  title: "Hafta sonu kütüphane açık olsun",
  description: "Sınav dönemi dışında da hafta sonları çalışma salonu açık kalmalı.",
  category: "ACADEMIC",
};

export async function createNeed(token: string, body: Record<string, unknown> = validDraft): Promise<NeedDto> {
  const res = await request(app()).post("/api/v1/needs").set("X-Client-Token", token).send(body);
  if (res.status !== 201) {
    throw new Error(`createNeed beklenmeyen durum: ${res.status} ${JSON.stringify(res.body)}`);
  }
  return res.body as NeedDto;
}

/** Test yönetici anahtarı (vitest.config.ts → ADMIN_KEY). */
export const ADMIN_KEY =
  process.env["ADMIN_KEY"] ?? process.env["ADMIN_API_KEY"] ?? "test-admin-key-0123456789-abcdefghijklmnopqrstuvwxyz";

/** Android `ClubDraft` uyumlu geçerli kulüp taslağı. */
export const validClubDraft = {
  name: "BŞEÜ Yazılım Topluluğu",
  description: "Kampüste yazılım geliştirme, açık kaynak ve hackathon etkinlikleri düzenleyen kulüp.",
  category: "TECHNOLOGY",
  memberCount: 42,
  links: [
    { type: "INSTAGRAM", url: "https://instagram.com/bseu_yazilim" },
    { type: "WHATSAPP", url: "https://chat.whatsapp.com/AbCdEf123456GhIj" },
  ],
};

export function futureMillis(offsetHours = 24): number {
  return Date.now() + offsetHours * 60 * 60 * 1000;
}

export async function createClubAs(
  token: string,
  override: Record<string, unknown> = {},
): Promise<Record<string, unknown> & { id: string }> {
  const res = await request(app())
    .post("/api/v1/clubs")
    .set("X-Client-Token", token)
    .send({ ...validClubDraft, ...override });
  if (res.status !== 201) {
    throw new Error(`createClubAs beklenmeyen durum: ${res.status} ${JSON.stringify(res.body)}`);
  }
  return res.body as Record<string, unknown> & { id: string };
}

export async function createEventAs(
  token: string,
  clubId: string,
  override: Record<string, unknown> = {},
): Promise<Record<string, unknown> & { id: string }> {
  const res = await request(app())
    .post("/api/v1/events")
    .set("X-Client-Token", token)
    .send({
      clubId,
      title: "Kotlin Atölyesi",
      description: "Android uygulama geliştirme temelleri ve Jetpack Compose atölyesi.",
      location: "Mühendislik Konferans Salonu",
      startsAtMillis: futureMillis(24),
      ...override,
    });
  if (res.status !== 201) {
    throw new Error(`createEventAs beklenmeyen durum: ${res.status} ${JSON.stringify(res.body)}`);
  }
  return res.body as Record<string, unknown> & { id: string };
}

const RFC4648 = "ABCDEFGHIJKLMNOPQRSTUVWXYZ234567";

/** Bağımsız RFC 4648 base32 kodlayıcı (padding yok) — pseudonym doğrulaması için. */
export function base32(buf: Uint8Array): string {
  let bits = 0;
  let value = 0;
  let out = "";
  for (const byte of buf) {
    value = ((value << 8) | byte) & 0xffff;
    bits += 8;
    while (bits >= 5) {
      out += RFC4648[(value >>> (bits - 5)) & 31];
      bits -= 5;
    }
  }
  if (bits > 0) out += RFC4648[(value << (5 - bits)) & 31];
  return out;
}

/** Bildir v2 §1 takma kod formülünün bağımsız referans hesabı. */
export function expectedPseudonym(hash: string): string {
  const pepper = process.env["SERVER_PEPPER"] ?? "";
  const mac = createHmac("sha256", pepper).update(`pseudonym:${hash}`).digest();
  return `#${base32(mac).slice(0, 6).toUpperCase()}`;
}
