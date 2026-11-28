import { z } from "zod";

export const ADMIN_ID_PATTERN = /^[A-Za-z0-9_-]{1,64}$/;

export const adminIdParams = z.object({
  id: z
    .string({ required_error: "Kayıt kimliği zorunludur." })
    .regex(ADMIN_ID_PATTERN, "Geçersiz kayıt kimliği."),
});

export type AdminIdParams = z.infer<typeof adminIdParams>;

export const verifyBody = z.object({
  isVerified: z
    .boolean({ invalid_type_error: "isVerified mantıksal (boolean) değer olmalıdır." })
    .default(true),
});

export type VerifyBody = z.infer<typeof verifyBody>;
