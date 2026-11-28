/**
 * Report veri erişim katmanı.
 *
 * - Polimorfik hedef (NEED | CLUB | EVENT) → FK yok; hedef silinince temizlik burada
 *   (`deleteForTarget(s)`) ve silme akışlarında aynı transaction içinde yapılır.
 * - Zero-PII: yalnızca `clientHash` (HMAC-SHA256) saklanır; serbest metin yoktur.
 */
import { Prisma } from "@prisma/client";
import { prisma } from "../db/prisma";
import {
  REPORT_REASONS,
  REPORT_TARGET_TYPES,
  type ReportReason,
  type ReportTargetType,
} from "../schemas/report.schema";

/** Prisma istemcisi veya transaction istemcisi (silme akışlarıyla atomik temizlik için). */
export type ReportDb = Prisma.TransactionClient;

export interface ReportSummaryRow {
  targetType: ReportTargetType;
  targetId: string;
  title: string;
  reportCount: number;
  reasons: Partial<Record<ReportReason, number>>;
  lastReportedAtMillis: number;
}

function isReason(value: string): value is ReportReason {
  return (REPORT_REASONS as readonly string[]).includes(value);
}

function isTargetType(value: string): value is ReportTargetType {
  return (REPORT_TARGET_TYPES as readonly string[]).includes(value);
}

function isRetryableConflict(error: unknown): boolean {
  return (
    error instanceof Prisma.PrismaClientKnownRequestError &&
    (error.code === "P2002" || error.code === "P2034")
  );
}

/**
 * İdempotent bildirim: kayıt yoksa ekler, varsa yalnızca sebebi (ve zamanı) günceller.
 * Eşzamanlı çift istekte P2002/P2034 yeniden denenir.
 */
export async function upsertReport(input: {
  targetType: ReportTargetType;
  targetId: string;
  clientHash: string;
  reason: ReportReason;
}): Promise<void> {
  const { targetType, targetId, clientHash, reason } = input;
  const maxAttempts = 3;
  for (let attempt = 1; ; attempt++) {
    try {
      const now = BigInt(Date.now());
      await prisma.report.upsert({
        where: { targetType_targetId_clientHash: { targetType, targetId, clientHash } },
        create: { targetType, targetId, clientHash, reason, createdAtMillis: now },
        update: { reason, createdAtMillis: now },
      });
      return;
    } catch (error) {
      if (attempt >= maxAttempts || !isRetryableConflict(error)) throw error;
    }
  }
}

/** Tek hedefin tüm bildirimlerini siler; silinen adedi döner (0 olabilir). */
export async function deleteForTarget(
  targetType: ReportTargetType,
  targetId: string,
  db: ReportDb = prisma,
): Promise<number> {
  const result = await db.report.deleteMany({ where: { targetType, targetId } });
  return result.count;
}

/** Aynı türden birden çok hedefin bildirimlerini siler (ör. kulüp silinince etkinlikleri). */
export async function deleteForTargets(
  targetType: ReportTargetType,
  ids: string[],
  db: ReportDb = prisma,
): Promise<number> {
  if (ids.length === 0) return 0;
  const result = await db.report.deleteMany({ where: { targetType, targetId: { in: ids } } });
  return result.count;
}

interface Acc {
  targetType: ReportTargetType;
  targetId: string;
  reportCount: number;
  reasons: Partial<Record<ReportReason, number>>;
  last: bigint;
}

/**
 * Hedef başına özet: adet, sebep dağılımı, son bildirim zamanı ve içerik başlığı.
 * Hedefi artık olmayan (yetim) bildirimler döndürülmez. Sıralama service'tedir.
 */
export async function summarize(): Promise<ReportSummaryRow[]> {
  const rows = await prisma.report.findMany({
    select: { targetType: true, targetId: true, reason: true, createdAtMillis: true },
  });
  if (rows.length === 0) return [];

  const groups = new Map<string, Acc>();
  for (const row of rows) {
    if (!isTargetType(row.targetType) || !isReason(row.reason)) continue;
    const key = `${row.targetType}:${row.targetId}`;
    let acc = groups.get(key);
    if (!acc) {
      acc = {
        targetType: row.targetType,
        targetId: row.targetId,
        reportCount: 0,
        reasons: {},
        last: 0n,
      };
      groups.set(key, acc);
    }
    acc.reportCount += 1;
    acc.reasons[row.reason] = (acc.reasons[row.reason] ?? 0) + 1;
    if (row.createdAtMillis > acc.last) acc.last = row.createdAtMillis;
  }

  const idsOf = (type: ReportTargetType): string[] =>
    [...groups.values()].filter((g) => g.targetType === type).map((g) => g.targetId);

  const [needs, clubs, events] = await Promise.all([
    prisma.need.findMany({ where: { id: { in: idsOf("NEED") } }, select: { id: true, title: true } }),
    prisma.club.findMany({ where: { id: { in: idsOf("CLUB") } }, select: { id: true, name: true } }),
    prisma.event.findMany({ where: { id: { in: idsOf("EVENT") } }, select: { id: true, title: true } }),
  ]);
  const titles = new Map<string, string>();
  for (const n of needs) titles.set(`NEED:${n.id}`, n.title);
  for (const c of clubs) titles.set(`CLUB:${c.id}`, c.name);
  for (const e of events) titles.set(`EVENT:${e.id}`, e.title);

  const result: ReportSummaryRow[] = [];
  for (const [key, acc] of groups) {
    const title = titles.get(key);
    if (title === undefined) continue; // yetim bildirim
    result.push({
      targetType: acc.targetType,
      targetId: acc.targetId,
      title,
      reportCount: acc.reportCount,
      reasons: acc.reasons,
      lastReportedAtMillis: Number(acc.last),
    });
  }
  return result;
}

export const reportRepository = {
  upsertReport,
  deleteForTarget,
  deleteForTargets,
  summarize,
};
