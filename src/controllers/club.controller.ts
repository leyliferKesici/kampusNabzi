import type { Request, RequestHandler, Response } from "express";
import { AppError, ErrorCodes } from "../errors/AppError";
import type {
  ClubIdParams,
  CreateClubBody,
  ListClubsQuery,
  UpdateClubBody,
} from "../schemas/club.schema";
import * as clubService from "../services/club.service";

function requireHash(req: Request): string {
  if (!req.clientHash) throw AppError.of(ErrorCodes.CLIENT_TOKEN_REQUIRED);
  return req.clientHash;
}

export const listClubs: RequestHandler = async (req: Request, res: Response) => {
  const query = (res.locals["validatedQuery"] ?? {}) as ListClubsQuery;
  const result = await clubService.listClubs(req.clientHash, query.category, {
    limit: query.limit,
    offset: query.offset,
  });
  res.status(200).json(result);
};

export const getClub: RequestHandler = async (req: Request, res: Response) => {
  const { id } = req.params as unknown as ClubIdParams;
  const club = await clubService.getClub(id, req.clientHash);
  res.status(200).json(club);
};

export const createClub: RequestHandler = async (req: Request, res: Response) => {
  const club = await clubService.createClub(req.body as CreateClubBody, requireHash(req));
  res.status(201).json(club);
};

export const updateClub: RequestHandler = async (req: Request, res: Response) => {
  const { id } = req.params as unknown as ClubIdParams;
  const club = await clubService.updateClub(id, req.body as UpdateClubBody, requireHash(req));
  res.status(200).json(club);
};

export const deleteClub: RequestHandler = async (req: Request, res: Response) => {
  const { id } = req.params as unknown as ClubIdParams;
  await clubService.deleteClub(id, requireHash(req));
  res.status(204).send();
};
