import type { Request, RequestHandler, Response } from "express";
import { AppError, ErrorCodes } from "../errors/AppError";
import type {
  CreateEventBody,
  EventIdParams,
  ListEventsQuery,
  UpdateEventBody,
} from "../schemas/event.schema";
import * as eventService from "../services/event.service";

function requireHash(req: Request): string {
  if (!req.clientHash) throw AppError.of(ErrorCodes.CLIENT_TOKEN_REQUIRED);
  return req.clientHash;
}

export const listEvents: RequestHandler = async (req: Request, res: Response) => {
  const query = (res.locals["validatedQuery"] ?? {}) as ListEventsQuery;
  const result = await eventService.listEvents(req.clientHash, query.clubId, {
    limit: query.limit,
    offset: query.offset,
  });
  res.status(200).json(result);
};

export const getEvent: RequestHandler = async (req: Request, res: Response) => {
  const { id } = req.params as unknown as EventIdParams;
  const event = await eventService.getEvent(id, req.clientHash);
  res.status(200).json(event);
};

export const createEvent: RequestHandler = async (req: Request, res: Response) => {
  const event = await eventService.createEvent(req.body as CreateEventBody, requireHash(req));
  res.status(201).json(event);
};

export const attendEvent: RequestHandler = async (req: Request, res: Response) => {
  const { id } = req.params as unknown as EventIdParams;
  const event = await eventService.attendEvent(id, requireHash(req));
  res.status(200).json(event);
};

export const cancelAttendance: RequestHandler = async (req: Request, res: Response) => {
  const { id } = req.params as unknown as EventIdParams;
  const event = await eventService.cancelAttendance(id, requireHash(req));
  res.status(200).json(event);
};

export const toggleAttendance: RequestHandler = async (req: Request, res: Response) => {
  const { id } = req.params as unknown as EventIdParams;
  const event = await eventService.toggleAttendance(id, requireHash(req));
  res.status(200).json(event);
};

export const updateEvent: RequestHandler = async (req: Request, res: Response) => {
  const { id } = req.params as unknown as EventIdParams;
  const event = await eventService.updateEvent(id, req.body as UpdateEventBody, requireHash(req));
  res.status(200).json(event);
};

export const deleteEvent: RequestHandler = async (req: Request, res: Response) => {
  const { id } = req.params as unknown as EventIdParams;
  await eventService.deleteEvent(id, requireHash(req));
  res.status(204).send();
};
