import type { ClubCategory, ClubLinkType } from "../schemas/club.schema";

export interface ClubLinkDto {
  id: string;
  type: ClubLinkType;
  url: string;
}

export interface ClubDto {
  id: string;
  name: string;
  description: string;
  category: ClubCategory;
  memberCount: number;
  isVerified: boolean;
  isMine: boolean;
  createdAtMillis: number;
  links: ClubLinkDto[];
}

export interface ClubListResponse {
  items: ClubDto[];
}
