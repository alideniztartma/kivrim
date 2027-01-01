# Kıvrım • devir notu

## 1 Ocak 2027 • 0.9.0 denemesi

- Kullanıcı modelin girişte hızlı hazırlanmasını ve telefonu yormadan kendi kendine çalışmasını istiyor. Akıllı Uyku: son seçili model görünür girişte otomatik, gereksiz model indeks taraması yok; hızlı dönüş için 2 dk sıcak, pil/bellek baskısında erken kapatma. Bir süreçte UI/rutin motorlarına tek sahiplik kilidi. Fiziksel hızlı yükleme ve enerji kazanımı henüz ölçülmedi.
- İsteğe bağlı günlük yerel metin rutini: yalnız şarjda/boşta/düşük olmayan pil, küçük GGUF, 2 CPU thread, 2048 bağlam, 128 token ve 90 saniye üretim sınırı. Kullanıcı açıkça planlar; iptal ve bildirim sonucu lokal. Native yükleme anlık garanti değildir, model dış işlem yürütmez.
- Yerel Python 4, TR30 ve 8192 C++ kontrolleri geçti. ModelGate, cihaz koşulu, boyut ve rutin UI testleri eklendi; Android CI/gerçek telefon bekleniyor. versionCode 11, aynı özel test imzası.
- 0.8 gerçek Qwen2.5 1.5B kabul ölçümü 2/4: sayaç ve hatırlatma doğru, alarm ve takvim başarısız. 0.9 basit saat komutunu Ajan açıkken de yerel ayrıştırıcıya verir; model seçici promptuna farklı tarih/saat örnekleri ve daha açık bugün/yarın bilgisi eklendi. Yeni Qwen testi ham kullanıcı verisi olmadan yalnız kurgu alan sonuçlarını ölçer.

## 1 Ocak 2027 • 0.8.0 denemesi

- Kullanıcının ikinci isteğiyle sohbet kutusuna isteğe bağlı Ajan modu eklendi. Dört telefon aracı için yerel modelden doğrulanabilir ve düzenlenebilir taslak alır; normal sohbeti ayırır, desteklenmeyen ve hatalı çıktı hiçbir işlem başlatmaz. Birden fazla eylem veya modelin kendiliğinden yürütmesi kapsam dışı. 0.7 doğrudan saat komutları korunur.
- 0.7 S25 Ultra APK, 53175280895 geçerli CI ve özel test imzasıyla doğrulandı (versionCode 9, paket me.alideniz.kivrim). 0.6 sertifikasıyla aynı; APK SHA-256 50c85a1901c01de2ae1836df595357b02333de9d774e45265817e0a62e030406. Fiziksel Samsung Saat kurulumu henüz denenmedi.
- 0.8'de dört Python testi, 30 senaryo veri kontrolü ve 8192 C++ önbellek geçişi geçti. Ajan JSON, gerçek araç seçimi ve onay ekranı testleri eklendi; Android ve isteğe bağlı Qwen CI sonucu bekleniyor. versionCode 10.

## 1 Ocak 2027 • 0.7.0 denemesi

- Kullanıcı doğrudan sohbetten alarm kurmanın çalışma biçimini düzelttirmeyi istedi. Önceki sürümde sadece Görevler paneli araç çağırıyordu. 0.7, açık Türkçe alarm ve dakika sayacı komutunu cihazda, model olmadan ayrıştırır; kısa saat ve süre onayı gösterir. Eksik, desteklenmeyen veya tarih ile uyuşmayan giriş çalıştırılmaz. Android Saat uygulamasına açıkça onaylanan istek gönderilir; sonuç fiziksel Saat'ten denetlenir. Kod modu ve normal sohbet korunur.
- Yeni testler ayrıştırmayı, tarih uyuşmazlığını, geçersiz/olumsuz ifadeleri, onay iptalini ve Android intent eklerini kapsar. Yerelde 4 Python testi, 30 veri kaydı ve 8192 C++ geçişi geçti. Kotlin/Compose ve APK derleme doğrulaması bekleniyor; gerçek telefon testi yok.
- Aynı paket kimliği, versionCode 9; imzalı dağıtım yalnız 0.4.1–0.6 serisinin özel test imzasıyla ve depo/CI dışında yapılmalı.

