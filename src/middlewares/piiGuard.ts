import type { NextFunction, Request, Response } from "express";
import { AppError, ErrorCodes } from "../errors/AppError";
import { detectPii } from "../utils/piiGuard";

/**
 * `req.body.title` / `req.body.description` içinde PII varsa `422 PII_DETECTED`.
 * Alanlar tek tek taranır (iki alanın birleşiminden doğan sahte eşleşmeleri önlemek için).
 * Yalnızca string alanlar taranır; tip/uzunluk doğrulaması `validate` middleware'inin işidir.
 *
 * Güvenlik: tespit edilen metin/tür ne hataya ne loga yazılır.
 */
export function piiGuard(req: Request, _res: Response, next: NextFunction): void {
  const body: unknown = req.body;
  if (typeof body === "object" && body !== null) {
    const { title, description } = body as { title?: unknown; description?: unknown };
    for (const field of [title, description]) {
      if (typeof field === "string" && detectPii(field).length > 0) {
        throw AppError.of(ErrorCodes.PII_DETECTED);
      }
    }
  }
  next();
}
