import { timingSafeEqual } from "node:crypto";
import { AppError, ErrorCodes } from "../errors/AppError";

/**
 * Sahiplik denetimi: `entity.ownerHash === clientHash` değilse (ya da clientHash yoksa)
 * `403 FORBIDDEN_NOT_OWNER`. Sabit zamanlı karşılaştırma kullanır.
 */
export function assertOwner(
  entity: { ownerHash: string },
  clientHash: string | undefined,
  message?: string,
): void {
  if (!clientHash) {
    throw AppError.of(ErrorCodes.FORBIDDEN_NOT_OWNER, message);
  }
  const owner = Buffer.from(entity.ownerHash);
  const caller = Buffer.from(clientHash);
  if (owner.length !== caller.length || !timingSafeEqual(owner, caller)) {
    throw AppError.of(ErrorCodes.FORBIDDEN_NOT_OWNER, message);
  }
}
