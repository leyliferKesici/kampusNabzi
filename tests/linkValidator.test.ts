import { describe, expect, it } from "vitest";
import { validateClubLink } from "../src/utils/linkValidator";

/**
 * Android `ClubLinkType.accepts(url)` (Club.kt) ile birebir parite.
 * Örnekler `CreateClubViewModelTest.linkValidation_acceptsClubChannels_rejectsPersonalOrInsecureLinks`.
 */
describe("validateClubLink — Android CreateClubViewModelTest örnekleri", () => {
  it.each([
    ["INSTAGRAM", "https://instagram.com/ornek.kulup"],
    ["INSTAGRAM", "https://www.instagram.com/ornek_kulup/"],
    ["WHATSAPP", "https://chat.whatsapp.com/AbCdEf123456GhIj"],
    ["WHATSAPP", "https://whatsapp.com/channel/0029VaAbCdEf1234"],
  ] as const)("%s kabul: %s (adres aynen saklanır)", (type, url) => {
    expect(validateClubLink(type, url)).toEqual({ ok: true, normalizedUrl: url });
  });

  it.each([
    ["INSTAGRAM", "http://instagram.com/ornek", "http"],
    ["WHATSAPP", "https://wa.me/905321234567", "wa.me telefon numarası"],
    ["WHATSAPP", "https://instagram.com/ornek", "yanlış tür"],
    ["INSTAGRAM", "https://instagram.com.sahte.com/x", "başka site"],
  ] as const)("%s red: %s (%s)", (type, url, _reason) => {
    expect(validateClubLink(type, url).ok).toBe(false);
  });
});

describe("validateClubLink — regex sınırları", () => {
  it("baştaki/sondaki boşluk trim edilir; www. ve sondaki / korunur", () => {
    expect(validateClubLink("INSTAGRAM", "  https://www.instagram.com/bseu.tech/  ")).toEqual({
      ok: true,
      normalizedUrl: "https://www.instagram.com/bseu.tech/",
    });
    expect(validateClubLink("WHATSAPP", "https://www.whatsapp.com/channel/0029VaAbCdEf/")).toEqual({
      ok: true,
      normalizedUrl: "https://www.whatsapp.com/channel/0029VaAbCdEf/",
    });
  });

  it("Zero-PII: kabul edilen linkin ?sorgu kısmı normalizedUrl'den atılır", () => {
    expect(validateClubLink("INSTAGRAM", "https://instagram.com/bseu_yazilim?igsh=abc")).toEqual({
      ok: true,
      normalizedUrl: "https://instagram.com/bseu_yazilim",
    });
    expect(validateClubLink("INSTAGRAM", "https://www.instagram.com/bseu_yazilim/?utm_source=qr")).toEqual({
      ok: true,
      normalizedUrl: "https://www.instagram.com/bseu_yazilim/",
    });
    expect(validateClubLink("WHATSAPP", "https://chat.whatsapp.com/AbCdEf123456?tel=05321234567")).toEqual({
      ok: true,
      normalizedUrl: "https://chat.whatsapp.com/AbCdEf123456",
    });
  });

  it("Instagram kullanıcı adı [A-Za-z0-9._]{1,30}", () => {
    expect(validateClubLink("INSTAGRAM", `https://instagram.com/${"a".repeat(30)}`).ok).toBe(true);
    expect(validateClubLink("INSTAGRAM", `https://instagram.com/${"a".repeat(31)}`).ok).toBe(false);
    expect(validateClubLink("INSTAGRAM", "https://instagram.com/a").ok).toBe(true);
    expect(validateClubLink("INSTAGRAM", "https://instagram.com/").ok).toBe(false);
    expect(validateClubLink("INSTAGRAM", "https://instagram.com/p/C12345").ok).toBe(false);
    expect(validateClubLink("INSTAGRAM", "https://instagram.com/bseu-yazilim").ok).toBe(false);
    expect(validateClubLink("INSTAGRAM", "https://twitter.com/bseu").ok).toBe(false);
    expect(validateClubLink("INSTAGRAM", "https://user:pass@instagram.com/bseu").ok).toBe(false);
  });

  it("WhatsApp kodu [A-Za-z0-9]{10,40}", () => {
    expect(validateClubLink("WHATSAPP", `https://chat.whatsapp.com/${"A".repeat(10)}`).ok).toBe(true);
    expect(validateClubLink("WHATSAPP", `https://chat.whatsapp.com/${"A".repeat(9)}`).ok).toBe(false);
    expect(validateClubLink("WHATSAPP", `https://chat.whatsapp.com/${"A".repeat(40)}`).ok).toBe(true);
    expect(validateClubLink("WHATSAPP", `https://chat.whatsapp.com/${"A".repeat(41)}`).ok).toBe(false);
    expect(validateClubLink("WHATSAPP", "https://chat.whatsapp.com/AbCdEf_12345").ok).toBe(false);
    expect(validateClubLink("WHATSAPP", "https://chat.whatsapp.com/AbCdEf-12345").ok).toBe(false);
    expect(validateClubLink("WHATSAPP", "https://whatsapp.com/channel/ok").ok).toBe(false);
    expect(validateClubLink("WHATSAPP", "https://whatsapp.com/1234567890AB").ok).toBe(false);
    expect(validateClubLink("WHATSAPP", "https://chat.whatsapp.com/").ok).toBe(false);
    expect(validateClubLink("WHATSAPP", "http://chat.whatsapp.com/AbCdEf123456").ok).toBe(false);
  });

  it("wa.me ve api.whatsapp.com açık telefon mesajıyla reddedilir", () => {
    for (const url of ["https://wa.me/905321234567", "https://api.whatsapp.com/send?phone=905321234567"]) {
      const res = validateClubLink("WHATSAPP", url);
      expect(res.ok).toBe(false);
      if (!res.ok) expect(res.message).toContain("telefon");
    }
  });
});
