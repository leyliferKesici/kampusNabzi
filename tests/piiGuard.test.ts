/** detectPii birim testleri: Türk GSM, e-posta, TCKN / öğrenci no ve yanlış-pozitif örnekleri. */
import { describe, expect, it } from "vitest";
import { detectPii } from "../src/utils/piiGuard";

describe("detectPii", () => {
  it.each([
    ["05xx boşluklu GSM", "Bana 0532 123 45 67 numarasından ulaşın"],
    ["05xx bitişik GSM", "Numaram 05321234567"],
    ["+90 GSM", "Ara: +90 532 123 45 67"],
    ["+90 tireli GSM", "+90-532-123-45-67 whatsapp"],
    ["5xx tireli GSM", "532-123-45-67 arayın"],
    ["e-posta", "Detaylar için ogrenci.adi@bilecik.edu.tr adresine yazın"],
    ["e-posta (gmail)", "test.kisi+kampus@gmail.com"],
    ["TCKN 11 hane", "Kimlik: 12345678901"],
    ["öğrenci no 9 hane", "Öğrenci no 221234567"],
    ["öğrenci no 10 hane", "No: 2112345678"],
  ])("%s → PII bulunur", (_label, text) => {
    const found = detectPii(text);
    expect(Array.isArray(found)).toBe(true);
    expect(found.length).toBeGreaterThan(0);
  });

  it("birden çok PII türünü ayrı ayrı raporlar", () => {
    const found = detectPii("Mail: a.b@c.com, tel: 0532 123 45 67");
    expect(new Set(found).size).toBeGreaterThanOrEqual(2);
  });

  it.each([
    ["boş metin", ""],
    ["saat", "Kütüphane 22.00'de kapanıyor"],
    ["akademik yıl", "2025-2026 güz dönemi"],
    ["kısa sayılar", "3. kattaki 40 masa ve 120 sandalye yetmiyor"],
    ["8 haneli sayı", "Proje kodu 12345678"],
    ["12 haneli sayı (sınır dışı)", "Seri 123456789012"],
    ["ders kodu", "BİL-101 ve MAT 201 dersleri"],
    ["@ işareti tek başına", "Toplantı @ kütüphane, saat 14:30"],
    ["fiyat", "Set 1.250 TL civarı"],
    ["tarih", "15.01.2026 tarihli sınav"],
    ["seed metni", "Vize ve final haftalarında kütüphane 22.00'de kapanıyor."],
  ])("%s → yanlış-pozitif yok", (_label, text) => {
    expect(detectPii(text)).toEqual([]);
  });
});
