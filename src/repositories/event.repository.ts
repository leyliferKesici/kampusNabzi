import { randomUUID } from "node:crypto";
import { Prisma, type Event } from "@prisma/client";
import { prisma } from "../db/prisma";
import { resolveOpenForTargets } from "./report.repository";

export interface EventEntity {
  id: string;
  clubId: string;
  clubName: string;
  /** Kulüp sahibinin özeti; seed (sahipsiz) kulüplerde `null`. */
  clubOwnerHash: string | null;
  title: string;
  description: string;
  location: string;
  startsAtMillis: bigint;
  isVerified: boolean;
  createdAtMillis: bigint;
  attendeeCount: number;
  attendances: { clientHash: string }[];
}

type EventRow = Event & {
  club: { name: string; ownerHash: string | null };
  _count: { attendances: number };
  attendances?: { clientHash: string }[];
};

type Tx = Prisma.TransactionClient;

function eventInclude(clientHash?: string): Prisma.EventInclude {
  return {
    club: { select: { name: true, ownerHash: true } },
    _count: { select: { attendances: true } },
    ...(clientHash
      ? { attendances: { where: { clientHash }, select: { clientHash: true } } }
      : {}),
  };
}

function toEntity(row: EventRow): EventEntity {
  return {
    id: row.id,
    clubId: row.clubId,
    clubName: row.club.name,
    clubOwnerHash: row.club.ownerHash,
    title: row.title,
    description: row.description,
    location: row.location,
    startsAtMillis: row.startsAtMillis,
    isVerified: row.isVerified,
    createdAtMillis: row.createdAtMillis,
    attendeeCount: row._count.attendances,
    attendances: row.attendances ?? [],
  };
}

/**
 * Yaklaşan etkinlikler (startsAtMillis >= now), startsAtMillis ASC; opsiyonel `clubId` filtresi.
 */
export async function findUpcoming(
  filter: { clubId?: string; limit?: number; offset?: number } = {},
  clientHash?: string,
  nowMillis: number = Date.now(),
): Promise<EventEntity[]> {
  const where: Prisma.EventWhereInput = {
    startsAtMillis: { gte: BigInt(nowMillis) },
    ...(filter.clubId ? { clubId: filter.clubId } : {}),
  };

  const rows = await prisma.event.findMany({
    where,
    include: eventInclude(clientHash),
    orderBy: { startsAtMillis: "asc" },
    ...(filter.offset !== undefined ? { skip: filter.offset } : {}),
    ...(filter.limit !== undefined ? { take: filter.limit } : {}),
  });
  return rows.map(toEntity);
}

export async function findById(id: string, clientHash?: string): Promise<EventEntity | null> {
  const row = await prisma.event.findUnique({
    where: { id },
    include: eventInclude(clientHash),
  });
  return row ? toEntity(row) : null;
}

export async function findUnverified(): Promise<EventEntity[]> {
  const rows = await prisma.event.findMany({
    where: { isVerified: false },
    include: eventInclude(),
    orderBy: { startsAtMillis: "asc" },
  });
  return rows.map(toEntity);
}

export async function create(input: {
  clubId: string;
  title: string;
  description: string;
  location: string;
  startsAtMillis: number;
}): Promise<EventEntity> {
  const now = BigInt(Date.now());
  const row = await prisma.event.create({
    data: {
      id: randomUUID(),
      clubId: input.clubId,
      title: input.title,
      description: input.description,
      location: input.location,
      startsAtMillis: BigInt(input.startsAtMillis),
      isVerified: false,
      createdAtMillis: now,
    },
    include: eventInclude(),
  });
  return toEntity(row);
}

function isRetryableConflict(error: unknown): boolean {
  return (
    error instanceof Prisma.PrismaClientKnownRequestError &&
    (error.code === "P2002" || error.code === "P2034")
  );
}

async function addAttendanceTx(
  tx: Tx,
  eventId: string,
  clientHash: string,
): Promise<EventRow | null> {
  const existingEvent = await tx.event.findUnique({ where: { id: eventId }, select: { id: true } });
  if (!existingEvent) return null;

  const existingAttendance = await tx.eventAttendance.findUnique({
    where: { eventId_clientHash: { eventId, clientHash } },
    select: { id: true },
  });
  if (!existingAttendance) {
    await tx.eventAttendance.create({
      data: {
        id: randomUUID(),
        eventId,
        clientHash,
        createdAtMillis: BigInt(Date.now()),
      },
    });
  }

  return tx.event.findUnique({ where: { id: eventId }, include: eventInclude(clientHash) });
}

async function removeAttendanceTx(
  tx: Tx,
  eventId: string,
  clientHash: string,
): Promise<EventRow | null> {
  const existingEvent = await tx.event.findUnique({ where: { id: eventId }, select: { id: true } });
  if (!existingEvent) return null;

  await tx.eventAttendance.deleteMany({ where: { eventId, clientHash } });

  return tx.event.findUnique({ where: { id: eventId }, include: eventInclude(clientHash) });
}

