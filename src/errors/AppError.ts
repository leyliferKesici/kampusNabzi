/**
 * Merkezi hata modeli. Tüm katmanlar (middleware, service, repository) iş/yetki/doğrulama
 * hatalarını `throw new AppError(status, code, message, details?)` ile fırlatır; tek yakalayıcı
 * `src/middlewares/errorHandler.ts` bunu `ErrorResponse` zarfına çevirir.
 */
import type { ErrorCode, ErrorDetail, ErrorResponse } from "../types/need.dto";

// Sözleşme tipleri tek kaynaktan (src/types/need.dto.ts) gelir; eski import yolları için yeniden dışa açılır.
export type { ErrorCode, ErrorDetail, ErrorResponse };

/** Android'in bildiği hata kodları (+ `ROUTE_NOT_FOUND`: tanımsız uç nokta için). */
export const ErrorCodes = {
  VALIDATION_ERROR: "VALIDATION_ERROR",
  CLIENT_TOKEN_REQUIRED: "CLIENT_TOKEN_REQUIRED",
  ADMIN_AUTH_REQUIRED: "ADMIN_AUTH_REQUIRED",
  PII_DETECTED: "PII_DETECTED",
  FORBIDDEN_NOT_OWNER: "FORBIDDEN_NOT_OWNER",
  CANNOT_REPORT_OWN: "CANNOT_REPORT_OWN",
  NEED_NOT_FOUND: "NEED_NOT_FOUND",
  CLUB_NOT_FOUND: "CLUB_NOT_FOUND",
  EVENT_NOT_FOUND: "EVENT_NOT_FOUND",
  REPORT_NOT_FOUND: "REPORT_NOT_FOUND",
  ROUTE_NOT_FOUND: "ROUTE_NOT_FOUND",
  ALREADY_REPORTED: "ALREADY_REPORTED",
  RATE_LIMITED: "RATE_LIMITED",
  INTERNAL_ERROR: "INTERNAL_ERROR",
} as const satisfies Record<ErrorCode, ErrorCode>;

/** Her hata kodunun varsayılan HTTP durumu. */
export const ErrorStatus: Readonly<Record<ErrorCode, number>> = {
  VALIDATION_ERROR: 400,
  CLIENT_TOKEN_REQUIRED: 401,
  ADMIN_AUTH_REQUIRED: 401,
  PII_DETECTED: 422,
  FORBIDDEN_NOT_OWNER: 403,
  CANNOT_REPORT_OWN: 403,
  NEED_NOT_FOUND: 404,
  CLUB_NOT_FOUND: 404,
  EVENT_NOT_FOUND: 404,
  REPORT_NOT_FOUND: 404,
  ROUTE_NOT_FOUND: 404,
  ALREADY_REPORTED: 409,
  RATE_LIMITED: 429,
  INTERNAL_ERROR: 500,
};

/** Her hata kodunun varsayılan, kullanıcıya gösterilebilir Türkçe mesajı. */
export const ErrorMessages: Readonly<Record<ErrorCode, string>> = {
  VALIDATION_ERROR: "Gönderilen bilgiler geçersiz.",
  CLIENT_TOKEN_REQUIRED: "İşlem için geçerli bir X-Client-Token başlığı gereklidir.",
  ADMIN_AUTH_REQUIRED: "Yönetici işlemi için geçerli bir X-Admin-Key başlığı gereklidir.",
  PII_DETECTED:
    "Kişisel bilgi paylaşma: Ad, öğrenci numarası, e-posta veya telefon yazmana gerek yok. İhtiyacın anonim olarak paylaşılır.",
  FORBIDDEN_NOT_OWNER: "Yalnızca ihtiyacın sahibi durumunu değiştirebilir.",
  CANNOT_REPORT_OWN: "Kendi paylaşımını bildiremezsin.",
  NEED_NOT_FOUND: "Bu ihtiyaç bulunamadı. Kaldırılmış olabilir.",
  CLUB_NOT_FOUND: "Bu kulüp bulunamadı. Kaldırılmış olabilir.",
  EVENT_NOT_FOUND: "Bu etkinlik bulunamadı. Kaldırılmış olabilir.",
  REPORT_NOT_FOUND: "Bildirim bulunamadı.",
  ROUTE_NOT_FOUND: "İstenen uç nokta bulunamadı.",
  ALREADY_REPORTED: "Bu içeriği zaten bildirdin; yönetici inceleyecek.",
  RATE_LIMITED: "Çok fazla istek gönderdin. Lütfen biraz bekleyip tekrar dene.",
  INTERNAL_ERROR: "Beklenmeyen bir hata oluştu. Lütfen daha sonra tekrar dene.",
};

export class AppError extends Error {
  readonly status: number;
  readonly code: ErrorCode;
  readonly details?: ErrorDetail[];

  constructor(status: number, code: ErrorCode, message: string, details?: ErrorDetail[]) {
    super(message);
    this.name = "AppError";
    this.status = status;
    this.code = code;
    if (details !== undefined && details.length > 0) {
      this.details = details;
    }
    // ES2022 hedefinde gerekmez ama alt sınıflama/transpile senaryolarında güvenli.
    Object.setPrototypeOf(this, new.target.prototype);
  }

  /** Varsayılan durum ve mesajla kısa yol: `throw AppError.of(ErrorCodes.NEED_NOT_FOUND)`. */
  static of(code: ErrorCode, message?: string, details?: ErrorDetail[]): AppError {
    return new AppError(ErrorStatus[code], code, message ?? ErrorMessages[code], details);
  }

  /** JSON zarfı. `errorHandler` ve `rateLimiter` bunu kullanır. */
  toResponse(): ErrorResponse {
    return {
      error: {
        code: this.code,
        message: this.message,
        ...(this.details ? { details: this.details } : {}),
      },
    };
  }
}

// --- Kısa yol yardımcıları (AppError.of ile aynı sonucu verir) ---

export function notFound(message?: string): AppError {
  return AppError.of(ErrorCodes.NEED_NOT_FOUND, message);
}

export function forbiddenNotOwner(): AppError {
  return AppError.of(ErrorCodes.FORBIDDEN_NOT_OWNER);
}

export function clientTokenRequired(): AppError {
  return AppError.of(ErrorCodes.CLIENT_TOKEN_REQUIRED);
}

export function piiDetected(): AppError {
  return AppError.of(ErrorCodes.PII_DETECTED);
}

export function validationError(details: ErrorDetail[], message?: string): AppError {
  return AppError.of(ErrorCodes.VALIDATION_ERROR, message ?? details[0]?.message, details);
}

export function isAppError(err: unknown): err is AppError {
  return err instanceof AppError;
}
