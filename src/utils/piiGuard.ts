/**
 * Kişisel veri (PII) tespiti. Saf fonksiyon; Express'ten bağımsızdır.
 *
 * Tasarım ilkesi: gerçek PII'yi yakala, yanlış pozitifleri (yıl, "3 kişi", ders kodu,
 * saat, tarih, fiyat) engelleme. Bu yüzden rakam örüntüleri rakam sınırlarına
 * (lookbehind/lookahead) bağlanır; ASCII dışı "\b" tuzağına düşmeyiz.
 */

export type PiiKind = "TR_PHONE" | "EMAIL" | "LONG_NUMBER_ID";

/** Rakamlar arası olası ayraçlar: boşluk, nokta, tire, eğik çizgi. */
const SEP = String.raw`[\s.\-/]*`;

/**
 * TR GSM: `05xx`, `5xx`, `+90 5xx`, `0090 5xx`, `90 5xx`, `(5xx)` ve 3-3-2-2 / 3-7 ayrıklı yazımlar.
 * Önünde/sonunda rakam olamaz (daha uzun bir sayının ortasından eşleşmeyi önler; uzun bloklar zaten
 * LONG_NUMBER_ID ile yakalanır).
 */
const TR_PHONE = new RegExp(
  String.raw`(?<!\d)(?:(?:\+|00)?90${SEP})?0?${SEP}\(?5\d{2}\)?${SEP}\d{3}${SEP}\d{2}${SEP}\d{2}(?!\d)`,
);

/** E-posta: standart biçim + "[at]" / "(at)" ile gizlenmiş biçim. */
const EMAIL = /[a-zA-Z0-9._%+-]+@[a-zA-Z0-9.-]+\.[a-zA-Z]{2,}/;
const EMAIL_OBFUSCATED = /[a-zA-Z0-9._%+-]+\s*[[(]\s*at\s*[\])]\s*[a-zA-Z0-9-]+\s*[[(]?\s*(?:dot|\.)\s*[\])]?\s*[a-zA-Z]{2,}/i;
/** Yerel kısmı olmayan, kurumsal/yaygın alan adı ("@bseu.edu.tr", "@gmail.com") paylaşımı. */
const EMAIL_BARE_DOMAIN =
  /@(?:[a-z0-9-]+\.)*(?:edu\.tr|gmail\.com|hotmail\.com|outlook\.com|yahoo\.com|icloud\.com|yandex\.com)(?![a-z0-9-])/i;

/** 9–11 haneli ardışık rakam bloğu: öğrenci no (9-10) / TCKN (11). Bitişik harf olsa da ("no2021123456") yakalanır. */
const LONG_NUMBER_ID = /(?<!\d)\d{9,11}(?!\d)/;

/** Normalizasyon: tam genişlikli rakamlar/@ vb. (NFKC) ve görünmez karakterler ile kaçışı engeller. */
function normalize(text: string): string {
  return text.normalize("NFKC").replace(/[\u200B-\u200D\u2060\uFEFF\u00AD]/g, "");
}

/** Bulunan PII türlerini döndürür (tekrarsız). Boş dizi = temiz metin. */
export function detectPii(text: string): PiiKind[] {
  if (typeof text !== "string" || text.length === 0) {
    return [];
  }
  const value = normalize(text);
  const found: PiiKind[] = [];
  if (TR_PHONE.test(value)) {
    found.push("TR_PHONE");
  }
  if (EMAIL.test(value) || EMAIL_OBFUSCATED.test(value) || EMAIL_BARE_DOMAIN.test(value)) {
    found.push("EMAIL");
  }
  if (LONG_NUMBER_ID.test(value)) {
    found.push("LONG_NUMBER_ID");
  }
  return found;
}
