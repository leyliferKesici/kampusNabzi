import { Router } from "express";
import * as eventController from "../controllers/event.controller";
import * as reportController from "../controllers/report.controller";
import { optionalClientIdentity, requireClientIdentity } from "../middlewares/clientIdentity";
import { piiGuard } from "../middlewares/piiGuard";
import { readLimiter, writeLimiter } from "../middlewares/rateLimit";
import { validate } from "../middlewares/validate";
import { reportBody } from "../schemas/report.schema";
import {
  createEventBody,
  eventIdParams,
  listEventsQuery,
  updateEventBody,
} from "../schemas/event.schema";

export const eventRouter = Router();

eventRouter.get(
  "/",
  readLimiter,
  optionalClientIdentity,
  validate({ query: listEventsQuery }),
  eventController.listEvents,
);

eventRouter.get(
  "/:id",
  readLimiter,
  optionalClientIdentity,
  validate({ params: eventIdParams }),
  eventController.getEvent,
);

eventRouter.post(
  "/",
  writeLimiter,
  requireClientIdentity,
  validate({ body: createEventBody }),
  piiGuard,
  eventController.createEvent,
);

eventRouter.patch(
  "/:id",
  writeLimiter,
  requireClientIdentity,
  validate({ params: eventIdParams, body: updateEventBody }),
  piiGuard,
  eventController.updateEvent,
);

eventRouter.delete(
  "/:id",
  writeLimiter,
  requireClientIdentity,
  validate({ params: eventIdParams }),
  eventController.deleteEvent,
);

// POST = aç/kapa (toggle); DELETE = idempotent geri al.
eventRouter.post(
  "/:id/attendance",
  writeLimiter,
  requireClientIdentity,
  validate({ params: eventIdParams }),
  eventController.toggleAttendance,
);

eventRouter.delete(
  "/:id/attendance",
  writeLimiter,
  requireClientIdentity,
  validate({ params: eventIdParams }),
  eventController.cancelAttendance,
);

// "Bildir": sabit sebep kodu, serbest metin yok. 204; tekrar bildirim idempotent.
eventRouter.post(
  "/:id/report",
  writeLimiter,
  requireClientIdentity,
  validate({ params: eventIdParams, body: reportBody }),
  reportController.reportEvent,
);
