import { randomUUID } from "node:crypto";
import { Prisma, type Club, type ClubLink } from "@prisma/client";
import { prisma } from "../db/prisma";
import {
  CLUB_CATEGORIES,
  CLUB_LINK_TYPES,
  type ClubCategory,
  type ClubLinkType,
} from "../schemas/club.schema";

export type ClubLinkEntity = Omit<ClubLink, "type"> & {
  type: ClubLinkType;
};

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
  memberCount: number;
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
      memberCount: input.memberCount,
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
  try {
    const row = await prisma.club.update({
      where: { id },
      data: { isVerified },
      include: clubInclude,
    });
    return toEntity(row);
  } catch (error) {
    if (error instanceof Prisma.PrismaClientKnownRequestError && error.code === "P2025") {
      return null;
    }
    throw error;
  }
}

export const clubRepository = {
  findAll,
  findById,
  findUnverified,
  create,
  setVerified,
};
