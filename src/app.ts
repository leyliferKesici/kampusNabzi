// src/app.ts
//
// Express uygulaması fabrikası (testlerde Supertest ile `createApp()` kullanılır; listen yok).
import cors from "cors";
import express, { type Express } from "express";
import helmet from "helmet";
import { corsOrigins, env } from "./config/env";
import { errorHandler, notFoundHandler } from "./middlewares/errorHandler";
import { routes } from "./routes";

export function createApp(): Express {
  const app = express();

  app.disable("x-powered-by");
  app.set("trust proxy", env.TRUST_PROXY);

  app.use(helmet());
  app.use(cors({ origin: corsOrigins }));
  app.use(express.json({ limit: "10kb" }));

  app.use(routes);

  app.use(notFoundHandler);
  app.use(errorHandler);

  return app;
}
