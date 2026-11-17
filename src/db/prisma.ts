import { PrismaClient } from "@prisma/client";
import { env } from "../config/env";

/**
 * Uygulama genelinde tek PrismaClient örneği.
 * `tsx watch` ile yeniden yüklemelerde bağlantı sızıntısını önlemek için
 * geliştirmede globalThis üzerinde önbelleğe alınır.
 */
const globalForPrisma = globalThis as unknown as { __kampusNabziPrisma?: PrismaClient };

export const prisma: PrismaClient =
  globalForPrisma.__kampusNabziPrisma ??
  new PrismaClient({
    datasourceUrl: env.DATABASE_URL,
    // Sorgu loglama bilinçli olarak kapalı: parametrelerde clientHash/ownerHash bulunur.
    log: env.NODE_ENV === "development" ? ["warn", "error"] : ["error"],
  });

if (env.NODE_ENV !== "production") {
  globalForPrisma.__kampusNabziPrisma = prisma;
}
