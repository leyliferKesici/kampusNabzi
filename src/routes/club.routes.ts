import { Router } from "express";
import * as clubController from "../controllers/club.controller";
import * as reportController from "../controllers/report.controller";
import { optionalClientIdentity, requireClientIdentity } from "../middlewares/clientIdentity";
import { piiGuard } from "../middlewares/piiGuard";
import { readLimiter, writeLimiter } from "../middlewares/rateLimit";
import { validate } from "../middlewares/validate";
import { reportBody } from "../schemas/report.schema";
import {
  clubIdParams,
  createClubBody,
  listClubsQuery,
  updateClubBody,
} from "../schemas/club.schema";

export const clubRouter = Router();

clubRouter.get(
  "/",
  readLimiter,
  optionalClientIdentity,
  validate({ query: listClubsQuery }),
  clubController.listClubs,
);

clubRouter.get(
  "/:id",
  readLimiter,
  optionalClientIdentity,
  validate({ params: clubIdParams }),
  clubController.getClub,
);

clubRouter.post(
  "/",
  writeLimiter,
  requireClientIdentity,
  validate({ body: createClubBody }),
  piiGuard,
  clubController.createClub,
);

clubRouter.patch(
  "/:id",
  writeLimiter,
  requireClientIdentity,
  validate({ params: clubIdParams, body: updateClubBody }),
  piiGuard,
  clubController.updateClub,
);

clubRouter.delete(
  "/:id",
  writeLimiter,
  requireClientIdentity,
  validate({ params: clubIdParams }),
  clubController.deleteClub,
);

// "Bildir": sabit sebep kodu, serbest metin yok. 204; tekrar bildirim idempotent.
clubRouter.post(
  "/:id/report",
  writeLimiter,
  requireClientIdentity,
  validate({ params: clubIdParams, body: reportBody }),
  reportController.reportClub,
);
