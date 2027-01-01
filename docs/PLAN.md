# Yol haritası

## 0.9 · Akıllı Uyku

- [x] Son modeli görünür açılışta otomatik başlat, gereksiz model listeleme ve seçili dosya yazımını kaldır.
- [x] İki dakikalık sıcak tutma, bellek/pil baskısında kapatma, tek motor erişim kilidi.
- [x] Kullanıcının açıkça planladığı sınırlı günlük yerel metin rutini (şarj/boşta/pil koşulları, bildirim ve iptal).
- [ ] Fiziksel S25 Ultra'da sıcak/soğuk süre, RAM ve enerji ölçümü; gerçek WorkManager idle/şarj çalışması.

## 0.8 · Ajan modu

- [x] Sohbet kutusunda isteğe bağlı Ajan modu, özel yerel model planı ve normal sohbet ayrımı.
- [x] Dört izinli araca sınırlı JSON, alan denetimi, düzenlenebilir onay, iptal ve hata yolları.
- [ ] Gerçek GGUF ile dört araç seçimi ve parametre kabul ölçümü; fiziksel S25 Ultra performansı.
- [ ] Birden çok adım, kullanıcı izinli yeni araçlar, dosya alanı ve tekrar eden rutinler.

## 0.7 · Sohbetten saat komutları

- [x] Açık alarm ve sayaç istekleri için modele bağımlı olmayan ayrıştırma, eksik bilgi seçimi ve onay.
- [x] Bir sonraki oluşumla tarih uyumsuzluğunu engelle; Saat'e aktarımı doğrulanmış kurulum gibi gösterme.
- [ ] Fiziksel S25 Ultra'da Samsung Saat alarmının gerçekleşmesini, sayaç, iptal ve güncelleme verisini doğrula.

## 0.6 denemesi

- [x] Hexagon v79 ve Adreno için ayrı motor, oturumluk anahtarlar ve desteklenmeyen bileşimleri eleyen hız testi.
- [x] Katlanan şerit ile hareketli karşılama, model kaynağı seçimi ve tam yanıtı kopyalama.
- [ ] Galaxy S25 Ultra'da uygulamayı güncelle. Aynı GGUF ile soğuk ve sıcak açılışı, yanıt doğruluğunu, iptali, pil ve bellek tüketimini incele. Telefon üzerinde HTP kullanımını profil kaydıyla doğrula.

## İlk hedef • Yerel sohbet ve kod

- [x] 0.4 ile sağ üstte geçici sohbet, çıkış onayı ve son mesaja dönüş.
- [x] Model başına CPU ve bağlam ayarı, anlık bellek ölçümü ve deneysel Adreno OpenCL yolu.
- [ ] Fiziksel cihazda GPU ve CPU karşılaştırması, imzalı güncelleme ve veri koruma denemesi.

- [x] Hugging Face arama, cihazdan içe aktarma, birden fazla kayıtlı model ve tek etkin motor.
- [x] Aktarım bildirimleri ve arka planda indirme kodu, koşullu kaldığı yerden sürdürme.
- [x] 0.3 ile yerel sohbet geçmişi, tek tek silme, geçici sohbet, mesaj düzenleme ve yanıt yenileme.
- [x] Gömülü Jinja yorumlama, Gemma 4 dahil alternatif biçimler ve model başına şablon seçimi.
- [x] Düşünme modu ve etiketli yanıtların ayrı görünümü.
- [ ] Gerçek telefonda arka plan ve ekran kilidi, bildirim reddi, ağ kesintisi, model geçişi ve düşünme akışı.
- [x] Kaynak iskeleti, tek etkin GGUF modeli, kod modu, akış ve iptal yolları.
- [x] Karşılaştırma aracı, sentetik testler ve ölçüm şablonu.
- [ ] Android derlemesinin ardından fiziksel cihazda GGUF yükle, uçak modunda kod üret ve kopyala.
- [ ] PocketPal karşılaştırması yap. Özellikle uzun kod, ikinci soru, pil ve bellek kullanımına bak.
- [ ] Türkçe metin ve kod için model uyumluluk tablosunu gerçek sonuçlarla doldur. Uzun konuşmada arayüzü profille.

## 0.4.1 ve 0.5

- [x] Aynı test sertifikasıyla yerel imza akışı, sohbet dışa aktarma ve içe aktarma.
- [x] Her model için düzenlenebilir sistem talimatı, beş düşünme ayarı ve etiketli çıktı için bütçe.
- [x] Düzenlenebilir görevler, izinle boşluk arama, çakışma kontrolü ve takvime aktarım.
- [x] Kullanıcı onayıyla alarm, sayaç ve iptal edilebilir yerel bildirim.
- [ ] Telefon üzerinde güncelleme, izinler, üretim hızı, pil kısıtları ve TR-30 kabul denemeleri.

## Sonraki aşamalar

1. Fiziksel telefonda aynı GGUF ile ölçüm yap. CPU ve OpenCL sonuçlarını karşılaştır. 0.4.1 → 0.5 güncellemesini örnek kayıtlarla sına.
2. 0.6 için açıkça seçilen PDF kaynaklarını, görülebilen ve silinebilen kullanıcı tercihlerini değerlendir.
3. 0.7 için kod çalışma alanını, dosya bazlı düzenleme ve değişiklik önizlemesini planla.
4. Tekrarlanan rutinler, erteleme, çevrimdışı ses ve alternatif yerel motorlar için ayrı izin ve doğrulama tasarla.

## Takvim kabul testi

[TR-30](Asistan-TR-30.json) kurgusal bir takvim ve 30 senaryo içerir. 20 günlük örnek için önerilen ilk eşik 18 doğru, 10 kritik durum için 10 doğrudur. Çift tıklama, izin reddi, hatalı süre, iptal, çakışma ve desteklenmeyen araç çağrıları kapsanır. Beklenen cevapları modele verme. Bugünkü Python kontrolü sadece veri ve saat hesabını doğrular.
