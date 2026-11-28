import type { ClubDto } from "./club.dto";
import type { EventDto } from "./event.dto";

export interface AdminPendingResponse {
  clubs: ClubDto[];
  events: EventDto[];
}

/** POST /api/v1/admin/session — anahtar geçerliyse (Kotlin `AdminRepository.signIn` → `true`). */
export interface AdminSessionResponse {
  ok: true;
}
