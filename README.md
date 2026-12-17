# Bilek

Cepteki Android telefonun ekranını Galaxy Watch8'den görüp kontrol etmek için kişisel bir uygulama çifti.
Tasarım ve plan: [docs/bilek-tasarim.md](docs/bilek-tasarim.md)

## Modüller

| Modül | Ne |
|---|---|
| `:phone` | Telefon uygulaması (Jetpack Compose) |
| `:wear` | Saat uygulaması (Wear Compose Material 3) |
| `:protocol` | İki tarafın ortak protokolü (saf Kotlin/JVM, birim testli) |

İki uygulamanın `applicationId`'si aynıdır (`com.etenoz.bilek`) ve ikisi de depodaki
`keystore/bilek-debug.jks` anahtarıyla imzalanır (şifre: `android`). Bu, Wear Data Layer'ın
çalışması için gerekir. Anahtar yalnızca kişisel sideload içindir.

## Derleme

Gerekenler: JDK 17+ ve Android SDK (platform `android-37.2`, build-tools 37). Android Studio
SDK yolunu `local.properties` dosyasına kendisi yazar.

```sh
./gradlew :protocol:test                 # protokol birim testleri
./gradlew :phone:assembleDebug :wear:assembleDebug
```

APK'lar: `phone/build/outputs/apk/debug/phone-debug.apk` ve `wear/build/outputs/apk/debug/wear-debug.apk`.

## Kurulum (sideload)

Telefon (USB hata ayıklama açık):

```sh
adb install -r phone/build/outputs/apk/debug/phone-debug.apk
```

Saat (Galaxy Watch8): Ayarlar → Saat hakkında → Yazılım → Yazılım sürümüne 7 kez dokun;
sonra Geliştirici seçenekleri → ADB hata ayıklama ve Kablosuz hata ayıklama'yı aç.
Kablosuz hata ayıklama ekranındaki "Yeni cihaz eşle" ile:

```sh
adb pair <saat-ip>:<eşleme-portu>     # ekrandaki kodu gir
adb connect <saat-ip>:<port>
adb -s <saat-ip>:<port> install -r wear/build/outputs/apk/debug/wear-debug.apk
```
