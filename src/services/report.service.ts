// src/services/report.service.ts
//
// "Bildir": içerik otomatik gizlenmez; yönetici karar verir. Bildirimler öğrenci yanıtlarında
// (sayı dahil) görünmez. Saf iş mantığı — Express'ten bağımsız.
import { AppError, ErrorCodes } from "../errors/AppError";
import * as clubRepository from "../repositories/club.repository";
import * as eventRepository from "../repositories/event.repository";
import * as needRepository from "../repositories/need.repository";
import * as reportRepository from "../repositories/report.repository";
import type { ReportReason, ReportTargetType } from "../schemas/report.schema";
import type { AdminReportListResponse, ReportSummaryDto } from "../types/report.dto";

/** İdempotent: aynı istemci aynı içeriği tekrar bildirirse yalnızca sebep güncellenir. Hedef yoksa 404. */
export async function reportNeed(id: string, reason: ReportReason, clientHash: string): Promise<void> {
  const need = await needRepository.findById(id);
  if (!need) throw AppError.of(ErrorCodes.NEED_NOT_FOUND);
  await reportRepository.upsertReport({ targetType: "NEED", targetId: id, clientHash, reason });
}

export async function reportClub(id: string, reason: ReportReason, clientHash: string): Promise<void> {
  const club = await clubRepository.findById(id);
  if (!club) throw AppError.of(ErrorCodes.CLUB_NOT_FOUND);
  await reportRepository.upsertReport({ targetType: "CLUB", targetId: id, clientHash, reason });
}

export async function reportEvent(id: string, reason: ReportReason, clientHash: string): Promise<void> {
  const event = await eventRepository.findById(id);
  if (!event) throw AppError.of(ErrorCodes.EVENT_NOT_FOUND);
  await reportRepository.upsertReport({ targetType: "EVENT", targetId: id, clientHash, reason });
}

/** reportCount DESC, eşitlikte lastReportedAtMillis DESC. */
export async function listReports(): Promise<AdminReportListResponse> {
  const rows = await reportRepository.summarize();
  const items: ReportSummaryDto[] = [...rows].sort(
    (a, b) => b.reportCount - a.reportCount || b.lastReportedAtMillis - a.lastReportedAtMillis,
  );
  return { items };
}

/** Bildirimleri reddet/temizle; içerik kalır. Hiç bildirim yoksa da başarılıdır (idempotent). */
export async function dismissReports(targetType: ReportTargetType, targetId: string): Promise<void> {
  await reportRepository.deleteForTarget(targetType, targetId);
}
