/**
 * Android `SampleNeeds.kt` (bilecik.kampusnabzi.data.fake) ile birebir aynı 9 örnek ihtiyaç.
 *
 * - `seedDatabase(prisma)` testlerden de çağrılabilir; idempotenttir (upsert).
 * - Dosya doğrudan çalıştırıldığında (`npm run db:seed` / `npx prisma db seed`) seed eder.
 *
 * Zaman kararı: Kotlin tarafı `now - 2 * DAY` gibi göreli zamanlar kullanır. Testlerin
 * deterministik olması için göreli farklar SABİT bir referans zamandan
 * (`SEED_REFERENCE_MILLIS` = 2026-11-17T09:00:00.000Z) hesaplanır. İstenirse
 * `seedDatabase(prisma, { now })` ile başka bir referans verilebilir.
 *
 * Kişiye özel alanlar (`isSupportedByMe`, `isMine`) istemciye göre hesaplanır, saklanmaz.
 * Kulüpler (v2): `prisma/data/kulupler.json` (frontend `docs/kulupler.json` kopyası) içindeki
 * 106 resmî kulüp `SEED_CLUBS` olarak dışa verilir ve id aynen korunarak upsert edilir:
 * `isVerified=true`, `ownerHash=null` (sahipsiz → isMine=false, PATCH/DELETE 403),
 * `memberCount=null`, `foundedTerm` dosyadan. Danışman/başkan gibi kişisel alanlar YOKTUR ve
 * eklenmez (Zero-PII). Açıklamalar 500 karakteri aşabilir (yalnızca API girdisi doğrulanır).
 * Kullanıcıların oluşturduğu kulüplere dokunulmaz.
 *
 * Seed kayıtlarının sahibi sabit `SEED_OWNER_HASH`'tir; bu değer hex olmayan karakter
 * içerdiği için hiçbir gerçek HMAC-SHA256 çıktısıyla çakışamaz (hiçbir istemci seed
 * kayıtlarının sahibi olamaz). Seed için NeedSupport satırı oluşturulmaz; `supportCount`
 * Android'deki toplam sayaçla aynı tutulur.
 */
import "dotenv/config";
import { PrismaClient } from "@prisma/client";
import type { NeedCategory, NeedStatus } from "../src/schemas/need.schema";
import { CLUB_CATEGORIES, type ClubCategory } from "../src/schemas/club.schema";
import kuluplerJson from "./data/kulupler.json";

const MINUTE = 60 * 1000;
const HOUR = 60 * MINUTE;
const DAY = 24 * HOUR;

/** Sabit seed referans zamanı (2026-11-17T09:00:00.000Z). */
export const SEED_REFERENCE_MILLIS = Date.UTC(2026, 10, 17, 9, 0, 0);

/** Seed kayıtlarının sabit sahip özeti (64 karakter, hex değil → gerçek hash ile çakışmaz). */
export const SEED_OWNER_HASH = "seed".padEnd(64, "0");

export interface SampleNeed {
  id: string;
  title: string;
  description: string;
  category: NeedCategory;
  status: NeedStatus;
  supportCount: number;
  /** Referans zamandan geriye ms cinsinden fark (Kotlin: `now - X`). */
  ageMillis: number;
}

