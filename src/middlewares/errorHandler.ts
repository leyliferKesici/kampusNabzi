// src/middlewares/errorHandler.ts
//
// Merkezi hata yakalayıcı. Tüm yanıtlar `{ error: { code, message, details? } }` zarfındadır.
// Beklenmeyen hatalarda stack trace yalnızca sunucu loguna yazılır; istemciye sızmaz.
import type { ErrorRequestHandler, NextFunction, Request, RequestHandler, Response } from "express";
import { AppError, ErrorCodes, ErrorMessages, isAppError } from "../errors/AppError";

interface WireDetail {
  field: string;
  message: string;
}

/** Sözleşmedeki (`ErrorDetail.field`) biçime çevirir. */
function toWire(error: AppError): {
  error: { code: string; message: string; details?: WireDetail[] };
} {
  return {
    error: {
      code: error.code,
      message: error.message,
      ...(error.details
        ? { details: error.details.map((d) => ({ field: d.field, message: d.message })) }
        : {}),
    },
  };
}

/** body-parser / http-errors kaynaklı istemci hataları (bozuk JSON, aşırı büyük gövde vb.). */
function isClientParseError(err: unknown): err is { type?: string; status: number } {
  if (typeof err !== "object" || err === null) return false;
  const status = (err as { status?: unknown }).status;
  const expose = (err as { expose?: unknown }).expose;
  return typeof status === "number" && status >= 400 && status < 500 && expose === true;
}

export const notFoundHandler: RequestHandler = (_req: Request, _res: Response, next: NextFunction) => {
  next(AppError.of(ErrorCodes.ROUTE_NOT_FOUND));
};

export const errorHandler: ErrorRequestHandler = (err: unknown, _req, res, next) => {
  if (res.headersSent) {
    next(err);
    return;
  }

  if (isAppError(err)) {
    res.status(err.status).json(toWire(err));
    return;
  }

  if (isClientParseError(err)) {
    const wrapped = AppError.of(
      ErrorCodes.VALIDATION_ERROR,
      err.type === "entity.parse.failed" ? "İstek gövdesi geçerli bir JSON değil." : undefined,
    );
    res.status(400).json(toWire(wrapped));
    return;
  }

  // Beklenmeyen hata: yalnızca sunucu logu (istek gövdesi/başlıkları asla loglanmaz).
  const stack = err instanceof Error ? (err.stack ?? err.message) : String(err);
  console.error(`[errorHandler] Beklenmeyen hata:\n${stack}`);

  res.status(500).json({
    error: { code: ErrorCodes.INTERNAL_ERROR, message: ErrorMessages.INTERNAL_ERROR },
  });
};
