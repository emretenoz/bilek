# Bilek

Galaxy Watch8 üzerinden Android telefonun ekranını görüntüleyen ve dokunma, kaydırma, geri işlemlerini ileten kişisel MVP. Android ve Wear OS için minimum API 30. Debug APK'lar derlendi. Galaxy Watch8 ve Samsung telefonda ilk eşleşme doğrulandı. Canlı yayın ve kontrol kabulü bekliyor.

## Kurulum

Telefonu ve saati önce sistem üzerinden eşleyin. Geliştirici seçeneklerinde telefonda USB hata ayıklamayı, saatte kablosuz hata ayıklamayı açın. Android SDK Platform Tools ile bilgisayardan çalıştırın. Eşleme ve bağlantı portları farklı olabilir.

```sh
adb pair SAAT_IP:ESLEME_PORTU
adb connect SAAT_IP:BAGLANTI_PORTU
adb devices -l
adb -s TELEFON_SERI install -r phone/build/outputs/apk/debug/phone-debug.apk
adb -s SAAT_IP:BAGLANTI_PORTU install -r wear/build/outputs/apk/debug/wear-debug.apk
```

1. Telefonda Bilek → Saat eşleştir. Yakındaki cihazlara ve paylaşım bildirimine izin verin.
2. Saatte Bilek → Telefon bul. Yakındaki cihazlara izin verip telefonu seçin. İki ekrandaki sekiz karakter aynıysa iki tarafta da **Kod aynı** seçin.
3. Telefonda **Erişilebilirlik ayarları** içinden Bilek'i etkinleştirin. Bu izin tüm ekranda jest uygulama yetkisi verir. Yalnızca izlemek için kapalı bırakın. Android dışarıdan yüklenen uygulamayı kısıtlarsa kaynağı doğrulamadan izin vermeyin.
4. Kilidi açık telefonda **Tüm ekranı paylaş** seçin ve sistem penceresini onaylayın. Saatte Bilek açıkken bağlantı otomatik denenir. İlk kez izin değiştirince gerekirse saat uygulamasını kapatıp yeniden açın.
5. Görüntü alanına dokunun veya üzerinde kaydırın. Saatin geri tuşu telefonda geri gider. **Çık** saatte görüntülemeyi bitirir. Telefon bildirimindeki **Durdur** paylaşım yetkisini sonlandırır.
6. Eşlemeyi kaldırmak için telefonda **Saati unut**, saatte bağlantı ekranında **Eşi unut** seçin. Uygulama yeniden kurulursa her iki uçta da kaydı temizleyin.

Telefonun internet erişimine ihtiyacı yoktur. INTERNET izni yerel soketler içindir. Aynı IPv4 ağında mDNS ve doğrudan erişim varsa Wi-Fi tercih edilir. Aksi durumda Bluetooth Classic denenir. Cihazların fiziksel Bluetooth menzilinde olması gerekir. Kilit, ekranın kapanması ve sistemin paylaşımı durdurması sonrasında telefonda yeniden izin verin. Korumalı içerikler siyah görünebilir.

## Geliştirme

JDK 17, SDK Platform 37.2, Build Tools 36.0.0 ve 37.0.0, Platform Tools kullanıldı. JAVA_HOME ve ANDROID_HOME ayarlı olmalıdır. İlk bağımlılık indirmeleri internet gerektirir. Repodaki ortak debug imzası yalnızca kişisel deneme içindir. Bu anahtarla güvenilir dağıtım yapmayın.

```sh
./gradlew clean test :phone:assembleDebug :wear:assembleDebug :phone:lintDebug :wear:lintDebug :link:lintDebug
```

- `:protocol` saf Kotlin/JVM paketleri, koordinat, geri çekilme, görüntü akışı ve testler
- `:link` Android Keystore, TLS, eşleme, Wi-Fi, RFCOMM ve soket testleri
- `:phone` Compose, MediaProjection ve AccessibilityService
- `:wear` Wear Compose, çizim, bağlantı ve dokunma

[Onaylanan tasarım](docs/superpowers/specs/2026-12-19-bilek-design.md) · [İlk tasarım](docs/bilek-tasarim.md) · [Protokol](docs/adr/001-wire.md) · [Taşıma ve güven](docs/adr/002-transport.md) · [Yakalama](docs/adr/003-capture.md) · [Cihaz kabulü](docs/cihaz-testi.md)

## Saatte büyütme • 0.1.2
Açılışta tüm ekran sığdırılır. **+** ile büyütün. İki parmakla görüntüyü taşıyın, tek parmakla telefonu kontrol edin. **−** ile tamamına dönün. Çık düğmesi bu görünümde bulunur. Yatay görüntüde düğmeler üst ve alt kenara taşınır.
