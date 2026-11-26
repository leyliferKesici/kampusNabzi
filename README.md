# Kampüsün Nabzı

**Bilecik Şeyh Edebali Üniversitesi** öğrencilerinin ihtiyaçlarını paylaştığı, kulüp etkinliklerini keşfettiği ve birbirine destek olduğu kampüs uygulaması.

> Yarışma teması: **Topluluk • Toplum • Toplanmak**

## 30 saniyede proje

> Kampüsün Nabzı, öğrencilerin ihtiyaçlarını paylaşıp birbirine destek olduğu ve kulüp etkinliklerini takip ettiği bir uygulama. Android tarafında MVVM mimarisi kullandık: ekran yalnızca çiziyor, ViewModel işi yönetiyor, repository de verinin nereden geldiğini gizliyor. Bu sayede uygulama tek satır değişiklikle örnek veriden gerçek sunucuya geçebiliyor. En önemli ilkemiz gizlilik: hiçbir kişisel veri almıyoruz, kullanıcıyı yalnızca rastgele bir anonim anahtarla tanıyoruz ve kişisel bilgi içeren paylaşımları sunucu tarafında engelliyoruz. Renklerimiz üniversitenin kurumsal bordosundan geliyor ve 42 otomatik testle uygulamanın doğru çalıştığını sürekli kontrol ediyoruz.

## İçindekiler
- [Depo düzeni](#depo-düzeni)
- [Uygulamada neler var?](#uygulamada-neler-var)
- [Kullanılan teknolojiler](#kullanılan-teknolojiler)
- [Proje sunumu](#proje-sunumu)
- [Gizlilik ilkeleri](#gizlilik-ilkeleri)
- [Yol haritası](#yol-haritası)
- [Ekip çalışması kuralları](#ekip-çalışması-kuralları)

## Depo düzeni

Kod `main` dalında değil, iki ayrı dalda geliştirilir. Bu dal yalnızca projenin tanıtımını içerir.

| Dal | İçerik | Ayrıntılı belge |
|---|---|---|
| [`frontend`](https://github.com/leyliferKesici/kampusNabzi/tree/frontend) | Android uygulaması (Kotlin, Jetpack Compose) | [Android README](https://github.com/leyliferKesici/kampusNabzi/blob/frontend/README.md) |
| [`backend`](https://github.com/leyliferKesici/kampusNabzi/tree/backend) | REST API (Node.js, Express, Prisma) | [Backend README](https://github.com/leyliferKesici/kampusNabzi/blob/backend/README.md) · [API sözleşmesi](https://github.com/leyliferKesici/kampusNabzi/blob/backend/docs/api-contract.md) |

## Uygulamada neler var?

Ana ekranın üstünde üç sekme vardır: **💬 İhtiyaçlar · 🎭 Kulüpler · 🗺️ Harita**.

| Bölüm | Özellikler |
|---|---|
| **💬 İhtiyaçlar** | İhtiyaç paylaşma (başlık, açıklama, kategori), destek verme, çözüm süreci (Açık → Çözüm sürecinde → Çözüldü), kategori filtresi, "Kampüsün nabzı" özet kartı. "Ekip arıyorum" ilanlarında "Destek ver" yerine "Katıl". |
| **🎭 Kulüpler** | Kulüp listesi ve detayı, kulüp ekleme (ad, genel amaç, kategori, Instagram/WhatsApp linkleri), etkinlik ekleme (tarih-saat, yer), etkinliğe katılım, Liste / Takvim görünümü, kendi eklediğin kulüp ve etkinlikleri düzenleme ve silme. |
| **🗺️ Harita** | Kampüsteki önemli yerlerin listesi; dokununca telefondaki harita uygulamasında açılır. |

- **Tasarım:** Üniversitenin kurumsal bordosu (`#A70E13`, resmi logodan alındı) ve beyaz; her kategorinin kendi rengi var. Uygulama ikonunda nabız çizgisi ve "BŞEÜ" yazısı bulunuyor.
- **Hesap yok:** Uygulama kullanıcı hesabı istemez, anonim çalışır.

## Kullanılan teknolojiler

| Alan | Teknoloji |
|---|---|
| **Android arayüz** | Kotlin, Jetpack Compose, Material 3 |
| **Android mimarisi** | MVVM (ViewModel, Kotlin Flow), repository deseni |
| **Ekranlar arası geçiş** | Navigation Compose |
| **Sunucuyla iletişim** | Retrofit, kotlinx-serialization |
| **Android derleme** | Gradle Kotlin DSL, version catalog · minSdk 26, targetSdk 37 |
| **Backend** | Node.js, TypeScript, Express, Prisma, Zod |
| **Backend güvenliği** | Helmet, istek sınırlama (express-rate-limit), kişisel veri filtresi, HMAC ile anonim kimlik |
| **Veritabanı** | SQLite (geliştirme), PostgreSQL (yayın) |
| **Test** | JUnit ve kotlinx-coroutines-test (Android, 42 test) · Vitest (backend) |

## Gizlilik ilkeleri

- Ad, e-posta, öğrenci numarası veya telefon **istenmez ve saklanmaz**.
- Telefon ilk açılışta rastgele bir anahtar üretir; sunucu bu anahtarın yalnızca tek yönlü özetini (HMAC) saklar.
- Paylaşılan metinde telefon numarası, e-posta veya kimlik numarası varsa sunucu paylaşımı reddeder.
- Kulüp linklerinde kişisel telefon numarası içeren WhatsApp (`wa.me`) linkleri kabul edilmez.
- Kişisel veri gerektiren her yeni özellik ekipçe ve KVKK açısından değerlendirilir.

## Yol haritası

**Tamamlandı**
- [x] İhtiyaç paylaşma, destek verme ve çözüm süreci
- [x] Kulüp ve etkinlik ekleme, düzenleme, silme
- [x] Etkinlik takvimi
- [x] "Ekip arıyorum" için "Katıl" akışı
- [x] İhtiyaçların backend'e bağlanması
- [x] Bordo tasarım ve uygulama ikonu

**Sırada**
- [ ] Kulüp ve etkinliklerin backend'e bağlanması
- [ ] Kulüp ve etkinlikler için yönetici onayı
- [ ] Uygunsuz içerik için "Bildir" butonu
- [ ] Gerçek kulüp ve bina bilgileri
- [ ] Kampüs haritası ve kampüs içi yol tarifi
- [ ] Pomodoro ve birlikte çalışan öğrenci sayısı

Her maddenin nedeni ve gerektirdikleri [Android README'nin yol haritası](https://github.com/leyliferKesici/kampusNabzi/blob/frontend/README.md#yol-haritası) bölümünde yazılıdır.

## Ekip çalışması kuralları

- `main` dalına doğrudan commit atılmaz; kod `frontend` ve `backend` dallarında kalır.
- API'de bir değişiklik gerekiyorsa önce [API sözleşmesi](https://github.com/leyliferKesici/kampusNabzi/blob/backend/docs/api-contract.md) güncellenir, sonra kod yazılır.
- Commit'lerde GitHub'ın gizli e-posta adresi (`...@users.noreply.github.com`) kullanılır.
