import { Router } from "express";
import * as clubController from "../controllers/club.controller";
import { optionalClientIdentity, requireClientIdentity } from "../middlewares/clientIdentity";
import { piiGuard } from "../middlewares/piiGuard";
import { readLimiter, writeLimiter } from "../middlewares/rateLimit";
import { validate } from "../middlewares/validate";
import { clubIdParams, createClubBody, listClubsQuery } from "../schemas/club.schema";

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
