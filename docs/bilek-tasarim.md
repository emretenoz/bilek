# Bilek — Galaxy Watch'tan telefon ekranı izleme ve kontrol

> Bu belge tasarım aşamasındaki kararları kaydeder. Güncel kurulum, bağlantı yolları ve görüntü ayarları için [0.1.2 kullanım kılavuzuna](../README.md) bakın.

18 Aralık 2026 · Emre Tenöz

## Amaç ve kapsam

Bilek, cepteki Android telefonun ekranını Galaxy Watch8'den görüp dokunarak kontrol etmeyi sağlar. Hedef kısa işler: bir butona basmak, bir şeye göz atmak, müziği değiştirmek. Bağlantı Bluetooth üzerinden kurulur, kişisel kullanım içindir ve APK olarak sideload edilir.

**MVP'de olanlar**

- Saatte telefon ekranının canlı görüntüsü (5–10 fps, yaklaşık 450×450)
- Saatte dokunma: telefonda aynı noktaya tıklama
- Kaydırma (swipe) ve bezel ile dikey kaydırma
- Geri, Ana ekran ve Son uygulamalar tuşları
- Saat uygulaması açılınca yayının başlaması, kapanınca durması

**Kapsam dışı (şimdilik)**

- Wi-Fi üzerinden yüksek fps modu
- Ses aktarımı
- Saatten metin yazma (klavye)
- Telefon kilidini saatten PIN ile açma
- Play Store yayını

## Mimari

Telefon görüntüyü gönderir, saat dokunmayı geri yollar. Hepsi tek Bluetooth kanalından geçer (`ChannelClient`, `/bilek/stream`).

```
Telefon (Android)                                   Galaxy Watch8 (Wear OS)
┌───────────────────────────────┐                   ┌───────────────────────────────┐
│ CaptureService                │ ── FRAME (JPEG) ─▶│ Görüntü                       │
│ MediaProjection+VirtualDisplay│ ◀────── ACK ───── │ JPEG çözülür, ekranda gösterilir│
│ Küçük kareyi JPEG sıkıştırır  │                   │ Sığdır ve Yakınlaştır modları │
├───────────────────────────────┤                   ├───────────────────────────────┤
│ BilekAccessibilityService     │ ◀─ TAP,SWIPE,KEY ─│ Hareket algılama              │
│ dispatchGesture() ile dokunur │                   │ Dokunma, uzun basma, kaydırma │
│ performGlobalAction() ile tuş │                   │ Bezel ve saatin geri tuşu     │
├───────────────────────────────┤                   ├───────────────────────────────┤
│ WearListenerService           │ ◀── START/STOP ── │ Bağlantı yöneticisi           │
│ Kanal açılınca ekranı uyandırır│                  │ Açılınca START, kapanınca STOP│
└───────────────────────────────┘                   └───────────────────────────────┘
```

*Bilek mimarisi · 2 uygulama, 1 Bluetooth kanalı*

Ağır işlerin hepsi telefonda yapılır: ekran yakalama, sıkıştırma ve dokunmaları uygulama. Saat yalnızca görüntüyü gösterir ve hareketleri iletir. Bu sayede saatin pili korunur.

## Protokol

İki uygulama tek bir `ChannelClient` kanalı üzerinden (yol: `/bilek/stream`) ikili (binary) mesajlarla konuşur. Her mesaj `[1 bayt tür][4 bayt uzunluk][gövde]` biçimindedir. Koordinatlar 0–1 arasında normalize edilir, böylece iki tarafın çözünürlüğü birbirinden bağımsız olur.

