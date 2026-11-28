import { Router } from "express";
import * as eventController from "../controllers/event.controller";
import { optionalClientIdentity, requireClientIdentity } from "../middlewares/clientIdentity";
import { piiGuard } from "../middlewares/piiGuard";
import { readLimiter, writeLimiter } from "../middlewares/rateLimit";
import { validate } from "../middlewares/validate";
import { createEventBody, eventIdParams, listEventsQuery } from "../schemas/event.schema";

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

eventRouter.post(
  "/:id/attendance",
  writeLimiter,
  requireClientIdentity,
  validate({ params: eventIdParams }),
  eventController.attendEvent,
);

eventRouter.delete(
  "/:id/attendance",
  writeLimiter,
  requireClientIdentity,
  validate({ params: eventIdParams }),
  eventController.cancelAttendance,
);
