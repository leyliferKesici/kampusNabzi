import type { ReportReason, ReportTargetType } from "../schemas/report.schema";

/** Yönetici bildirim özeti: hedef başına tek satır. Öğrenci yanıtlarında ASLA yer almaz. */
export interface ReportSummaryDto {
  targetType: ReportTargetType;
  targetId: string;
  /** NEED → title, CLUB → name, EVENT → title */
  title: string;
  reportCount: number;
  /** Sebep başına adet; yalnızca en az 1 bildirimi olan sebepler yer alır. */
  reasons: Partial<Record<ReportReason, number>>;
  lastReportedAtMillis: number;
}

/** GET /api/v1/admin/reports */
export interface AdminReportListResponse {
  items: ReportSummaryDto[];
}
