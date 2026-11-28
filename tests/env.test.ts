import { describe, expect, it } from "vitest";
import { parseEnv } from "../src/config/env";

const base = {
  NODE_ENV: "test",
  DATABASE_URL: "file:./test.db",
  SERVER_PEPPER: "test-pepper-0123456789-abcdefghijklmnopqrstuvwxyz",
} as NodeJS.ProcessEnv;

const KEY_NEW = "new-admin-key-0123456789-abcdefghijklmnopqrstuvwxyz";
const KEY_OLD = "old-admin-key-0123456789-abcdefghijklmnopqrstuvwxyz";

describe("parseEnv — ADMIN_KEY (ADMIN_API_KEY geriye uyum)", () => {
  it("ADMIN_KEY öncelikli okunur", () => {
    expect(parseEnv({ ...base, ADMIN_KEY: KEY_NEW, ADMIN_API_KEY: KEY_OLD }).ADMIN_KEY).toBe(KEY_NEW);
  });

  it("ADMIN_KEY yoksa (veya boşsa) ADMIN_API_KEY'e düşer", () => {
    expect(parseEnv({ ...base, ADMIN_API_KEY: KEY_OLD }).ADMIN_KEY).toBe(KEY_OLD);
    expect(parseEnv({ ...base, ADMIN_KEY: "", ADMIN_API_KEY: KEY_OLD }).ADMIN_KEY).toBe(KEY_OLD);
  });

  it("hiçbiri yoksa tanımsız; 32 karakterden kısa anahtar reddedilir ve hata değeri sızdırmaz", () => {
    expect(parseEnv({ ...base }).ADMIN_KEY).toBeUndefined();
    const short = "kisa-anahtar-12345";
    let message = "";
    try {
      parseEnv({ ...base, ADMIN_KEY: short });
    } catch (error) {
      message = (error as Error).message;
    }
    expect(message).toContain("ADMIN_KEY");
    expect(message).not.toContain(short);
  });

  it("yönetici rate limit varsayılanları 900000 ms / 5", () => {
    const env = parseEnv({ ...base });
    expect(env.ADMIN_RATE_LIMIT_WINDOW_MS).toBe(900_000);
    expect(env.ADMIN_RATE_LIMIT_MAX).toBe(5);
  });
});
