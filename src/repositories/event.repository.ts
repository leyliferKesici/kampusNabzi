import { randomUUID } from "node:crypto";
import { Prisma, type Event } from "@prisma/client";
import { prisma } from "../db/prisma";

export interface EventEntity {
  id: string;
  clubId: string;
  clubName: string;
  clubOwnerHash: string;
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
  club: { name: string; ownerHash: string };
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

export async function findUpcoming(
  filter: { clubId?: string; limit?: number; offset?: number } = {},
  nowMillis: number = Date.now(),
  clientHash?: string,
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
  try {
    const row = await prisma.event.update({
      where: { id },
      data: { isVerified },
      include: eventInclude(),
    });
    return toEntity(row);
  } catch (error) {
    if (error instanceof Prisma.PrismaClientKnownRequestError && error.code === "P2025") {
      return null;
    }
    throw error;
  }
}

export const eventRepository = {
  findUpcoming,
  findById,
  findUnverified,
  create,
  addAttendance,
  removeAttendance,
  setVerified,
};
