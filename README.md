# Kıvrım

Kıvrım, kendi Android telefonunda GGUF modelleriyle Türkçe sohbet etmeni ve kod yazdırmanı sağlar. İnternet yalnızca Hugging Face araması ve model indirmek için kullanılır. Cihazdan GGUF ekleyebilir, kayıtlı modelinle uçak modunda konuşabilirsin.

[Android derlemeleri](https://github.com/alideniztartma/kivrim/actions/workflows/android.yml) · [Kurulum](docs/KURULUM.md) · [Geliştirme durumu](DURUM.md) · [Ajanlar için başlangıç](AGENTS.md)

## İlk kullanım

1. ARM64 Android cihazına deneme APK’sını yükle. Model dosyaları APK’ya dahil değildir.
2. **Hugging Face’ten indir** ile bir öneri seç veya model adı, `sahibi/depo` ya da depo bağlantısı gir. İlk deneme için listedeki Qwen3-1.7B-GGUF sürümünü deneyebilirsin. Boyutunu kontrol edip bir dosya seç. Yerel dosyan varsa **Telefondan GGUF seç** ile içe aktar.
3. İndirme başladığında uygulamayı arka plana alabilirsin. Bildirimlere izin verirsen ilerlemeyi telefonun bildirim alanından izleyebilir veya iptal edebilirsin. Uygulama içinden de **Modeller → Cihazım** ile sıraya ulaşabilirsin. İlk indirme uygulama ön plandayken otomatik açılır.
4. Üstte model adına dokun. **Cihazım** içindeki başka bir modelde **Kullan** seçeneğiyle mevcut konuşmayı sürdürebilirsin. Yalnız etkin model belleğe alınır. Her cevabın üstünde modelin adı yer alır.
5. **</>** düğmesi kod modunu açar. Örneğin “Kotlin ile bir listeyi sıralayan bir fonksiyon ve iki test yaz.” Kod bloklarını yatay kaydırıp kopyalayabilirsin. Kıvrım üretilen kodu çalıştırmaz.
6. **+** yeni sohbet başlatır. Uygulama kopyasını silmek için **Cihazım → Sil** yolunu kullan. Kayıtlı sohbetler modelden bağımsızdır. Telefondan seçtiğin asıl dosya korunur.

## Sohbetler

- Sol üstteki menüde **Sohbetler** bölümünden bir konuşmayı aç veya çöp kutusuyla sil. Uygulama açılışta boş bir sohbet gösterir. Normal konuşmalar yalnızca bu telefonda, uygulamanın özel alanında saklanır. Uygulamayı kaldırdığında geçmiş de silinir.
- Sağ üstteki kesik çizgili konuşma simgesine dokunarak **Geçici sohbet** aç. Simge ve yazı alanının kenarı yeşile döner. Mesajlar diske yazılmaz. Çıkmak için aynı düğmeye tekrar dokun. Mesaj veya taslak varsa kapatmadan önce onay istenir.
- **Düzenle** ile önceki soruyu değiştir. **Yeniden oluştur** ile etkin modele aynı soruyu tekrar gönder. Normal sohbette önceki konuşma korunur ve değişiklik ayrı bir kayıtta açılır. Geçici sohbette düzenlenen sorudan sonrası değişir.
- Yalnızca tamamlanan yanıtlar saklanır. Durdurulan bir yanıtın sorusunu daha sonra yeniden gönderebilirsin. Düşünme bölümleri geçmişe yazılmaz.

## 0.6 deneysel sürümü

Galaxy S25 Ultra için `0.6.0-s25` paketi Android 14 ve üstünde, Snapdragon 8 Elite ve Hexagon v79 ile denenmek üzere hazırlanır. Genel ARM64 paketi Android 9 ve üstünde CPU ve isteğe bağlı Adreno kullanır. İkisinin Android kimliği aynıdır. İmza uyuşmazlığında uygulamayı kaldırmadan önce verileri koru. Kaldırma uygulama içindeki tüm modelleri ve sohbetleri siler. 0.4.1 ve sonrasında **Sohbet yedeği** normal konuşmaları şifresiz JSON olarak dışarı aktarır. Modeller bu dosyaya girmez.

Bir model açıkken **Performans** bölümünde denenecek hızlandırıcıları aç. **En hızlı ayarı bul** seçili ayarları CPU ile karşılaştırıp oturuma uygular. İki anahtarı da açarsan sırasıyla CPU, CPU + GPU, CPU + NPU ve üçlü dağıtım denenir. Katmanlar sırayla çalışabilir. Üç birimin aynı anda işlem yapması veya denemenin hız artışı sağlaması garanti edilmez. Sürücü veya model bazı işlemleri CPU'ya aktarabilir. Sürücü kaynaklı çökme riskine karşı uygulama her yeni yüklemeye CPU ile başlar.

Her geçerli ayar için 4 tokenlık ısınma ve iki ayrı 32 tokenlık ölçüm yapılır. Aynı istek kullanılır. Geçmiş ve sistem talimatı teste katılmaz. Her ölçümden önce modelin bağlamı temizlenir. 64 tokenlık tahmini toplam süre ilk token gecikmesi ve sonraki 63 tokenın hızından hesaplanır. CPU en iyi sürenin yüzde 5 yakınındaysa CPU seçilir. Sonuç o model ve o anki cihaz koşulları için geçerlidir.

Kıvrım, yeni konuşmada katlanmış şeridi ve kısa bir dalga hareketini gösterir. İlk mesajda işaret sol üste çekilir. **Kopyala** yalnızca yanıtı, kod bloğundaki düğme yalnızca kodu alır.

## Performans ayarları

Model açıkken sol menüden **Performans** bölümüne gir. Son yanıtın altındaki süreye dokunarak da açabilirsin. CPU iş parçacığı sayısını ve bağlamı seçip **Modeli yeniden yükle** düğmesine bas. Ayarlar her model için ayrı hatırlanır. Sohbet korunur.

- İlk denemede 4 iş parçacığı ve 4.096 token kullan. Bellek sınırlıysa 2.048 tokenı dene. 8.192 token daha fazla bellek gerektirir.
- **GPU hızlandırma** deneyseldir. Uyumlu Adreno aygıtlarında OpenCL üzerinden en fazla sekiz katmanı GPU’ya gönderir. Sürücü açılamazsa CPU ile devam eder. Model tekrar açıldığında varsayılan işlemci CPU’dur.
- İlk token süresi, üretim hızı ve yanıt sonunda uygulamanın kullandığı bellek panelde görünür. Farklı ayarları aynı modelle ve aynı istemle karşılaştır.

## Sohbet şablonu

**Otomatik**, GGUF içindeki Jinja şablonunu kullanır. Eksik veya işlenemeyen bir şablonda Kıvrım modelin mimarisinden ve özel tokenlarından uygun biçimi seçmeye çalışır. Hiçbir eşleşme yoksa düz metin kullanır. Şablon seçimi, temel bir dil modeline sohbet eğitimi kazandırmaz.

Bir model beklenmedik çıktı verirse sol menüden **Sohbet şablonu** seçimini değiştirip **Yeniden oluştur** düğmesine bas. Örneğin Gemma 4 E2B için **Gemma 4** seç. Önceki Gemma sürümleri ayrı bir biçim kullanır. Tercih yalnızca açık modelin kopyası için saklanır. Yanıt tamamlandığında menünün alt kısmında kullanılan biçim görünür.

## Düşünme modu

Mesaj alanının üstündeki menüden yanıt biçimini seç. **Otomatik** ek komut göndermez. **Düşün** ve **Hızlı**, destekleyen şablonlarda düşünme ayarını açar veya kapatır. Gerektiğinde ChatML biçiminde `/think` ve `/no_think` kullanılır. Model bu seçenekleri tanımıyorsa Otomatik kullan. Seçim model değiştiğinde sıfırlanır.

Modelin çıktısında `<think>…</think>` veya Gemma 4 tarzı `<|channel>thought…<channel|>` varsa bu metin açılıp kapanabilen ayrı bir bölümde gösterilir. Sonraki isteğe yalnız tamamlanan cevaplar ve kullanıcı mesajları eklenir. Uygulama modelin yazmadığı bir düşünme metni üretmez.

## Sınırlar

- Herkese açık, erişim onayı gerektirmeyen, tek dosyalı GGUF sohbet modellerini seç. Parçalı dosyalar ve görüntü ekleri süzülür. Her mimari veya sohbet şablonu desteklenmeyebilir.
- Modelin boyutu kadar boş alan ve ek 128 MiB pay gerekir. Bir modelin diske sığması RAM'e sığacağını garanti etmez.
- İndirmeler mobil veri kullanabilir. Ağ kesilince sistem yeniden dener. Sunucu bayt aralığı destekliyorsa ve yayıncı SHA-256 bilgisi verdiyse yarım dosya doğrulanıp sürdürülür. Kullanıcının iptal ettiği aktarım yeniden başlatılmaz. Android'in pil ve arka plan kısıtları gecikmeye neden olabilir.
- Görevler bölümünde takvim, alarm, sayaç ve hatırlatma için taslak hazırlanır. İşlemi kullanıcı onaylar. Mikrofon ve zamanlanmış rutinler henüz yok.
- [PocketPal karşılaştırma protokolü](docs/PERFORMANS.md) hazır. Galaxy S25 Ultra hız ölçümü bekliyor.

## Geliştirme

[Mimari ve kararlar](docs/MIMARI.md) · [Arayüz ve hareket](docs/TASARIM.md) · [Yol haritası](docs/PLAN.md)

[llama.cpp](https://github.com/ggml-org/llama.cpp) motoru ilk derlemede alınır. [Motorun MIT lisansı](https://github.com/ggml-org/llama.cpp/blob/7d9b57b782f3a37bbbae382aa725c459ff0b5705/LICENSE) geçerlidir. Her modelin kullanım koşullarını kendi sayfasında kontrol et. Arayüzdeki Bricolage Grotesque, Manrope ve DM Mono yazı tipleri [SIL OFL 1.1](app/src/main/assets/licenses) ile dağıtılır.
