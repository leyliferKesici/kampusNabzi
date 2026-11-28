// src/services/need.service.ts
//
// Saf iş mantığı: Express nesnelerinden bağımsız. Veri erişimi yalnızca repository üzerinden.
import * as needRepository from "../repositories/need.repository";
import type { NeedEntity } from "../repositories/need.repository";
import { AppError, ErrorCodes } from "../errors/AppError";
import { assertOwner } from "../utils/ownership";
import type { CreateNeedBody, NeedCategory, NeedStatus } from "../schemas/need.schema";
import type { NeedDto, NeedListResponse } from "../types/need.dto";

/** Entity → DTO. `createdAtMillis` BigInt → Number (JSON serileştirme için zorunlu). */
export function toNeedResponse(entity: NeedEntity, clientHash?: string): NeedDto {
  return {
    id: entity.id,
    title: entity.title,
    description: entity.description,
    category: entity.category as NeedCategory,
    status: entity.status as NeedStatus,
    supportCount: entity.supportCount,
    isSupportedByMe: Boolean(clientHash && entity.supports.some((s) => s.clientHash === clientHash)),
    isMine: Boolean(clientHash && entity.ownerHash === clientHash),
    createdAtMillis: Number(entity.createdAtMillis),
  };
}

/**
 * HomeViewModel sıralaması: çözülmemişler (OPEN, IN_PROGRESS) üstte, RESOLVED altta;
 * her grup kendi içinde createdAtMillis DESC. Girdiyi değiştirmez.
 */
export function sortNeeds(items: readonly NeedDto[]): NeedDto[] {
  const rank = (n: NeedDto): number => (n.status === "RESOLVED" ? 1 : 0);
  return [...items].sort((a, b) => rank(a) - rank(b) || b.createdAtMillis - a.createdAtMillis);
}

function needNotFound(): AppError {
  return AppError.of(ErrorCodes.NEED_NOT_FOUND);
}

/**
 * Liste: `category`/`status` yalnızca `items`'ı filtreler; `pulse` her zaman filtresiz,
 * tüm ihtiyaçların durum dağılımıdır. Opsiyonel `limit`/`offset` ile sayfalanabilir.
 */
export async function listNeeds(
  clientHash?: string,
  category?: NeedCategory,
  status?: NeedStatus,
  pagination?: { limit?: number; offset?: number },
): Promise<NeedListResponse> {
  const [entities, counts] = await Promise.all([
    needRepository.findAll({ category, status }, clientHash),
    needRepository.countByStatus(),
  ]);

  const sorted = sortNeeds(entities.map((e) => toNeedResponse(e, clientHash)));
  const offset = pagination?.offset ?? 0;
  const items =
    pagination?.limit !== undefined
      ? sorted.slice(offset, offset + pagination.limit)
      : offset > 0
        ? sorted.slice(offset)
        : sorted;

  return {
    items,
    pulse: {
      openCount: counts.OPEN,
      inProgressCount: counts.IN_PROGRESS,
      resolvedCount: counts.RESOLVED,
    },
  };
}

export async function getNeed(id: string, clientHash?: string): Promise<NeedDto> {
  const entity = await needRepository.findById(id, clientHash);
  if (!entity) throw needNotFound();
  return toNeedResponse(entity, clientHash);
}

/** Oluşturan istemci sahibi ve ilk destekçidir (repository tek transaction'da supportCount=1 yazar). */
export async function createNeed(body: CreateNeedBody, clientHash: string): Promise<NeedDto> {
  const entity = await needRepository.create({
    title: body.title.trim(),
    description: body.description.trim(),
    category: body.category,
    ownerHash: clientHash,
  });
  return toNeedResponse(entity, clientHash);
}

/** Destek aç/kapa (Android uyumu; atomik, repository sorumlu). Kayıt yoksa 404. */
export async function toggleSupport(id: string, clientHash: string): Promise<NeedDto> {
  const entity = await needRepository.toggleSupport(id, clientHash);
  if (!entity) throw needNotFound();
  return toNeedResponse(entity, clientHash);
}

/** Idempotent destek ekleme (atomik; repository sorumlu). Kayıt yoksa 404. */
export async function addSupport(id: string, clientHash: string): Promise<NeedDto> {
  const entity = await needRepository.addSupport(id, clientHash);
  if (!entity) throw needNotFound();
  return toNeedResponse(entity, clientHash);
}

/** Idempotent destek geri alma (atomik; repository sorumlu). Kayıt yoksa 404. */
export async function removeSupport(id: string, clientHash: string): Promise<NeedDto> {
  const entity = await needRepository.removeSupport(id, clientHash);
  if (!entity) throw needNotFound();
  return toNeedResponse(entity, clientHash);
}

/**
 * Sahip üç durumdan herhangi birine geçebilir (aynı durumu tekrar göndermek de 200).
 * Tek kontrol: varlık (404) → sahiplik (403).
 */
export async function updateStatus(
  id: string,
  status: NeedStatus,
  clientHash: string | undefined,
): Promise<NeedDto> {
  const existing = await needRepository.findById(id, clientHash);
  if (!existing) throw needNotFound();
  assertOwner(existing, clientHash);
  const updated = await needRepository.updateStatus(id, status, clientHash);
  return toNeedResponse(updated, clientHash);
}
