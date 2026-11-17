/**
 * Vitest globalSetup: test SQLite veritabanının şemasını koşu başına BİR KEZ hazırlar.
 * Eski `prisma/test.db` dosyası silinir (yalnızca test DB'si; geliştirme/üretim DB'sine
 * dokunulmaz), ardından `prisma db push` ile şema sıfırdan oluşturulur.
 * Prisma Client üretimi (`prisma generate`) db-persistence sorumluluğundadır; burada atlanır.
 */
import { execSync } from "node:child_process";
import fs from "node:fs";
import path from "node:path";

export const TEST_DATABASE_URL = "file:./test.db";

export default function setup(): void {
  const root = path.resolve(__dirname, "..");
  // `file:./test.db` Prisma tarafından schema.prisma'nın klasörüne (prisma/) göre çözülür.
  for (const suffix of ["", "-journal", "-wal", "-shm"]) {
    fs.rmSync(path.join(root, "prisma", `test.db${suffix}`), { force: true });
  }
  execSync("npx prisma db push --skip-generate", {
    cwd: root,
    stdio: "inherit",
    env: { ...process.env, NODE_ENV: "test", DATABASE_URL: TEST_DATABASE_URL },
  });
}
