// src/schemas/report.schema.ts
//
// "Bildir" v2 şemaları. Gövde: { targetType, targetId?, reason, description }.
// `description` serbest metindir: trim sonrası 10–300 karakter ve piiGuard'dan geçer (422).
import { z } from "zod";

export const REPORT_TARGET_TYPES = ["NEED", "CLUB", "EVENT", "APP"] as const;

/** İçerik (NEED/CLUB/EVENT) bildirim sebepleri. */
export const CONTENT_REPORT_REASONS = [
  "INAPPROPRIATE",
  "PERSONAL_INFO",
  "MISLEADING",
  "SPAM",
  "OTHER",
] as const;

/** Uygulama (APP) bildirim sebepleri. */
export const APP_REPORT_REASONS = ["BUG", "OTHER"] as const;

export const REPORT_REASONS = [
  "INAPPROPRIATE",
  "PERSONAL_INFO",
  "MISLEADING",
  "SPAM",
  "OTHER",
  "BUG",
] as const;

export const REPORT_STATUSES = ["OPEN", "RESOLVED"] as const;

export const REPORT_DESCRIPTION_MIN = 10;
export const REPORT_DESCRIPTION_MAX = 300;

export const REPORT_TARGET_ID_PATTERN = /^[A-Za-z0-9_-]{1,64}$/;

export type ReportTargetType = (typeof REPORT_TARGET_TYPES)[number];
export type ReportReason = (typeof REPORT_REASONS)[number];
export type ReportStatus = (typeof REPORT_STATUSES)[number];
export type ContentReportTargetType = Exclude<ReportTargetType, "APP">;

export const ReportTargetTypeSchema = z.enum(REPORT_TARGET_TYPES, {
  errorMap: () => ({ message: "Geçersiz bildirim hedef türü." }),
});

export const ReportReasonSchema = z.enum(REPORT_REASONS, {
  errorMap: () => ({ message: "Geçersiz bildirim sebebi." }),
});

/** POST /api/v1/reports gövdesi. */
export const createReportBody = z
  .object({
    targetType: ReportTargetTypeSchema,
    targetId: z
      .string({ invalid_type_error: "Geçersiz hedef kimliği." })
      .regex(REPORT_TARGET_ID_PATTERN, "Geçersiz hedef kimliği.")
      .nullish(),
    reason: ReportReasonSchema,
    description: z
      .string({
        required_error: "Açıklama zorunludur.",
        invalid_type_error: "Açıklama metin olmalıdır.",
      })
      .trim()
      .min(REPORT_DESCRIPTION_MIN, `Açıklama en az ${REPORT_DESCRIPTION_MIN} karakter olmalıdır.`)
      .max(REPORT_DESCRIPTION_MAX, `Açıklama en fazla ${REPORT_DESCRIPTION_MAX} karakter olabilir.`),
  })
  .superRefine((value, ctx) => {
    if (value.targetType === "APP") {
      if (value.targetId !== undefined && value.targetId !== null) {
        ctx.addIssue({
          code: z.ZodIssueCode.custom,
          path: ["targetId"],
          message: "Uygulama bildiriminde hedef kimliği gönderilmemelidir.",
        });
      }
      if (!(APP_REPORT_REASONS as readonly string[]).includes(value.reason)) {
        ctx.addIssue({
          code: z.ZodIssueCode.custom,
          path: ["reason"],
          message: "Uygulama bildirimi için geçersiz sebep.",
        });
      }
      return;
    }
    if (value.targetId === undefined || value.targetId === null) {
      ctx.addIssue({
        code: z.ZodIssueCode.custom,
        path: ["targetId"],
        message: "Hedef kimliği zorunludur.",
      });
    }
    if (!(CONTENT_REPORT_REASONS as readonly string[]).includes(value.reason)) {
      ctx.addIssue({
        code: z.ZodIssueCode.custom,
        path: ["reason"],
        message: "İçerik bildirimi için geçersiz sebep.",
      });
    }
  })
  .transform((value) => ({ ...value, targetId: value.targetId ?? null }));

export type CreateReportBody = z.infer<typeof createReportBody>;

/** PATCH /admin/reports/:id/resolve yol parametresi. */
export const reportIdParams = z.object({
  id: z
    .string({ required_error: "Bildirim kimliği zorunludur." })
    .regex(REPORT_TARGET_ID_PATTERN, "Geçersiz bildirim kimliği."),
});

export type ReportIdParams = z.infer<typeof reportIdParams>;
