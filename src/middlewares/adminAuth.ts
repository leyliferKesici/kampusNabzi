import { timingSafeEqual } from "node:crypto";
import type { NextFunction, Request, Response } from "express";
import { env } from "../config/env";
import { AppError, ErrorCodes } from "../errors/AppError";

const ADMIN_KEY_HEADER = "x-admin-key";

/**
 * Yönetici doğrulaması: `X-Admin-Key` başlığını `env.ADMIN_KEY` ile sabit zamanlı
 * karşılaştırır. Başlık okunur okunmaz silinir, böylece sonraki katmanlara/loglara
 * sızmaz. Beklenen ya da sunulan anahtar hiçbir hata/log çıktısına yazılmaz.
 */
export function requireAdminAuth(req: Request, _res: Response, next: NextFunction): void {
  const raw = req.headers[ADMIN_KEY_HEADER];
  delete req.headers[ADMIN_KEY_HEADER];

  const expectedKey = env.ADMIN_KEY;
  if (!expectedKey || typeof raw !== "string") {
    throw AppError.of(ErrorCodes.ADMIN_AUTH_REQUIRED);
  }

  const provided = Buffer.from(raw.trim(), "utf8");
  const expected = Buffer.from(expectedKey, "utf8");
  if (provided.length === 0 || provided.length !== expected.length || !timingSafeEqual(provided, expected)) {
    throw AppError.of(ErrorCodes.ADMIN_AUTH_REQUIRED);
  }

  next();
}