| Tür | Yön | Gövde | Amaç |
|---|---|---|---|
| `HELLO` | Telefon → Saat | ekran genişliği, yüksekliği, döndürme | Oturum başında oranı bildirir |
| `FRAME` | Telefon → Saat | kare no, genişlik, yükseklik, JPEG baytları | Ekran görüntüsü |
| `ACK` | Saat → Telefon | kare no | Kare çizildi, sıradakini gönder |
| `TAP` | Saat → Telefon | x, y (0–1) | Tek dokunma |
| `LONG_PRESS` | Saat → Telefon | x, y, süre (ms) | Uzun basma |
| `SWIPE` | Saat → Telefon | x1, y1, x2, y2, süre (ms) | Kaydırma |
| `SCROLL` | Saat → Telefon | adım (+/−) | Bezel ile dikey kaydırma |
| `KEY` | Saat → Telefon | BACK, HOME, RECENTS, NOTIFICATIONS | Sistem tuşları |
| `START` / `STOP` | Saat → Telefon | kalite, hedef fps | Yayını açar veya kapatır |

**Akış kontrolü:** Telefon aynı anda en fazla 1–2 kareyi "yolda" tutar ve `ACK` gelmeden yenisini göndermez. Bluetooth yavaşladığında kareler kuyrukta birikmez. Gecikme düşük kalır, sadece fps düşer.

**Sıkıştırma:** MVP'de JPEG yeterli (kalite 40–60, kare başına yaklaşık 15–30 KB). Ekran değişmediğinde kare gönderilmez. Bunun için bir önceki karenin özeti (hash) karşılaştırılır.

## Telefon tarafı

Telefon uygulaması üç parçadan oluşur: ekranı yakalayan bir foreground service, dokunmaları uygulayan bir AccessibilityService ve saatten gelen bağlantıyı dinleyen bir WearableListenerService.

**1. Kurulum ekranı (Activity)**

- Erişilebilirlik iznini açmak için kullanıcıyı ayarlara yönlendirir.
- Ekran paylaşımı iznini `MediaProjectionManager.createScreenCaptureIntent()` ile ister. Kullanıcı "Tek uygulama" değil "Tüm ekran" seçmeli.
- İzin gelince yakalama servisini başlatır.

**2. CaptureService (foreground service, türü `mediaProjection`)**

- Android 14 ve sonrasında verilen izin yalnızca bir kez kullanılabilir. Bu yüzden MediaProjection oturumu kapatılmaz, servis ayakta kalır. Yayın yokken `VirtualDisplay.setSurface(null)` ile duraklatılır, `START` gelince surface geri bağlanır.
- VirtualDisplay doğrudan küçük boyutta açılır (örneğin uzun kenar 480 px). Ölçekleme işini GPU yapar.
- `ImageReader` (RGBA_8888) → Bitmap → JPEG, arka plan thread'inde yapılır.
- `ACK` beklemeli gönderim ve aynı kareyi atlama burada uygulanır.
- Yayın sırasında ekranı açık tutmak için wake lock alınır, `STOP` gelince bırakılır.

**3. BilekAccessibilityService**

- Ayar dosyasında `canPerformGestures="true"` olmalı.
- `TAP`, `LONG_PRESS` ve `SWIPE` mesajları `GestureDescription` + `dispatchGesture()` ile uygulanır. Normalize koordinatlar gerçek ekran boyutuyla (`WindowMetrics.bounds`) çarpılır.
- `SCROLL` kısa bir dikey swipe'a çevrilir.
- `KEY` mesajları `performGlobalAction()` ile yapılır (BACK, HOME, RECENTS, NOTIFICATIONS).
- `STOP` sonrası ekranı kapatmak için `GLOBAL_ACTION_LOCK_SCREEN` kullanılabilir.

**4. WearListenerService**

- Saat kanalı açınca (`onChannelOpened`) CaptureService'e haber verir ve ekranı uyandırır.
- Ekranı uyandırmak için `ACQUIRE_CAUSES_WAKEUP` bayraklı wake lock en basit yoldur. Bu yöntem eski (deprecated) sayılır, cihazda erken test edilmeli.

**Önemli:** Wear Data Layer'ın çalışması için telefon ve saat uygulamasının `applicationId`'si aynı olmalı ve ikisi aynı anahtarla imzalanmalı.

## Saat tarafı

