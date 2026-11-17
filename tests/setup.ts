/**
 * Her test dosyası için çalışır: her testten önce veritabanını temizler ve
 * Android `SampleNeeds.kt` ile birebir 9 kaydı yeniden tohumlar (state pollution yok).
 */
import { afterAll, beforeEach } from "vitest";
import { prisma } from "../src/db/prisma";
import { resetDatabase } from "../src/repositories/need.repository";
import { seedDatabase } from "../prisma/seed";

beforeEach(async () => {
  await resetDatabase();
  await seedDatabase(prisma);
});

afterAll(async () => {
  await prisma.$disconnect();
});
