/**
 * Kulüp sosyal medya / iletişim bağlantısı doğrulaması.
 * Android tarafındaki kurallarla birebir uyumludur:
 * - Yalnızca `https:` protokolü kabul edilir, kullanıcı adı/parola bilgisi içeremez.
 * - `INSTAGRAM`: `instagram.com/<kullanıcıadı>` (veya `www.instagram.com`).
 * - `WHATSAPP`: yalnızca `chat.whatsapp.com/<davetKodu>` (grup) ve `whatsapp.com/channel/<kanalId>` (kanal).
 *   `wa.me` ve `api.whatsapp.com` linkleri kişisel telefon numarası içerdiği için reddedilir.
 */

export type ClubLinkType = "INSTAGRAM" | "WHATSAPP";

export type LinkValidationResult =
  | { ok: true; normalizedUrl: string }
  | { ok: false; message: string };

const INSTAGRAM_PATH_PATTERN = /^\/[A-Za-z0-9](?:[A-Za-z0-9._]{0,28}[A-Za-z0-9])?\/?$/;
const WHATSAPP_GROUP_PATH_PATTERN = /^\/[A-Za-z0-9_-]{4,64}\/?$/;
const WHATSAPP_CHANNEL_PATH_PATTERN = /^\/channel\/[A-Za-z0-9_-]{4,64}\/?$/;

export function validateClubLink(type: ClubLinkType, rawUrl: string): LinkValidationResult {
  const trimmed = rawUrl.trim();
  if (trimmed.length === 0) {
    return { ok: false, message: "Bağlantı adresi boş olamaz." };
  }

  let parsed: URL;
  try {
    parsed = new URL(trimmed);
  } catch {
    return { ok: false, message: "Geçerli bir URL giriniz." };
  }

  if (parsed.protocol !== "https:") {
    return { ok: false, message: "Bağlantı yalnızca https:// ile başlamalıdır." };
  }

  if (parsed.username || parsed.password) {
    return { ok: false, message: "Bağlantı kimlik bilgisi içeremez." };
  }

  const host = parsed.hostname.toLowerCase();

  if (type === "INSTAGRAM") {
    if (host !== "instagram.com" && host !== "www.instagram.com") {
      return { ok: false, message: "Instagram bağlantısı instagram.com alan adını kullanmalıdır." };
    }
    if (!INSTAGRAM_PATH_PATTERN.test(parsed.pathname) || parsed.pathname.includes("..")) {
      return {
        ok: false,
        message: "Instagram bağlantısı instagram.com/<kullanıcıadı> biçiminde olmalıdır.",
      };
    }
    const cleanPath = parsed.pathname.replace(/\/+$/, "");
    return { ok: true, normalizedUrl: `https://www.instagram.com${cleanPath}` };
  }

  if (host === "wa.me" || host === "www.wa.me" || host === "api.whatsapp.com") {
    return {
      ok: false,
      message: "Kişisel telefon numarası içerdiği için wa.me bağlantıları kabul edilmez.",
    };
  }

  if (host === "chat.whatsapp.com") {
    if (!WHATSAPP_GROUP_PATH_PATTERN.test(parsed.pathname)) {
      return {
        ok: false,
        message: "WhatsApp grup bağlantısı chat.whatsapp.com/<davetKodu> biçiminde olmalıdır.",
      };
    }
    const cleanPath = parsed.pathname.replace(/\/+$/, "");
    return { ok: true, normalizedUrl: `https://chat.whatsapp.com${cleanPath}` };
  }

  if (host === "whatsapp.com" || host === "www.whatsapp.com") {
    if (!WHATSAPP_CHANNEL_PATH_PATTERN.test(parsed.pathname)) {
      return {
        ok: false,
        message: "WhatsApp kanal bağlantısı whatsapp.com/channel/<kanalId> biçiminde olmalıdır.",
      };
    }
    const cleanPath = parsed.pathname.replace(/\/+$/, "");
    return { ok: true, normalizedUrl: `https://whatsapp.com${cleanPath}` };
  }

  return {
    ok: false,
    message:
      "WhatsApp bağlantısı yalnızca chat.whatsapp.com/... veya whatsapp.com/channel/... olabilir.",
  };
}
