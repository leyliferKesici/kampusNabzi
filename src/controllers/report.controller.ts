// src/controllers/report.controller.ts
//
// Yalnızca req/res yönetimi; iş mantığı service katmanındadır.
import type { Request, RequestHandler, Response } from "express";
import { AppError, ErrorCodes } from "../errors/AppError";
import type { CreateReportBody, ReportIdParams } from "../schemas/report.schema";
import * as reportService from "../services/report.service";

export const createReport: RequestHandler = async (req: Request, res: Response) => {
  if (!req.clientHash) throw AppError.of(ErrorCodes.CLIENT_TOKEN_REQUIRED);
  const result = await reportService.createReport(req.body as CreateReportBody, req.clientHash);
  res.status(201).json(result);
};

export const listReports: RequestHandler = async (_req: Request, res: Response) => {
  const result = await reportService.listOpenReports();
  res.status(200).json(result);
};

export const resolveReport: RequestHandler = async (req: Request, res: Response) => {
  const { id } = req.params as unknown as ReportIdParams;
  await reportService.resolveReport(id);
  res.status(204).send();
};
