import type { NextFunction, Request, Response } from "express";
import { AppError, ErrorCodes } from "../errors/AppError";
import { detectPii } from "../utils/piiGuard";

/**
 * `req.body` içindeki metin alanlarında (`title`, `description`, `name`, `location`) PII varsa
 * `422 PII_DETECTED`.
 * Alanlar tek tek taranır (iki alanın birleşiminden doğan sahte eşleşmeleri önlemek için).
 * Yalnızca string alanlar taranır; tip/uzunluk doğrulaması `validate` middleware'inin işidir.
 *
 * Güvenlik: tespit edilen metin/tür ne hataya ne loga yazılır.
 */
export function piiGuard(req: Request, _res: Response, next: NextFunction): void {
  const body: unknown = req.body;
  if (typeof body === "object" && body !== null) {
    const { title, description, name, location } = body as {
      title?: unknown;
      description?: unknown;
      name?: unknown;
      location?: unknown;
    };
    for (const field of [title, description, name, location]) {
      if (typeof field === "string" && detectPii(field).length > 0) {
        throw AppError.of(ErrorCodes.PII_DETECTED);
      }
    }
  }
  next();
}
