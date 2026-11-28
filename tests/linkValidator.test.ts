import { describe, expect, it } from "vitest";
import { validateClubLink } from "../src/utils/linkValidator";

describe("validateClubLink", () => {
  it("geçerli Instagram bağlantılarını kabul ve normalize eder", () => {
    expect(validateClubLink("INSTAGRAM", "https://instagram.com/bseu_yazilim")).toEqual({
      ok: true,
      normalizedUrl: "https://www.instagram.com/bseu_yazilim",
    });
    expect(validateClubLink("INSTAGRAM", "  https://www.instagram.com/bseu.tech/  ")).toEqual({
      ok: true,
      normalizedUrl: "https://www.instagram.com/bseu.tech",
    });
  });

  it("geçerli WhatsApp grup ve kanal bağlantılarını kabul eder", () => {
    expect(validateClubLink("WHATSAPP", "https://chat.whatsapp.com/AbCdEf123456")).toEqual({
      ok: true,
      normalizedUrl: "https://chat.whatsapp.com/AbCdEf123456",
    });
    expect(validateClubLink("WHATSAPP", "https://whatsapp.com/channel/0029VaAbCdEf/")).toEqual({
      ok: true,
      normalizedUrl: "https://whatsapp.com/channel/0029VaAbCdEf",
    });
    expect(validateClubLink("WHATSAPP", "https://www.whatsapp.com/channel/0029VaAbCdEf")).toEqual({
      ok: true,
      normalizedUrl: "https://whatsapp.com/channel/0029VaAbCdEf",
    });
  });

  it("https dışı ve kimlik bilgisi içeren bağlantıları reddeder", () => {
    expect(validateClubLink("INSTAGRAM", "http://instagram.com/bseu").ok).toBe(false);
    expect(validateClubLink("WHATSAPP", "http://chat.whatsapp.com/AbCdEf123456").ok).toBe(false);
    expect(validateClubLink("INSTAGRAM", "https://user:pass@instagram.com/bseu").ok).toBe(false);
  });

  it("wa.me ve api.whatsapp.com kişisel telefon numarası linklerini reddeder", () => {
    const waMe = validateClubLink("WHATSAPP", "https://wa.me/905321234567");
    expect(waMe.ok).toBe(false);
    if (!waMe.ok) expect(waMe.message).toContain("telefon");

    expect(validateClubLink("WHATSAPP", "https://api.whatsapp.com/send?phone=905321234567").ok).toBe(
      false,
    );
  });

  it("geçersiz Instagram ve WhatsApp yollarını reddeder", () => {
    expect(validateClubLink("INSTAGRAM", "https://instagram.com/").ok).toBe(false);
    expect(validateClubLink("INSTAGRAM", "https://instagram.com/p/C12345").ok).toBe(false);
    expect(validateClubLink("INSTAGRAM", "https://instagram.com/user..name").ok).toBe(false);
    expect(validateClubLink("INSTAGRAM", "https://twitter.com/bseu").ok).toBe(false);
    expect(validateClubLink("WHATSAPP", "https://whatsapp.com/12345").ok).toBe(false);
    expect(validateClubLink("WHATSAPP", "https://chat.whatsapp.com/").ok).toBe(false);
  });
});
