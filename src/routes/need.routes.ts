// src/routes/need.routes.ts
//
// Zincir: rateLimit → clientIdentity → validate(Zod) → [piiGuard] → controller.
// Doğrulama sırası (api-contract): token (401) → Zod (400) → PII (422).
import { Router } from "express";
import * as needController from "../controllers/need.controller";
import * as reportController from "../controllers/report.controller";
import { optionalClientIdentity, requireClientIdentity } from "../middlewares/clientIdentity";
import { piiGuard } from "../middlewares/piiGuard";
import { readLimiter, writeLimiter } from "../middlewares/rateLimit";
import { validate } from "../middlewares/validate";
import { createNeedBody, listNeedsQuery, needIdParams, updateStatusBody } from "../schemas/need.schema";
import { reportBody } from "../schemas/report.schema";

export const needRouter = Router();

// Okuma: token opsiyonel
needRouter.get(
  "/",
  readLimiter,
  optionalClientIdentity,
  validate({ query: listNeedsQuery }),
  needController.listNeeds,
);

needRouter.get(
  "/:id",
  readLimiter,
  optionalClientIdentity,
  validate({ params: needIdParams }),
  needController.getNeed,
);

// Yazma: token zorunlu
needRouter.post(
  "/",
  writeLimiter,
  requireClientIdentity,
  validate({ body: createNeedBody }),
  piiGuard,
  needController.createNeed,
);

needRouter.post(
  "/:id/support",
  writeLimiter,
  requireClientIdentity,
  validate({ params: needIdParams }),
  needController.toggleSupport,
);

needRouter.delete(
  "/:id/support",
  writeLimiter,
  requireClientIdentity,
  validate({ params: needIdParams }),
  needController.removeSupport,
);

needRouter.patch(
  "/:id/status",
  writeLimiter,
  requireClientIdentity,
  validate({ params: needIdParams, body: updateStatusBody }),
  needController.updateStatus,
);

// "Bildir": sabit sebep kodu, serbest metin yok. 204; tekrar bildirim idempotent.
needRouter.post(
  "/:id/report",
  writeLimiter,
  requireClientIdentity,
  validate({ params: needIdParams, body: reportBody }),
  reportController.reportNeed,
);
