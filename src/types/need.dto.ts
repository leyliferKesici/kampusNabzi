// src/types/need.dto.ts
//
// HTTP yanıt tipleri. Alan adları Android `bilecik.kampusnabzi.data.model.Need`
// ile birebir aynıdır (camelCase). Sözleşme: docs/api-contract.md
import type { NeedCategory, NeedStatus } from "../schemas/need.schema";

/** Kotlin `data class Need` karşılığı. */
export interface NeedDto {
  id: string;
  title: string;
  description: string;
  category: NeedCategory;
  status: NeedStatus;
  /** Tamsayı, >= 0. Yeni ihtiyaçta 1 (sahibi ilk destekçidir). */
  supportCount: number;
  isSupportedByMe: boolean;
  isMine: boolean;
  /**
   * Unix epoch milisaniye (Kotlin `Long`). Prisma'da `BigInt` tutulur;
   * JSON'a yazmadan önce mutlaka `Number(entity.createdAtMillis)` yapılmalıdır.
   */
  createdAtMillis: number;
}

/** "Kampüsün Nabzı" özet kartı. Kategori filtresinden bağımsız, tüm ihtiyaçların toplamı. */
export interface PulseSummaryDto {
  openCount: number;
  inProgressCount: number;
  resolvedCount: number;
}

/** GET /api/v1/needs yanıtı (Kotlin `NeedsListResponse`). */
export interface NeedListResponse {
  items: NeedDto[];
  pulse: PulseSummaryDto;
}

/** Kotlin tarafındaki `NeedsListResponse` adıyla eşleşen takma ad. */
export type NeedsListResponse = NeedListResponse;

/** Sözleşmedeki tüm hata kodları. */
export type ErrorCode =
  | "VALIDATION_ERROR" // 400
  | "CLIENT_TOKEN_REQUIRED" // 401
  | "ADMIN_AUTH_REQUIRED" // 401
  | "FORBIDDEN_NOT_OWNER" // 403
  | "CANNOT_REPORT_OWN" // 403
  | "NEED_NOT_FOUND" // 404
  | "CLUB_NOT_FOUND" // 404
  | "EVENT_NOT_FOUND" // 404
  | "REPORT_NOT_FOUND" // 404
  | "ROUTE_NOT_FOUND" // 404
  | "ALREADY_REPORTED" // 409
  | "PII_DETECTED" // 422
  | "RATE_LIMITED" // 429
  | "INTERNAL_ERROR"; // 500

/** Zod doğrulama hatası ayrıntısı (yalnızca VALIDATION_ERROR'da dolu). */
export interface ErrorDetail {
  /** Hatalı alanın yolu, ör. "title", "category", "id". */
  field: string;
  message: string;
}

/** Tüm hata yanıtlarının standart zarfı. */
export interface ErrorResponse {
  error: {
    code: ErrorCode;
    message: string;
    details?: ErrorDetail[];
  };
}

/** GET /api/v1/health yanıtı. */
export interface HealthResponse {
  status: "ok";
  db: "up" | "down";
}
