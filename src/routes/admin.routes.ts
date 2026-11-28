import { Router } from "express";
import * as adminController from "../controllers/admin.controller";
import { requireAdminAuth } from "../middlewares/adminAuth";
import { readLimiter, writeLimiter } from "../middlewares/rateLimit";
import { validate } from "../middlewares/validate";
import { adminIdParams, verifyBody } from "../schemas/admin.schema";

export const adminRouter = Router();

adminRouter.get("/pending", readLimiter, requireAdminAuth, adminController.listPending);

adminRouter.patch(
  "/clubs/:id/verify",
  writeLimiter,
  requireAdminAuth,
  validate({ params: adminIdParams, body: verifyBody }),
  adminController.verifyClub,
);

adminRouter.patch(
  "/events/:id/verify",
  writeLimiter,
  requireAdminAuth,
  validate({ params: adminIdParams, body: verifyBody }),
  adminController.verifyEvent,
);
