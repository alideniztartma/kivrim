# Yol haritası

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

## Sonraki aşamalar

1. 0.4 için aynı telefon ve GGUF üzerinde ilk token, uzun yanıt, bellek ve pil ölçümleri. CPU ayarlarını karşılaştır, GPU desteğini ölçümle değerlendir. Deneme paketlerinde veri kaybını önlemek için proje sahibinin yönettiği kalıcı imzayı planla.
2. Görev aracı olarak ilk takvim önerisi. Model konuyu ve süreyi çıkarsın. Kotlin gerçek meşgul aralıklarından boşluk hesaplasın. İzin yoksa boşluk uydurma. Düzenlenebilir kartı göster. Kullanıcı eklemeye dokunursa son kontrolü yapıp Android Takvim ekranına aktar. Kayıt doğrulanmadan “eklendi” deme.
3. Onaylı rutinler. Sabah özeti, çalışma saati önerisi ve erteleme. Kesin saat gerekmeyen işleri WorkManager ile planla. Zamanı geçmiş önerileri yeniden hesapla.
4. Görülebilen ve silinebilen tercihler, seçili PDF’lerden kaynaklı cevaplar, çevrimdışı ses. Her yetenek ayrı kapatılabilsin.
5. LiteRT-LM ve Gemma karşılaştırması. Bilge ailesi dahil uyumlu yerel modeller için sohbet, kod ve araç doğruluğunu ayrı değerlendir. Android entegrasyonlarını kullanıcı izinlerine göre genişlet.

## Takvim kabul testi

[TR-30](Asistan-TR-30.json) kurgusal bir takvim ve 30 senaryo içerir. 20 günlük örnek için önerilen ilk eşik 18 doğru, 10 kritik durum için 10 doğrudur. Çift tıklama, izin reddi, hatalı süre, iptal, çakışma ve desteklenmeyen araç çağrıları kapsanır. Beklenen cevapları modele verme. Bugünkü Python kontrolü sadece veri ve saat hesabını doğrular.
