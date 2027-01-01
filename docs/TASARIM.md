# Koyu sohbet ekranı

Kullanıcının seçtiği ilk konsept, siyaha yakın zemin üzerinde nane yeşili katlanmış bir şerit simgesidir. Odak her zaman konuşmadadır.

| Öğe | Uygulama |
| --- | --- |
| Zemin ve mesaj | #101213 ve #282A2C |
| Ana vurgu | #A2E8CC |
| Metin | #F6F8F7 ve #C0C4C4 |
| Başlık | Model adı, yükleme ve çalışma durumu |
| Mesajlar | Kullanıcı balonu sağda, asistan açık zeminsiz solda |
| Alt alan | Kod modu, büyüyen giriş, gönder veya durdur |
| Sol menü | Yandan açılan ve sürüklenebilen gezinme çekmecesi |
| Geçmiş | Sol menüde son kullanılan sohbetler, seçili kayıtta nane vurgusu ve silme onayı |
| Soru ve yanıt | Balonun altında Düzenle, cevabın altında Yeniden oluştur |
| Şablon | Model açıkken sol menüde Otomatik ve elle seçim |
| Model adı | Cihazım ve Hugging Face sekmeleri |
| Yanıt modu | Otomatik, Düşün ve Hızlı |

## Yazı tipi

[Recursive](https://github.com/arrowtype/recursive), SIL OFL 1.1. Lisans metni APK içinde `assets/licenses/Recursive-OFL.txt` olarak taşınır. Başlık, sohbet ve kod aynı aileden gelir. Başlıklarda harflerin uçları kıvrılır, uzun metinde sakinleşir.

| Dosya | Yer | MONO | CASL | wght |
| --- | --- | --- | --- | --- |
| kivrim_title | Karşılama, panel ve pencere başlıkları | 0 | 1 | 800 |
| kivrim_text, _medium, _semibold | Sohbet, menü, düğmeler | 0 | 0.35 | 400, 500, 650 |
| kivrim_mono | Kod blokları | 1 | 0.35 | 400 |

Dosyalar Google Fonts deposundaki değişken sürüm 1.085'ten fontTools ile sabitlendi (slnt 0, CRSV 0.5). Harf çıkarılmadı. Ailede olmayan işaretleri (＋ ◌ ⌄ ↻ ●) ve diğer alfabeleri Android kendi yazı tipiyle çizer. Yeni bir metin stili eklerken `Type.kt` içindeki aileleri kullan.

## Hareket

- Karşılama ortada, arka plansız nane yeşili şeritle başlar. İlk mesajda simge ve başlık 380 ms içinde sol üste gider, yeni sohbette merkeze döner. Ana ekrandaki Android simgesinin zemini yeşildir. Sürekli döngü yok.
- Durum geçişleri, mesaj girişi, kod modu rengi ve klavyeye uyumlu yazı alanı kısa tutulur. Üretimde her sözcüğü ayrıca canlandırma.
- Yeni durum gelince önceki animasyonun bitmesini bekletme. Kullanıcı geçmişe kaydırdıysa onu aşağı çekme.
- Fiziksel cihazda Android animasyon ölçeği 0 ve 1, büyük yazı, ekran döndürme, TalkBack, uzun kod satırları ve açık klavye test edilecek.

İlk tasarımdaki kişisel selamlama yerine genel metin kullanılır. Takvim kartı yalnızca doğrulanmış veri geldiğinde eklenecek. Mikrofon ve ses dalgası işlevleri hazır olduğunda görünür olacak.
