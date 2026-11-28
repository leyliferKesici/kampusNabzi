import type { ClubCategory, ClubLinkType } from "../schemas/club.schema";

/** Kotlin `ClubLink(type, url)`. `id` ek alandır; Android `ignoreUnknownKeys` ile yok sayar. */
export interface ClubLinkDto {
  id: string;
  type: ClubLinkType;
  url: string;
}

/** Kotlin `data class Club`. `ownerHash` ASLA dönmez. `createdAtMillis` ek alandır. */
export interface ClubDto {
  id: string;
  name: string;
  description: string;
  category: ClubCategory;
  /** Bilinmiyorsa `null` (Kotlin `Int?`). Seed kulüplerinde her zaman `null`. */
  memberCount: number | null;
  /** Kuruluş dönemi, ör. "2024-2025 Güz" (Kotlin `String?`). Uygulamadan eklenenlerde `null`. */
  foundedTerm: string | null;
  isVerified: boolean;
  isMine: boolean;
  createdAtMillis: number;
  links: ClubLinkDto[];
}

export interface ClubListResponse {
  items: ClubDto[];
}