Saat uygulaması tek ekranlı bir Wear OS uygulamasıdır (Kotlin + Wear Compose). Kareleri gösterir, hareketleri telefona yollar ve bezeli kaydırmaya çevirir.

**Bağlantı**

- `CapabilityClient` ile `bilek_phone` yeteneğini taşıyan telefon düğümü bulunur, `ChannelClient.openChannel()` ile kanal açılır.
- Uygulama ön plana gelince `START` gönderilir. Arka plana geçince veya ambient moda girince `STOP` gönderilir.
- Uygulama açıkken ekranın kapanmaması için `FLAG_KEEP_SCREEN_ON` kullanılır.

**Görüntü**

- JPEG arka planda `BitmapFactory` ile çözülür, `Image` bileşenine verilir, ardından `ACK` gönderilir.
- Telefon ekranı uzun (yaklaşık 20:9), saat yuvarlak. Bu yüzden iki görünüm modu olmalı:
  - **Sığdır:** Ekranın tamamı görünür ama dar bir şerit olur. Yazılar zor okunur.
  - **Yakınlaştır:** Genişlik saate sığar, görüntünün bir bölümü gösterilir. Gösterilen pencere bezel ile yukarı aşağı kaydırılır.
- Dokunma koordinatı telefona gönderilmeden önce aktif modun kaydırma ve ölçek dönüşümü tersine çevrilir.

**Hareketler**

- `detectTapGestures`: tek dokunma → `TAP`, uzun basma → `LONG_PRESS`
- `detectDragGestures`: sürükleme bitince başlangıç, bitiş ve süreyle `SWIPE` gönderilir
- `onRotaryScrollEvent`: bezel (döner ya da dokunmatik) → `SCROLL`
- Saatin geri tuşu → telefonda `BACK`
- Ekranın üst kenarında küçük bir tutamak bulunur. Dokununca Ana ekran, Son uygulamalar, Bildirimler, mod değiştirme ve bağlantıyı kesme seçenekleri açılır.

**Dikkat:** Wear OS'un soldan kaydırıp kapatma (swipe-to-dismiss) hareketi telefona gönderilecek kaydırmalarla çakışır. Temada `android:windowSwipeToDismiss="false"` ayarlanmalı, `SwipeDismissableNavHost` kullanılmamalı.

## Sınırlar ve riskler

En büyük risk, telefon cepteyken ve ekran kapalıyken ekran yakalama oturumunun ayakta kalıp kalmayacağı. Bu yüzden ilk test edilecek şey bu olmalı.

