# Bilek • Yerel yayın ve kontrol

> Bu belge tasarım aşamasındaki kararları kaydeder. Güncel kurulum, bağlantı yolları ve görüntü ayarları için [0.1.2 kullanım kılavuzuna](../../../README.md) bakın.
19 Aralık 2026 · Onaylandı · Temel bf27e19

## Kullanım ve sınırlar
Kullanıcı kilidi açık Android telefonda erişilebilirliği etkinleştirir ve tüm ekran paylaşımına izin verir. Galaxy Watch8'de uygulamayı açar, telefon ekranını görür, dokunur, kaydırır veya geri gider. Telefonda kalıcı bildirim ve durdurma eylemi bulunur. Denetim yalnızca kullanıcı onaylı aktif yayın sırasında açıktır. Ses, yazı girişi, kilit açma, korumalı içeriği yakalama, mağaza dağıtımı ve iOS uygulaması kapsam dışı. Eski tasarımdaki yakınlaştırma, bezel ve ek tuşlar temel akıştan sonra gelir.

## Yaklaşımlar ve karar önerileri
- Wear Data Layer kurulumu kolaylaştırır ancak ağ yolunu sistem seçer ve bulut kullanılabilir. Sadece Bluetooth, Wi-Fi performans hedefini karşılamaz. Doğrudan yerel Wi-Fi ve güvenli Bluetooth Classic RFCOMM seçiyorum. Ek izin ve Galaxy Watch'ta soket uyumluluğu riski var. Bulut, dış sunucu, hücresel ağ ve Wear proxy üzerinden bağlantı yok.
- H.264 daha verimli olabilir. İlk sürümde bağımsız JPEG kareleri kayıp ve geçiş sonrası hemen çözülebilir. Gecikme ve güç tüketimi cihazda ölçülmeden performans sözü verilmez.
- Kotlin, Compose, Wear Compose, API 30+ korunur. Saf JVM protocol modülünde sürümlü, büyük uçlu ikili biçim, örnek bayt dizileri, oturum ve koordinat kuralları belgelenir. Android soket, keşif, izin ve anahtar yönetimi adaptörlerde kalır. Gelecekte Swift istemci aynı Wi-Fi protokolünü uygulayabilir. iOS'ta RFCOMM varsayılmaz.

## Güven ve bağlantı
İlk kurulumda sistemde eşleşmiş telefon seçilir. Şifreli RFCOMM üzerinden uygulama kimliklerinin açık anahtarları değişilir. İki ekrandaki kısa doğrulama kodu karşılaştırılır ve iki tarafta onaylanır. Her kurulumda Android Keystore'da ayrı anahtar üretilir. Depodaki debug imzası kimlik kanıtı sayılmaz. Tek eş kaydedilir. Eşi unutmak bağlantıyı kapatır ve yeniden onay gerektirir. Her iki yolda TLS ile karşılıklı, kaydedilen anahtara bağlı kimlik doğrulama yapılır. Kimlik uyuşmazlığında görüntü ve komut engellenir, otomatik yeniden eşleme yapılmaz. Ekran ve sırlar kaydedilmez.

Telefon fiziksel Wi-Fi arayüzünde yerel hizmet ilan eder (NSD). Saat aynı yerel ağdaki adrese Wi-Fi ağına bağlanmış soketle ulaşmayı dener. İnternet doğrulaması gerekmez. İki saniyede ulaşamazsa eşleşmiş RFCOMM kanalına geçer. Wi-Fi geri geldiğinde doğrulanmış yeni bağlantı hazır olana kadar yedek sürer. Tek aktif oturum vardır. Eski komutlar tekrar oynatılmaz. Kalp atışı ve zaman aşımı sessiz kopmayı algılar. Yeniden deneme 1, 2, 4, 8 saniyeyle sınırlı artar. Saatte bağlantı türü, yeniden bağlanma ve izin gereksinimi görünür.

## Görüntü ve giriş
Telefonda MediaProjection foreground service, tek VirtualDisplay ve ImageReader çalışır. Duraklamada yüzey ayrılır. Android 15 QPR1 ve üstünde kilit paylaşımı sistem tarafından sonlandırılır. Önceki sürümlerde de uygulama kilit algıladığında paylaşımı bitirir. Kilit açılınca otomatik devam edilmez. onStop kaynakları ve komut yetkisini bırakır. Yeni izin telefondan alınır. İzin durumu için bağlantı dinleyicisi ile yakalama yaşam döngüsü ayrılır. Erişilebilirlik kapalıysa yalnızca görüntüleme uyarısı verilir.

Mevcut 1 bayt tür ve 4 bayt uzunluk korunur. En fazla 512 KiB, geçersiz yön, uzunluk, sürüm, boyut ve koordinat reddedilir. HELLO ekran geometrisini, FRAME sıra ve JPEG'i taşır. Saat çizimden sonra ACK döner. En fazla bir kare bekler, en yeni görüntü alınır, aynı kare atlanır. Başlangıç hedefleri Wi-Fi 480 px uzun kenar, kalite 55, 10 fps ve Bluetooth 240 px, kalite 35, 3 fps. ACK gecikmesi artınca kalite ve hız düşer, kararlı bağlantıda kademeli yükselir. Arka plan ve ambient durumunda STOP, bağlantı kapatma ve yakalamayı duraklatma uygulanır.

Saatte görüntü daire içine oranı korunarak sığar. Boş alana dokunma yok sayılır. Normalize TAP ve SWIPE ile BACK yalnızca güncel ekran geometrisi için kabul edilir. Döndürmede geometri yenilenene kadar giriş durur. AccessibilityService hareketleri gerçek ekran sınırlarına dönüştürür. Sistem güvenlik kısıtları korunur.

## Fazlar ve kanıt
Her fazda ilgili yeni testler, önceki testler ve iki debug derlemesi tekrarlanır. Başarısızlıklar kaydedilir. Cihaz kabulü ayrıca raporlanır.
1. Araç zinciri ve başlangıç derlemesi. Ardından protokol, bozuk paketler, koordinatlar ve oturum testleri.
2. Telefon yakalama ve giriş. İzin kaybı ve duraklatma testleri. Cihazda kilit, döndürme, korumalı ekran ve izin iptali.
3. Eşleme ve iki taşıma yolu. Kimlik reddi, kopma, zaman aşımı ve yol değişimi testleri. Cihazda internetsiz erişim noktası ve farklı Wi-Fi ağlarında Bluetooth testi.
4. Saat görüntüsü, giriş ve kalite. ACK, kuyruk sınırı, kalite ve yaşam döngüsü testleri. Cihazda dokunma, kaydırma, geri, ambient, yeniden bağlanma, iki yolda gerçek fps ve yüksek hızlı kamerayla gecikme, eşit sürelerde pil karşılaştırması.
5. ADR'ler, kurulum ve cihaz kontrol listesi. Temiz derleme ve otomatik testler geçmeden tamamlandı denmez. ADB cihazları yoksa kurulum ve saha sonuçları beklemede kalır.
