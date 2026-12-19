# Bilek · 0.1.2

Bilek, Android telefonun ekranını Galaxy Watch’ta gösterir. Saatten bir düğmeye dokunabilir, listeyi kaydırabilir veya telefonda geri gidebilirsin. Yayın yerel ağda çalışır ve internet bağlantısı gerektirmez.

## APK indir · 0.1.2

| Cihaz | İndirme bağlantısı |
|---|---|
| Android telefon | [Telefon APK’sını indir](https://github.com/emretenoz/bilek/releases/download/v0.1.2/Bilek-0.1.2-phone-debug.apk) |
| Galaxy Watch (Wear OS) | [Saat APK’sını indir](https://github.com/emretenoz/bilek/releases/download/v0.1.2/Bilek-0.1.2-wear-debug.apk) |

Her cihaza yalnızca kendi APK’sını yükleyin. Bunlar kişisel test için hazırlanmış debug paketleridir. [Sürüm notları](https://github.com/emretenoz/bilek/releases/tag/v0.1.2) · [SHA-256 dosyası](https://github.com/emretenoz/bilek/releases/download/v0.1.2/SHA256SUMS.txt)

**Cihaz durumu** · Samsung SM-S942B ve Galaxy Watch8 (SM-L330) üzerinde eşleştirme ve canlı görüntü doğrulandı. 0.1.2 iki cihaza da kuruldu. Bu sürümün gerçek kare hızı, gecikmesi ve pil tüketimi henüz ölçülmedi. [Doğrulama kaydı](docs/dogrulama.md) · [Cihaz testleri](docs/cihaz-testi.md)

<a id="ilk-baglanti"></a>
## İlk bağlantı

Telefon ve saat için ayrı uygulamalar gerekir. Hazır APK’ları indirdiyseniz [kurulum bölümündeki](#kurulum) derleme adımını atlayabilirsiniz.

1. **Telefonda** Bilek’i açın ve **Saat eşleştir** seçeneğine dokunun. Yakındaki cihazlar iznini verin. Paylaşımı bildirimden durdurabilmek için bildirimlere izin verin.
2. **Saatte** Bilek’i açın, **Telefon bul** seçeneğine dokunun ve Bluetooth ile eşleşmiş telefonunuzu seçin.
3. **İki ekrandaki sekiz karakteri karşılaştırın.** Yalnızca kodlar aynıysa her iki cihazda **Kod aynı** seçeneğini onaylayın.
4. **Telefonda** kontrol istiyorsanız **Erişilebilirlik ayarları** üzerinden Bilek’i etkinleştirin. Bu izin Bilek’in telefon genelinde dokunma, kaydırma ve geri eylemlerini uygulamasını sağlar. Yalnızca görüntü izlemek için kapalı bırakabilirsiniz.
5. **Tüm ekranı paylaş** seçeneğine dokunun ve Android’in ekran paylaşımı isteğini onaylayın. Telefonun kilidi açıkken saatte Bilek’i açın. Sonraki oturumlarda eşleştirmeyi tekrarlamanız gerekmez.

## Saatte kullanım

| İstediğiniz işlem | Yapılacak hareket |
|---|---|
| Ekranın tamamını görmek | Uygulama bu görünümde açılır. Yakın görünümde **−** düğmesine dokunun. |
| Yazıları büyütmek | **+** düğmesine dokunun. |
| Büyütülmüş görüntünün başka bölümüne bakmak | **İki parmakla** görüntüyü sürükleyin. |
| Telefonda dokunmak veya kaydırmak | Görüntü üzerinde **tek parmak** kullanın. |
| Telefonda geri gitmek | Kontrol açıkken saatin geri tuşuna basın. |
| Saatten izlemeyi bırakmak | Tam görünümde **Çık** düğmesine dokunun. |
| Ekran paylaşımını tamamen bitirmek | Telefonda **Paylaşımı durdur** veya bildirimde **Durdur** seçeneğini kullanın. |

Saat arka plana veya ortam moduna geçtiğinde aktarım duraklar. Telefonda paylaşım izni hâlâ geçerliyse saat uygulamasını yeniden açmak yeterlidir. Telefon ekranı kapanırsa paylaşımı yeniden başlatın. Korumalı içerikler siyah görünebilir.

## Bağlantı ve görüntü kalitesi

Bilek, aynı yerel IPv4 ağında Wi-Fi üzerinden doğrudan bağlantıyı tercih eder. Yerel keşif veya bağlantı başarısız olursa Bluetooth Classic üzerinden daha düşük kaliteli yayını dener. Bluetooth menzilindeyken Wi-Fi geri gelirse uygulama yeniden geçiş yapmayı dener.

| 0.1.2 ayarı | Wi-Fi | Bluetooth |
|---|---:|---:|
| Görüntünün uzun kenarı | 960 px | 240 px |
| Başlangıç JPEG kalitesi | 75/100 | 35/100 |
| Hedef üst sınır | 20 kare/sn | Yaklaşık 3 kare/sn |

Bu değerler yapılandırma hedefleridir. Telefon, saat önceki kareyi çizdiğini bildirene kadar yeni kare göndermez. Gecikme artınca kalite ve gönderim sıklığı düşer. Değişmeyen JPEG kareleri atlanır.

İletişimde TLS 1.3 ve karşılıklı cihaz kimliği doğrulaması kullanılır. Eşleştirmede onaylanan açık anahtar kaydedilir. Android’in INTERNET izni yerel ağ soketleri için gereklidir. [Bağlantı ve güven kararları](docs/adr/002-transport.md)

<a id="kurulum"></a>
## Derleme ve kurulum

Android ve Wear OS için minimum API 30, hedef API 36. Doğrulanan araçlar JDK 17, Android SDK Platform 37.2, Build Tools 36.0.0 ve 37.0.0 ile Platform Tools. JAVA_HOME ve ANDROID_HOME değişkenlerini ayarlayın. İlk bağımlılık indirmeleri için internet gerekir.

Proje kökünde çalıştırın. Windows’ta `./gradlew` yerine `gradlew.bat` kullanın.

```sh
./gradlew clean test :phone:assembleDebug :wear:assembleDebug :phone:lintDebug :wear:lintDebug :link:lintDebug
```

**Geliştirici kurulumu** · Repodaki ortak debug anahtarı kişisel test içindir. Dağıtımda kendi özel imzalama anahtarınızı kullanın. Yalnızca güvendiğiniz bilgisayara hata ayıklama yetkisi verin.

1. Telefon ve saati sistem üzerinden eşleyin. Telefonda USB hata ayıklamayı açın, bilgisayara bağlayın ve bağlantı isteğini onaylayın.
2. Saati bilgisayarla aynı Wi-Fi ağına bağlayın. Saatin geliştirici seçeneklerinde ADB ve kablosuz hata ayıklamayı açın.
3. Saatte **Yeni cihaz eşleştir** ekranındaki adresi ilk komutta kullanın. İstendiğinde geçici kodu girin. İkinci komut için kablosuz hata ayıklama ana ekranındaki bağlantı portunu kullanın.

```sh
adb pair SAAT_IP:ESLEME_PORTU
adb connect SAAT_IP:BAGLANTI_PORTU
adb devices -l
```

4. Aşağıdaki cihaz kimliklerini listede görünen değerlerle değiştirin. İki uygulama da `com.etenoz.bilek` paket adını kullandığından hedef cihazı dikkatle seçin.

```sh
adb -s TELEFON_KIMLIGI install -r phone/build/outputs/apk/debug/phone-debug.apk
adb -s SAAT_KIMLIGI install -r wear/build/outputs/apk/debug/wear-debug.apk
```

Kurulumdan sonra hata ayıklamayı kapatabilirsiniz. ADB eşleştirmesi bilgisayarla saat arasındadır. Bilek için ayrıca [ilk bağlantı](#ilk-baglanti) adımlarını tamamlayın.

## Sorun giderme

| Belirti | Önce kontrol edin |
|---|---|
| Saat “Telefonda paylaşımı açın” diyor | Telefonda **Tüm ekranı paylaş** seçeneğini onaylayın. Eş kaydını silmeniz gerekmez. |
| Görüntü var, dokunma çalışmıyor | Telefonda Bilek erişilebilirlik hizmetini kontrol edin. İzni değiştirdiyseniz saat uygulamasını yeniden açın. |
| Görüntü küçük veya bulanık | **+** ile büyütün. Tam görünümde **BT** yazıyorsa iki cihazın aynı Wi-Fi ağında olduğunu ve ağın cihazlar arası iletişime izin verdiğini kontrol edin. |
| Eşleştirme iptal oluyor | İki uygulamayı da güncelleyin. Bluetooth ve Yakındaki cihazlar iznini kontrol edin. Yalnızca bir tarafın eş kaydı kaldıysa telefonda **Saati unut**, saatte **Eşi unut** ile yeniden başlayın. |
| Play Protect kurulumu engelliyor | Korumayı açık tutun. APK kaynağını ve talep edilen izinleri inceleyin. [Google’ın geliştirici rehberi](https://developers.google.com/android/play-protect/warning-dev-guidance) |

## Kod ve belgeler

| Modül | Sorumluluk |
|---|---|
| [phone](phone) | Android ekran yakalama, paylaşım bildirimi ve erişilebilirlik hareketleri |
| [wear](wear) | Saat arayüzü, JPEG çizimi, yakınlaştırma ve dokunma koordinatları |
| [link](link) | Android Keystore, eşleştirme, TLS, Wi-Fi keşfi ve Bluetooth RFCOMM |
| [protocol](protocol) | Saf Kotlin/JVM mesajları, görüntü geometrisi ve akış kontrolü |

Yeni bir istemci için başlangıç noktası [ikili protokol sözleşmesi](docs/adr/001-wire.md). iOS istemcisi henüz yok. [Yakalama ve izinler](docs/adr/003-capture.md) · [Sürüm geçmişi](CHANGELOG.md) · [MVP tasarımı](docs/superpowers/specs/2026-12-19-bilek-design.md) · [İlk tasarım](docs/bilek-tasarim.md)
