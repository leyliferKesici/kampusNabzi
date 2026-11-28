// src/controllers/need.controller.ts
//
// Yalnızca req/res yönetimi. İş mantığı service katmanında; Prisma çağrısı yok.
// Doğrulanmış girdiler `validate` middleware'inden gelir (query → res.locals.validatedQuery).
import type { Request, RequestHandler, Response } from "express";
import * as needService from "../services/need.service";
import type { CreateNeedBody, ListNeedsQuery, NeedIdParams, UpdateStatusBody } from "../schemas/need.schema";
import { AppError, ErrorCodes } from "../errors/AppError";

/** Yazma uçları `requireClientIdentity` ile korunur; savunma amaçlı ikinci kontrol. */
function requireHash(req: Request): string {
  if (!req.clientHash) throw AppError.of(ErrorCodes.CLIENT_TOKEN_REQUIRED);
  return req.clientHash;
}

export const listNeeds: RequestHandler = async (req: Request, res: Response) => {
  const query = (res.locals["validatedQuery"] ?? {}) as ListNeedsQuery;
  const result = await needService.listNeeds(req.clientHash, query.category, query.status, {
    limit: query.limit,
    offset: query.offset,
  });
  res.status(200).json(result);
};

export const getNeed: RequestHandler = async (req: Request, res: Response) => {
  const { id } = req.params as unknown as NeedIdParams;
  const need = await needService.getNeed(id, req.clientHash);
  res.status(200).json(need);
};

export const createNeed: RequestHandler = async (req: Request, res: Response) => {
  const need = await needService.createNeed(req.body as CreateNeedBody, requireHash(req));
  res.status(201).json(need);
};

/** POST /needs/:id/support = aç/kapa (toggle). */
export const toggleSupport: RequestHandler = async (req: Request, res: Response) => {
  const { id } = req.params as unknown as NeedIdParams;
  const need = await needService.toggleSupport(id, requireHash(req));
  res.status(200).json(need);
};

export const addSupport: RequestHandler = async (req: Request, res: Response) => {
  const { id } = req.params as unknown as NeedIdParams;
  const need = await needService.addSupport(id, requireHash(req));
  res.status(200).json(need);
};

export const removeSupport: RequestHandler = async (req: Request, res: Response) => {
  const { id } = req.params as unknown as NeedIdParams;
  const need = await needService.removeSupport(id, requireHash(req));
  res.status(200).json(need);
};

export const updateStatus: RequestHandler = async (req: Request, res: Response) => {
  const { id } = req.params as unknown as NeedIdParams;
  const { status } = req.body as UpdateStatusBody;
  const need = await needService.updateStatus(id, status, requireHash(req));
  res.status(200).json(need);
};
