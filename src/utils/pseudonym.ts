import { createHmac } from "node:crypto";
import { env } from "../config/env";

/** RFC 4648 base32 alfabesi (A-Z, 2-7). */
const BASE32_ALPHABET = "ABCDEFGHIJKLMNOPQRSTUVWXYZ234567";
const PSEUDONYM_LENGTH = 6;

/** Bayt dizisini RFC 4648 base32 olarak kodlar (padding yok); yalnızca ilk `length` karakter üretilir. */
function base32Prefix(bytes: Buffer, length: number): string {
  let bits = 0;
  let value = 0;
  let out = "";
  for (const byte of bytes) {
    value = (value << 8) | byte;
    bits += 8;
    while (bits >= 5 && out.length < length) {
      out += BASE32_ALPHABET[(value >>> (bits - 5)) & 31];
      bits -= 5;
    }
    if (out.length >= length) break;
    value &= (1 << bits) - 1;
  }
  return out;
}

/**
 * Yöneticiye gösterilen takma kod: `"#" + base32(HMAC_SHA256(SERVER_PEPPER, "pseudonym:" + hash))`
 * ilk 6 karakter (büyük harf). Deterministik ve geri döndürülemez; ham `clientHash`/`ownerHash`
 * HİÇBİR yanıtta dönmez, yalnızca bu kod döner. Örn. `#A7F3K2`.
 */
export function pseudonymCode(hash: string): string {
  const digest = createHmac("sha256", env.SERVER_PEPPER).update(`pseudonym:${hash}`).digest();
  return `#${base32Prefix(digest, PSEUDONYM_LENGTH).toUpperCase()}`;
}
