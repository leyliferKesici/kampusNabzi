import "dotenv/config";
import { z } from "zod";

/**
 * Ortam değişkenlerinin tek doğrulama noktası. Uygulamanın başka hiçbir yeri
 * `process.env`'e doğrudan dokunmaz; yalnızca `env` import edilir.
 *
 * Hata mesajlarına DEĞER yazılmaz (SERVER_PEPPER sızmasın), yalnızca alan adı + kural.
 */

const PLACEHOLDER_PEPPER = "change-me-to-a-long-random-secret-at-least-32-chars";
const PLACEHOLDER_ADMIN_KEY = "change-me-to-a-long-random-admin-secret-at-least-32-chars";

const emptyToUndefined = (value: unknown): unknown =>
  typeof value === "string" && value.trim() === "" ? undefined : value;

const positiveInt =(fallback: number) => z.coerce.number().int().positive().default(fallback);

export const EnvSchema = z
  .object({
    NODE_ENV: z.enum(["development", "test", "production"]).default("development"),
    PORT: z.coerce.number().int().min(1).max(65535).default(3000),
    /** Geliştirme/test: SQLite `file:./dev.db` (prisma/ klasörüne göreli). Üretim: PostgreSQL URL. */
    DATABASE_URL: z.string().min(1, "DATABASE_URL zorunludur."),
    /** X-Client-Token HMAC-SHA256 gizli tuzu. */
    SERVER_PEPPER: z.string().min(32, "SERVER_PEPPER en az 32 karakter olmalıdır."),
    /** Yönetici doğrulama uç noktaları için X-Admin-Key anahtarı. Boş değer = tanımsız. */
    ADMIN_KEY: z.preprocess(emptyToUndefined, z.string().min(32, "ADMIN_KEY en az 32 karakter olmalıdır.").optional()),
    /** Geriye uyum: ADMIN_KEY yoksa bu okunur. Çıktıda `ADMIN_KEY` altında birleşir. */
    ADMIN_API_KEY: z.preprocess(
      emptyToUndefined,
      z.string().min(32, "ADMIN_API_KEY en az 32 karakter olmalıdır.").optional(),
    ),
    /** Yönetici girişi başarısız deneme penceresi (ms). Varsayılan 15 dk. */
    ADMIN_RATE_LIMIT_WINDOW_MS: positiveInt(900_000),
    /** Pencere başına `ip:istemciÖzeti` başına izin verilen BAŞARISIZ yönetici girişi sayısı. */
    ADMIN_RATE_LIMIT_MAX: positiveInt(5),
    /** IP bazlı geniş emniyet: pencere başına IP başına izin verilen BAŞARISIZ yönetici denemesi (token döndürerek kaba kuvveti engeller). */
    ADMIN_IP_RATE_LIMIT_MAX: positiveInt(50),
    /** Bildirim ("Bildir") sınırı penceresi (ms). Varsayılan 1 saat. */
    REPORT_RATE_LIMIT_WINDOW_MS: positiveInt(3_600_000),
    /** Pencere başına istemci başına izin verilen bildirim sayısı. */
    REPORT_RATE_LIMIT_MAX: positiveInt(10),
    /** "*" veya virgülle ayrılmış origin listesi. */
    CORS_ORIGIN: z.string().min(1).default("*"),
    RATE_LIMIT_WINDOW_MS: positiveInt(60_000),
    /** Pencere başına genel (tüm /api/v1) istek sınırı. */
    RATE_LIMIT_MAX: positiveInt(300),
    /** Pencere başına yazma (POST/PATCH/DELETE) istek sınırı. */
    RATE_LIMIT_WRITE_MAX: positiveInt(60),
    /** Ters vekil (reverse proxy) sayısı; 0 = güvenme. `app.set("trust proxy", n)`. */
    TRUST_PROXY: z.coerce.number().int().min(0).default(0),
  })
  .superRefine((value, ctx) => {
    // Test koşusu yanlışlıkla geliştirme/üretim veritabanını silmesin.
    if (value.NODE_ENV === "test" && !value.DATABASE_URL.includes("test")) {
      ctx.addIssue({
        code: z.ZodIssueCode.custom,
        path: ["DATABASE_URL"],
        message: 'NODE_ENV=test iken DATABASE_URL "test" içeren ayrı bir veritabanını göstermelidir.',
      });
    }
    if (value.NODE_ENV === "production" && value.SERVER_PEPPER === PLACEHOLDER_PEPPER) {
      ctx.addIssue({
        code: z.ZodIssueCode.custom,
        path: ["SERVER_PEPPER"],
        message: "Üretimde .env.example içindeki örnek SERVER_PEPPER kullanılamaz.",
      });
    }
    if (value.NODE_ENV === "production") {
      for (const field of ["ADMIN_KEY", "ADMIN_API_KEY"] as const) {
        if (value[field] === PLACEHOLDER_ADMIN_KEY) {
          ctx.addIssue({
            code: z.ZodIssueCode.custom,
            path: [field],
            message: `Üretimde .env.example içindeki örnek ${field} kullanılamaz.`,
          });
        }
      }
    }
  })
  // ADMIN_KEY öncelikli; yoksa eski ADMIN_API_KEY'e düş. Uygulama yalnızca `env.ADMIN_KEY` okur.
  .transform((value) => ({ ...value, ADMIN_KEY: value.ADMIN_KEY ?? value.ADMIN_API_KEY }));

export type Env = z.infer<typeof EnvSchema>;

/** Test edilebilirlik için dışa açık: verilen kaynaktan doğrulanmış Env üretir veya fırlatır. */
export function parseEnv(source: NodeJS.ProcessEnv = process.env): Env {
  const result = EnvSchema.safeParse(source);
  if (!result.success) {
    const lines = result.error.issues.map((issue) => ` - ${issue.path.join(".") || "(env)"}: ${issue.message}`);
    throw new Error(`Geçersiz ortam değişkenleri:\n${lines.join("\n")}`);
  }
  return result.data;
}

export const env: Env = parseEnv();

/** `CORS_ORIGIN` ayrıştırılmış hali: "*" veya origin dizisi (`cors({ origin })` ile uyumlu). */
export const corsOrigins: "*" | string[] =
  env.CORS_ORIGIN.trim() === "*"
    ? "*"
    : env.CORS_ORIGIN.split(",")
        .map((origin) => origin.trim())
        .filter((origin) => origin.length > 0);
