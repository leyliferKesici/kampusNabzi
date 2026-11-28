// src/routes/report.routes.ts
//
// POST /api/v1/reports — zincir: reportLimiter → requireClientIdentity → validate(body) → piiGuard(description) → controller.
// Hata sırası: 429 → 401 → 400 → 422 → (service) 404 → 403 → 409.
import { Router } from "express";
import * as reportController from "../controllers/report.controller";
import { requireClientIdentity } from "../middlewares/clientIdentity";
import { piiGuard } from "../middlewares/piiGuard";
import { reportLimiter } from "../middlewares/rateLimit";
import { validate } from "../middlewares/validate";
import { createReportBody } from "../schemas/report.schema";

export const reportRouter = Router();

reportRouter.post(
  "/",
  reportLimiter,
  requireClientIdentity,
  validate({ body: createReportBody }),
  piiGuard,
  reportController.createReport,
);
