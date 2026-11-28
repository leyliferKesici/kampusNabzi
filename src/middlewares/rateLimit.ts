import type { Request, Response } from "express";
import { rateLimit } from "express-rate-limit";
import { env } from "../config/env";
import { AppError, ErrorCodes } from "../errors/AppError";
import { hashClientToken } from "../utils/crypto";
import { extractValidClientToken } from "./clientIdentity";

/**
 * Anahtar = `<ip>:<istemciÖzeti>` (token yoksa `<ip>:anon`).
 * Kampüs Wi-Fi'ında herkes aynı IP'den çıktığı için yalnızca IP bazlı sınır
 * yoğun saatlerde tüm kampüsü 429'a düşürür; IP + istemci özeti birleşimi
 * farklı öğrencilerin birbirinin kotasını tüketmesini engeller.
 *
 * NODE_ENV=test iken devre dışıdır (`skip`).
 */
const isTest = (): boolean => env.NODE_ENV === "test";

export function rateLimitKeyGenerator(req: Request): string {
  const ip = req.ip || "unknown";
  if (req.clientHash) {
    return `${ip}:${req.clientHash}`;
  }
  const token = extractValidClientToken(req);
  if (token) {
    return `${ip}:${hashClientToken(token)}`;
  }
  return `${ip}:anon`;
}

/** `adminLimiter` anahtarı: `ip:hash(X-Client-Token)`, token yoksa `ip:anon` (istemci anahtarıyla aynı biçim). */
export function adminLimiterKeyGenerator(req: Request): string {
  return rateLimitKeyGenerator(req);
}

/** `adminIpLimiter` anahtarı: yalnızca IP. */
export function adminIpKeyGenerator(req: Request): string {
  return req.ip || "unknown";
}

/** Standart hata zarfıyla 429 RATE_LIMITED. Retry-After başlığını kütüphane zaten yazar. */
function rateLimited(_req: Request, res: Response): void {
  const error = AppError.of(ErrorCodes.RATE_LIMITED);
  res.status(error.status).json(error.toResponse());
}

const common = {
  windowMs: env.RATE_LIMIT_WINDOW_MS,
  standardHeaders: true,
  legacyHeaders: false,
  skip: isTest,
  keyGenerator: rateLimitKeyGenerator,
  handler: rateLimited,
} as const;

/** GET uç noktaları için genel sınır (RATE_LIMIT_MAX / pencere). */
export const readLimiter = rateLimit({ ...common, limit: env.RATE_LIMIT_MAX });

/** POST/PATCH/DELETE yazma uç noktaları için daha sıkı sınır (RATE_LIMIT_WRITE_MAX / pencere). */
export const writeLimiter = rateLimit({ ...common, limit: env.RATE_LIMIT_WRITE_MAX });

/**
 * "Bildir" sınırı: istemci başına (anahtar `ip:clientHash`, token yoksa `ip:anon`) pencerede
 * `REPORT_RATE_LIMIT_MAX` bildirim (varsayılan saatte 10). Zincirde ilk sırada (429 önce gelir).
 */
export const reportLimiter = rateLimit({
  ...common,
  windowMs: env.REPORT_RATE_LIMIT_WINDOW_MS,
  limit: env.REPORT_RATE_LIMIT_MAX,
});

/**
 * Yönetici uçları için kaba kuvvet koruması, katman 1: anahtar `ip:hash(X-Client-Token)`
 * (token yoksa/geçersizse `ip:anon`) ve yalnızca BAŞARISIZ (status >= 400) denemeleri sayar;
 * başarılı istekler kotayı tüketmez. Zincirde `adminIpLimiter`'dan SONRA, `requireAdminAuth`'tan
 * ÖNCE konmalıdır. NODE_ENV=test iken devre dışıdır. Aşımda standart 429 RATE_LIMITED zarfı döner.
 * Ham token anahtara/loga girmez (yalnızca `hashClientToken` özeti).
 */
export const adminLimiter = rateLimit({
  windowMs: env.ADMIN_RATE_LIMIT_WINDOW_MS,
  limit: env.ADMIN_RATE_LIMIT_MAX,
  standardHeaders: true,
  legacyHeaders: false,
  skip: isTest,
  skipSuccessfulRequests: true,
  keyGenerator: adminLimiterKeyGenerator,
  handler: rateLimited,
});

/**
 * Katman 2 (geniş emniyet): yalnızca IP, yalnızca BAŞARISIZ denemeler, `ADMIN_IP_RATE_LIMIT_MAX`
 * (varsayılan 50). Her denemede farklı X-Client-Token göndererek `adminLimiter`'ı aşmayı engeller.
 */
export const adminIpLimiter = rateLimit({
  windowMs: env.ADMIN_RATE_LIMIT_WINDOW_MS,
  limit: env.ADMIN_IP_RATE_LIMIT_MAX,
  standardHeaders: true,
  legacyHeaders: false,
  skip: isTest,
  skipSuccessfulRequests: true,
  keyGenerator: adminIpKeyGenerator,
  handler: rateLimited,
});
