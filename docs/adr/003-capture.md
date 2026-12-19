# 003 • Yakalama ve erişilebilirlik
Kabul edildi • 2026-12-19

Telefon kullanıcısının başlattığı tek bir MediaProjection foreground service tam ekranı yayınlar. Bir izin yalnızca bir projection ve bir VirtualDisplay oluşturur. Saat ayrıldığında yüzey sökülür ve ImageReader kapanır. Oturum hâlâ geçerliyse bir sonraki saat bağlantısı aynı sanal ekranı yeniden boyutlandırır. Sistem paylaşımı sonlandırırsa veya ekran kapanırsa telefon yeniden onay ister. Güvenli pencere, kilit ve sistem izinleri aşılmaz.

Kontrol, ayrıca etkinleştirilen AccessibilityService ile uygulanır. Pencere içeriğini okuma istenmez. Eşleşmiş tek bağlantı, güncel geometri, kontrol izni ve kilitsiz ekran şarttır. Sistem kenar hareketleri, korunan ekranlar ve cihaz yönetim politikaları komutları engelleyebilir.

Sürekli wake lock yok. Ekran zaman aşımı yayını sonlandırabilir. Amaç kısa etkileşimlerdir. Saat arka plana veya ambient moda geçtiğinde bağlantıyı kapatır. İlk sürümde Wi-Fi hedefi 10 kare/sn idi. 0.1.2 ile Wi-Fi için 50 ms, Bluetooth için 334 ms asgari kare aralığı uygulanır. Bu, sırasıyla 20 ve yaklaşık 3 kare/sn üst sınırına karşılık gelir. ACK süresine göre JPEG kalitesi 5 veya 10 puan değişir. Gönderim aralığı en fazla üç katına çıkar. Aynı JPEG yeniden gönderilmez. Ölçümler için cihaz kontrol listesine bakın.
