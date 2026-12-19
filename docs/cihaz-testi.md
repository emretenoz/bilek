# Gerçek cihaz kabul listesi

## Gözlenen sonuçlar

| Sürüm | Samsung SM-S942B ve Galaxy Watch8 SM-L330 |
|---|---|
| 0.1.1 | Eşleşme, canlı görüntü ve Bluetooth’tan Wi-Fi’a geçiş gözlendi. |
| 0.1.2 | İki cihazda kurulum ve açılış doğrulandı. Eş kayıtları korundu. Saatte yakınlaştırma denendi. |

## Tekrarlanacak kabul testleri

Aşağıdaki tabloda beklenen davranışlar yer alır. Her satır için sonucu ayrıca kaydedin. Telefon ve saat modeli, işletim sistemi, APK sürümü, ağ türü ve gözlenen sonucu kaydedin. Denemelerde hassas içerik kullanmayın.

| Deneme | Beklenen sonuç |
|---|---|
| Telefon ve Galaxy Watch8'e ayrı APK yükleme | İki uygulama açılır, izinler açıklanır. |
| Bluetooth açıkken farklı kod veya ret | Yayın ve giriş başlamaz. Eş kaydedilmez. |
| Eşleştirme ve yeniden açma | Aynı kodu iki uçta onaylayınca sonraki bağlantı kod istemez. Tek tarafta unutulmuş anahtarla erişim reddedilir. |
| Erişilebilirlik kapalı | Görüntü gelir, giriş uygulanmaz. İzni açın ve saati yeniden bağlayın. |
| WAN kablosu çıkarılmış ortak Wi-Fi, mobil veri kapalı | Wi-Fi ibaresi, yayın ve kontrol çalışır. |
| Farklı Wi-Fi veya saatte Wi-Fi kapalı | BT ibaresi, düşük çözünürlük ve kontrol çalışır. Wi-Fi geri gelince yüksek kaliteye döner. |
| İki bağlantıyı da kesip geri açma | Eski kare silinir, yeniden denenir. Eski dokunmalar yürütülmez. |
| Yakınlaştırma ve taşıma | **+** ile büyütün. İki parmakla farklı bir bölgeye gidin. Telefonun içeriği kaymamalı. Tek parmakla görünür bir düğmeye dokununca doğru hedef çalışmalı. **−** tüm ekranı geri getirmeli. |
| Saatte köşelere ve boş alana dokunma | Sadece görüntü içindeki dokunmalar doğru noktaya gider. |
| Liste kaydırma, geri, döndürme ve Çık | Telefon listeyi kaydırır. Geri telefona gider. Yatay görünümde Çık üst üste binmez. |
| Saat arka planı, ambient, yeniden açma | Aktarım durur ve izin geçerliyse yeniden başlar. |
| Telefon kilidi, bildirimden durdurma ve sistemden iptal | Görüntü ve yetki kesilir. Yeniden onay gerekir. |
| Korumalı pencere | Korumalı içerik gösterilmez. Siyah kare tek başına güvenli pencere kanıtı sayılmaz. |
| Gecikme | İki ekranı aynı kadrajda 120 fps veya üstünde çekin. 30 değişimde ilk görünen kare farkı / kamera fps ile medyan ve p95 hesaplayın. İki yolu ayrı ölçün. |
| Pil ve hız | Aynı parlaklık ve içerikle 10 dakika boşta, Wi-Fi ve BT ölçün. Her iki cihazın başlangıç ve son pil yüzdesini, saniyedeki benzersiz kareyi, sıcaklığı ve kopmaları kaydedin. |
