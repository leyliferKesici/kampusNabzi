import type { NextFunction, Request, Response } from "express";
import { AppError, ErrorCodes } from "../errors/AppError";
import { hashClientToken } from "../utils/crypto";

/** X-Client-Token uzunluk sınırları (trim sonrası). */
export const CLIENT_TOKEN_MIN_LENGTH = 16;
export const CLIENT_TOKEN_MAX_LENGTH = 128;

const CLIENT_TOKEN_HEADER = "x-client-token";

/** Boşluksuz, yazdırılabilir ASCII (UUID-UUID gibi). Tekrarlı başlıklar ", " ile birleştiği için reddedilir. */
const CLIENT_TOKEN_CHARSET = /^[\x21-\x7E]+$/;

/** Başlıktan geçerli `X-Client-Token` değerini (silmeden) çıkarır; geçersizse `undefined`. */
export function extractValidClientToken(req: Request): string | undefined {
  const raw = req.headers[CLIENT_TOKEN_HEADER];
  if (typeof raw !== "string") {
    return undefined;
  }
  const token = raw.trim();
  if (
    token.length < CLIENT_TOKEN_MIN_LENGTH ||
    token.length > CLIENT_TOKEN_MAX_LENGTH ||
    !CLIENT_TOKEN_CHARSET.test(token)
  ) {
    return undefined;
  }
  return token;
}

/**
 * İsteğin başlığından geçerli bir token çıkarıp `req.clientHash` üretir.
 * Geçerli token yoksa `undefined` döner ve hiçbir şey fırlatmaz.
 * Başarıda ham token istekten silinir: sonraki katmanlar/loglayıcılar göremez.
 */
function resolveClientHash(req: Request): string | undefined {
  if (req.clientHash) {
    return req.clientHash;
  }
  const token = extractValidClientToken(req);
  if (!token) {
    return undefined;
  }
  const hash = hashClientToken(token);
  delete req.headers[CLIENT_TOKEN_HEADER];
  return hash;
}

/** Okuma uç noktaları: token varsa ve geçerliyse `req.clientHash` set edilir, yoksa anonim misafir olarak devam. */
export function optionalClientIdentity(req: Request, _res: Response, next: NextFunction): void {
  const hash = resolveClientHash(req);
  if (hash) {
    req.clientHash = hash;
  }
  next();
}

/** Yazma uç noktaları: token yoksa/geçersizse `401 CLIENT_TOKEN_REQUIRED`. Tek başına da çalışır. */
export function requireClientIdentity(req: Request, _res: Response, next: NextFunction): void {
  const hash = resolveClientHash(req);
  if (!hash) {
    throw AppError.of(ErrorCodes.CLIENT_TOKEN_REQUIRED);
  }
  req.clientHash = hash;
  next();
}
