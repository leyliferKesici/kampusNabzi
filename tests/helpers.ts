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
