import type { Request, RequestHandler, Response } from "express";
import type { AdminIdParams, VerifyBody } from "../schemas/admin.schema";
import type { AdminSessionResponse } from "../types/admin.dto";
import * as adminService from "../services/admin.service";

export const listPending: RequestHandler = async (_req: Request, res: Response) => {
  const result = await adminService.listPending();
  res.status(200).json(result);
};

export const verifyClub: RequestHandler = async (req: Request, res: Response) => {
  const { id } = req.params as unknown as AdminIdParams;
  const { isVerified } = req.body as VerifyBody;
  const club = await adminService.verifyClub(id, isVerified);
  res.status(200).json(club);
};

export const verifyEvent: RequestHandler = async (req: Request, res: Response) => {
  const { id } = req.params as unknown as AdminIdParams;
  const { isVerified } = req.body as VerifyBody;
  const event = await adminService.verifyEvent(id, isVerified);
  res.status(200).json(event);
};

/** POST /admin/session: adminLimiter + requireAdminAuth geçtiyse anahtar geçerlidir. */
export const session: RequestHandler = (_req: Request, res: Response) => {
  const body: AdminSessionResponse = { ok: true };
  res.status(200).json(body);
};

export const deleteClub: RequestHandler = async (req: Request, res: Response) => {
  const { id } = req.params as unknown as AdminIdParams;
  await adminService.deleteClub(id);
  res.status(204).send();
};

export const deleteEvent: RequestHandler = async (req: Request, res: Response) => {
  const { id } = req.params as unknown as AdminIdParams;
  await adminService.deleteEvent(id);
  res.status(204).send();
};

export const deleteNeed: RequestHandler = async (req: Request, res: Response) => {
  const { id } = req.params as unknown as AdminIdParams;
  await adminService.deleteNeed(id);
  res.status(204).send();
};
