# Kıvrım üzerinde çalışmaya başlarken

Kullanıcıyla ve proje belgelerinde Türkçe iletişim kur. Ürün adı **Kıvrım**, teknik ad `kivrim`, Android kimliği `me.alideniz.kivrim`. Kullanıcı önceki ad önerilerini son kararıyla değiştirdi.

1. Önce [DURUM.md](DURUM.md), [README.md](README.md) ve [docs/PLAN.md](docs/PLAN.md) oku. Çalışma ağacını ve son commit’i denetle. Başka birinin değişikliklerini koru.
2. [Kurulumu](docs/KURULUM.md) ve değiştireceğin parçanın testlerini kontrol et. Belgelerle kod farklıysa çalıştırılabilir kodu ve CI sonuçlarını incele, durumu düzelt.
3. Küçük, bağımsız değişiklik yap. Yeni bir oturumda ilk hedef gerçek GGUF ile cihaz doğrulamasıdır. Önceki performans varsayımlarını ölçüm yerine kullanma.
4. Dokunduğun davranış için test ekle. Komutları, gerçek sonuçları ve eksik doğrulamayı DURUM.md'ye yaz. Sıradaki somut işi açık bırak. İşlevi yalnızca görseli varsa tamamlandı sayma.

## Ürün kararları

- Koyu zemin, nane yeşili vurgu, sohbet odaklı açılış ve kısa hareketler korunur. [Tasarım](docs/TASARIM.md) belgesine bak.
- Öncelik çevrimdışı yerel model, kod yazdırma ve akıcı yanıt. PocketPal ile karşılaştırma aynı GGUF ve aynı cihazda yapılır. Testleri hızlandırmak için üretilmiş örnek metni model yanıtı gibi gösterme.
- İnternet izni yalnızca kullanıcının başlattığı Hugging Face arama ve indirme akışı içindir. Yerel modele veri gönderimi cihazda kalır. Model, sohbet, bilgisayar anahtarı, gerçek bildirim, kullanıcı ekran görüntüsü veya imza dosyası commit etme. Kişisel verileri loglara ve CI çıktısına yazma.
- Android arayüzü `app/src/main/java/me/alideniz/kivrim` içinde. Model yaşam döngüsü ChatModel, JNI sınırı Engine.kt ve cpp/bridge.cpp içindedir. JNI çağrılarını tek iş parçacığında tut. Belleği üretim devam ederken serbest bırakma.
- Model çıktısı yürütülebilir uygulama komutu değildir. Araçlar eklenirken izin ve kullanıcının açık onayını uygulama katmanında doğrula. Modelin “tamamladım” demesi işlem sonucu değildir.

## Hızlı doğrulama

```sh
python3 tests/check_fixture.py
python3 -m unittest discover -s tests
g++ -std=c++17 -Wall -Wextra -Werror -Iapp/src/main/cpp tests/reuse.cpp -o /tmp/kivrim-reuse
/tmp/kivrim-reuse
gradle --no-daemon testDebugUnitTest assembleDebug
```

Yerel Android SDK yoksa ilgili commit için Actions sonucunu denetle. Test verisi kontrolü, modelin 30 görevi geçtiği anlamına gelmez.

## 0.2 ile değişenler

- ModelStore.kt, uygulama alanında birden çok modeli ve son seçimi tutar. Eski tek dosyalı kaydı aynı kurulumda taşır. Yerel dosya yollarını uzak dosya adlarından türetme.
- ModelDownload.kt içindeki WorkManager görevleri, sohbet ve JNI kuyruğundan bağımsızdır. Hub.kt içindeki yayıncı özeti, revizyon ve Content-Range kontrolünü koru. İptal, kesinti, yeniden deneme ve temizliği ayrı sınamaya devam et.
- Thinking.kt çıktıyı ayrıştırır. Otomatik modda ek komut gönderme. Düşünme alanını sonraki sohbet bağlamına veya kopyalanan koda katma. Ham etiketleri Markdown örneklerinin içinde koru.
- Karşılama ve menü arka plansız ribbon.xml kullanır. Telefon simgesinin yeşil arka planı bağımsızdır.
- Canlı ağ ve JNI testleri isteğe bağlıdır. Başarılı Actions sonucu yanında günlükteki üç test işaretini ayrıca doğrula. Ayrıntılar docs/KURULUM.md içinde.

## 0.3 ile değişenler

- `History.kt` ve `ChatModel.kt` sohbet dosyalarını tek iş parçacığında yönetir. Geçici sohbetleri, düşünme metinlerini ve yarım yanıtları diske yazma. Sohbet silmeyi model silmeyle birleştirme.
- `chat_format.h` Jinja yorumlayıcısını ve alternatif biçimleri içerir. Motor sürümünü değiştirirken CMake kaynaklarını, Jinja API’sini ve Gemma 4 biçimini birlikte denetle. Gemma 4 ile daha eski Gemma şablonlarını ayır.
- Üç standart canlı işarete ek olarak isteğe bağlı Gemma 4 kontrolü var. Çalıştırma koşulları ve ağ maliyeti docs/KURULUM.md içinde.

## 0.4 ile değişenler

