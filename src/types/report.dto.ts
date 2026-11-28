import type { ReportReason, ReportTargetType } from "../schemas/report.schema";

/** POST /api/v1/reports yanıtı (201). */
export interface CreateReportResponse {
  id: string;
  createdAtMillis: number;
}

/**
 * Yönetici bildirim satırı. Ham clientHash/ownerHash HİÇBİR alanda yer almaz;
 * kişiler yalnızca takma kodla (`#A7F3K2`) görünür. Öğrenci yanıtlarında ASLA yer almaz.
 */
export interface ReportDto {
  id: string;
  targetType: ReportTargetType;
  /** APP bildirimlerinde null. */
  targetId: string | null;
  /** NEED → title, CLUB → name, EVENT → title; içerik silindiyse veya APP ise null. */
  targetTitle: string | null;
  reason: ReportReason;
  description: string;
  reporterCode: string;
  /** Bu reporterHash'in TOPLAM bildirim sayısı (tüm durumlar). */
  reporterReportCount: number;
  /** Resmi/sahipsiz içerik ve APP'de null. */
  authorCode: string | null;
  /** Bu authorHash hakkındaki TOPLAM bildirim sayısı (tüm durumlar); authorHash null ise 0. */
  authorReportedCount: number;
  createdAtMillis: number;
}

/** GET /api/v1/admin/reports (yalnızca OPEN, createdAtMillis DESC). */
export interface AdminReportListResponse {
  items: ReportDto[];
}
