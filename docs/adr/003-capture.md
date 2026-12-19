# 003 • Yakalama ve erişilebilirlik
Kabul edildi • 2026-12-19

Telefon kullanıcısının başlattığı tek bir MediaProjection foreground service tam ekranı yayınlar. Bir izin yalnızca bir projection ve bir VirtualDisplay oluşturur. Saat ayrıldığında yüzey sökülür ve ImageReader kapanır. Oturum hâlâ geçerliyse bir sonraki saat bağlantısı aynı sanal ekranı yeniden boyutlandırır. Sistem paylaşımı sonlandırırsa veya ekran kapanırsa telefon yeniden onay ister. Güvenli pencere, kilit ve sistem izinleri aşılmaz.

Kontrol, ayrıca etkinleştirilen AccessibilityService ile uygulanır. Pencere içeriğini okuma istenmez. Eşleşmiş tek bağlantı, güncel geometri, kontrol izni ve kilitsiz ekran şarttır. Sistem kenar hareketleri, korunan ekranlar ve cihaz yönetim politikaları komutları engelleyebilir.

Sürekli wake lock yok. Ekran zaman aşımı yayını sonlandırabilir. Amaç kısa etkileşimlerdir. Saat arka plana veya ambient moda geçtiğinde bağlantıyı kapatır. Hedef hızlar 10 ve yaklaşık 3 kare/sn. ACK süresine göre JPEG kalitesi 5 veya 10 puan değişir. Gönderim aralığı en fazla üç katına çıkar. Aynı JPEG yeniden gönderilmez. Ölçümler için cihaz kontrol listesine bakın.
