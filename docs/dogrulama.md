# Bilek MVP doğrulama kaydı
19 Aralık 2026 • Yerel feature/local-watch dalı • Başlangıç bf27e19

| Faz | Otomatik test sayısı (birikimli) | Telefon ve saat debug |
|---|---:|---|
| 1 • Protokol | 11 | Geçti |
| 2 • Yakalama ve giriş kuralları | 13 | Geçti |
| 3 • Güven ve bağlantı seçimi | 17 | Geçti |
| 4 • Çizim geometrisi ve akış | 20 | Geçti |
| 5 • İnceleme düzeltmeleri ve TLS | 25 | Geçti |

Son komut `./gradlew clean :phone:lintDebug :wear:lintDebug :link:lintDebug --no-build-cache test :phone:assembleDebug :wear:assembleDebug`. Test XML'lerinde hata, başarısızlık ve atlama yok. 23 saf JVM testi ve 2 yerel TCP/TLS testi. TLS testinde geçici EC anahtarlarıyla TLS 1.3 bağlantısı, START/HELLO/TAP ve yanlış anahtar reddi doğrulandı. Android Keystore, Bluetooth ve ekran paylaşımı bu testin dışında kalır.

Lint üç modülde sıfır hata verdi. 13 uyarı arasında özel X509TrustManager, yedekleme kuralları, Wear gezinmesi ve erişilebilirlik bulunuyor. Sabitlenmiş eş anahtarı denetimi için özel doğrulayıcı kullanılıyor. Bu çalışma bağımsız bir güvenlik denetimi değildir.

Her APK apksigner ile doğrulandı. Paket adı com.etenoz.bilek, minSdk 30 ve hedef 36. Ortak debug imzası üretim dağıtımı için uygun değildir. ADB listesi boş döndü. Cihaz kurulumu ve uçtan uca kabul yapılmadı. FPS ve gecikme hedefleri ölçülmedi. [Cihaz testleri](cihaz-testi.md)

## 0.1.1 • Galaxy Watch8 eşleştirme düzeltmesi
SM-S942B ve SM-L330 üzerinde önceki sürümün Bluetooth bağlantısı kurulurken Android Keystore imzalama aşamasında INCOMPATIBLE_DIGEST hatası oluştu. Conscrypt'in önceden hesaplanmış TLS özetini imzalayabilmesi için yeni anahtar takma adı ve DIGEST_NONE yetkisi kullanıldı. TLS 1.3 ve karşılıklı açık anahtar doğrulaması korunuyor.

Temiz derleme, lint ve 26 otomatik test geçti. Her iki cihazda 0.1.1 kurulumu ve açılışı doğrulandı. Telefon eşleşmeyi bildirdi, saat paylaşım bekleme durumuna geçti. Ekran paylaşımı, kontrol ve bağlantı geçişleri bu doğrulamaya dahil değil.

## 0.1.2 • Görüntü ve yakınlaştırma
0.1.1 ile kullanıcı görüntü aldığını bildirdi. Cihaz kayıtlarında 111×240 Bluetooth ve ardından 222×480 Wi-Fi yakalama gözlendi. Kullanıcı yavaşlık ve küçük görüntü bildirdi.

0.1.2 temiz derleme, lint ve 28 otomatik testten geçti. Wi-Fi uzun kenarı 960 px ve JPEG başlangıç kalitesi 75. Bekleme alt sınırı 50 ms, en fazla 20 fps hedefleniyor. Bunlar ölçülmüş performans değerleri değildir. Bluetooth 240 px ve yaklaşık 3 fps. Daha yüksek çözünürlük ve hız Wi-Fi verisini ve pil kullanımını artırabilir. Hareketli görüntüde hız, iki parmakla gezinme ve dokunma doğruluğu cihazda tekrar ölçülmeli.