## 1 Ocak 2027 • 0.6.0-s25 deneysel

[54c2028](https://github.com/alideniztartma/kivrim/commit/54c2028f1e4e13717dcab36ec6f110ed722b0050) için [Snapdragon paketlemesi](https://github.com/alideniztartma/kivrim/actions/runs/53138973745) başarılı. CPU varsayılan. Performans ekranında GPU ve NPU ayrı açılabilir. İki düğme de açıkken hız testi dört düzeni dener. Üçlü seçenek katman dağıtır. Donanımın aynı anda çalıştığını göstermez.

- `gradle -PkivrimHtp=true --no-daemon testDebugUnitTest assembleRelease` çalışmasında 41 test, sıfır hata, sıfır atlama. Erişilebilirlik testinde çekmecedeki aynı adlı düğme ayrıştırıldı. Robolectric görüntüsünde kesilen kod simgesi vektör çizime çevrildi. Son iki görüntü incelendi. Mod değişimi ve geçici sohbet testi geçti.
- [Motor derlemesi](https://github.com/alideniztartma/kivrim/actions/runs/53137887899) sonrası ARM64 kitaplığının 12 JNI girişi ve 16 KiB sayfa hizası doğrulandı. Hexagon v79 DSP dosyası paketlemeden önce ve sonra aynı. OpenCL ve CDSP sürücüleri isteğe bağlı. `g++ -std=c++17 -Wall -Wextra -Werror reuse.cpp -o reuse && ./reuse` yerelde 8.192 geçişi doğruladı.
- [Aynı motorla genel derleme](https://github.com/alideniztartma/kivrim/actions/runs/53138484717) 41 test ile KIVRIM_HUB_OK, KIVRIM_RESUME_OK ve KIVRIM_JNI_OK kayıtlarını verdi. Linux'ta SmolLM2 ile iki hızlandırıcı isteği CPU'ya döndü, 38 token girdiden 133 bayt çıktı alındı.
- Özel test dosyası Kivrim-0.6.0-S25.apk, 48.456.169 bayt, SHA-256 `152b19e84f67fd9e82a11f7b6b60a57ee47686b1b3c401ed5ec5d2cff11dda98`. API 34+, versionCode 8. 0.4.1 ve 0.5 ile aynı uygulama kimliği ve v2 sertifikası, apksig ile kontrol edildi. 0.4.0 imzası farklı.
- Sırada fiziksel S25 Ultra üzerinde yerinde güncelleme, sürücü erişimi, işlem dağılımı, uzun üretim, gecikme, ısı ve enerji ölçümü var. Şu aşamada telefonda hız kazancı veya sürücü kararlılığı doğrulanmadı.

## 1 Ocak 2027 • 0.5.0

[409e167](https://github.com/alideniztartma/kivrim/commit/409e167aab121fe89977bbd5cda63163e18d6341) için [Android çalışması](https://github.com/alideniztartma/kivrim/actions/runs/53137899987) testDebugUnitTest ve assembleRelease adımlarını geçti. İmzasız arşiv ile özel imzalı APK farklı dosyalardır.

- Paket me.alideniz.kivrim, versionCode 7, API 28+, ARM64. Özel test APK’sı 35.205.607 bayt. SHA-256 değeri `8fc89fa2753e4520aa07a0e525542937f52fb7d8e567070518c9824870c346ff`. V2 imzası apksig ve ikinci bir içerik özeti kontrolüyle doğrulandı. 0.4.1 ile sertifikası ve paket adı aynı, sürüm kodu daha yüksek. Eski 0.4.0-dev imzası farklı. Fiziksel cihazda yerinde güncelleme henüz denenmedi.
- Modele özel sistem talimatı, boş veya varsayılan metin, model başına beş düzey ve etiketli düşünme bütçesi eklendi. Geçmiş seçimi sondan en fazla altı tamamlanan tura kadar ilerler. Etiketsiz metin için ayrıştırıcı hızlı yolu var. Düzeyi değiştirip yeniden oluşturduğunda seçili düzey kullanılır.
- Görevler ekranında modelle veya elle taslak hazırla. Takvim okuma isteğe bağlıdır. Çakışma denetimi, Saat uygulamasına alarm ve sayaç aktarımı, WorkManager ile yerel hatırlatma ve iptal eklendi. Model doğrudan işlem çalıştıramaz.
- Yerelde python3 tests/check_fixture.py, python3 -m unittest discover -s tests ve AGENTS.md içindeki g++ komutu geçti. Dört Python testi, 30 senaryonun veri kontrolleri ve 8.192 önbellek geçişi doğrulandı. TR-30 için gerçek model başarı oranı henüz ölçülmedi.
- İki boş Robolectric ekranının dosya özetleri 0.4 ile aynı. APK’da 11 JNI girişi, beş özgün font, 16 KiB hizalı ARM64 kitaplıkları, takvim okuma ve alarm izinleri doğrulandı. Takvim yazma yetkisi ve model ağırlıkları yok.
- KIVRIM_TESTS_OK sonucunda 38 test geçti, atlanan veya başarısız test yok. İlk çalışmada Profil ekranında Yüksek seçimi dokunma testiyle doğrulanamadı. Düzey seçilince klavye odağı bırakıldı. Son çalışmada Android 14 Robolectric üzerinde talimatı değiştirme, erişilebilirlik tıklama eylemi ile Yüksek seçme, seçili durumu ve kaydetme sonucu doğrulandı. Görevlerde boş form, takvim ve saat istekleri, hatalı taslaklar, çakışmalar ve tarih denetimleri geçti.
- Beş canlı işaret de görüldü. KIVRIM_HUB_OK Qwen2.5 dosya başlığını, KIVRIM_RESUME_OK SmolLM2 indirmesinin 1.003.268 bayttan 105.454.144 bayta devam ettiğini ve KIVRIM_JNI_OK 2.048 bağlamla CPU üzerinde 133 bayt üretildiğini doğruladı.
- KIVRIM_GEMMA_OK ve KIVRIM_PROFILE_OK, Linux JNI üzerinde 3.616.703.552 baytlık Gemma4-E2B-Turkish-Legal-QA-v4-Q5_K_M ile geçti. Jinja girdisi talimatsız 17, varsayılan sistem talimatıyla 56 token oldu. İlk üretimde 8 karakterlik boş olmayan yanıt alındı. Elle Gemma 4 ve Yüksek ile devam isteği hazırlandı. İki tokenlık düşünme kapanışından sonra sonraki token okunabildi. Bu deneme tüm düzeylerin kalitesini, talimata uyma oranını veya telefon hızını ölçmüyor.
- Fiziksel cihazda henüz denenmeyenler arasında 0.4.1 üstüne 0.5 kurma, JSON yedeğini geri alma, klavye açıkken düzey seçimi, üçüncü taraf saat ve takvim uygulamaları, ekran kilidinde bildirim ve GPU hızları var. Sıradaki iş docs/KURULUM.md listesini iki modelle uygulayıp docs/PERFORMANS.md ölçümlerini doldurmak.

## 1 Ocak 2027 • 0.4.1

[cd6473d](https://github.com/alideniztartma/kivrim/commit/cd6473d871f5cbb4e4ce60cf6b9f23046b4ee8e7) için [Android çalışması](https://github.com/alideniztartma/kivrim/actions/runs/53136831308) başarılı. testDebugUnitTest, assembleRelease ve Qwen2.5 GGUF başlık kontrolü geçti.

- Sohbet yedeği ile dışa aktarma ve geri yükleme eklendi. BackupTest, eksik yanıt ve düşünme metnini dışarıda bırakmayı, çakışan kimliği atlamayı, geçersiz dosyada yazmadan durmayı ve boyut sınırını denetledi.
- Paket me.alideniz.kivrim, versionCode 6, API 28+, ARM64. İmzalı özel test APK’sı 35.099.055 bayt. SHA-256 değeri `b3bba97ee5e8ea5f2ec0e14e7bacd5a86a17d877024389bfec362b266005076e`. APK v2 imzası, içerik özeti, dokuz JNI işlevi, 16 KiB kitaplık hizalaması ve beş özgün yazı tipi doğrulandı.
- 0.4.0-dev ile imza uyumsuz. Uygulamayı kaldırmak içindeki verileri siler. Yeni seri aynı paket adıyla hazırlanıyor. GitHub Actions yalnızca imzasız paket üretir. Anahtar ve parola proje sahibinin özel alanında kalır.

## 1 Ocak 2027 • 0.4.0-dev, geçici sohbet ve performans

[d315dac](https://github.com/alideniztartma/kivrim/commit/d315dacda1d2a046d757341310c69fae98d7d45e) için [Android derlemesi](https://github.com/alideniztartma/kivrim/actions/runs/53134674462) tamamlandı. [APK arşivi](https://github.com/alideniztartma/kivrim/actions/runs/53134674462/artifacts/18400150822) ve [iki boş Android test ekranı](https://github.com/alideniztartma/kivrim/actions/runs/53134674462/artifacts/18399209014) geçicidir.

- 40.331.432 bayt, ARM64, versionCode 5, API 28 ve üstü. APK SHA-256 değeri `b7fd011651da1810573ccea01f161a36c8c49bc707674949487935aee3b80d0c`. Arşiv ve APK özeti, v2 imzası, dokuz JNI işlevi ve 16 KiB arşiv hizalaması denetlendi. OpenCL zorunlu bir dinamik bağımlılık olarak görünmüyor.
- 0.3 ve 0259d50 deneme paketleriyle imza farklı. Eski uygulamanın kaldırılması uygulamaya özel sohbetleri ve modelleri siler. Öncelik proje sahibinin yönettiği kalıcı test imzası ve dışa aktarma. Herkese açık depoya imza anahtarı veya parola ekleme.
- 0259d50 içindeki motor düzeltmesi ve yazı tipi değişiklikleri korundu. Beş font dosyasının iki APK içindeki baytları eşleşti. Geçici sohbet simgesi sağ üstte. Taslak ve sohbet içeriği olan geçici oturumlar için çıkış onayı, akış sırasında son mesaja dönüş ve yerleşim katmanlarıyla karşılama hareketi eklendi.
- Yerel Python kontrolleri dört testi, 30 senaryo kaydını ve C++ testi 8.192 önbellek geçişini geçti. Gradle testDebugUnitTest ve assembleDebug başarılı. Android 14 Robolectric testindeki konum, geçici moda giriş, kapatmaktan vazgeçme ve taslağın normal sohbete taşınmaması denetlendi. İki ekran görüntüsü incelendi. Model yanıtı kullanılmadı.
- Dört canlı doğrulama geçti. KIVRIM_HUB_OK Qwen2.5 dosya başlığını doğruladı. KIVRIM_RESUME_OK SmolLM2 aktarımını 1.004.034 bayttan sürdürüp 105.454.144 bayta tamamladı. KIVRIM_JNI_OK Linux üzerinde GPU isteğinin CPU’ya düşmesini, 2.048 token bağlamını ve Jinja ile 38 token girdi, 133 bayt çıktı alınmasını doğruladı. KIVRIM_GEMMA_OK önceki 3.616.703.552 baytlık Gemma4-E2B-Turkish-Legal-QA-v4-Q5_K_M ile 17 token girdiden 18 karakterlik yanıt aldı. Bunlar hız veya yanıt kalitesi ölçümü değildir.
- Fiziksel telefonda Adreno/OpenCL ve CPU hızları, ısınma, bellek, uzun akış, animasyon kare süreleri ve PocketPal henüz karşılaştırılmadı. Bir sonraki deneme belgeleri docs/PERFORMANS.md ve docs/KURULUM.md içinde.

## 1 Ocak 2027 • 0.4.0-dev, derleme düzeltmesi ve yazı tipi

- [b5947af](https://github.com/alideniztartma/kivrim/actions/runs/53105757810) derlemesi `bridge.cpp` içindeki `mp.use_mmap` yüzünden durdu. Sabitlenen llama.cpp sürümünde bu alan yok. Aynı satır 31 Aralık'ta da çıkarılmıştı. Yeniden çıkarıldı, varsayılan `load_mode` CPU'da bellek eşlemeyi kullanır.
- Arayüz önce Recursive'e, ardından alideniz.me'deki Bricolage Grotesque, Manrope ve DM Mono yazı tiplerine geçti. Ayrıntı docs/TASARIM.md içinde. Aşağıdaki öykünücü denemesi Recursive ile yapıldı. tests/test_fonts.py beş dosyada da Türkçe harfleri denetler.
- Düzeltme ve yazı tipiyle [8ea034f derlemesi](https://github.com/alideniztartma/kivrim/actions/runs/53107078805) geçti. KIVRIM_HUB_OK, KIVRIM_RESUME_OK ve KIVRIM_JNI_OK görüldü (bağlam 2048, CPU, 38 token girdi, 133 bayt çıktı). APK 40.569.970 bayt. Sonraki commit yalnızca harf aralığını ve ajan notlarını değiştirir.
- Karşılama, menü, sohbet, kod, modeller, silme penceresi ve 1,3 kat büyük yazı Android 14 öykünücüsünde örnek metinle açıldı, çökme olmadı.
- Denenmedi: fiziksel telefon, Adreno GPU yolu, Performans paneli ve model açıkken görünen ekranlar.

## 1 Ocak 2027 • 0.3.0-dev

[2777c2e](https://github.com/alideniztartma/kivrim/commit/2777c2e5e5c7165bc90fea31f3cdeb8cd8e4b3d4) için [Actions derlemesinde](https://github.com/alideniztartma/kivrim/actions/runs/53103334076) Android birim testleri ve assembleDebug geçti. [ARM64 deneme APK arşivi](https://github.com/alideniztartma/kivrim/actions/runs/53103334076/artifacts/18387605802) geçicidir.

- APK 34.983.380 bayt, versionCode 4, me.alideniz.kivrim, API 28 ve üstü. SHA-256 değeri `f0c3a24bed29b36d73fb39260c0f5d5984085e334d373aed6d99288128ca6b04`. Arşiv özeti, APK v2 imzası ve içerik özeti doğrulandı. ARM64 kitaplıkları 16 KiB hizalı. Sekiz JNI işlevi var. Model ağırlıkları yok.
- Önceki 0.2 deneme APK’sıyla imzalar farklı. Kaldırma öncesinde asıl model dosyasını uygulama dışında koru. Uygulamaya özel modeller ve konuşmalar kaldırmayla silinir. 0.4 öncesinde sabit imzalama yöntemi planla.
- Gömülü Jinja, özel tokenlara göre otomatik seçim, elle biçim değiştirme ve Gemma 4 düşünme ayracı desteği eklendi. Şablon eksikliği tek başına yüklemeyi engellemez. Her GGUF mimarisi veya özelleştirilmiş şablonun çalışacağı garanti edilmez.
- Kayıtlı sohbetler, geçici sohbet, silme onayı ve farklı kayıtta düzenleme ve yeniden üretme eklendi. Geçici sohbette eski sürümler saklanmaz.
- Yerelde AGENTS.md içindeki Python ve C++ komutları geçti. 8.192 önbellek geçişi, iki sentetik değerlendirme testi ve 30 takvim örneğinin veri yapısı kontrol edildi. Android testleri HistoryTest ile dosya kaydını, yarım cevap ve düşünme metninin dışarıda kalmasını, konuşma dallarını ve parçalı Gemma 4 etiketlerini kapsıyor.
- Ek yerel C++ denemesinde sabitlenmiş Jinja kaynakları, [Gemma 4 E2B şablonu](https://huggingface.co/google/gemma-4-E2B-it/blob/main/chat_template.jinja) ve üç mesajla Otomatik, Düşün ve Hızlı girişleri denetlendi. Sahte model üstverisiyle şablonun eksik, bozuk veya kullanılamaz olduğu durumlarda Gemma 4 ve düz metin yolları sınandı.
- Canlı çalışmada dört sonuç da geçti. KIVRIM_HUB_OK ile Qwen2.5 1.5B dosya başlığı kontrol edildi. KIVRIM_RESUME_OK ile SmolLM2 Q4_K_M 1.003.268 bayttan 105.454.144 bayta devam etti. KIVRIM_JNI_OK aynı dosyayla Jinja üzerinden 38 token girdi ve 133 bayt çıktı bildirdi.
- KIVRIM_GEMMA_OK testinde [Gemma4-E2B-Turkish-Legal-QA-v4-Q5_K_M.gguf](https://huggingface.co/sinanelms/Gemma4-E2B-Turkish-Legal-QA-v4-GGUF/tree/cb85edc8066c84d4b0c4120e45a1c43c22201931) indirildi. 3.616.703.552 bayt, yayıncı özeti eşleşti. Otomatik mod Jinja kullandı. 17 tokenlık girdiden 18 karakterlik yanıt alındı. Takip mesajı ve elle seçilen Gemma 4 için düşünme başlangıcı da hazırlandı. Test Linux JNI üzerinde yapıldı. Anlamsal doğruluk, hukuki içerik kalitesi veya telefon performansı ölçülmedi.
- Sırada fiziksel cihazda GGUF açılışı, uzun konuşma, geçici sohbetten çıkış, düzenleme ve model değiştirme var. Önce docs/KURULUM.md içindeki denemeleri yap.

## 1 Ocak 2027 • 0.2.0-dev

[9688913](https://github.com/alideniztartma/kivrim/commit/96889131f52d6735ae647606c6ee9c7aad6621fa) için [Actions çalışmasında](https://github.com/alideniztartma/kivrim/actions/runs/53099898852) Android birim testleri ve APK derlemesi geçti. [Deneme APK arşivi](https://github.com/alideniztartma/kivrim/actions/runs/53099898852/artifacts/18386082216) geçicidir.

- Dosya 33.929.244 bayt. APK SHA-256 değeri `9a60580b6b345b15505d518550c0693370c43b362defae0693992da3b36d1422`.
- Arşiv özeti ve APK bütünlüğü doğrulandı. Paket ARM64 motoru, yedi JNI metodu, bildirim ve dataSync izinleri içeriyor. Model ağırlığı veya mikrofon izni yok.
- **Güncelleme.** Önceki 0.1.0 test APK'sıyla sertifikalar farklı. Eski uygulamayı kaldırmak içindeki kopyaları siler. İlk dosyayı koru. Devam eden sürümler için proje sahibinin yönettiği sabit imzalama anahtarı planlanmalı. Özel anahtarı depoya koyma.
- **Modeller.** 0.1.1 ile eklenen Hugging Face ve yerel dosya akışı 0.2'de çoklu kütüphaneye taşındı. Aynı anda tek model açık. Sohbetten bağımsız arka plan indirmesi, koşullu devam ve indirme iptali eklendi. Etkin model değişince açık sohbet korunur.
- **Sohbet.** Otomatik, Düşün ve Hızlı seçenekleri, ayrı düşünme görünümü ve cevabı yazan modelin adı eklendi. Karşılama simgesinde arka plan yok. Android uygulama simgesi yeşil.
- **Yerel testler.** Önbellek için 8.192 geçiş, iki sentetik kıyaslama testi ve takvim veri kontrolleri geçti. Takvim komutlarını henüz uygulama yürütmüyor.
- **Canlı testler.** Aynı çalışmada KIVRIM_HUB_OK, KIVRIM_RESUME_OK ve KIVRIM_JNI_OK kayıtları görüldü. Qwen2.5 1.5B Instruct Q4_K_M için dosya başlığı doğrulandı. SmolLM2 135M Instruct Q4_K_M aktarımı 1.007.480 baytta kesildi, aynı noktadan devam edip 105.454.144 bayta ulaştı. Yayıncı özeti eşleşti. Linux JNI köprüsü bu modeli yükledi, 17 tokenlık girdiden 72 baytlık boş olmayan çıktı üretti ve kapandı. Test anlamsal doğruluğu ölçmüyor.
- **Bekleyen testler.** Fiziksel cihazda Android arka plan kısıtları, bildirim reddi, gerçek model geçişi, uzun çıktı kaydırma ve PocketPal karşılaştırması.

## Başlangıç sürümü 0.1.0-dev

- [x] Kotlin ve Jetpack Compose, koyu nane yeşili arayüz, model paneli ve kısa etkileşim animasyonları.
- [x] Tek dosyalı GGUF seçimi, CPU üzerinde llama.cpp JNI bağlantısı, akış, iptal ve ortak token önbelleği için kod.
- [x] Kod istemi, dil etiketi, kopyalama, ilk token ve üretim hızı gösterimi.
- [x] GitHub Actions derleme tanımı, Türkçe test verisi ve hız karşılaştırma aracı.
- [ ] Cihazda ilk model, Kotlin ve Python kod örneği, çevrimdışı takip mesajı ve durdurma.
- [ ] Galaxy S25 Ultra ve PocketPal ölçümleri.

## 31 Aralık 2026 • Doğrulanmış Android derlemesi

[731e1c3](https://github.com/alideniztartma/kivrim/commit/731e1c3e6e148cf48eb1339c96fd6eb08a015708) için [Actions çalışması](https://github.com/alideniztartma/kivrim/actions/runs/53031825449) başarıyla bitti. Kotlin birim testleri ve assembleDebug geçti. İlk denemelerdeki Compose kapsam hatası ve kaldırılmış llama.cpp alanı düzeltildi.

- [Deneme APK arşivi](https://github.com/alideniztartma/kivrim/actions/runs/53031825449/artifacts/18356453358) geçici bir Actions çıktısıdır.
- APK boyutu 31.357.468 bayt. APK SHA-256 değeri `70f5d6deef386a05cda04ad66b8af0576a316fae3f8c8e6a3405633cf4b37074`.
- Arşiv özeti, APK bütünlüğü, ARM64 motor kitaplığı, altı JNI sembolü ve manifest kontrol edildi. İnternet ve mikrofon izni yok.
- Fiziksel cihaz denemesi, gerçek GGUF üretimi, hız ve animasyon akıcılığı henüz doğrulanmadı.

## Yerel kontroller

Yerel Linux ortamında 8.192 önbellek geçişi ve iki sentetik karşılaştırma testi geçti. TR-30 veri setinde 30 kimlik ve saat beklentileri denetlendi. Bu kontroller dil modeli çalıştırmaz. Android derlemesini ve Kotlin testlerini [Actions](https://github.com/alideniztartma/kivrim/actions/workflows/android.yml) üzerinden aynı kaynak sürümü için kontrol et.

## Sıradaki iş

1. Başarılı derlemenin APK’sını ARM64 cihazda aç. [Kurulum kontrol listesini](docs/KURULUM.md) uygula. Model dosyası dağıtılmıyor.
2. Doğrulanmış cihaz, model, dosya özeti, denenen komutlar ve hız ölçümlerini kaydet. Sohbet içeriği veya kişisel dosya yükleme.
3. Uzun konuşmanın kaydırmasını ve düşük bellek davranışını incele. Ardından [yol haritasına](docs/PLAN.md) geç.
