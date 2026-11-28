import type { ClubDto } from "./club.dto";
import type { EventDto } from "./event.dto";

export interface AdminPendingResponse {
  clubs: ClubDto[];
  events: EventDto[];
}
