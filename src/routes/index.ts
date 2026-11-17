// src/routes/index.ts
//
// Kök yönlendirici: /health, /api/v1/health ve /api/v1/needs.
import { Router, type RequestHandler } from "express";
import { ping } from "../repositories/need.repository";
import type { HealthResponse } from "../types/need.dto";
import { needRouter } from "./need.routes";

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
