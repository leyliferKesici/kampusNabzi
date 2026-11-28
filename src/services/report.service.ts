// src/services/report.service.ts
//
// "Bildir" v2: içerik otomatik gizlenmez; yönetici karar verir. Ham hash'ler hiçbir yanıtta dönmez
// (yalnızca takma kod). Saf iş mantığı — Express'ten bağımsız.
// Kontrol sırası (route zinciri 429 → 401 → 400 → 422 sonrası): 404 → 403 → 409.
import { AppError, ErrorCodes } from "../errors/AppError";
import * as clubRepository from "../repositories/club.repository";
import * as eventRepository from "../repositories/event.repository";
import * as needRepository from "../repositories/need.repository";
import * as reportRepository from "../repositories/report.repository";
import type { CreateReportBody } from "../schemas/report.schema";
import type { AdminReportListResponse, CreateReportResponse, ReportDto } from "../types/report.dto";
import { pseudonymCode } from "../utils/pseudonym";

/** İçeriğin ownerHash'i (resmi/sahipsiz içerikte null); içerik yoksa 404. APP → null. */
async function resolveAuthorHash(body: CreateReportBody): Promise<string | null> {
  const targetId = body.targetId ?? "";
  switch (body.targetType) {
    case "APP":
      return null;
    case "NEED": {
      const need = await needRepository.findById(targetId);
      if (!need) throw AppError.of(ErrorCodes.NEED_NOT_FOUND);
      return need.ownerHash;
    }
    case "CLUB": {
      const club = await clubRepository.findById(targetId);
      if (!club) throw AppError.of(ErrorCodes.CLUB_NOT_FOUND);
      return club.ownerHash;
    }
    case "EVENT": {
      const event = await eventRepository.findById(targetId);
      if (!event) throw AppError.of(ErrorCodes.EVENT_NOT_FOUND);
      return event.clubOwnerHash;
    }
  }
}

export async function createReport(
  body: CreateReportBody,
  reporterHash: string,
): Promise<CreateReportResponse> {
  const authorHash = await resolveAuthorHash(body);
  if (authorHash !== null && authorHash === reporterHash) {
    throw AppError.of(ErrorCodes.CANNOT_REPORT_OWN);
  }
  const created = await reportRepository.createIfNotAlreadyOpen({
    targetType: body.targetType,
    targetId: body.targetType === "APP" ? null : body.targetId,
    reason: body.reason,
    description: body.description,
    reporterHash,
    authorHash,
  });
  if (!created) throw AppError.of(ErrorCodes.ALREADY_REPORTED);
  return { id: created.id, createdAtMillis: Number(created.createdAtMillis) };
}

/** Yalnızca OPEN, createdAtMillis DESC (repository sırası). */
export async function listOpenReports(): Promise<AdminReportListResponse> {
  const rows = await reportRepository.findOpenWithCounts();
  const items: ReportDto[] = rows.map((row) => ({
    id: row.id,
    targetType: row.targetType,
    targetId: row.targetId,
    targetTitle: row.targetTitle,
    reason: row.reason,
    description: row.description,
    reporterCode: pseudonymCode(row.reporterHash),
    reporterReportCount: row.reporterReportCount,
    authorCode: row.authorHash === null ? null : pseudonymCode(row.authorHash),
    authorReportedCount: row.authorReportedCount,
    createdAtMillis: Number(row.createdAtMillis),
  }));
  return { items };
}

/** Idempotent: zaten RESOLVED ise de başarılı; yoksa 404 REPORT_NOT_FOUND. */
export async function resolveReport(id: string): Promise<void> {
  const found = await reportRepository.resolveById(id);
  if (!found) throw AppError.of(ErrorCodes.REPORT_NOT_FOUND);
}
