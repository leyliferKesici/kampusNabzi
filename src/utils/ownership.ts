import { timingSafeEqual } from "node:crypto";
import { AppError, ErrorCodes } from "../errors/AppError";

/**
 * Sahiplik denetimi: `need.ownerHash === clientHash` değilse (ya da clientHash yoksa)
 * `403 FORBIDDEN_NOT_OWNER`. Sabit zamanlı karşılaştırma kullanır.
 */
export function assertOwner(need: { ownerHash: string }, clientHash: string | undefined): void {
  if (!clientHash) {
    throw AppError.of(ErrorCodes.FORBIDDEN_NOT_OWNER);
  }
  const owner = Buffer.from(need.ownerHash);
  const caller = Buffer.from(clientHash);
  if (owner.length !== caller.length || !timingSafeEqual(owner, caller)) {
    throw AppError.of(ErrorCodes.FORBIDDEN_NOT_OWNER);
  }
}
