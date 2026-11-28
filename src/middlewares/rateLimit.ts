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
 * Yönetici uçları için kaba kuvvet koruması: yalnızca IP bazlı (istemci özeti yok) ve
 * yalnızca BAŞARISIZ (status >= 400) denemeleri sayar; başarılı istekler kotayı tüketmez.
 * Zincirde `requireAdminAuth`'tan ÖNCE konmalıdır. NODE_ENV=test iken devre dışıdır.
 * Aşımda standart 429 RATE_LIMITED zarfı döner; anahtar/başlık hiçbir yerde loglanmaz.
 */
export const adminLimiter = rateLimit({
  windowMs: env.ADMIN_RATE_LIMIT_WINDOW_MS,
  limit: env.ADMIN_RATE_LIMIT_MAX,
  standardHeaders: true,
  legacyHeaders: false,
  skip: isTest,
  skipSuccessfulRequests: true,
  keyGenerator: (req: Request): string => req.ip || "unknown",
  handler: rateLimited,
});
