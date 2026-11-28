import { z } from "zod";

export const EVENT_TITLE_MIN = 5;
export const EVENT_TITLE_MAX = 80;
export const EVENT_DESCRIPTION_MIN = 10;
export const EVENT_DESCRIPTION_MAX = 500;
export const EVENT_LOCATION_MIN = 3;
export const EVENT_LOCATION_MAX = 80;

export const EVENT_ID_PATTERN = /^[A-Za-z0-9_-]{1,64}$/;

export const createEventBody = z.object({
  clubId: z
    .string({ required_error: "Kulüp kimliği zorunludur." })
    .regex(EVENT_ID_PATTERN, "Geçersiz kulüp kimliği."),
  title: z
    .string({ required_error: "Etkinlik başlığı zorunludur.", invalid_type_error: "Etkinlik başlığı metin olmalıdır." })
    .trim()
    .min(EVENT_TITLE_MIN, `Etkinlik başlığı en az ${EVENT_TITLE_MIN} karakter olmalıdır.`)
    .max(EVENT_TITLE_MAX, `Etkinlik başlığı en fazla ${EVENT_TITLE_MAX} karakter olabilir.`),
  description: z
    .string({
      required_error: "Etkinlik açıklaması zorunludur.",
      invalid_type_error: "Etkinlik açıklaması metin olmalıdır.",
    })
    .trim()
    .min(EVENT_DESCRIPTION_MIN, `Etkinlik açıklaması en az ${EVENT_DESCRIPTION_MIN} karakter olmalıdır.`)
    .max(EVENT_DESCRIPTION_MAX, `Etkinlik açıklaması en fazla ${EVENT_DESCRIPTION_MAX} karakter olabilir.`),
  location: z
    .string({ required_error: "Etkinlik konumu zorunludur.", invalid_type_error: "Etkinlik konumu metin olmalıdır." })
    .trim()
    .min(EVENT_LOCATION_MIN, `Etkinlik konumu en az ${EVENT_LOCATION_MIN} karakter olmalıdır.`)
    .max(EVENT_LOCATION_MAX, `Etkinlik konumu en fazla ${EVENT_LOCATION_MAX} karakter olabilir.`),
  startsAtMillis: z
    .number({
      required_error: "Etkinlik başlangıç zamanı zorunludur.",
      invalid_type_error: "Etkinlik başlangıç zamanı sayı olmalıdır.",
    })
    .int("Etkinlik başlangıç zamanı tam sayı olmalıdır.")
    .positive("Etkinlik başlangıç zamanı pozitif olmalıdır.")
    .refine((value) => value > Date.now(), "Etkinlik tarihi geçmişte olamaz."),
});

export type CreateEventBody = z.infer<typeof createEventBody>;

export const listEventsQuery = z.object({
  clubId: z.string().regex(EVENT_ID_PATTERN, "Geçersiz kulüp kimliği.").optional(),
  limit: z.coerce.number().int().min(1).max(100).optional(),
  offset: z.coerce.number().int().min(0).optional(),
});

export type ListEventsQuery = z.infer<typeof listEventsQuery>;

export const eventIdParams = z.object({
  id: z
    .string({ required_error: "Etkinlik kimliği zorunludur." })
    .regex(EVENT_ID_PATTERN, "Geçersiz etkinlik kimliği."),
});

export type EventIdParams = z.infer<typeof eventIdParams>;
