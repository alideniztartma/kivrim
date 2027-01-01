# PocketPal ile cihaz karşılaştırması

Henüz cihaz ölçümü yok. Hedef, aynı koşullarda ilk token gecikmesinde PocketPal'ın en fazla %10 üzerinde kalmak ve üretim hızında en az %95'ine ulaşmak. Bunlar önerilen başarı eşikleri.

## Test düzeni

- Aynı Galaxy S25 Ultra, aynı sistem ve güç modu, benzer pil ve başlangıç sıcaklığı. Uçak modunda, şarjdan çıkarılmış cihaz. Arka planda başka model çalışmasın.
- İki uygulamanın sürümünü, motor sürümünü, GGUF dosyasının SHA-256 değerini, örnekleme ayarlarını, şablonu ve bağlamı kaydet. CPU, dört iş parçacığı, 4.096 bağlam, 256 parti ve açgözlü örneklemeyi eşleştir. Eşleşmeyen sonuçları ayrı raporla.
- Soğuk model açılışını kopyalamadan ayrı ölç. Ardından bir ısınma turu yap. Her uygulamada aynı istem için en az beş eşleşmiş tur çalıştır. Uygulama sırasını değiştir. Yeni sohbet ve ortak geçmişli takip sorusu ayrı koşullardır. Tam tekrarlar önbellekten etkilenebilir.
- Kıvrım'ın göstergesi motor çağrısından ilk token dönüşüne kadar geçen süreyi ölçer. İlk görünür karakter için iki tarafta da aynı ekran kaydı yöntemini kullan. Farklı tanımları tek sütunda karıştırma.
- Hız için ilk token sonrasındaki token sayısını kalan üretim süresine böl. 1 tokenlık ve yarım kalmış yanıtları karşılaştırma. Her iki uygulamada aynı metrik sağlanamıyorsa koşulu eksik işaretle. 10 ardışık turda bellek ve termal düşüşü ayrıca not et.

## Sabit istemler

| Kimlik | Metin |
| --- | --- |
| TR1 | Güneş tutulmasını bir lise öğrencisine altı cümleyle anlat. |
| CODE1 | Python ile bir listedeki tekrarları sırayı bozmadan kaldıran bir fonksiyon ve üç test yaz. |
| CODE2 | Kotlin ile bir metindeki sözcükleri sayan fonksiyon yaz. Türkçe karakterleri koru. |
| FOLLOW | Önceki fonksiyonun zaman karmaşıklığını açıkla ve uç durumları göster. |

CODE1 ve CODE2 için her iki uygulamanın gerçek istemlerini aynı yap. Kıvrım'ın kod modu ek talimat içerir. Ham hız için normal sohbeti, ürün deneyimi için kod modunu ayrı ölç.

## Rapor

[Boş CSV](measurements.csv) dosyasının kopyasında app alanı `kivrim` veya `pocketpal`, round alanı eşleşen tur numarasıdır. config, iki tarafta aynı olan koşulları adlandırır. first_ms ve tokens_s için ondalık ayraç noktadır. Sürüm ve sıcaklık notlarını raporda tut.

```sh
python3 tests/compare.py /path/to/results.csv
```

Araç eşleşmiş tur oranlarının medyanını alır. Gecikmede küçük, hızda büyük değer iyidir. Eksik çiftler, yinelenen kayıtlar, geçersiz sayılar ve beşten az tur reddedilir. Betik telefon ölçümü yapmaz.

## 0.4 ölçüm akışı

1. **Sol menü → Performans** bölümünden önce 4 iş parçacığı, 4.096 token ve CPU seç. Ayarlar değiştiyse modeli yeniden yükle.
2. İlk yanıt tamamlanınca alt kısımdaki süreye dokun. Süre, hız, token sayısı ve uygulamanın anlık PSS değerini not et. Mümkünse pil ve ısı bilgilerini de Android üzerinden kaydet.
3. Bellek deneyi için 2.048 tokenı seç. Bağlamla birlikte giriş partisi 128’e düşer. Önceki sonuçlardan ayrı tut.
4. Uyumlu cihazda 4.096 token ve aynı iş parçacığı sayısına dön. GPU’yu açıp modeli yeniden yükle. Panelde CPU yazarsa bu turu GPU sonucu sayma. Karma çalışmada en fazla sekiz katman GPU’ya ayrılır. Sürücü desteği ve hız kazancı fiziksel cihazda doğrulanmalıdır.
5. Eşleşmiş PocketPal ölçümünde CPU ve GPU koşullarını karıştırma. Bir uygulamada aynı ayar sağlanamıyorsa bunu kaydet. Linux üzerindeki model deneyi telefon hız ölçümü sağlamaz.
