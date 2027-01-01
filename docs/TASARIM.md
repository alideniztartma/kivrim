# Koyu sohbet ekranı

Kullanıcının seçtiği ilk konsept, siyaha yakın zemin üzerinde nane yeşili katlanmış bir şerit simgesidir. Odak her zaman konuşmadadır.

| Öğe | Uygulama |
| --- | --- |
| Zemin ve mesaj | #101213 ve #282A2C |
| Ana vurgu | #A2E8CC |
| Metin | #F6F8F7 ve #C0C4C4 |
| Başlık | Model adı, çalışma durumu ve sağda geçici sohbet düğmesi |
| Geçici sohbet | Kesik çizgili konuşma simgesi, yeşil çerçeve ve açık durum etiketi |
| Mesajlar | Kullanıcı balonu sağda, asistan açık zeminsiz solda |
| Alt alan | Kod modu, büyüyen giriş, gönder veya durdur |
| Sol menü | Yandan açılan ve sürüklenebilen gezinme çekmecesi |
| Geçmiş | Sol menüde son kullanılan sohbetler, seçili kayıtta nane vurgusu ve silme onayı |
| Soru ve yanıt | Balonun altında Düzenle, cevabın altında Kopyala ve Yeniden oluştur |
| Şablon | Model açıkken sol menüde Otomatik ve elle seçim |
| Model adı | Cihazım ve Hugging Face sekmeleri |
| Yanıt modu | Otomatik, Hızlı, Düşük, Orta ve Yüksek |
| Model ayarları | Model adı, sistem talimatı ve varsayılan düzey |
| Görevler | Model taslağı, düzenlenebilir alanlar ve seçili işleme özgü onay düğmesi |
| Sohbet yedeği | Sol menüde şifresiz dışa aktarma uyarısı ve içe aktarma |

## Yazı tipi

[alideniz.me](https://alideniz.me) ile aynı üç aile kullanılır. Hepsi SIL OFL 1.1, lisans metinleri APK içinde `assets/licenses/` klasöründedir.

| Dosya | Aile | Yer | Değerler |
| --- | --- | --- | --- |
| kivrim_title | [Bricolage Grotesque](https://github.com/ateliertriay/bricolage) | Karşılama, panel ve pencere başlıkları | wght 700, opsz 28, wdth 100 |
| kivrim_text, _medium, _semibold | [Manrope](https://github.com/googlefonts/manrope) | Sohbet, menü, düğmeler | wght 450, 550, 680 |
| kivrim_mono | [DM Mono](https://github.com/googlefonts/dm-mono) | Kod blokları | Regular |

Dosyalar Google Fonts deposundan alındı, değişken olanlar fontTools ile sabitlendi, harf çıkarılmadı. DM Mono'da ₺ ve oklar yok. Eksik işaretleri ve diğer alfabeleri Android kendi yazı tipiyle çizer. Yeni bir metin stili eklerken `Type.kt` içindeki aileleri kullan.

## Hareket

- Karşılama ortada, nane yeşili şerit ve iki yana açılan çizgilerle başlar. Kıvrım adı 44 sp, geçici sohbet başlığı 32 sp. Çizgiler 750 ms içinde bir kez açılır. Çizim yolları önbellekte kalır. Başlık küçülürken çizgiler kaybolur. İlk mesajda simge ve başlık 410 ms içinde sol üste gider, yeni sohbette 340 ms içinde merkeze döner. Metin ve simge sabit boyutta ölçülür. Hareket sırasında yerleşim katmanlarının konum ve ölçekleri değişir. Ana ekrandaki Android simgesinin zemini yeşildir. Sürekli döngü yok.
- Durum geçişleri, mesaj girişi, kod modu rengi ve klavyeye uyumlu yazı alanı kısa tutulur. Üretimde her sözcüğü ayrıca canlandırma.
- Yeni durum gelince önceki animasyonun bitmesini bekletme. Kullanıcı geçmişe kaydırdıysa onu aşağı çekme. Uzaklaşınca son mesaja döndüren ok gösterilir. Akışta her güncelleme için yeniden kaydırma çağrısı yapma.
- Fiziksel cihazda Android animasyon ölçeği 0 ve 1, büyük yazı, ekran döndürme, TalkBack, uzun kod satırları ve açık klavye test edilecek.

Karşılamada ürün adı kullanılır. Kod simgesi, yazı boyutundan etkilenmemesi için çizgilerle çizilir. Görev paneli, takvim izni verilmediyse uygunluğun kontrol edilmediğini belirtir. Uygulama dışına aktarım, tamamlanmış bir işlem gibi gösterilmez. Mikrofon ve ses dalgası işlevleri hazır olduğunda görünür olacak.
