import { defineConfig } from "vitest/config";

export default defineConfig({
  test: {
    environment: "node",
    include: ["tests/**/*.test.ts"],
    globalSetup: ["tests/globalSetup.ts"],
    setupFiles: ["tests/setup.ts"],
    // Tek bir SQLite test veritabanı paylaşıldığı için test dosyaları sırayla koşar.
    fileParallelism: false,
    pool: "forks",
    poolOptions: { forks: { singleFork: true } },
    sequence: { concurrent: false },
    env: {
      NODE_ENV: "test",
      DATABASE_URL: "file:./test.db",
      SERVER_PEPPER: "test-pepper-0123456789-abcdefghijklmnopqrstuvwxyz",
      ADMIN_API_KEY: "test-admin-key-0123456789-abcdefghijklmnopqrstuvwxyz",
      CORS_ORIGIN: "*",
    },
    testTimeout: 20000,
    hookTimeout: 60000,
  },
});
