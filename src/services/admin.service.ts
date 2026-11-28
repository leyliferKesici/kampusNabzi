import { AppError, ErrorCodes } from "../errors/AppError";
import * as clubRepository from "../repositories/club.repository";
import * as eventRepository from "../repositories/event.repository";
import * as needRepository from "../repositories/need.repository";
import { toClubDto } from "./club.service";
import { toEventDto } from "./event.service";
import type { AdminPendingResponse } from "../types/admin.dto";
import type { ClubDto } from "../types/club.dto";
import type { EventDto } from "../types/event.dto";

export async function listPending(): Promise<AdminPendingResponse> {
  const [clubs, events] = await Promise.all([
    clubRepository.findUnverified(),
    eventRepository.findUnverified(),
  ]);
  return {
    clubs: clubs.map((c) => toClubDto(c)),
    events: events.map((e) => toEventDto(e)),
  };
}

export async function verifyClub(id: string, isVerified: boolean): Promise<ClubDto> {
  const updated = await clubRepository.setVerified(id, isVerified);
  if (!updated) throw AppError.of(ErrorCodes.CLUB_NOT_FOUND);
  return toClubDto(updated);
}

export async function verifyEvent(id: string, isVerified: boolean): Promise<EventDto> {
  const updated = await eventRepository.setVerified(id, isVerified);
  if (!updated) throw AppError.of(ErrorCodes.EVENT_NOT_FOUND);
  return toEventDto(updated);
}

export async function deleteClub(id: string): Promise<void> {
  const removed = await clubRepository.removeAsAdmin(id);
  if (!removed) throw AppError.of(ErrorCodes.CLUB_NOT_FOUND);
}

export async function deleteEvent(id: string): Promise<void> {
  const removed = await eventRepository.removeAsAdmin(id);
  if (!removed) throw AppError.of(ErrorCodes.EVENT_NOT_FOUND);
}

export async function deleteNeed(id: string): Promise<void> {
  const removed = await needRepository.remove(id);
  if (!removed) throw AppError.of(ErrorCodes.NEED_NOT_FOUND);
}
