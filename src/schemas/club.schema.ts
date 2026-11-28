import { z } from "zod";
import { validateClubLink } from "../utils/linkValidator";

export const CLUB_NAME_MIN = 3;
export const CLUB_NAME_MAX = 60;
export const CLUB_DESCRIPTION_MIN = 20;
export const CLUB_DESCRIPTION_MAX = 500;
export const CLUB_LINKS_MIN = 1;
export const CLUB_LINKS_MAX = 5;
export const CLUB_MEMBER_COUNT_MAX = 100_000;

export const CLUB_ID_PATTERN = /^[A-Za-z0-9_-]{1,64}$/;

export const CLUB_CATEGORIES = [
  "TECHNOLOGY",
  "SCIENCE",
  "ARTS",
  "CULTURE",
  "SPORTS",
  "SOCIAL",
] as const;

export const CLUB_LINK_TYPES = ["INSTAGRAM", "WHATSAPP"] as const;

export const ClubCategorySchema = z.enum(CLUB_CATEGORIES, {
  errorMap: () => ({ message: "Geçersiz kulüp kategorisi." }),
});

export const ClubLinkTypeSchema = z.enum(CLUB_LINK_TYPES, {
  errorMap: () => ({ message: "Geçersiz bağlantı türü. INSTAGRAM veya WHATSAPP olmalıdır." }),
});

export type ClubCategory = z.infer<typeof ClubCategorySchema>;
export type ClubLinkType = z.infer<typeof ClubLinkTypeSchema>;

export const clubLinkInputSchema = z
  .object({
    type: ClubLinkTypeSchema,
    url: z
      .string({
        required_error: "Bağlantı adresi zorunludur.",
        invalid_type_error: "Bağlantı adresi metin olmalıdır.",
      })
      .trim()
      .min(1, "Bağlantı adresi boş olamaz."),
  })
  .transform((link, ctx) => {
    const result = validateClubLink(link.type, link.url);
    if (!result.ok) {
      ctx.addIssue({
        code: z.ZodIssueCode.custom,
        path: ["url"],
        message: result.message,
      });
      return z.NEVER;
    }
    return { type: link.type, url: result.normalizedUrl };
  });

export const createClubBody = z.object({
  name: z
    .string({ required_error: "Kulüp adı zorunludur.", invalid_type_error: "Kulüp adı metin olmalıdır." })
    .trim()
    .min(CLUB_NAME_MIN, `Kulüp adı en az ${CLUB_NAME_MIN} karakter olmalıdır.`)
    .max(CLUB_NAME_MAX, `Kulüp adı en fazla ${CLUB_NAME_MAX} karakter olabilir.`),
  description: z
    .string({
      required_error: "Kulüp açıklaması zorunludur.",
      invalid_type_error: "Kulüp açıklaması metin olmalıdır.",
    })
    .trim()
    .min(CLUB_DESCRIPTION_MIN, `Kulüp açıklaması en az ${CLUB_DESCRIPTION_MIN} karakter olmalıdır.`)
    .max(CLUB_DESCRIPTION_MAX, `Kulüp açıklaması en fazla ${CLUB_DESCRIPTION_MAX} karakter olabilir.`),
  category: ClubCategorySchema,
  /** Opsiyonel; gönderilmezse veya `null` ise "bilinmiyor" (Kotlin `Club.memberCount: Int?`). */
  memberCount: z
    .number({ invalid_type_error: "Üye sayısı tam sayı olmalıdır." })
    .int("Üye sayısı tam sayı olmalıdır.")
    .min(1, "Üye sayısı en az 1 olmalıdır.")
    .max(CLUB_MEMBER_COUNT_MAX, `Üye sayısı en fazla ${CLUB_MEMBER_COUNT_MAX} olabilir.`)
    .nullable()
    .optional(),
  links: z
    .array(clubLinkInputSchema, {
      required_error: "En az 1 bağlantı gereklidir.",
      invalid_type_error: "Bağlantılar dizi olmalıdır.",
    })
    .min(CLUB_LINKS_MIN, `En az ${CLUB_LINKS_MIN} bağlantı eklenmelidir.`)
    .max(CLUB_LINKS_MAX, `En fazla ${CLUB_LINKS_MAX} bağlantı eklenebilir.`),
});

export type CreateClubBody = z.infer<typeof createClubBody>;

/**
 * PATCH /api/v1/clubs/:id — Kotlin `ClubRepository.updateClub(id, draft: ClubDraft)`.
 * Tam taslak gönderilir (kısmi güncelleme yok); linkler komple değiştirilir, `isVerified=false` olur.
 */
export const updateClubBody = createClubBody;

export type UpdateClubBody = z.infer<typeof updateClubBody>;

export const listClubsQuery = z.object({
  category: ClubCategorySchema.optional(),
  limit: z.coerce.number().int().min(1).max(100).optional(),
  offset: z.coerce.number().int().min(0).optional(),
});

export type ListClubsQuery = z.infer<typeof listClubsQuery>;

export const clubIdParams = z.object({
  id: z
    .string({ required_error: "Kulüp kimliği zorunludur." })
    .regex(CLUB_ID_PATTERN, "Geçersiz kulüp kimliği."),
});

export type ClubIdParams = z.infer<typeof clubIdParams>;
