/**
 * Bildir v2 §7: admin hız sınırı anahtar üretimi birim testleri.
 * - adminLimiterKeyGenerator: `ip:hashClientToken(token)`, token yoksa/geçersizse `ip:anon`
 * - adminIpKeyGenerator: yalnızca IP
 * Ham token / X-Admin-Key hiçbir anahtarda yer almaz.
 */
import type { Request } from "express";
import { describe, expect, it } from "vitest";
import { adminIpKeyGenerator, adminLimiterKeyGenerator, rateLimitKeyGenerator } from "../src/middlewares/rateLimit";
import { hashClientToken } from "../src/utils/crypto";
import { ADMIN_KEY, TOKEN_A, TOKEN_B } from "./helpers";

function fakeReq(ip: string | undefined, headers: Record<string, string> = {}): Request {
  return { ip, headers } as unknown as Request;
}

describe("adminLimiterKeyGenerator", () => {
  it("anahtar = ip:hash(X-Client-Token); ham token içermez", () => {
    const key = adminLimiterKeyGenerator(fakeReq("10.0.0.1", { "x-client-token": TOKEN_A, "x-admin-key": ADMIN_KEY }));
    expect(key).toBe(`10.0.0.1:${hashClientToken(TOKEN_A)}`);
    expect(key).not.toContain(TOKEN_A);
    expect(key).not.toContain(ADMIN_KEY);
  });

  it("token baştaki/sondaki boşluklardan bağımsız aynı anahtarı verir", () => {
    const a = adminLimiterKeyGenerator(fakeReq("10.0.0.1", { "x-client-token": TOKEN_A }));
    const b = adminLimiterKeyGenerator(fakeReq("10.0.0.1", { "x-client-token": `  ${TOKEN_A}  ` }));
    expect(b).toBe(a);
  });

  it("farklı token → farklı anahtar; farklı IP → farklı anahtar", () => {
    const a = adminLimiterKeyGenerator(fakeReq("10.0.0.1", { "x-client-token": TOKEN_A }));
    const b = adminLimiterKeyGenerator(fakeReq("10.0.0.1", { "x-client-token": TOKEN_B }));
    const c = adminLimiterKeyGenerator(fakeReq("10.0.0.2", { "x-client-token": TOKEN_A }));
    expect(new Set([a, b, c]).size).toBe(3);
  });

  it("token yok veya geçersiz (kısa) → ip:anon", () => {
    expect(adminLimiterKeyGenerator(fakeReq("10.0.0.1"))).toBe("10.0.0.1:anon");
    const short = adminLimiterKeyGenerator(fakeReq("10.0.0.1", { "x-client-token": "kisa" }));
    expect(short).toBe("10.0.0.1:anon");
    expect(short).not.toContain("kisa");
  });

  it("istemci anahtarı biçimiyle uyumludur (rateLimitKeyGenerator)", () => {
    const req = fakeReq("10.0.0.9", { "x-client-token": TOKEN_B });
    expect(adminLimiterKeyGenerator(req)).toBe(rateLimitKeyGenerator(req));
  });
});

describe("adminIpKeyGenerator", () => {
  it("yalnızca IP döner; token/anahtar içermez", () => {
    const key = adminIpKeyGenerator(fakeReq("10.0.0.1", { "x-client-token": TOKEN_A, "x-admin-key": ADMIN_KEY }));
    expect(key).toBe("10.0.0.1");
    expect(adminIpKeyGenerator(fakeReq("10.0.0.1", { "x-client-token": TOKEN_B }))).toBe(key);
  });
});
