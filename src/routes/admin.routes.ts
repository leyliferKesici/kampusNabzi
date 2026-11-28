import { Router } from "express";
import * as adminController from "../controllers/admin.controller";
import * as reportController from "../controllers/report.controller";
import { requireAdminAuth } from "../middlewares/adminAuth";
import { adminIpLimiter, adminLimiter } from "../middlewares/rateLimit";
import { validate } from "../middlewares/validate";
import { adminIdParams, verifyBody } from "../schemas/admin.schema";
import { reportIdParams } from "../schemas/report.schema";

export const adminRouter = Router();

// Tüm admin uçlarında sıra: adminIpLimiter → adminLimiter → requireAdminAuth (ikisi de yalnızca başarısız denemeleri sayar).

// Anahtar doğrulama: adminIpLimiter → adminLimiter → requireAdminAuth → 200 { ok: true }
adminRouter.post("/session", adminIpLimiter, adminLimiter, requireAdminAuth, adminController.session);

adminRouter.get("/pending", adminIpLimiter, adminLimiter, requireAdminAuth, adminController.listPending);

adminRouter.patch(
  "/clubs/:id/verify",
  adminIpLimiter,
  adminLimiter,
  requireAdminAuth,
  validate({ params: adminIdParams, body: verifyBody }),
  adminController.verifyClub,
);

adminRouter.patch(
  "/events/:id/verify",
  adminIpLimiter,
  adminLimiter,
  requireAdminAuth,
  validate({ params: adminIdParams, body: verifyBody }),
  adminController.verifyEvent,
);

adminRouter.delete(
  "/clubs/:id",
  adminIpLimiter,
  adminLimiter,
  requireAdminAuth,
  validate({ params: adminIdParams }),
  adminController.deleteClub,
);

adminRouter.delete(
  "/events/:id",
  adminIpLimiter,
  adminLimiter,
  requireAdminAuth,
  validate({ params: adminIdParams }),
  adminController.deleteEvent,
);

adminRouter.delete(
  "/needs/:id",
  adminIpLimiter,
  adminLimiter,
  requireAdminAuth,
  validate({ params: adminIdParams }),
  adminController.deleteNeed,
);

// Bildirim yönetimi: yalnızca OPEN bildirimler (createdAtMillis DESC) ve çözme (idempotent 204).
adminRouter.get(
  "/reports",
  adminIpLimiter,
  adminLimiter,
  requireAdminAuth,
  reportController.listReports,
);

adminRouter.patch(
  "/reports/:id/resolve",
  adminIpLimiter,
  adminLimiter,
  requireAdminAuth,
  validate({ params: reportIdParams }),
  reportController.resolveReport,
);
