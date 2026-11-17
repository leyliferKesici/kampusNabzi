import type { Request, Response } from "express";
import { rateLimit } from "express-rate-limit";
import { env } from "../config/env";
import { AppError, ErrorCodes } from "../errors/AppError";

/**
 * Anahtar = istemci IP'si (varsayılan keyGenerator; `trust proxy` app.ts'te ayarlanır).
 * X-Client-Token ile anahtarlamıyoruz: token'ı her istekte değiştiren biri limiti aşardı.
 *
 * NODE_ENV=test iken devre dışıdır (`skip`).
 */
const isTest = (): boolean => env.NODE_ENV === "test";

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
  handler: rateLimited,
} as const;

/** GET uç noktaları için genel sınır (RATE_LIMIT_MAX / pencere). */
export const readLimiter = rateLimit({ ...common, limit: env.RATE_LIMIT_MAX });

/** POST/PATCH yazma uç noktaları için daha sıkı sınır (RATE_LIMIT_WRITE_MAX / pencere). */
export const writeLimiter = rateLimit({ ...common, limit: env.RATE_LIMIT_WRITE_MAX });
