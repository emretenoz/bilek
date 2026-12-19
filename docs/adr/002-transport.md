# 002 • Yerel bağlantı ve güven
Kabul edildi • 2026-12-19

Wear Data Layer uzak ağ yoluna geçebilir. Kullanıcı çevrimdışı çalışmayı ve belirli bir Bluetooth yedeğini istediği için bu yolu kullanmıyoruz. Saat açıkken fiziksel Wi-Fi talep eder. NSD ile _bilek._tcp. servisi aranır. Soket Wi-Fi ağına bağlanır ve IPv4 yerel öneki kontrol edilir. Keşif ve TCP için toplam iki saniye ayrılır. TLS doğrulaması ek süre alabilir. Aynı ağa erişilemezse güvenli RFCOMM kullanılır. IPv6-only, istemci izolasyonu ve mDNS engeli Bluetooth'a düşebilir. Yedekte Wi-Fi yeniden denenir.

İlk güven yalnızca sistemin eşlediği Bluetooth soketinde kurulur. İki Android Keystore P-256 anahtarı TLS 1.3 el sıkışmasında karşılıklı sunulur. Her cihaz SHA-256 SPKI özetlerini küçük harfli hex biçiminde sıralar, iki nokta ile birleştirir, UTF-8 SHA-256 sonucunun ilk dört baytını gösterir. Kodları iki ekranda karşılaştırıp iki tarafta onaylamak gerekir. Sonraki her oturum kayıtlı açık anahtarla doğrulanır. Depodaki debug anahtarı güven kanıtı değildir. RFCOMM için yerel TCP köprüsünden yalnızca TLS kayıtları geçer. Yeni bir iOS istemcisi için Wi-Fi öncesi ayrı bir güvenli kayıt yöntemi gerekir.

Eş kaydı iki uç arasında atomik değildir. Son onay sırasında kopma veya uygulama silme sonrasında her iki uçta unutup yeniden eşleyin. Eşleşme kayıtları yedeklenmez. Hiçbir komut tekrar bağlantısına taşınmaz.
