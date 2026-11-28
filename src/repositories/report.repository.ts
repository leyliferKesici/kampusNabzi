/**
 * Report veri erişim katmanı ("Bildir" v2).
 *
 * - Polimorfik hedef (NEED | CLUB | EVENT | APP) → FK yok.
 * - Bildirimler HİÇBİR durumda silinmez (authorReportedCount için geçmiş korunur): içerik
 *   silinince OPEN bildirimler RESOLVED yapılır (`resolveOpenForTargets`, silme transaction'ında).
 * - Zero-PII: yalnızca `reporterHash`/`authorHash` (HMAC-SHA256) + sabit sebep + piiGuard'dan geçmiş açıklama.
 */
import { randomUUID } from "node:crypto";
import { Prisma } from "@prisma/client";
import { prisma } from "../db/prisma";
import {
  REPORT_REASONS,
  REPORT_TARGET_TYPES,
  type ContentReportTargetType,
  type ReportReason,
  type ReportTargetType,
} from "../schemas/report.schema";

/** Prisma istemcisi veya transaction istemcisi (silme akışlarıyla atomik çözüm için). */
export type ReportDb = Prisma.TransactionClient;

export interface CreatedReport {
  id: string;
  createdAtMillis: bigint;
}

export interface OpenReportRow {
  id: string;
  targetType: ReportTargetType;
  targetId: string | null;
  /** İçerik silindiyse veya APP ise null. */
  targetTitle: string | null;
  reason: ReportReason;
  description: string;
  reporterHash: string;
  reporterReportCount: number;
  authorHash: string | null;
  authorReportedCount: number;
  createdAtMillis: bigint;
}

function isTargetType(value: string): value is ReportTargetType {
  return (REPORT_TARGET_TYPES as readonly string[]).includes(value);
}

function isReason(value: string): value is ReportReason {
  return (REPORT_REASONS as readonly string[]).includes(value);
}

function isRetryableConflict(error: unknown): boolean {
  return error instanceof Prisma.PrismaClientKnownRequestError && error.code === "P2034";
}

/**
 * Bildirim oluşturur. İçerik türlerinde aynı reporterHash'in aynı (targetType,targetId) için OPEN
 * bildirimi varsa `null` döner (service 409 ALREADY_REPORTED'a çevirir). Kontrol + ekleme tek
 * (serializable) transaction'dadır; eşzamanlı çakışmada (P2034) yeniden denenir. APP için tekrar
 * kontrolü YOKTUR (yalnızca rate limit).
 */
export async function createIfNotAlreadyOpen(input: {
  targetType: ReportTargetType;
  targetId: string | null;
  reason: ReportReason;
  description: string;
  reporterHash: string;
  authorHash: string | null;
}): Promise<CreatedReport | null> {
  const maxAttempts = 3;
  for (let attempt = 1; ; attempt++) {
    try {
      return await prisma.$transaction(
        async (tx) => {
          if (input.targetType !== "APP") {
            const existing = await tx.report.findFirst({
              where: {
                reporterHash: input.reporterHash,
                targetType: input.targetType,
                targetId: input.targetId,
                status: "OPEN",
              },
              select: { id: true },
            });
            if (existing) return null;
          }
          return tx.report.create({
            data: {
              id: randomUUID(),
              targetType: input.targetType,
              targetId: input.targetId,
              reason: input.reason,
              description: input.description,
              reporterHash: input.reporterHash,
              authorHash: input.authorHash,
              status: "OPEN",
              createdAtMillis: BigInt(Date.now()),
            },
            select: { id: true, createdAtMillis: true },
          });
        },
        { isolationLevel: Prisma.TransactionIsolationLevel.Serializable },
      );
    } catch (error) {
      if (attempt >= maxAttempts || !isRetryableConflict(error)) throw error;
    }
  }
}

/**
 * Yalnızca OPEN bildirimler (createdAtMillis DESC) + toplu sayımlar (groupBy; N+1 yok) + hedef başlıkları.
 * Sayımlar tüm durumları (OPEN + RESOLVED) kapsar. Bozuk (bilinmeyen tür/sebep) satırlar atlanır.
 */
