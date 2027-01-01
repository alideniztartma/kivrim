# Kıvrım

Kıvrım, kendi Android telefonunda GGUF modelleriyle Türkçe sohbet etmeni ve kod yazdırmanı sağlar. İnternet yalnızca Hugging Face araması ve model indirmek için kullanılır. Cihazdan GGUF ekleyebilir, kayıtlı modelinle uçak modunda konuşabilirsin.

[Android derlemeleri](https://github.com/alideniztartma/kivrim/actions/workflows/android.yml) · [Kurulum](docs/KURULUM.md) · [Geliştirme durumu](DURUM.md) · [Ajanlar için başlangıç](AGENTS.md)

## 0.6 deneysel sürümü

Galaxy S25 Ultra için `0.6.0-s25` paketi Android 14 ve üstünde, Snapdragon 8 Elite ve Hexagon v79 ile denenmek üzere hazırlanır. Genel ARM64 paketi Android 9 ve üstünde CPU ve isteğe bağlı Adreno kullanır. İkisinin Android kimliği aynıdır. İmza uyuşmazlığında uygulamayı kaldırmadan önce verileri koru. Kaldırma uygulama içindeki tüm modelleri ve sohbetleri siler. 0.4.1 ve sonrasında **Sohbet yedeği** normal konuşmaları şifresiz JSON olarak dışarı aktarır. Modeller bu dosyaya girmez.

Bir model açıkken **Performans** bölümünde denenecek hızlandırıcıları aç. **En hızlı ayarı bul** seçili ayarları CPU ile karşılaştırıp oturuma uygular. İki anahtarı da açarsan sırasıyla CPU, CPU + GPU, CPU + NPU ve üçlü dağıtım denenir. Katmanlar sırayla çalışabilir. Üç birimin aynı anda işlem yapması veya denemenin hız artışı sağlaması garanti edilmez. Sürücü veya model bazı işlemleri CPU'ya aktarabilir. Sürücü kaynaklı çökme riskine karşı uygulama her yeni yüklemeye CPU ile başlar.

Her geçerli ayar için 4 tokenlık ısınma ve iki ayrı 32 tokenlık ölçüm yapılır. Aynı istek kullanılır. Geçmiş ve sistem talimatı teste katılmaz. Her ölçümden önce modelin bağlamı temizlenir. 64 tokenlık tahmini toplam süre ilk token gecikmesi ve sonraki 63 tokenın hızından hesaplanır. CPU en iyi sürenin yüzde 5 yakınındaysa CPU seçilir. Sonuç o model ve o anki cihaz koşulları için geçerlidir.

Kıvrım, yeni konuşmada katlanmış şeridi ve kısa bir dalga hareketini gösterir. İlk mesajda işaret sol üste çekilir. **Kopyala** yalnızca yanıtı, kod bloğundaki düğme yalnızca kodu alır.

## 0.5 sürümüne geçiş

0.4.1 ve 0.5.0 için aynı paket adı ve aynı özel test imzası kullanılır. İlk kurulumda doğrudan imzalı 0.5.0 APK’sını seçebilirsin. 0.4.1 kuruluysa silmeden güncelle.

**Eski 0.4.0-dev kurulumu farklı imzalı.** Bu kurulumun kaldırılması içindeki modelleri ve sohbetleri siler. Önce önemli mesajları elle kopyala ve asıl GGUF dosyalarını uygulama dışında sakla. Sohbet yedekleme 0.4.1 ile geldi. 0.4.0-dev verilerini sonradan kurtaramaz.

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

## Sohbet yedeği

Sol menüden **Sohbet yedeği → Dışa aktar** ile kayıtlı sohbetlerini JSON olarak sakla. Dosya şifresizdir. Kaydettiğin konumu dikkatli seç. **İçe aktar** mevcut konuşmaların üzerine yazmaz. En fazla 2.000 sohbet ve 8 MiB desteklenir. Geçici sohbetler, düşünme metinleri, yarım yanıtlar, modeller, ayarlar ve hatırlatmalar yedeğe girmez.

## Performans ayarları

Model açıkken sol menüden **Performans** bölümüne gir. Son yanıtın altındaki süreye dokunarak da açabilirsin. CPU iş parçacığı sayısını ve bağlamı seçip **Modeli yeniden yükle** düğmesine bas. Ayarlar her model için ayrı hatırlanır. Sohbet korunur.

- İlk denemede 4 iş parçacığı ve 4.096 token kullan. Bellek sınırlıysa 2.048 tokenı dene. 8.192 token daha fazla bellek gerektirir.
- **GPU hızlandırma** deneyseldir. Uyumlu Adreno aygıtlarında OpenCL üzerinden en fazla sekiz katmanı GPU’ya gönderir. Sürücü açılamazsa CPU ile devam eder. Model tekrar açıldığında varsayılan işlemci CPU’dur.
- İlk token süresi, üretim hızı ve yanıt sonunda uygulamanın kullandığı bellek panelde görünür. Farklı ayarları aynı modelle ve aynı istemle karşılaştır.

## Sohbet şablonu

**Otomatik**, GGUF içindeki Jinja şablonunu kullanır. Eksik veya işlenemeyen bir şablonda Kıvrım modelin mimarisinden ve özel tokenlarından uygun biçimi seçmeye çalışır. Hiçbir eşleşme yoksa düz metin kullanır. Şablon seçimi, temel bir dil modeline sohbet eğitimi kazandırmaz.

Bir model beklenmedik çıktı verirse sol menüden **Sohbet şablonu** seçimini değiştirip **Yeniden oluştur** düğmesine bas. Örneğin Gemma 4 E2B için **Gemma 4** seç. Önceki Gemma sürümleri ayrı bir biçim kullanır. Tercih yalnızca açık modelin kopyası için saklanır. Yanıt tamamlandığında menünün alt kısmında kullanılan biçim görünür.

## Modele özel ayarlar

Model açıkken **Sol menü → Model ayarları** yoluyla sistem talimatını düzenle. Örneğin “Türkçe yaz. Kod örneklerinde önce çalışan en küçük çözümü, ardından bir test ver.” Boş bırakırsan Kıvrım sohbet için ek sistem talimatı göndermez. **Varsayılana dön** metni geri getirir. **Bu model için kaydet** seçeneği talimatı ve düşünme düzeyini yalnız bu model kopyası için saklar. Değişiklik sonraki istekte geçerli olur.

Mesaj kutusunun üstünden düzeyi değiştirebilirsin. **Otomatik** model şablonunun kararına bırakır. **Hızlı** düşünmeyi kapatmayı ister. **Düşük**, **Orta** ve **Yüksek** için hedef üst sınırlar sırasıyla 128, 512 ve 1.536 tokendır. Kullanılabilir bağlam azaldığında yanıt için yer ayrılır. Şablon desteği ve model davranışı değişebilir. Daha yüksek düzey daha uzun sürebilir ve doğruluğu garanti etmez.

Modelin çıktısında `<think>…</think>` veya Gemma 4 tarzı `<|channel>thought…<channel|>` varsa bu metin açılıp kapanabilen ayrı bir bölümde gösterilir. Sonraki isteğe yalnız tamamlanan cevaplar ve kullanıcı mesajları eklenir. Uygulama modelin yazmadığı bir düşünme metni üretmez.

## Akıllı Uyku ve yerel rutin (0.9)

Son seçilen GGUF uygulama görünür olur olmaz açılır. Başka uygulamaya geçtiğinde modeli iki dakika boyunca hazır tutar; yeni token üretmez. Düşük pil, güç tasarrufu veya bellek baskısı durumunda daha erken bırakır. Açık kullanıcının yanıtı tamamlanırken motoru zorla kapatmaz. Yeniden açarken seçili modeli otomatik yükler ve sohbeti korur. Büyük bir modelin soğuk yüklemesi cihaz ve dosya boyutuna bağlıdır; anlık olduğu garanti edilmez.

Sol menüde **Akıllı Uyku → Günlük yerel rutin** bölümünde en fazla 1,5 GB'lık GGUF, kendi kısa istemini ve planlama düğmesini seç. İlk çalışma en erken 24 saat sonra, yalnız şarjda/boşta/yeterli pilde gerçekleşir; Android çalışma saatini kaydırabilir. Rutin CPU'da iki iş parçacığı, 2.048 token bağlam ve en fazla 128 çıkış tokenı kullanır; üretim en fazla 90 saniye sürer. Model açma süresinin native kısmı bu süreye dahil değildir. Ön planda açık modelle eşzamanlı ikinci motor çalıştırılmaz, cihazı kullanmaya başladığında rutin uygun sonraki çalışmaya bırakılır. Sonuç cihazda saklanır, bildirim açıldığında rutin paneli gösterilir. Rutin metin üretir; alarm oluşturmaz, mesaj göndermez veya genel telefon kontrolü yapmaz. **Rutini durdur** geçmiş sonucu saklayarak sonraki çalışmaları iptal eder.

## Ajan modu (0.8)

Bir GGUF modelini aç, mesaj kutusunun üstünde **Ajan** seçeneğini etkinleştir. Örneğin “Yarın 16.00’da 45 dakika fizik çalışmam için takvime bir etkinlik ekle” yaz. Yerel model dört izinli araçtan birini seçip düzenlenebilir bir görev taslağı hazırlar. Doğru başlık, gün, saat ve süreyi kontrol edip onayla. İptal etmek hiçbir işlem yapmaz. Sıradan bir soru seçilirse sohbet yanıtı üretilir; desteklenmeyen istek veya hatalı model çıktısı işlem başlatmaz. Basit, açık alarm ve sayaç komutları 0.9 ile Ajan açıkken bile hızlı, modelsiz yoldan çözülür; diğer görevleri Ajan modeli önerir.

İşlem yeteneği dört araçla sınırlıdır: alarm, sayaç, takvim etkinliği, yerel hatırlatma. Çok adımlı görev, uygulama kontrolü, mesaj gönderme veya tekrarlanan rutinler henüz desteklenmez. Model çıktısı icra komutu değildir. Takvim ve Saat uygulamasına aktarım tamamlanmış bir kayıt olarak gösterilmez. Modelin anlayışı seçtiğin GGUF'a bağlıdır.

## Sohbetten alarm ve sayaç (0.7)

Mesaj kutusuna **“Yarın sabah 7'ye alarm kur”** veya **“5 dakikalık sayaç başlat”** yaz. Model açık olmasa bile, doğrudan saat onayı gelir. Saati/süreyi kontrol et ve Onayla'ya dokun. Eksik saat sorulur; uygulama tarihi ya da süreyi uydurmaz. İstek telefonun Saat uygulamasına gönderilir; Android'in gerçek alarmı/sayacı oradan kontrol et. Tekrarlı veya bir sonraki saatten daha uzak tarihli alarmları Saat uygulamasında kur. Bu komutlar yerel kurallarla ayrıştırılır; normal sohbet ve kod modu değişmez, model çıktıları işlem başlatmaz.

## Görevler

Sol menüden **Görevler** ekranını aç. Bir model yüklüyse mesaj kutusundaki taslakla da başlayabilirsin. Örneğin “Yarın 16.00’da takvime 45 dakika fizik çalışması ekle” yazıp **Modelle taslak hazırla** düğmesine bas. Tür, başlık, tarih, saat ve süreyi kontrol et. Gerekli alanları model olmadan da doldurabilirsin. Taslak hazırlanırken hiçbir görev çalıştırılmaz.

- **Takvim** için gün ve süreyi seçip **Takvimde boşluk bul** seçeneğine dokun. Okuma izniyle 09.00–21.00 aralığında boşluk aranır. İzin varsa aktarım öncesi çakışma tekrar kontrol edilir. İzin yoksa saati kendin seçebilirsin. Kaydı telefondaki takvim uygulamasında tamamla.
- **Hatırlatma** yerel bildirim planlar. Bildirim iznini yeni verdiysen tekrar onayla. Bekleyenleri aynı panelden iptal edebilirsin. Pil kısıtlamaları veya sistem zamanlaması bildirimi geciktirebilir.
- **Alarm** bir sonraki saat ve dakika için istek gönderir. **Sayaç** dakika cinsinden süre alır. İkisini de telefonun Saat uygulaması işler. Sonucu oradan kontrol et.

Geçici sohbetten ayrıca onayladığın görevler sohbeti kapattığında silinmez. Başka bir uygulamaya aktardığın kayıtlar o uygulamanın eşitleme ayarlarına tabidir.

## Sınırlar

- Herkese açık, erişim onayı gerektirmeyen, tek dosyalı GGUF sohbet modellerini seç. Parçalı dosyalar ve görüntü ekleri süzülür. Her mimari veya sohbet şablonu desteklenmeyebilir.
- Modelin boyutu kadar boş alan ve ek 128 MiB pay gerekir. Bir modelin diske sığması RAM'e sığacağını garanti etmez.
- İndirmeler mobil veri kullanabilir. Ağ kesilince sistem yeniden dener. Sunucu bayt aralığı destekliyorsa ve yayıncı SHA-256 bilgisi verdiyse yarım dosya doğrulanıp sürdürülür. Kullanıcının iptal ettiği aktarım yeniden başlatılmaz. Android'in pil ve arka plan kısıtları gecikmeye neden olabilir.
- Görevler dört işlemle sınırlı. Mikrofon, otomatik rutinler veya genel telefon denetimi yok.
- [PocketPal karşılaştırma protokolü](docs/PERFORMANS.md) hazır. Galaxy S25 Ultra hız ölçümü bekliyor.

## Geliştirme

[Mimari ve kararlar](docs/MIMARI.md) · [Arayüz ve hareket](docs/TASARIM.md) · [Yol haritası](docs/PLAN.md)

[llama.cpp](https://github.com/ggml-org/llama.cpp) motoru ilk derlemede alınır. [Motorun MIT lisansı](https://github.com/ggml-org/llama.cpp/blob/7d9b57b782f3a37bbbae382aa725c459ff0b5705/LICENSE) geçerlidir. Her modelin kullanım koşullarını kendi sayfasında kontrol et. Arayüzdeki Bricolage Grotesque, Manrope ve DM Mono yazı tipleri [SIL OFL 1.1](app/src/main/assets/licenses) ile dağıtılır.
