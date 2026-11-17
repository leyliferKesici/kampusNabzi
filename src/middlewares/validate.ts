// src/middlewares/validate.ts
//
// Zod doğrulama middleware'i. Başarısızlıkta 400 VALIDATION_ERROR (AppError) fırlatır.
//
// Express 5'te `req.query` salt okunur bir getter'dır; bu yüzden doğrulanmış (ve dönüştürülmüş)
// değerler şöyle taşınır:
//   - body   → `req.body` (yazılabilir) üzerine geri yazılır
//   - params → `req.params` üzerine geri yazılır
//   - query  → `res.locals.validatedQuery` (controller buradan okur)
import type { NextFunction, Request, Response } from "express";
import type { ZodTypeAny, ZodIssue } from "zod";
import { AppError, ErrorCodes, type ErrorDetail } from "../errors/AppError";

export interface ValidateSchemas {
  body?: ZodTypeAny;
  query?: ZodTypeAny;
  params?: ZodTypeAny;
}

type Location = "body" | "query" | "params";

function toDetails(location: Location, issues: ZodIssue[]): ErrorDetail[] {
  return issues.map((issue) => ({
    // Sözleşmedeki `field` alanı: "title", "category", "id". Kök hata için konum adı kullanılır.
    field: issue.path.length > 0 ? issue.path.join(".") : location,
    message: issue.message,
  }));
}

export function validate(schemas: ValidateSchemas) {
  return (req: Request, res: Response, next: NextFunction): void => {
    const details: ErrorDetail[] = [];

    if (schemas.params) {
      const result = schemas.params.safeParse(req.params);
      if (result.success) {
        req.params = result.data as Request["params"];
      } else {
        details.push(...toDetails("params", result.error.issues));
      }
    }

    if (schemas.query) {
      const result = schemas.query.safeParse(req.query);
      if (result.success) {
        res.locals["validatedQuery"] = result.data;
      } else {
        details.push(...toDetails("query", result.error.issues));
      }
    }

    if (schemas.body) {
      const result = schemas.body.safeParse(req.body ?? {});
      if (result.success) {
        req.body = result.data;
      } else {
        details.push(...toDetails("body", result.error.issues));
      }
    }

    if (details.length > 0) {
      next(AppError.of(ErrorCodes.VALIDATION_ERROR, "İstek doğrulanamadı.", details));
      return;
    }
    next();
  };
}