export const SAMPLE_NEEDS: readonly SampleNeed[] = [
  {
    id: "kutuphane-24-saat",
    title: "Kütüphane sınav haftasında 24 saat açık olsun",
    description:
      "Vize ve final haftalarında kütüphane 22.00'de kapanıyor. Yurtta sessiz " +
      "çalışma alanı yetersiz. Sınav dönemlerinde en azından bir katın 24 saat açık " +
      "kalmasını istiyoruz.",
    category: "ACADEMIC",
    status: "OPEN",
    supportCount: 128,
    ageMillis: 2 * DAY,
  },
  {
    id: "aksam-servisi",
    title: "Akşam servis seferleri artırılsın",
    description:
      "18.00'den sonra şehir merkezine giden servisler çok seyrek. Akşam " +
      "dersinden çıkan öğrenciler 40 dakikaya kadar bekliyor.",
    category: "TRANSPORT",
    status: "IN_PROGRESS",
    supportCount: 47,
    ageMillis: 5 * DAY,
  },
  {
    id: "sokak-lambalari",
    title: "Mühendislik binası yolundaki lambalar yanmıyor",
    description:
      "Yurtlardan mühendislik fakültesine giden yürüyüş yolunda üç sokak " +
      "lambası bir haftadır yanmıyor. Akşam saatlerinde yol çok karanlık.",
    category: "CAMPUS_ISSUE",
    status: "IN_PROGRESS",
    supportCount: 54,
    ageMillis: 7 * HOUR,
  },
  {
    id: "tasarimci-araniyor",
    title: "Mobil uygulama yarışması için tasarımcı arıyoruz",
    description:
      "Bahar dönemindeki mobil uygulama yarışmasına iki yazılımcıyla " +
      "katılıyoruz. Arayüz tasarımıyla ilgilenen bir ekip arkadaşı arıyoruz. Bölüm fark etmez.",
    category: "TEAM_SEARCH",
    status: "OPEN",
    supportCount: 5,
    ageMillis: 3 * HOUR,
  },
  {
    id: "diferansiyel-calisma-grubu",
    title: "Diferansiyel denklemler için çalışma grubu",
    description:
      "Final öncesi haftada iki gün birlikte soru çözmek isteyen arkadaşlarla " +
      "bir çalışma grubu kurmak istiyorum.",
    category: "ACADEMIC",
    status: "OPEN",
    supportCount: 12,
    ageMillis: 1 * DAY,
  },
  {
    id: "teknik-cizim-seti",
    title: "İkinci el teknik çizim seti",
    description:
      "Birinci sınıf teknik resim dersi için kullanılmış bir çizim seti " +
      "arıyorum. Dönem sonunda geri verebilirim.",
    category: "SUPPLIES",
    status: "OPEN",
    supportCount: 3,
    ageMillis: 30 * MINUTE,
  },
  {
    id: "ev-arkadasi",
    title: "Merkeze yakın ev için ev arkadaşı",
    description:
      "Şehir merkezinde iki odalı bir evde kalıyorum, ikinci odaya ev " +
      "arkadaşı arıyorum. Detayları uygulama içinden konuşabiliriz.",
    category: "HOUSING",
    status: "OPEN",
    supportCount: 8,
    ageMillis: 3 * DAY,
  },
  {
    id: "vejetaryen-menu",
    title: "Yemekhanede vejetaryen menü seçeneği",
    description: "Her öğünde en az bir vejetaryen ana yemek seçeneği olmasını istiyoruz.",
    category: "FOOD",
    status: "RESOLVED",
    supportCount: 36,
    ageMillis: 20 * DAY,
  },
  {
    id: "mama-istasyonu",
    title: "Kampüse sokak hayvanları için mama istasyonları",
    description:
      "Kampüsteki kedi ve köpekler için kalıcı mama ve su istasyonları kurulsun. " +
      "Gönüllü öğrenciler doldurma işini üstlenebilir.",
    category: "OTHER",
    status: "RESOLVED",
    supportCount: 61,
    ageMillis: 14 * DAY,
  },
];

export interface SeedClub {
  id: string;
  name: string;
  description: string;
  category: ClubCategory;
  foundedTerm: string;
}