| Risk | Etkisi | Çözüm veya kabul |
|---|---|---|
| Ekran paylaşımı izni oturum başına | İzin bitince telefona dokunmadan yayın yeniden başlamaz | Oturumu kapatmadan duraklat. Servis ölürse saatte "Telefonda izin ver" uyarısı göster |
| Ekran kilitlenince oturum bitebilir (sürüme veya One UI'a göre değişir) | Cepten çıkarmadan kullanılamaz | Aşama 1'de cihazda test et. Smart Lock'ta saati güvenilir cihaz yap |
| Kilit ekranı (PIN) | Uyandırınca kilit ekranı görünür | Smart Lock ile saat bağlıyken telefon kilitsiz kalır |
| `FLAG_SECURE` ekranlar | Banka ve şifre ekranları siyah görünür | Kabul. Saatte "Bu ekran korunuyor" yazısı göster |
| Sideload edilen uygulamada Erişilebilirlik | İzin düğmesi gri gelir | Uygulama bilgisi → … → "Kısıtlı ayarlara izin ver" |
| Samsung pil optimizasyonu | Servisler arka planda öldürülür | Uygulamayı "Kısıtlanmamış" yap, uyku listesinden çıkar |
| Bluetooth bant genişliği | 5–10 fps, gecikme | Akış kontrolü, değişmeyen kareyi atlama, düşük JPEG kalitesi |
| Saat pili | Sürekli ekran ve Bluetooth pil tüketir | Kısa kullanım hedefi. Uygulama kapanınca yayın durur |
| Saatte metin yazma yok | Arama, mesaj yazma yapılamaz | MVP dışı. İleride saatin klavyesi veya sesle yazma ile `ACTION_SET_TEXT` |

## Uygulama planı

Plan yedi aşamadan oluşuyor ve en riskli kısım ilk sırada. Aşama 4 bitince elinde kullanılabilir bir sürüm olur. Her aşama telefonda ve saatte denenmeden bir sonrakine geçilmez.

1. **Proje iskeleti.** Tek Gradle projesi, `:phone`, `:wear` ve ortak `:protocol` modülleri. İki uygulamada aynı `applicationId` ve aynı debug anahtarı.
   - Bitti sayılır: İki APK da kendi cihazına kuruluyor.
2. **Risk testi: ekran yakalama.** Sadece telefonda MediaProjection + CaptureService. Kareleri sadece logla.
   - Bitti sayılır: Ekran kapanıp wake lock ile açıldığında oturum yaşıyor ve yeni kareler geliyor. Yaşamıyorsa tasarım burada gözden geçirilir.
3. **Kanal ve protokol.** `:protocol` modülünde mesaj kodlama ve çözme (birim testli). Saat `HELLO` alıp ekrana yazıyor.
   - Bitti sayılır: Saat telefonun ekran boyutunu gösteriyor.
4. **Görüntü + dokunma (ilk kullanılabilir sürüm).** `FRAME` / `ACK` akışı, saatte "Sığdır" modu, `TAP` ve AccessibilityService.
   - Bitti sayılır: Saatten telefonda bir uygulama ikonuna dokunup uygulamayı açabiliyorsun.
5. **Hareketler ve tuşlar.** `SWIPE`, `LONG_PRESS`, bezel ile `SCROLL`, saat geri tuşu ve üst kenar menüsü.
   - Bitti sayılır: Saatten bir listeyi kaydırıp geri ve ana ekrana dönebiliyorsun.
6. **Cep senaryosu.** Saat uygulaması açılınca telefonun ekranı uyanıyor, kapanınca yayın duruyor ve ekran kilitleniyor. Bağlantı kopunca saatte uyarı çıkıyor.
   - Bitti sayılır: Telefon cepteyken ve ekranı kapalıyken saatten müziği geçebiliyorsun.
7. **Yakınlaştırma modu ve cila.** "Yakınlaştır" modu, `FLAG_SECURE` uyarısı, kalite ve fps ayarı.
   - Bitti sayılır: Yakınlaştır modunda bir bildirimin yazısı saatte okunabiliyor.

## Claude Code için başlangıç promptu

Bu dokümanı Markdown olarak dışa aktarıp proje klasörüne `docs/bilek-tasarim.md` adıyla koy. Sonra Claude Code'a aşağıdaki promptu ver. Prompt her seferinde tek bir aşama ister.

```
Bilek adında bir Android + Wear OS projesi yapıyoruz. Tasarım ve plan
docs/bilek-tasarim.md dosyasında; önce onu oku.

Kurallar:
- Kotlin, Jetpack Compose (telefon) ve Wear Compose (saat) kullan. Minimum
  SDK: telefon 30, saat 30.
- Tek Gradle projesi: :phone, :wear, :protocol. İki uygulamanın
  applicationId'si aynı olsun (com.etenoz.bilek).
- Sadece "Uygulama planı"ndaki Aşama 1'i yap. Bitince dur, bana neyi nasıl
  test edeceğimi anlat.
- :protocol modülündeki kodlama/çözme için birim test yaz.
- Bir API'den emin değilsen güncel dokümana bak, tahmin etme.

Cihazlar: Samsung Android telefon ve Galaxy Watch8 (Wear OS). Uygulama
sideload edilecek, Play Store yok.
```

Sonraki aşamalarda aynı promptta sadece aşama numarasını değiştirmen yeterli.
