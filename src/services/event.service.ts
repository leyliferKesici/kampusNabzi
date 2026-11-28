import * as clubRepository from "../repositories/club.repository";
import * as eventRepository from "../repositories/event.repository";
import type { EventEntity } from "../repositories/event.repository";
import { AppError, ErrorCodes } from "../errors/AppError";
import { assertOwnerOrNull } from "./club.service";
import type { CreateEventBody, UpdateEventBody } from "../schemas/event.schema";
import type { EventDto, EventListResponse } from "../types/event.dto";

export function toEventDto(entity: EventEntity, clientHash?: string): EventDto {
  return {
    id: entity.id,
    clubId: entity.clubId,
    clubName: entity.clubName,
    title: entity.title,
    description: entity.description,
    location: entity.location,
    startsAtMillis: Number(entity.startsAtMillis),
    attendeeCount: entity.attendeeCount,
    isAttending: Boolean(clientHash && entity.attendances.some((a) => a.clientHash === clientHash)),
    isVerified: entity.isVerified,
    isMine: Boolean(clientHash && entity.clubOwnerHash === clientHash),
    createdAtMillis: Number(entity.createdAtMillis),
  };
}

export async function listEvents(
  clientHash?: string,
  clubId?: string,
  pagination?: { limit?: number; offset?: number },
): Promise<EventListResponse> {
  const entities = await eventRepository.findUpcoming(
    { clubId, limit: pagination?.limit, offset: pagination?.offset },
    clientHash,
  );
  return {
    items: entities.map((e) => toEventDto(e, clientHash)),
  };
}

export async function getEvent(id: string, clientHash?: string): Promise<EventDto> {
  const entity = await eventRepository.findById(id, clientHash);
  if (!entity) throw AppError.of(ErrorCodes.EVENT_NOT_FOUND);
  return toEventDto(entity, clientHash);
}

export async function createEvent(body: CreateEventBody, clientHash: string): Promise<EventDto> {
  const club = await clubRepository.findById(body.clubId);
  if (!club) throw AppError.of(ErrorCodes.CLUB_NOT_FOUND);
  assertOwnerOrNull(club.ownerHash, clientHash, "Yalnızca kulübün sahibi etkinlik ekleyebilir.");

  const entity = await eventRepository.create({
    clubId: body.clubId,
    title: body.title.trim(),
    description: body.description.trim(),
    location: body.location.trim(),
    startsAtMillis: body.startsAtMillis,
  });
  return toEventDto(entity, clientHash);
}

export async function attendEvent(id: string, clientHash: string): Promise<EventDto> {
  const entity = await eventRepository.addAttendance(id, clientHash);
  if (!entity) throw AppError.of(ErrorCodes.EVENT_NOT_FOUND);
  return toEventDto(entity, clientHash);
}

export async function cancelAttendance(id: string, clientHash: string): Promise<EventDto> {
  const entity = await eventRepository.removeAttendance(id, clientHash);
  if (!entity) throw AppError.of(ErrorCodes.EVENT_NOT_FOUND);
  return toEventDto(entity, clientHash);
}

/** Aç/kapa (atomik; repository sorumlu). Kayıt yoksa 404. */
export async function toggleAttendance(id: string, clientHash: string): Promise<EventDto> {
  const entity = await eventRepository.toggleAttendance(id, clientHash);
  if (!entity) throw AppError.of(ErrorCodes.EVENT_NOT_FOUND);
  return toEventDto(entity, clientHash);
}

/** Kulüp sahibi etkinliği tam taslakla günceller (clubId değişmez); isVerified=false. */
export async function updateEvent(
  id: string,
  body: UpdateEventBody,
  clientHash: string,
): Promise<EventDto> {
  const existing = await eventRepository.findById(id, clientHash);
  if (!existing) throw AppError.of(ErrorCodes.EVENT_NOT_FOUND);
  assertOwnerOrNull(
    existing.clubOwnerHash,
    clientHash,
    "Yalnızca kulübün sahibi etkinliği düzenleyebilir.",
  );

  const updated = await eventRepository.update(
    id,
    {
      title: body.title.trim(),
      description: body.description.trim(),
      location: body.location.trim(),
      startsAtMillis: body.startsAtMillis,
    },
    clientHash,
  );
  if (!updated) throw AppError.of(ErrorCodes.EVENT_NOT_FOUND);
  return toEventDto(updated, clientHash);
}

/** Kulüp sahibi etkinliği siler. */
export async function deleteEvent(id: string, clientHash: string): Promise<void> {
  const existing = await eventRepository.findById(id, clientHash);
  if (!existing) throw AppError.of(ErrorCodes.EVENT_NOT_FOUND);
  assertOwnerOrNull(
    existing.clubOwnerHash,
    clientHash,
    "Yalnızca kulübün sahibi etkinliği silebilir.",
  );

  const removed = await eventRepository.remove(id);
  if (!removed) throw AppError.of(ErrorCodes.EVENT_NOT_FOUND);
}
