/** hashClientToken: HMAC-SHA256(SERVER_PEPPER, token) — deterministik, ham token sızdırmaz. */
import { createHash, createHmac } from "node:crypto";
import { describe, expect, it } from "vitest";
import { hashClientToken } from "../src/utils/crypto";

const TOKEN = "c1a8e329-87c2-4a55-b441-5dfa14b0df14";

describe("hashClientToken", () => {
  it("aynı token için deterministik", () => {
    expect(hashClientToken(TOKEN)).toBe(hashClientToken(TOKEN));
  });

  it("64 karakter hex özet döner ve ham token'ı içermez", () => {
    const hash = hashClientToken(TOKEN);
    expect(hash).toMatch(/^[0-9a-f]{64}$/);
    expect(hash).not.toBe(TOKEN);
    expect(hash).not.toContain(TOKEN);
    expect(hash).not.toContain("c1a8e329");
  });

  it("farklı token'lar farklı özet üretir", () => {
    expect(hashClientToken(TOKEN)).not.toBe(hashClientToken(`${TOKEN}-2`));
  });

  it("pepper'sız düz SHA-256 değildir; SERVER_PEPPER ile HMAC-SHA256'dır", () => {
    const hash = hashClientToken(TOKEN);
    expect(hash).not.toBe(createHash("sha256").update(TOKEN).digest("hex"));
    const pepper = process.env.SERVER_PEPPER;
    expect(pepper).toBeTruthy();
    expect(hash).toBe(createHmac("sha256", pepper!).update(TOKEN).digest("hex"));
  });
});
