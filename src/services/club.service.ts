import * as clubRepository from "../repositories/club.repository";
import type { ClubEntity } from "../repositories/club.repository";
import { AppError, ErrorCodes } from "../errors/AppError";
import { assertOwner } from "../utils/ownership";
import type { ClubCategory, CreateClubBody, UpdateClubBody } from "../schemas/club.schema";
import type { ClubDto, ClubListResponse } from "../types/club.dto";

export function toClubDto(entity: ClubEntity, clientHash?: string): ClubDto {
  return {
    id: entity.id,
    name: entity.name,
    description: entity.description,
    category: entity.category,
    memberCount: entity.memberCount ?? null,
    foundedTerm: entity.foundedTerm ?? null,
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

/**
 * Sahiplik denetimi (null-güvenli). `ownerHash` null (seed kulübü) → hiç kimse sahip değildir → 403.
 */
export function assertOwnerOrNull(
  ownerHash: string | null | undefined,
  clientHash: string | undefined,
  message?: string,
): void {
  if (!ownerHash) throw AppError.of(ErrorCodes.FORBIDDEN_NOT_OWNER, message);
  assertOwner({ ownerHash }, clientHash, message);
}

/** Sahip kulübü tam taslakla günceller; düzenleme sonrası isVerified=false (repository sorumlu). */
export async function updateClub(
  id: string,
  body: UpdateClubBody,
  clientHash: string,
): Promise<ClubDto> {
  const existing = await clubRepository.findById(id);
  if (!existing) throw AppError.of(ErrorCodes.CLUB_NOT_FOUND);
  assertOwnerOrNull(existing.ownerHash, clientHash, "Yalnızca kulübün sahibi kulübü düzenleyebilir.");

  const updated = await clubRepository.update(id, {
    name: body.name.trim(),
    description: body.description.trim(),
    category: body.category,
    memberCount: body.memberCount,
    links: body.links,
  });
  if (!updated) throw AppError.of(ErrorCodes.CLUB_NOT_FOUND);
  return toClubDto(updated, clientHash);
}

/** Sahip kulübü siler (etkinlikleri cascade ile silinir). */
export async function deleteClub(id: string, clientHash: string): Promise<void> {
  const existing = await clubRepository.findById(id);
  if (!existing) throw AppError.of(ErrorCodes.CLUB_NOT_FOUND);
  assertOwnerOrNull(existing.ownerHash, clientHash, "Yalnızca kulübün sahibi kulübü silebilir.");

  const removed = await clubRepository.remove(id);
  if (!removed) throw AppError.of(ErrorCodes.CLUB_NOT_FOUND);
}