function toSeedClubs(raw: unknown): SeedClub[] {
  if (!Array.isArray(raw)) throw new Error("kulupler.json bir dizi olmalı.");
  const ids = new Set<string>();
  return raw.map((item: unknown, index): SeedClub => {
    const c = item as Record<string, unknown>;
    const { id, name, description, category, foundedTerm } = c;
    if (
      typeof id !== "string" ||
      typeof name !== "string" ||
      typeof description !== "string" ||
      typeof foundedTerm !== "string" ||
      typeof category !== "string" ||
      !(CLUB_CATEGORIES as readonly string[]).includes(category)
    ) {
      throw new Error(`kulupler.json geçersiz kayıt (index ${index}).`);
    }
    if (ids.has(id)) throw new Error(`kulupler.json yinelenen id: ${id}`);
    ids.add(id);
    // Yalnızca beyaz listedeki alanlar alınır; dosyaya ileride kişisel alan eklense bile DB'ye girmez.
    return { id, name, description, category: category as ClubCategory, foundedTerm };
  });
}

/** Frontend `docs/kulupler.json` ile birebir 106 resmî kulüp. */
export const SEED_CLUBS: readonly SeedClub[] = toSeedClubs(kuluplerJson);

/**
 * 9 örnek ihtiyacı yükler/sıfırlar. Mevcut seed kayıtları SampleNeeds.kt değerlerine geri
 * döndürülür ve bunlara ait destek kayıtları silinir (sayaç/satır tutarlılığı). Seed dışı
 * kayıtlara dokunulmaz.
 */
export async function seedDatabase(
  prisma: PrismaClient,
  options: { now?: number; includeClubs?: boolean } = {},
): Promise<number> {
  const now = options.now ?? SEED_REFERENCE_MILLIS;
  const ids = SAMPLE_NEEDS.map((n) => n.id);
  const includeClubs = options.includeClubs ?? true;

  await prisma.$transaction([
    prisma.needSupport.deleteMany({ where: { needId: { in: ids } } }),
    ...SAMPLE_NEEDS.map((n) => {
      const createdAtMillis = BigInt(now - n.ageMillis);
      const data = {
        title: n.title,
        description: n.description,
        category: n.category,
        status: n.status,
        supportCount: n.supportCount,
        ownerHash: SEED_OWNER_HASH,
        createdAtMillis,
        updatedAtMillis: createdAtMillis,
      };
      return prisma.need.upsert({
        where: { id: n.id },
        create: { id: n.id, ...data },
        update: data,
      });
    }),
  ]);

  if (includeClubs) {
    await seedClubs(prisma, now);
  }

  return SAMPLE_NEEDS.length;
}

/**
 * 106 resmî kulübü upsert eder (id aynen). Kayıt sırası dosya sırasıyla korunur:
 * `createdAtMillis = now - index` (liste createdAtMillis DESC sıralandığında dosya sırası).
 */
export async function seedClubs(prisma: PrismaClient, now: number = SEED_REFERENCE_MILLIS): Promise<number> {
  await prisma.$transaction(
    SEED_CLUBS.map((c, index) => {
      const data = {
        name: c.name,
        description: c.description,
        category: c.category,
        memberCount: null,
        foundedTerm: c.foundedTerm,
        isVerified: true,
        ownerHash: null,
        createdAtMillis: BigInt(now - index),
      };
      return prisma.club.upsert({
        where: { id: c.id },
        create: { id: c.id, ...data },
        update: data,
      });
    }),
  );
  return SEED_CLUBS.length;
}

async function main(): Promise<void> {
  const prisma = new PrismaClient();
  try {
    const count = await seedDatabase(prisma);
    const byStatus = await prisma.need.groupBy({ by: ["status"], _count: { _all: true } });
    const summary = byStatus.map((g) => `${g.status}=${g._count._all}`).join(", ");
    const verifiedClubs = await prisma.club.count({ where: { isVerified: true, ownerHash: null } });
    console.info(
      `Seed tamamlandı: ${count} örnek ihtiyaç (${summary}), ${SEED_CLUBS.length} resmî kulüp ` +
        `(DB'de sahipsiz+onaylı: ${verifiedClubs}).`,
    );
  } finally {
    await prisma.$disconnect();
  }
}

if (require.main === module) {
  main().catch((error: unknown) => {
    console.error("Seed başarısız:", error instanceof Error ? error.message : error);
    process.exit(1);
  });
}
