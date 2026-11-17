/**
 * Need veri erişim katmanı.
 *
 * - Yalnızca Prisma sorguları ve atomik transaction'lar burada yaşar; iş kuralları
 *   (sahiplik, sıralama, DTO) service katmanındadır.
 * - SQLite enum desteklemediği için `category`/`status` String saklanır; bu sınırda
 *   `NeedCategory`/`NeedStatus` tiplerine daraltılır (bilinmeyen değer → hata).
 * - Zero-PII: yalnızca `ownerHash` / `clientHash` (HMAC-SHA256) işlenir.
 */
import { randomUUID } from "node:crypto";
import { Prisma, type Need } from "@prisma/client";
import { prisma } from "../db/prisma";
import {
  NEED_CATEGORIES,
  NEED_STATUSES,
  type NeedCategory,
  type NeedStatus,
} from "../schemas/need.schema";

export type NeedEntity = Omit<Need, "category" | "status"> & {
  category: NeedCategory;
  status: NeedStatus;
  supports: { clientHash: string }[];
};

const needInclude = {
  supports: { select: { clientHash: true } },
} satisfies Prisma.NeedInclude;

type NeedRow = Prisma.NeedGetPayload<{ include: typeof needInclude }>;
type Tx = Prisma.TransactionClient;

function isNeedCategory(value: string): value is NeedCategory {
  return (NEED_CATEGORIES as readonly string[]).includes(value);
}

function isNeedStatus(value: string): value is NeedStatus {
  return (NEED_STATUSES as readonly string[]).includes(value);
}

/** DB satırını tipli varlığa daraltır. Bozuk veri sessizce geçmez. */
function toEntity(row: NeedRow): NeedEntity {
  const { category, status } = row;
  if (!isNeedCategory(category)) {
    throw new Error(`Veritabanında geçersiz kategori değeri (need ${row.id}).`);
  }
  if (!isNeedStatus(status)) {
    throw new Error(`Veritabanında geçersiz durum değeri (need ${row.id}).`);
  }
  return { ...row, category, status };
}

export async function findAll(
  filter: { category?: NeedCategory; status?: NeedStatus } = {},
): Promise<NeedEntity[]> {
  const where: Prisma.NeedWhereInput = {};
  if (filter.category) where.category = filter.category;
  if (filter.status) where.status = filter.status;
  const rows = await prisma.need.findMany({ where, include: needInclude });
  return rows.map(toEntity);
}

export async function findById(id: string): Promise<NeedEntity | null> {
  const row = await prisma.need.findUnique({ where: { id }, include: needInclude });
  return row ? toEntity(row) : null;
}

/** Filtresiz, tüm kayıtların durum dağılımı (pulse). */
export async function countByStatus(): Promise<{ OPEN: number; IN_PROGRESS: number; RESOLVED: number }> {
  const groups = await prisma.need.groupBy({ by: ["status"], _count: { _all: true } });
  const result = { OPEN: 0, IN_PROGRESS: 0, RESOLVED: 0 };
  for (const g of groups) {
    if (isNeedStatus(g.status)) result[g.status] = g._count._all;
  }
  return result;
}

/** Need + sahibinin ilk NeedSupport kaydı tek atomik transaction'da (supportCount=1, OPEN). */
export async function create(input: {
  title: string;
  description: string;
  category: NeedCategory;
  ownerHash: string;
}): Promise<NeedEntity> {
  const now = BigInt(Date.now());
  const row = await prisma.$transaction(async (tx) => {
    return tx.need.create({
      data: {
        id: randomUUID(),
        title: input.title,
        description: input.description,
        category: input.category,
        status: "OPEN",
        supportCount: 1,
        ownerHash: input.ownerHash,
        createdAtMillis: now,
        updatedAtMillis: now,
        supports: { create: { clientHash: input.ownerHash, createdAtMillis: now } },
      },
      include: needInclude,
    });
  });
  return toEntity(row);
}

function isRetryableConflict(error: unknown): boolean {
  return (
    error instanceof Prisma.PrismaClientKnownRequestError &&
    // P2002: unique ihlali (eşzamanlı çift ekleme), P2034: yazma çakışması/deadlock
    (error.code === "P2002" || error.code === "P2034")
  );
}

async function toggleSupportTx(tx: Tx, needId: string, clientHash: string): Promise<NeedRow | null> {
  const need = await tx.need.findUnique({ where: { id: needId }, select: { id: true } });
  if (!need) return null;

  // Önce silmeyi dene: SQLite'ta yazma kilidini hemen alır; varsa destek geri çekilir.
  const removed = await tx.needSupport.deleteMany({ where: { needId, clientHash } });
  if (removed.count > 0) {
    // supportCount asla negatife düşmez.
    await tx.need.updateMany({
      where: { id: needId, supportCount: { gt: 0 } },
      data: { supportCount: { decrement: 1 } },
    });
  } else {
    // Eşzamanlı ikinci ekleme @@unique([needId, clientHash]) ile P2002 fırlatır → tx geri alınır.
    await tx.needSupport.create({
      data: { needId, clientHash, createdAtMillis: BigInt(Date.now()) },
    });
    await tx.need.update({ where: { id: needId }, data: { supportCount: { increment: 1 } } });
  }

  return tx.need.findUnique({ where: { id: needId }, include: needInclude });
}

/**
 * Destek toggle'ı — tek `prisma.$transaction`. Çift tıklama yarışında unique kısıtı
 * ihlal edilirse transaction tamamen geri alınır ve güncel durum üzerinden yeniden denenir.
 * İhtiyaç yoksa `null`.
 */
export async function toggleSupport(needId: string, clientHash: string): Promise<NeedEntity | null> {
  const maxAttempts = 3;
  for (let attempt = 1; ; attempt++) {
    try {
      const row = await prisma.$transaction((tx) => toggleSupportTx(tx, needId, clientHash));
      return row ? toEntity(row) : null;
    } catch (error) {
      if (attempt >= maxAttempts || !isRetryableConflict(error)) throw error;
    }
  }
}

/** Durum günceller. Varlık kontrolü service'tedir; kayıt yoksa Prisma P2025 fırlatır. */
export async function updateStatus(id: string, status: NeedStatus): Promise<NeedEntity> {
  const row = await prisma.need.update({
    where: { id },
    data: { status, updatedAtMillis: BigInt(Date.now()) },
    include: needInclude,
  });
  return toEntity(row);
}

/** Sağlık kontrolü: veritabanı erişilebilir mi (SELECT 1). Erişilemezse fırlatır. */
export async function ping(): Promise<void> {
  await prisma.$queryRaw`SELECT 1`;
}

/** Testler için tüm tabloları temizler. */
export async function resetDatabase(): Promise<void> {
  await prisma.$transaction([
    prisma.needReport.deleteMany(),
    prisma.needSupport.deleteMany(),
    prisma.need.deleteMany(),
  ]);
}

export const needRepository = {
  findAll,
  findById,
  countByStatus,
  create,
  toggleSupport,
  updateStatus,
  resetDatabase,
  ping,
};
