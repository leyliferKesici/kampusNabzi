import * as clubRepository from "../repositories/club.repository";
import * as eventRepository from "../repositories/event.repository";
import type { EventEntity } from "../repositories/event.repository";
import { AppError, ErrorCodes } from "../errors/AppError";
import { assertOwner } from "../utils/ownership";
import type { CreateEventBody } from "../schemas/event.schema";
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
    Date.now(),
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
  assertOwner(club, clientHash, "Yalnızca kulübün sahibi etkinlik ekleyebilir.");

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