export async function addAttendance(
  eventId: string,
  clientHash: string,
): Promise<EventEntity | null> {
  const maxAttempts = 3;
  for (let attempt = 1; ; attempt++) {
    try {
      const row = await prisma.$transaction((tx) => addAttendanceTx(tx, eventId, clientHash));
      return row ? toEntity(row) : null;
    } catch (error) {
      if (attempt >= maxAttempts || !isRetryableConflict(error)) throw error;
    }
  }
}

export async function removeAttendance(
  eventId: string,
  clientHash: string,
): Promise<EventEntity | null> {
  const maxAttempts = 3;
  for (let attempt = 1; ; attempt++) {
    try {
      const row = await prisma.$transaction((tx) => removeAttendanceTx(tx, eventId, clientHash));
      return row ? toEntity(row) : null;
    } catch (error) {
      if (attempt >= maxAttempts || !isRetryableConflict(error)) throw error;
    }
  }
}

export async function setVerified(id: string, isVerified: boolean): Promise<EventEntity | null> {
  // updateMany: kayıt yoksa P2025 fırlatıp Prisma error log'una düşmek yerine count=0 döner.
  const { count } = await prisma.event.updateMany({ where: { id }, data: { isVerified } });
  if (count === 0) return null;
  const row = await prisma.event.findUnique({ where: { id }, include: eventInclude() });
  return row ? toEntity(row) : null;
}

/**
 * Etkinliği günceller (clubId değişmez), `isVerified=false`. Yoksa `null`.
 * Sahiplik ve "geçmiş tarih" kontrolleri service/şema katmanındadır.
 */
export async function update(
  id: string,
  input: { title: string; description: string; location: string; startsAtMillis: number },
  clientHash?: string,
): Promise<EventEntity | null> {
  try {
    const row = await prisma.event.update({
      where: { id },
      data: {
        title: input.title,
        description: input.description,
        location: input.location,
        startsAtMillis: BigInt(input.startsAtMillis),
        isVerified: false,
      },
      include: eventInclude(clientHash),
    });
    return toEntity(row);
  } catch (error) {
    if (error instanceof Prisma.PrismaClientKnownRequestError && error.code === "P2025") {
      return null;
    }
    throw error;
  }
}

/**
 * Sahibin kendi silmesi: etkinlik silinir (katılımlar Cascade ile); `Report` kayıtlarına DOKUNULMAZ
 * (açık kalır, admin `targetTitle=null` ile görür). Yoksa `false`.
 */
export async function remove(id: string): Promise<boolean> {
  const result = await prisma.event.deleteMany({ where: { id } });
  return result.count > 0;
}

/** Admin silmesi: etkinlik silinir; OPEN bildirimleri aynı transaction'da RESOLVED yapılır (silinmez). Yoksa `false`. */
export async function removeAsAdmin(id: string): Promise<boolean> {
  return prisma.$transaction(async (tx) => {
    const result = await tx.event.deleteMany({ where: { id } });
    await resolveOpenForTargets("EVENT", [id], tx);
    return result.count > 0;
  });
}

async function toggleAttendanceTx(
  tx: Tx,
  eventId: string,
  clientHash: string,
): Promise<EventRow | null> {
  const existingEvent = await tx.event.findUnique({ where: { id: eventId }, select: { id: true } });
  if (!existingEvent) return null;

  const removed = await tx.eventAttendance.deleteMany({ where: { eventId, clientHash } });
  if (removed.count === 0) {
    await tx.eventAttendance.create({
      data: {
        id: randomUUID(),
        eventId,
        clientHash,
        createdAtMillis: BigInt(Date.now()),
      },
    });
  }

  return tx.event.findUnique({ where: { id: eventId }, include: eventInclude(clientHash) });
}

/**
 * Katılım aç/kapa (Android uyumu): kayıt varsa siler, yoksa ekler — tek transaction.
 * `@@unique([eventId, clientHash])` çift kaydı engeller; P2002/P2034'te yeniden denenir.
 * attendeeCount satır sayımından gelir, bu yüzden negatife düşemez. Etkinlik yoksa `null`.
 */
export async function toggleAttendance(
  eventId: string,
  clientHash: string,
): Promise<EventEntity | null> {
  const maxAttempts = 3;
  for (let attempt = 1; ; attempt++) {
    try {
      const row = await prisma.$transaction((tx) => toggleAttendanceTx(tx, eventId, clientHash));
      return row ? toEntity(row) : null;
    } catch (error) {
      if (attempt >= maxAttempts || !isRetryableConflict(error)) throw error;
    }
  }
}

export const eventRepository = {
  findUpcoming,
  findById,
  findUnverified,
  create,
  update,
  remove,
  removeAsAdmin,
  addAttendance,
  removeAttendance,
  toggleAttendance,
  setVerified,
};
