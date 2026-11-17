import { createHmac } from "node:crypto";
import { env } from "../config/env";

/**
 * Ham `X-Client-Token` değerini tek yönlü, anonim istemci özetine çevirir:
 * `HMAC-SHA256(SERVER_PEPPER, token)` -> hex (64 karakter).
 *
 * Ham token bu fonksiyonun dışında saklanmaz, loglanmaz, hataya yazılmaz.
 */
export function hashClientToken(token: string): string {
  return createHmac("sha256", env.SERVER_PEPPER).update(token.trim()).digest("hex");
}
