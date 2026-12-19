# 001 • Taşınabilir protokol ve kare akışı
Kabul edildi • 2026-12-19

Saat ile telefon arasında tek sıralı, güvenilir çift yönlü bayt akışı kullanılır. JVM veri tiplerini veya Android nesnelerini serileştirmek Swift istemciyi zorlaştırır. Bu nedenle aşağıdaki sözleşme platformdan bağımsızdır. Codec ve test örnekleri protocol modülündedir.

Tüm sayılar big endian. Başlık bir unsigned tür baytı ve dört bayt işaretli gövde uzunluğudur (0…524288). Aksi belirtilmedikçe alanlar Int32. Giriş noktaları Float32 IEEE 754 ve sonlu [0,1]. Sol üst (0,0). Tanınmayan tür, fazladan alan, hatalı yön veya boyut bağlantıyı sonlandırır. Oturum TLS bağlantısıyla sınırlıdır.

| Hex | Yön | Gövde |
|---|---|---|
|20|saat → telefon|sürüm UInt8 = 1|
|21|saat → telefon|boş, oturumu bırak|
|01|telefon → saat|geometri kimliği, ekran genişliği, yüksekliği, kontrol açık UInt8|
|02|telefon → saat|geometri kimliği, kare no, genişlik, yükseklik, kalan baytlar JPEG|
|03|saat → telefon|çizilen kare no|
|10|saat → telefon|geometri kimliği, x,y|
|12|saat → telefon|geometri kimliği, x,y,u,v, süre ms (1…2000)|
|14|saat → telefon|geometri kimliği, BACK UInt8 = 1|
|22|iki yön|boş, bağlantı canlı|
|23|telefon → saat|boş, paylaşım izni gerekli|

START örneği `20 00 00 00 01 01`. ACK(3) örneği `03 00 00 00 04 00 00 00 03`.
H.264 yerine her kare tek başına çözülebilen JPEG. Bu seçim veri kullanımını artırır ama kanal değişiminde anahtar kare beklemeyi önler. Tek bekleyen kare, yavaş alıcıda kuyruk birikmesini sınırlar.
