import { randomUUID } from "node:crypto";
import { Prisma, type Club, type ClubLink } from "@prisma/client";
import { prisma } from "../db/prisma";
import { resolveOpenForTargets } from "./report.repository";
import {
  CLUB_CATEGORIES,
  CLUB_LINK_TYPES,
  type ClubCategory,
  type ClubLinkType,
} from "../schemas/club.schema";

export type ClubLinkEntity = Omit<ClubLink, "type"> & {
  type: ClubLinkType;
};

/**
 * Kulüp varlığı. `ownerHash`, `memberCount`, `foundedTerm` nullable'dır:
 * seed (resmî) kulüplerin sahibi yoktur (`ownerHash = null`), üye sayısı bilinmez.
 */
export type ClubEntity = Omit<Club, "category"> & {
  category: ClubCategory;
  links: ClubLinkEntity[];
};

const clubInclude = {
  links: true,
} satisfies Prisma.ClubInclude;

type ClubRow = Prisma.ClubGetPayload<{ include: typeof clubInclude }>;

function isClubCategory(value: string): value is ClubCategory {
  return (CLUB_CATEGORIES as readonly string[]).includes(value);
}

function isClubLinkType(value: string): value is ClubLinkType {
  return (CLUB_LINK_TYPES as readonly string[]).includes(value);
}

function toEntity(row: ClubRow): ClubEntity {
  if (!isClubCategory(row.category)) {
    throw new Error(`Veritabanında geçersiz kulüp kategorisi (club ${row.id}).`);
  }
  const links: ClubLinkEntity[] = row.links.map((l) => {
    if (!isClubLinkType(l.type)) {
      throw new Error(`Veritabanında geçersiz bağlantı türü (link ${l.id}).`);
    }
    return { ...l, type: l.type };
  });
  return { ...row, category: row.category, links };
}

export async function findAll(
  filter: { category?: ClubCategory; limit?: number; offset?: number } = {},
): Promise<ClubEntity[]> {
  const where: Prisma.ClubWhereInput = {};
  if (filter.category) where.category = filter.category;

  const rows = await prisma.club.findMany({
    where,
    include: clubInclude,
    orderBy: { createdAtMillis: "desc" },
    ...(filter.offset !== undefined ? { skip: filter.offset } : {}),
    ...(filter.limit !== undefined ? { take: filter.limit } : {}),
  });
  return rows.map(toEntity);
}

export async function findById(id: string): Promise<ClubEntity | null> {
  const row = await prisma.club.findUnique({ where: { id }, include: clubInclude });
  return row ? toEntity(row) : null;
}

export async function findUnverified(): Promise<ClubEntity[]> {
  const rows = await prisma.club.findMany({
    where: { isVerified: false },
    include: clubInclude,
    orderBy: { createdAtMillis: "desc" },
  });
  return rows.map(toEntity);
}

export async function create(input: {
  name: string;
  description: string;
  category: ClubCategory;
  memberCount?: number | null;
  ownerHash: string;
  links: { type: ClubLinkType; url: string }[];
}): Promise<ClubEntity> {
  const now = BigInt(Date.now());
  const row = await prisma.club.create({
    data: {
      id: randomUUID(),
      name: input.name,
      description: input.description,
      category: input.category,
      memberCount: input.memberCount ?? null,
      foundedTerm: null,
      isVerified: false,
      ownerHash: input.ownerHash,
      createdAtMillis: now,
      links: {
        create: input.links.map((link) => ({
          id: randomUUID(),
          type: link.type,
          url: link.url,
        })),
      },
    },
    include: clubInclude,
  });
  return toEntity(row);
}

export async function setVerified(id: string, isVerified: boolean): Promise<ClubEntity | null> {
  // updateMany: kayıt yoksa P2025 fırlatıp Prisma error log'una düşmek yerine count=0 döner.
  const { count } = await prisma.club.updateMany({ where: { id }, data: { isVerified } });
  if (count === 0) return null;
  const row = await prisma.club.findUnique({ where: { id }, include: clubInclude });
  return row ? toEntity(row) : null;
}

function isRetryableConflict(error: unknown): boolean {
  return (
    error instanceof Prisma.PrismaClientKnownRequestError &&
    (error.code === "P2002" || error.code === "P2034")
  );
}

/**
 * Kulübü tam taslakla günceller (tek transaction): alanlar yazılır, linkler komple silinip
 * yeniden oluşturulur, `isVerified=false` olur. Kulüp yoksa `null`.
 * `memberCount` verilmezse (undefined) mevcut değer korunur; `null` verilirse temizlenir.
 * Sahiplik kontrolü service katmanındadır.
 */
export async function update(
  id: string,
  input: {
    name: string;
    description: string;
    category: ClubCategory;
    links: { type: ClubLinkType; url: string }[];
    memberCount?: number | null;
  },
): Promise<ClubEntity | null> {
  const maxAttempts = 3;
  for (let attempt = 1; ; attempt++) {
    try {
      const row = await prisma.$transaction(async (tx) => {
        const existing = await tx.club.findUnique({ where: { id }, select: { id: true } });
        if (!existing) return null;
        await tx.clubLink.deleteMany({ where: { clubId: id } });
        return tx.club.update({
          where: { id },
          data: {
            name: input.name,
            description: input.description,
            category: input.category,
            ...(input.memberCount !== undefined ? { memberCount: input.memberCount } : {}),
            isVerified: false,
            links: {
              create: input.links.map((link) => ({
                id: randomUUID(),
                type: link.type,
                url: link.url,
              })),
            },
          },
          include: clubInclude,
        });
      });
      return row ? toEntity(row) : null;
    } catch (error) {
      if (error instanceof Prisma.PrismaClientKnownRequestError && error.code === "P2025") {
        return null;
      }
      if (attempt >= maxAttempts || !isRetryableConflict(error)) throw error;
    }
  }
}

async function removeClub(id: string, resolveReports: boolean): Promise<boolean> {
  return prisma.$transaction(async (tx) => {
    const events = resolveReports
      ? await tx.event.findMany({ where: { clubId: id }, select: { id: true } })
      : [];
    const result = await tx.club.deleteMany({ where: { id } });
    if (resolveReports) {
      await resolveOpenForTargets("CLUB", [id], tx);
      await resolveOpenForTargets("EVENT", events.map((e) => e.id), tx);
    }
    return result.count > 0;
  });
}

/**
 * Sahibin kendi silmesi: kulüp (linkler/etkinlikler Cascade ile) silinir; `Report` kayıtlarına
 * DOKUNULMAZ (açık kalır, admin `targetTitle=null` ile görür). Yoksa `false`.
 */
export async function remove(id: string): Promise<boolean> {
  return removeClub(id, false);
}

/**
 * Admin silmesi: kulüp silinir; kulübün VE etkinliklerinin OPEN bildirimleri aynı transaction'da
 * RESOLVED yapılır (silinmez). Yoksa `false`.
 */
export async function removeAsAdmin(id: string): Promise<boolean> {
  return removeClub(id, true);
}

export const clubRepository = {
  findAll,
  findById,
  findUnverified,
  create,
  update,
  remove,
  removeAsAdmin,
  setVerified,
};
