// src/routes/index.ts
//
// Kök yönlendirici: /health, /api/v1/health, /api/v1/needs, /api/v1/clubs, /api/v1/events, /api/v1/reports, /api/v1/admin.
import { Router, type RequestHandler } from "express";
import { ping } from "../repositories/need.repository";
import type { HealthResponse } from "../types/need.dto";
import { adminRouter } from "./admin.routes";
import { clubRouter } from "./club.routes";
import { eventRouter } from "./event.routes";
import { needRouter } from "./need.routes";
import { reportRouter } from "./report.routes";

const health: RequestHandler = async (_req, res) => {
  let db: HealthResponse["db"] = "up";
  try {
    await ping();
  } catch {
    db = "down";
  }
  const body: HealthResponse = { status: "ok", db };
  res.status(200).json(body);
};

export const routes = Router();

routes.get("/health", health);
routes.get("/api/v1/health", health);
routes.use("/api/v1/needs", needRouter);
routes.use("/api/v1/clubs", clubRouter);
routes.use("/api/v1/events", eventRouter);
routes.use("/api/v1/reports", reportRouter);
routes.use("/api/v1/admin", adminRouter);
