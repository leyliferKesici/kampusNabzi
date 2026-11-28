// src/controllers/report.controller.ts
//
// Yalnızca req/res yönetimi; iş mantığı service katmanındadır.
import type { Request, RequestHandler, Response } from "express";
import { AppError, ErrorCodes } from "../errors/AppError";
import type { AdminReportTargetParams, ReportBody } from "../schemas/report.schema";
import * as reportService from "../services/report.service";

function requireHash(req: Request): string {
  if (!req.clientHash) throw AppError.of(ErrorCodes.CLIENT_TOKEN_REQUIRED);
  return req.clientHash;
}

export const reportNeed: RequestHandler = async (req: Request, res: Response) => {
  const { id } = req.params as unknown as { id: string };
  const { reason } = req.body as ReportBody;
  await reportService.reportNeed(id, reason, requireHash(req));
  res.status(204).send();
};

export const reportClub: RequestHandler = async (req: Request, res: Response) => {
  const { id } = req.params as unknown as { id: string };
  const { reason } = req.body as ReportBody;
  await reportService.reportClub(id, reason, requireHash(req));
  res.status(204).send();
};

export const reportEvent: RequestHandler = async (req: Request, res: Response) => {
  const { id } = req.params as unknown as { id: string };
  const { reason } = req.body as ReportBody;
  await reportService.reportEvent(id, reason, requireHash(req));
  res.status(204).send();
};

export const listReports: RequestHandler = async (_req: Request, res: Response) => {
  const result = await reportService.listReports();
  res.status(200).json(result);
};

export const dismissReports: RequestHandler = async (req: Request, res: Response) => {
  const { targetType, targetId } = req.params as unknown as AdminReportTargetParams;
  await reportService.dismissReports(targetType, targetId);
  res.status(204).send();
};
