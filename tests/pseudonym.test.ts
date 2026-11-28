/**
 * `pseudonymCode(hash)` birim testi (Bildir v2 §1):
 * `"#" + base32(HMAC_SHA256(SERVER_PEPPER, "pseudonym:" + hash)).slice(0, 6).toUpperCase()`
 * base32 = RFC 4648 (A-Z2-7), padding yok. Bağımsız bir referans uygulamayla karşılaştırılır.
 */
import { createHmac } from "node:crypto";
import { describe, expect, it } from "vitest";
import { env } from "../src/config/env";
import { hashClientToken } from "../src/utils/crypto";
import { pseudonymCode } from "../src/utils/pseudonym";
import { base32, expectedPseudonym as expectedCode } from "./helpers";

describe("base32 referans kodlayıcı (RFC 4648 test vektörleri)", () => {
  it.each([
    ["", ""],
    ["f", "MY"],
    ["fo", "MZXQ"],
    ["foo", "MZXW6"],
    ["foob", "MZXW6YQ"],
    ["fooba", "MZXW6YTB"],
    ["foobar", "MZXW6YTBOI"],
  ])("base32(%j) = %s", (input, output) => {
    expect(base32(Buffer.from(input, "utf8"))).toBe(output);
  });
});

describe("pseudonymCode", () => {
  const hashes = [
    hashClientToken("test-client-token-aaaaaaaaaaaaaaaa"),
    hashClientToken("test-client-token-bbbbbbbbbbbbbbbb"),
    "0".repeat(64),
    "f".repeat(64),
    "x",
  ];

  it("biçim: '#' + 6 karakter RFC 4648 alfabesi (A-Z2-7)", () => {
    for (const h of hashes) {
      expect(pseudonymCode(h)).toMatch(/^#[A-Z2-7]{6}$/);
    }
  });

  it("formül bağımsız referans hesapla birebir eşleşir", () => {
    for (const h of hashes) {
      expect(pseudonymCode(h)).toBe(expectedCode(h));
    }
  });

  it("deterministiktir ve farklı özetler farklı kod üretir", () => {
    const a = hashes[0]!;
    const b = hashes[1]!;
    expect(pseudonymCode(a)).toBe(pseudonymCode(a));
    expect(pseudonymCode(a)).not.toBe(pseudonymCode(b));
  });

  it("ham özetin herhangi bir parçasını içermez ve 'pseudonym:' öneki olmadan hesaplanmaz", () => {
    const h = hashes[0]!;
    const code = pseudonymCode(h);
    expect(h.toUpperCase()).not.toContain(code.slice(1));
    const withoutPrefix = createHmac("sha256", env.SERVER_PEPPER).update(h).digest();
    // Önek gerçekten kullanılıyor: öneksiz HMAC farklı bir kod verir (çakışma olasılığı ihmal edilebilir).
    expect(code).not.toBe(`#${base32(withoutPrefix).slice(0, 6)}`);
  });
});
