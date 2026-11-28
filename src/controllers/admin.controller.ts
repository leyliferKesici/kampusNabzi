import type { Request, RequestHandler, Response } from "express";
import type { AdminIdParams, VerifyBody } from "../schemas/admin.schema";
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
