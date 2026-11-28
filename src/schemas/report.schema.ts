// src/schemas/report.schema.ts
//
// "Bildir" (içerik şikâyeti) şemaları. Zero-PII: gövde yalnızca sabit bir sebep kodu taşır;
// serbest metin alanı YOKTUR (Zod bilinmeyen alanları atar, ör. `note` saklanmaz).
import { z } from "zod";

export const REPORT_REASONS = ["SPAM", "OFFENSIVE", "PERSONAL_INFO", "MISLEADING", "OTHER"] as const;

export const REPORT_TARGET_TYPES = ["NEED", "CLUB", "EVENT"] as const;

export const ReportReasonSchema = z.enum(REPORT_REASONS, {
  errorMap: () => ({ message: "Geçersiz bildirim sebebi." }),
});

export const ReportTargetTypeSchema = z.enum(REPORT_TARGET_TYPES, {
  errorMap: () => ({ message: "Geçersiz bildirim hedef türü." }),
});

export type ReportReason = z.infer<typeof ReportReasonSchema>;
export type ReportTargetType = z.infer<typeof ReportTargetTypeSchema>;

/** POST /needs|clubs|events/:id/report gövdesi. */
export const reportBody = z.object({
  reason: ReportReasonSchema,
});

export type ReportBody = z.infer<typeof reportBody>;

const REPORT_TARGET_ID_PATTERN = /^[A-Za-z0-9_-]{1,64}$/;

/** DELETE /admin/reports/:targetType/:targetId yol parametreleri. */
export const adminReportTargetParams = z.object({
  targetType: ReportTargetTypeSchema,
  targetId: z
    .string({ required_error: "Hedef kimliği zorunludur." })
    .regex(REPORT_TARGET_ID_PATTERN, "Geçersiz hedef kimliği."),
});

export type AdminReportTargetParams = z.infer<typeof adminReportTargetParams>;