export async function findOpenWithCounts(): Promise<OpenReportRow[]> {
  const rows = await prisma.report.findMany({
    where: { status: "OPEN" },
    orderBy: { createdAtMillis: "desc" },
  });
  if (rows.length === 0) return [];

  const reporterHashes = [...new Set(rows.map((r) => r.reporterHash))];
  const authorHashes = [
    ...new Set(rows.map((r) => r.authorHash).filter((h): h is string => h !== null)),
  ];
  const idsOf = (type: ContentReportTargetType): string[] => [
    ...new Set(
      rows
        .filter((r) => r.targetType === type && r.targetId !== null)
        .map((r) => r.targetId as string),
    ),
  ];

  const [reporterCounts, authorCounts, needs, clubs, events] = await Promise.all([
    prisma.report.groupBy({
      by: ["reporterHash"],
      where: { reporterHash: { in: reporterHashes } },
      _count: { _all: true },
    }),
    authorHashes.length === 0
      ? Promise.resolve([] as { authorHash: string | null; _count: { _all: number } }[])
      : prisma.report.groupBy({
          by: ["authorHash"],
          where: { authorHash: { in: authorHashes } },
          _count: { _all: true },
        }),
    prisma.need.findMany({ where: { id: { in: idsOf("NEED") } }, select: { id: true, title: true } }),
    prisma.club.findMany({ where: { id: { in: idsOf("CLUB") } }, select: { id: true, name: true } }),
    prisma.event.findMany({ where: { id: { in: idsOf("EVENT") } }, select: { id: true, title: true } }),
  ]);

  const reporterCount = new Map(reporterCounts.map((g) => [g.reporterHash, g._count._all]));
  const authorCount = new Map<string, number>();
  for (const g of authorCounts) {
    if (g.authorHash !== null) authorCount.set(g.authorHash, g._count._all);
  }

  const titles = new Map<string, string>();
  for (const n of needs) titles.set(`NEED:${n.id}`, n.title);
  for (const c of clubs) titles.set(`CLUB:${c.id}`, c.name);
  for (const e of events) titles.set(`EVENT:${e.id}`, e.title);

  const result: OpenReportRow[] = [];
  for (const row of rows) {
    if (!isTargetType(row.targetType) || !isReason(row.reason)) continue;
    result.push({
      id: row.id,
      targetType: row.targetType,
      targetId: row.targetId,
      targetTitle:
        row.targetId === null ? null : (titles.get(`${row.targetType}:${row.targetId}`) ?? null),
      reason: row.reason,
      description: row.description,
      reporterHash: row.reporterHash,
      reporterReportCount: reporterCount.get(row.reporterHash) ?? 0,
      authorHash: row.authorHash,
      authorReportedCount: row.authorHash === null ? 0 : (authorCount.get(row.authorHash) ?? 0),
      createdAtMillis: row.createdAtMillis,
    });
  }
  return result;
}

/**
 * Bildirimi RESOLVED yapar. Kayıt yoksa `false`; zaten RESOLVED ise `true` (idempotent, değişiklik yok).
 */
export async function resolveById(id: string): Promise<boolean> {
  const existing = await prisma.report.findUnique({ where: { id }, select: { id: true } });
  if (!existing) return false;
  await prisma.report.updateMany({
    where: { id, status: "OPEN" },
    data: { status: "RESOLVED", resolvedAtMillis: BigInt(Date.now()) },
  });
  return true;
}

/**
 * Hedef içeriklerin OPEN bildirimlerini RESOLVED yapar (SİLMEZ). Admin silme akışlarında içerik
 * silme ile aynı transaction'da çağrılır. Çözülen satır sayısını döner.
 */
export async function resolveOpenForTargets(
  targetType: ContentReportTargetType,
  ids: string[],
  db: ReportDb = prisma,
): Promise<number> {
  if (ids.length === 0) return 0;
  const result = await db.report.updateMany({
    where: { targetType, targetId: { in: ids }, status: "OPEN" },
    data: { status: "RESOLVED", resolvedAtMillis: BigInt(Date.now()) },
  });
  return result.count;
}

export const reportRepository = {
  createIfNotAlreadyOpen,
  findOpenWithCounts,
  resolveById,
  resolveOpenForTargets,
};
