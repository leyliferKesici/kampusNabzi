import { Router } from "express";
import * as adminController from "../controllers/admin.controller";
import * as reportController from "../controllers/report.controller";
import { requireAdminAuth } from "../middlewares/adminAuth";
import { adminLimiter } from "../middlewares/rateLimit";
import { validate } from "../middlewares/validate";
import { adminIdParams, verifyBody } from "../schemas/admin.schema";
import { adminReportTargetParams } from "../schemas/report.schema";

export const adminRouter = Router();

// Tüm admin uçlarında adminLimiter ilk sıradadır (yalnızca başarısız denemeleri sayar).

// Anahtar doğrulama: adminLimiter → requireAdminAuth → 200 { ok: true }
adminRouter.post("/session", adminLimiter, requireAdminAuth, adminController.session);

adminRouter.get("/pending", adminLimiter, requireAdminAuth, adminController.listPending);

adminRouter.patch(
  "/clubs/:id/verify",
  adminLimiter,
  requireAdminAuth,
  validate({ params: adminIdParams, body: verifyBody }),
  adminController.verifyClub,
);

adminRouter.patch(
  "/events/:id/verify",
  adminLimiter,
  requireAdminAuth,
  validate({ params: adminIdParams, body: verifyBody }),
  adminController.verifyEvent,
);

adminRouter.delete(
  "/clubs/:id",
  adminLimiter,
  requireAdminAuth,
  validate({ params: adminIdParams }),
  adminController.deleteClub,
);

adminRouter.delete(
  "/events/:id",
  adminLimiter,
  requireAdminAuth,
  validate({ params: adminIdParams }),
  adminController.deleteEvent,
);

adminRouter.delete(
  "/needs/:id",
  adminLimiter,
  requireAdminAuth,
  validate({ params: adminIdParams }),
  adminController.deleteNeed,
);

// Bildirim yönetimi: özet liste (reportCount DESC) ve bildirimleri reddet/temizle (içerik kalır).
adminRouter.get("/reports", adminLimiter, requireAdminAuth, reportController.listReports);

adminRouter.delete(
  "/reports/:targetType/:targetId",
  adminLimiter,
  requireAdminAuth,
  validate({ params: adminReportTargetParams }),
  reportController.dismissReports,
);
