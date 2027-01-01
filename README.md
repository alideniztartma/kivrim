# Kıvrım

Kıvrım, kendi Android telefonunda GGUF modelleriyle Türkçe sohbet etmeni ve kod yazdırmanı sağlar. İnternet yalnızca Hugging Face araması ve model indirmek için kullanılır. Cihazdan GGUF ekleyebilir, kayıtlı modelinle uçak modunda konuşabilirsin.

[Android derlemeleri](https://github.com/alideniztartma/kivrim/actions/workflows/android.yml) · [Kurulum](docs/KURULUM.md) · [Geliştirme durumu](DURUM.md) · [Ajanlar için başlangıç](AGENTS.md)

## İlk kullanım

1. ARM64 Android cihazına deneme APK’sını yükle. Model dosyaları APK’ya dahil değildir.
2. **Hugging Face’ten indir** ile bir öneri seç veya model adı, `sahibi/depo` ya da depo bağlantısı gir. İlk deneme için listedeki Qwen3-1.7B-GGUF sürümünü deneyebilirsin. Boyutunu kontrol edip bir dosya seç. Yerel dosyan varsa **Telefondan GGUF seç** ile içe aktar.
3. İndirme başladığında uygulamayı arka plana alabilirsin. Bildirimlere izin verirsen ilerlemeyi telefonun bildirim alanından izleyebilir veya iptal edebilirsin. Uygulama içinden de **Modeller → Cihazım** ile sıraya ulaşabilirsin. İlk indirme uygulama ön plandayken otomatik açılır.
4. Üstte model adına dokun. **Cihazım** içindeki başka bir modelde **Kullan** seçeneğiyle mevcut konuşmayı sürdürebilirsin. Yalnız etkin model belleğe alınır. Her cevabın üstünde modelin adı yer alır.
5. **</>** düğmesi kod modunu açar. Örneğin “Kotlin ile bir listeyi sıralayan bir fonksiyon ve iki test yaz.” Kod bloklarını yatay kaydırıp kopyalayabilirsin. Kıvrım üretilen kodu çalıştırmaz.
6. **+** yeni sohbet başlatır. Uygulama kopyasını silmek için **Cihazım → Sil** yolunu kullan. Etkin modeli silmek mevcut sohbeti kapatır. Telefondan seçtiğin asıl dosya korunur.

## Düşünme modu

Mesaj alanının üstündeki menüden yanıt biçimini seç. **Otomatik** ek komut göndermez. **Düşün** ve **Hızlı** uyumlu Qwen3 modellerine sırasıyla `/think` ve `/no_think` ekler. Komutları desteklemeyen bir modelde Otomatik kullan. Seçim model değiştiğinde sıfırlanır.

Modelin çıktısında `<think>…</think>` varsa bu metin açılıp kapanabilen ayrı bir bölümde gösterilir. Sonraki isteğe yalnız tamamlanan cevaplar ve kullanıcı mesajları eklenir. Uygulama modelin yazmadığı bir düşünme metni üretmez.

## Sınırlar

- Herkese açık, erişim onayı gerektirmeyen, tek dosyalı GGUF sohbet modellerini seç. Parçalı dosyalar ve görüntü ekleri süzülür. Her mimari veya sohbet şablonu desteklenmeyebilir.
- Modelin boyutu kadar boş alan ve ek 128 MiB pay gerekir. Bir modelin diske sığması RAM'e sığacağını garanti etmez.
- İndirmeler mobil veri kullanabilir. Ağ kesilince sistem yeniden dener. Sunucu bayt aralığı destekliyorsa ve yayıncı SHA-256 bilgisi verdiyse yarım dosya doğrulanıp sürdürülür. Kullanıcının iptal ettiği aktarım yeniden başlatılmaz. Android'in pil ve arka plan kısıtları gecikmeye neden olabilir.
- Konuşmalar oturum belleğindedir. Geçmiş, ajan araçları, takvim, mikrofon ve zamanlanmış rutinler henüz yok.
- [PocketPal karşılaştırma protokolü](docs/PERFORMANS.md) hazır. Galaxy S25 Ultra hız ölçümü bekliyor.

## Geliştirme

[Mimari ve kararlar](docs/MIMARI.md) · [Arayüz ve hareket](docs/TASARIM.md) · [Yol haritası](docs/PLAN.md)

[llama.cpp](https://github.com/ggml-org/llama.cpp) motoru ilk derlemede alınır. [Motorun MIT lisansı](https://github.com/ggml-org/llama.cpp/blob/7d9b57b782f3a37bbbae382aa725c459ff0b5705/LICENSE) geçerlidir. Her modelin kullanım koşullarını kendi sayfasında kontrol et.
