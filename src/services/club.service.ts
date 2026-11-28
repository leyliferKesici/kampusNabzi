import * as clubRepository from "../repositories/club.repository";
import type { ClubEntity } from "../repositories/club.repository";
import { AppError, ErrorCodes } from "../errors/AppError";
import type { ClubCategory, CreateClubBody } from "../schemas/club.schema";
import type { ClubDto, ClubListResponse } from "../types/club.dto";

export function toClubDto(entity: ClubEntity, clientHash?: string): ClubDto {
  return {
    id: entity.id,
    name: entity.name,
    description: entity.description,
    category: entity.category,
    memberCount: entity.memberCount,
    isVerified: entity.isVerified,
    isMine: Boolean(clientHash && entity.ownerHash === clientHash),
    createdAtMillis: Number(entity.createdAtMillis),
    links: entity.links.map((link) => ({
      id: link.id,
      type: link.type,
      url: link.url,
    })),
  };
}

export async function listClubs(
  clientHash?: string,
  category?: ClubCategory,
  pagination?: { limit?: number; offset?: number },
): Promise<ClubListResponse> {
  const entities = await clubRepository.findAll({
    category,
    limit: pagination?.limit,
    offset: pagination?.offset,
  });
  return {
    items: entities.map((e) => toClubDto(e, clientHash)),
  };
}

export async function getClub(id: string, clientHash?: string): Promise<ClubDto> {
  const entity = await clubRepository.findById(id);
  if (!entity) throw AppError.of(ErrorCodes.CLUB_NOT_FOUND);
  return toClubDto(entity, clientHash);
}

export async function createClub(body: CreateClubBody, clientHash: string): Promise<ClubDto> {
  const entity = await clubRepository.create({
    name: body.name.trim(),
    description: body.description.trim(),
    category: body.category,
    memberCount: body.memberCount,
    ownerHash: clientHash,
    links: body.links,
  });
  return toClubDto(entity, clientHash);
}