- Sabitlenen llama.cpp sürümünde `llama_model_params.use_mmap` alanı yok. Bu ayar iki kez eklenip derlemeyi bozdu. Varsayılan `load_mode` zaten bellek eşlemeyi seçer, geri ekleme. Motor alanı kullanmadan önce sabitlenen sürümün `llama.h` dosyasına bak.
- Yazı tipi aileleri `Type.kt` içinde. Yeni başlıkta `KivrimTitle`, kodda `KivrimMono` kullan. tests/test_fonts.py Türkçe harfleri denetler.
- Geçici sohbetin sağ üstteki düğmesi ChatHeader.kt içinde. Yeni gezinme yollarında Navigation.kt içindeki çıkış onayını ve taslağın normal sohbete taşınmaması kuralını koru. Karşılama ölçülerini animasyonun her karesinde değiştirme.
- Performance.kt içindeki bağlam değerlerini değiştirirsen JNI giriş doğrulamasını, kalan token hesabını ve testleri birlikte güncelle. Android OpenCL sürücüsü isteğe bağlı kalmalı. GPU’yu varsayılan açma ve fiziksel cihazda ölçmeden hız artışı bildirme.

## 0.4.1 ve 0.5 ile değişenler

- Otomatik derleme imzasız release üretir. Yerel debug anahtarı ile dağıtım yapma. Test anahtarının kendisi, parola, sohbet yedeği ve imzalı dosyalar hiçbir zaman Git veya CI'a girmez. İmza adımları docs/KURULUM.md içinde.
- Sistem talimatı ve düşünme düzeyi etkin model kopyasına aittir. Geçmişteki ON değerini Orta olarak oku. Sistem talimatını sohbet kaydına yazma. Giriş kısalırken talimatı koru. Motor sınırlarını değiştirirken Kotlin, C++, JNI ve HubTest çağrılarını birlikte güncelle.
- TaskPlan yalnızca taslaktır. İzinleri ve kullanıcı onayını TaskSheet içinde doğrula. Takvim veya saat uygulamasına geçişi başarıyla kaydedilmiş bir etkinlik gibi sunma. Takvim başlığı veya açıklamasını modele ve günlüklere taşıma.
- Gerçek testleri kontrol ederken KIVRIM_TESTS_OK ve istenmişse KIVRIM_HUB_OK, KIVRIM_RESUME_OK, KIVRIM_JNI_OK, KIVRIM_GEMMA_OK, KIVRIM_PROFILE_OK kayıtlarını denetle. Modelin dosyasının indirilmesi tek başına üretim başarısı sayılmaz.

## 0.6 ile değişenler

- S25 denemesinin `-PkivrimHtp=true` derlemesi için docs/KURULUM.md içindeki iki kitaplık gereklidir. Normal derlemede NPU kontrolü görünmez. Sabitlenmiş motoru değiştirirken araç zinciri sürümlerini ve yerel ağaç kimliğini de yenile.
- Hız karşılaştırmasında desteklenmeyen düzeni başarılı sayma. Gerçek donanım doğrulaması için fiziksel cihaz gerekir.

## 0.7 ile değişenler

- ClockCommand yalnız kullanıcının açık tek saat komutunu yerel olarak tanır; model metni veya kod modu bu yola girmez. ClockConfirm tek onaydan önce kesin saat/günü gösterir, iptal taslağı korur ve Saat uygulamasına gönderim yapılmasını gerçek alarm kurulumu diye sunmaz. Saat uygulamasının davranışı fiziksel telefonda doğrulanmalıdır.

## 0.8 ile değişenler

- Ajan modu kullanıcı tarafından seçilir; AgentPlan yalnız CHAT, UNSUPPORTED veya dört izinli araçtan birinin TASK taslağını kabul eder. ChatModel.proposeAgent yerel tek motor kuyruğunda çalışır, kullanıcı profili ve geçmişini araç seçiciye taşımaz. Model çıktısının kendisi hiçbir izin veya eylem yetkisi vermez. TaskSheet başlık, zaman, süre ve kullanıcının açık onayı üzerinden işlem yapar. Asla modelin bir dış işlemi tamamladığını söyleme.
- İsteğe bağlı gerçek Qwen ajan testi dört kurgu istekte araç ve zaman alanını ölçer; sonuç yoksa başarılı diye kaydetme.

## 0.9 ile değişenler

- ModelGate ön plan ve rutin motorlarını aynı süreçte seri tutar. Her native motor kapandığında sahibinin kilidini bırak; UI geri geldiğinde seçili model yeniden açılır. Akıllı Uyku arka planda yeni üretim başlatmaz; açık yanıt bitince en çok iki dakika hazır bekler, düşük pil/güç tasarrufu veya bellek baskısında daha erken kapanır.
- Yerel rutin yalnız kullanıcının açıkça aldığı tek günlük metin görevidir. WorkManager şarj/boşta/pil koşulları, en çok 1,5 GB GGUF, CPU 2 thread, 2.048 bağlam ve 128 token / 90 saniye üretim sınırı korunur. Native model açılışı bloklayabilir; telefon ölçümü olmadan süre veya hız garanti etme. Model çıktısından eylem çıkarma, özel bildirim ve yerel sonuç; dış hizmete veri gönderme.
