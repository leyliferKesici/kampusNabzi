// src/schemas/need.schema.ts
//
// Android (bilecik.kampusnabzi.data.model) modelleriyle birebir eşleşen Zod şemaları.
// Kaynak: Need.kt, NeedDraft (Need.kt içinde), NeedCategory.kt, NeedStatus.kt, NeedRepository.kt
// Sözleşme dokümanı: docs/api-contract.md
import { z } from "zod";

// ---------------------------------------------------------------------------
// Sabitler — Kotlin `NeedDraft.Companion` ile birebir aynı
// ---------------------------------------------------------------------------
export const TITLE_MIN = 5;
export const TITLE_MAX = 80;
export const DESCRIPTION_MIN = 10;
export const DESCRIPTION_MAX = 500;

/**
 * İhtiyaç kimliği. Yeni kayıtlar UUID v4 alır; seed kayıtları ise Android
 * `SampleNeeds.kt` ile aynı slug kimlikleri kullanır (ör. `kutuphane-24-saat`).
 * Bu yüzden yalnızca UUID değil, güvenli slug karakter kümesi kabul edilir.
 */
export const NEED_ID_PATTERN = /^[A-Za-z0-9_-]{1,64}$/;

// ---------------------------------------------------------------------------
// Enum'lar — Kotlin `enum class` sırasıyla birebir aynı (sıra önemlidir)
// ---------------------------------------------------------------------------
export const NEED_CATEGORIES = [
  "ACADEMIC",
  "HOUSING",
  "TRANSPORT",
  "FOOD",
  "SUPPLIES",
  "CAMPUS_ISSUE",
  "TEAM_SEARCH",
  "OTHER",
] as const;

export const NEED_STATUSES = ["OPEN", "IN_PROGRESS", "RESOLVED"] as const;

export const NeedCategorySchema = z.enum(NEED_CATEGORIES, {
  errorMap: () => ({ message: "Geçersiz kategori." }),
});

export const NeedStatusSchema = z.enum(NEED_STATUSES, {
  errorMap: () => ({ message: "Geçersiz durum." }),
});

export type NeedCategory = z.infer<typeof NeedCategorySchema>;
export type NeedStatus = z.infer<typeof NeedStatusSchema>;

// ---------------------------------------------------------------------------
// POST /api/v1/needs — Kotlin `NeedDraft`
// ---------------------------------------------------------------------------
export const createNeedBody = z.object({
  title: z
    .string({ required_error: "Başlık zorunludur.", invalid_type_error: "Başlık metin olmalıdır." })
    .trim()
    .min(TITLE_MIN, `Başlık en az ${TITLE_MIN} karakter olmalıdır.`)
    .max(TITLE_MAX, `Başlık en fazla ${TITLE_MAX} karakter olabilir.`),
  description: z
    .string({
      required_error: "Açıklama zorunludur.",
      invalid_type_error: "Açıklama metin olmalıdır.",
    })
    .trim()
    .min(DESCRIPTION_MIN, `Açıklama en az ${DESCRIPTION_MIN} karakter olmalıdır.`)
    .max(DESCRIPTION_MAX, `Açıklama en fazla ${DESCRIPTION_MAX} karakter olabilir.`),
  category: NeedCategorySchema,
});

/** Doğrulanmış (trim edilmiş) gövde. Zod varsayılanı gereği bilinmeyen alanlar atılır. */
export type CreateNeedBody = z.infer<typeof createNeedBody>;

// ---------------------------------------------------------------------------
// PATCH /api/v1/needs/:id/status — Kotlin `UpdateStatusRequest`
// ---------------------------------------------------------------------------
export const updateStatusBody = z.object({
  status: NeedStatusSchema,
});

export type UpdateStatusBody = z.infer<typeof updateStatusBody>;

// ---------------------------------------------------------------------------
// GET /api/v1/needs?category=&status=
// ---------------------------------------------------------------------------
// Not: `category` filtresi yalnızca `items` dizisini etkiler; `pulse` her zaman
// tüm ihtiyaçların toplamıdır (HomeViewModelTest.selectCategory_filtersList_butKeepsTotals).
// Aynı parametre birden çok kez gönderilirse (dizi) enum doğrulaması başarısız olur → 400.
export const listNeedsQuery = z.object({
  category: NeedCategorySchema.optional(),
  status: NeedStatusSchema.optional(),
  limit: z.coerce.number().int().min(1).max(100).optional(),
  offset: z.coerce.number().int().min(0).optional(),
});

export type ListNeedsQuery = z.infer<typeof listNeedsQuery>;

// ---------------------------------------------------------------------------
// /api/v1/needs/:id — yol parametresi
// ---------------------------------------------------------------------------
export const needIdParams = z.object({
  id: z
    .string({ required_error: "İhtiyaç kimliği zorunludur." })
    .regex(NEED_ID_PATTERN, "Geçersiz ihtiyaç kimliği."),
});

export type NeedIdParams = z.infer<typeof needIdParams>;

// ---------------------------------------------------------------------------
// Geriye dönük uyumlu şema takma adları
// ---------------------------------------------------------------------------
export const CreateNeedBodySchema = createNeedBody;
export const UpdateNeedStatusBodySchema = updateStatusBody;
export const ListNeedsQuerySchema = listNeedsQuery;
export const NeedIdParamsSchema = needIdParams;
