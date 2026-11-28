/**
 * Kulüp sosyal medya / iletişim bağlantısı doğrulaması.
 *
 * Android `ClubLinkType.accepts(url)` (data/model/Club.kt) ile BİREBİR aynıdır:
 * girdi `trim()` edilir ve aşağıdaki düzenli ifadelerle TAM eşleşme aranır
 * (Kotlin `Regex.matches` = baştan sona eşleşme → burada `^...$`).
 *
 * - `INSTAGRAM`: `https://(www\.)?instagram\.com/[A-Za-z0-9._]{1,30}/?(\?\S*)?`
 * - `WHATSAPP`:  `https://(chat\.whatsapp\.com/[A-Za-z0-9]{10,40}|(www\.)?whatsapp\.com/channel/[A-Za-z0-9]{10,40})/?(\?\S*)?`
 *
 * `wa.me` ve `api.whatsapp.com` linkleri kişisel telefon numarası içerdiği için açık bir
 * hata mesajıyla reddedilir. Kabul edilen adres değiştirilmeden (yalnızca trim) saklanır;
 * böylece Android'in gönderdiği ve geri okuduğu değer aynıdır.
 */

export type ClubLinkType = "INSTAGRAM" | "WHATSAPP";

export type LinkValidationResult =
  | { ok: true; normalizedUrl: string }
  | { ok: false; message: string };

/** Android `ClubLinkType.INSTAGRAM` deseni (tam eşleşme). */
export const INSTAGRAM_LINK_PATTERN =
  /^https:\/\/(www\.)?instagram\.com\/[A-Za-z0-9._]{1,30}\/?(\?\S*)?$/;

/** Android `ClubLinkType.WHATSAPP` deseni (tam eşleşme). */
export const WHATSAPP_LINK_PATTERN =
  /^https:\/\/(chat\.whatsapp\.com\/[A-Za-z0-9]{10,40}|(www\.)?whatsapp\.com\/channel\/[A-Za-z0-9]{10,40})\/?(\?\S*)?$/;

/** Savunma amaçlı üst sınır (Android desenleri zaten bundan çok kısa adres üretir). */
export const CLUB_LINK_URL_MAX = 2048;

/** Kişisel telefon numarası taşıyan WhatsApp adresleri (wa.me, api.whatsapp.com). */
const PHONE_WHATSAPP_PATTERN = /^(https?:\/\/)?(www\.)?(wa\.me|api\.whatsapp\.com)(\/|\?|$)/i;

export const LINK_MESSAGES = {
  empty: "Bağlantı adresi boş olamaz.",
  tooLong: `Bağlantı adresi en fazla ${CLUB_LINK_URL_MAX} karakter olabilir.`,
  phone: "Kişisel telefon numarası içerdiği için wa.me / api.whatsapp.com bağlantıları kabul edilmez. Grup (chat.whatsapp.com/...) veya kanal (whatsapp.com/channel/...) linki kullan.",
  instagram:
    "Instagram bağlantısı https://instagram.com/<kullanıcıadı> biçiminde olmalıdır.",
  whatsapp:
    "WhatsApp bağlantısı https://chat.whatsapp.com/<davetKodu> veya https://whatsapp.com/channel/<kanalId> biçiminde olmalıdır.",
} as const;

/** Android `ClubLinkType.accepts(url)` karşılığı. */
export function acceptsClubLink(type: ClubLinkType, rawUrl: string): boolean {
  const url = rawUrl.trim();
  if (url.length === 0 || url.length > CLUB_LINK_URL_MAX) return false;
  return type === "INSTAGRAM" ? INSTAGRAM_LINK_PATTERN.test(url) : WHATSAPP_LINK_PATTERN.test(url);
}

/**
 * Zero-PII: Android regex'i `?...` sorgu kısmına izin verir; bu kısım serbest metin (ör. telefon)
 * taşıyabileceği için kabul edilir ama veritabanına sorgu kısmı atılarak yazılır.
 */
function stripQuery(url: string): string {
  const i = url.indexOf("?");
  return i === -1 ? url : url.slice(0, i);
}

export function validateClubLink(type: ClubLinkType, rawUrl: string): LinkValidationResult {
  const url = rawUrl.trim();
  if (url.length === 0) {
    return { ok: false, message: LINK_MESSAGES.empty };
  }
  if (url.length > CLUB_LINK_URL_MAX) {
    return { ok: false, message: LINK_MESSAGES.tooLong };
  }

  if (type === "INSTAGRAM") {
    return INSTAGRAM_LINK_PATTERN.test(url)
      ? { ok: true, normalizedUrl: stripQuery(url) }
      : { ok: false, message: LINK_MESSAGES.instagram };
  }

  if (PHONE_WHATSAPP_PATTERN.test(url)) {
    return { ok: false, message: LINK_MESSAGES.phone };
  }
  return WHATSAPP_LINK_PATTERN.test(url)
    ? { ok: true, normalizedUrl: stripQuery(url) }
    : { ok: false, message: LINK_MESSAGES.whatsapp };
}
