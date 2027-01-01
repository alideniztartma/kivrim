# Derleme ve ilk deneme

## Geliştirme ortamı

Python 3, JDK 17, Gradle 8.11.1, Android SDK 35, Build Tools 35.0.0, NDK 28.1.13356709 ve CMake 3.22.1 kullan. Paket kimliği `me.alideniz.kivrim`. Minimum Android API 28, hedef ABI arm64-v8a. Gradle Wrapper henüz depoda yok. Android Studio'da bu Gradle dağıtımını seç veya aynı sürümün komut satırını kullan.

```sh
sdkmanager "platforms;android-35" "build-tools;35.0.0" "ndk;28.1.13356709" "cmake;3.22.1"
gradle --no-daemon testDebugUnitTest assembleDebug
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

SDK yolunu ANDROID_HOME veya yerel local.properties ile sağla. İlk derleme Gradle bağımlılıklarını ve CMake üzerinden sabitlenmiş llama.cpp kaynağını indirir. Uygulamanın çalışması için sunucu gerekmez. Yerel motor kaynağı için CMake argümanlarına `-DFETCHCONTENT_SOURCE_DIR_LLAMA_SRC=/absolute/path/to/llama.cpp` eklenebilir. Kaynak sürümünü CMakeLists.txt ile eşleştir.

## Test sürümünü imzalama

Geliştirme komutları kişisel debug anahtarını kullanır. Yukarıdaki adb komutunu ayrı bir test cihazında veya aynı debug imzası üzerinde çalıştır. 0.4.1 ile başlayan test serisinin imzası farklıdır.

GitHub Actions yalnızca **kivrim-arm64-unsigned** arşivinde imzasız release APK üretir. Kaynak commit ve arşiv SHA-256 özetini doğrula. İmzalama proje sahibinin özel ortamında yapılır. İmza dosyası, parolası ve imzalı paket depoya veya Actions ortamına yüklenmez. Sadece bu test serisi için ayrılan PKCS12 dosyasını kullan. Bu anahtar mağaza dağıtımı için ayrılmamıştır.

JDK 17 ile Android Gradle Plugin sürümüne uygun Google Maven `com.android.tools.build:apksig:8.9.2` kullan. CI mesajında `[sign-tool]` olduğunda kütüphane iki gün süreyle ayrı bir arşiv olarak hazırlanır. Bu sürümde kullanılan JAR'ın SHA-256 özeti `c070ed1394629d74641aa0906f60b2ffa1ee77e6366a1f93437f59717b1aeb89`. Parolayı komut satırına yazma. Konsol istemini kullan.

```sh
java --class-path /private/apksig.jar tools/Sign.java /private/test.p12 app-release-unsigned.apk /private/kivrim.apk
apksigner verify --verbose --print-certs /private/kivrim.apk
```

Android paket adını, aynı imza sertifikasını ve artan versionCode değerini kontrol et. 0.4.1 → 0.5.0 için 6 → 7 olmalı. 0.4.0-dev farklı anahtarla imzalandığı için doğrudan geçiş yok. Uygulamayı kaldırmak içindeki verileri siler. Bu sürümde yedek desteği yoktu. Önemli metinleri ve GGUF dosyalarını önce başka yere kopyala.

## Fiziksel cihaz kontrolü

- [ ] Modeli önceden telefona al. Uçak modunda ilk açılışta izin isteyen gereksiz ekran olmamalı.
- [ ] Yanlış dosya, yarım GGUF ve yetersiz alan hatalarını kontrol et. Şablonsuz bir sohbet modelinde uygun biçime geçişi dene.
- [ ] Türkçe karakterler ve emojiler bölünmeden görünmeli. Arka arkaya iki soru ve bir takip sorusu gönder.
- [ ] Üretimi durdurup hemen yeni istek gönder. Eski yanıt yeni mesaja karışmamalı.
- [ ] Kod modunda girintiyi ve kopyalanan içeriği karşılaştır. Yatay kaydırma ve klavye ile uzun satırları incele.
- [ ] Ekranı döndür, uygulamayı arka plana al ve aç. İşletim sistemi süreci kapatırsa yeni sohbet açılmalı ve önceki kayıtlar sol menüde kalmalı.
- [ ] Model seçimini değiştir, uygulamayı yeniden aç ve kopyayı sil. Kaynak dosya korunmalı.
- [ ] Uçak modunda yalnız yerel sohbet ve içe aktarmayı dene. İndirmeler için INTERNET ve dataSync izinleri kullanılır.
- [ ] Bildirim izni kabul ve ret durumlarında indirme başlat. Uygulamadan çık, ekranı kilitle, geri dön ve ilerlemeyi denetle. Zorla durdurmayı ayrı kaydet.
- [ ] İnternet bağlantısını kes ve geri getir. Uyumlu depoda aktarımın kaldığı yerden sürdüğünü kontrol et. İptal edilen dosya kitaplığa eklenmemeli.
- [ ] İki farklı model indir ve birini seç. Diğerinde Kullan seçeneğine basınca önceki konuşma korunmalı. Yalnız bir motor çalışmalı.
- [ ] Düşünme destekli modelde beş modu dene. Kod örneği içindeki etiketlerin korunmasını ve yarım yanıtın sonraki isteğe eklenmemesini denetle.
- [ ] Sol menüyü sürükle, kapat, karşılama ekranında ilk mesajı gönder. Arka plansız şerit ve başlık sola yerleşmeli.

- [ ] Gemma 4 E2B Q5_K_M ile Otomatik seçimi dene. Birkaç Türkçe mesaj gönder. Şablonu elle Gemma 4 yapıp modeli yeniden yükle. Ayar korunmalı ve diğer modele uygulanmamalı.
- [ ] İkinci soruyu değiştir, yeni konuşmada sonraki mesajların taşınmadığını ve özgün kaydın korunduğunu denetle. Yanıtı yenile, uygulamayı kapatıp aç. Bir kaydı silince diğerleri kalmalı.
- [ ] Geçici sohbeti kapatıp aç. Sorular, düşünme metinleri ve yarım yanıtlar geçmişte görünmemeli. Normal sohbetin durdurulan sorusu yanıt olmadan saklanmalı.

- [ ] Geçici sohbeti sağ üstten aç. Taslak yaz. Kapatmayı iptal edince taslak kalmalı. Kapatmayı onayladıktan sonra normal sohbete taşınmamalı.
- [ ] Performans panelinden 2.048 ve 4.096 tokenı sırayla dene. Yeniden yüklemede sohbet ve CPU ayarı korunmalı. GPU seçeneğini hem Adreno cihazında hem sürücüye erişilemeyen bir cihazda kontrol et.
- [ ] Uzun yanıt akışı sırasında yukarı kaydırıp oku. Son mesaja dönüş okunu ve 1,3 kat yazı boyutunda karşılama animasyonunu denetle.

- [ ] 0.4.1 ile kayıt oluştur. JSON dosyasını dışa aktar. 0.5 APK’sını kaldırmadan yükle. Kayıtlı model, sohbet ve ayarlar kalsın. Aynı yedek ikinci kez içe aktarıldığında yeni kayıt oluşmasın.
- [ ] İki modelde farklı sistem talimatları ve düzeyler seç. Uygulamayı ve modelleri yeniden aç. Boş sistem talimatı ve varsayılanı geri getirmeyi ayrı dene.
- [ ] Görevlerde hatalı model çıktısını, elle düzeltmeyi, çift dokunuşu, vazgeçmeyi ve izin reddini dene. Öneriyle onay arasında takvime başka bir etkinlik ekle. Çakışma gösterilmeli.
- [ ] Alarm ve sayaç isteklerini uyumlu uygulama varken ve yokken dene. Hatırlatmayı planla, iptal et ve ayrı bir hatırlatmanın ekran kilidinde ulaşmasını kontrol et.

- [ ] 0.7'de model yüklü değilken “yarın sabah 7'ye alarm kur” yaz; saati/tarihi kontrol et, iptal et, tekrar dene ve Samsung Saat'te oluşan alarmı doğrula. “Alarm kur” saati seçtirmeli; “alarm nasıl kurulur?” araç çalıştırmamalı. 5 dakika sayacı ve uçak modu ayrı kontrol edilmeli.

- [ ] 0.8'de Ajan modunu bir gerçek yerel modelle aç. Alarm, sayaç, takvim ve hatırlatma için sırayla birer istek ver; her taslağı kontrol et. Bir sohbet sorusu, desteklenmeyen mesaj gönderme isteği ve iptali dene. Model çıktısı hatalıysa hiçbir araç çalışmamalı. Telefonun Saat/Takvim uygulamasında gerçek sonucu ayrıca kontrol et.

- [ ] 0.9'da bir modelle uygulamayı kapatmadan arka plana al ve 30 saniye sonra aç: yeniden yükleme olmadan sohbet sürmeli. 2 dakikayı aşınca önceki model otomatik yüklenmeli, sohbet korunmalı. Güç tasarrufu, düşük pil ve bellek baskısında erken kapatma; model üretirken arka plana geçiş ve döndürme ayrı denenmeli.
- [ ] Akıllı Uyku'da küçük GGUF ile bir günlük rutin seç; planlama, izin reddi, iptal, şarjdan çıkarma, ekranı açıp ön plana dönme ve bildirime dokunarak sonuç panelini açma akışını fiziksel telefonda doğrula. Rutin asla ikinci bir motoru eşzamanlı çalıştırmamalı.

## Arayüz kontrolü

TemporaryTest, Robolectric ile Android 14 üzerinde uygulamayı açar. Geçici sohbet düğmesinin sağ üstte olmasını ve taslak davranışını denetler. Görev formu ve Android aktarım istekleri de test edilir. ProfileSheetTest sistem talimatını ve düzeyi değiştirip kaydeder. Yalnızca boş test ekranlarının çıktıları app/build/ui-checks içinde tutulur. İlk çalışmada Android test ortamının bağımlılıkları indirilir.

## Canlı testler

Standart testler model indirmez. Commit mesajındaki `[agent-test]` isteğe bağlı Linux JNI ve Qwen2.5 1.5B Q4_K_M ajan kabul testini başlatır; dört sentetik istek için `KIVRIM_AGENT_RESULT` ve başarılıysa `KIVRIM_AGENT_OK` kaydı verir. Sonuç gerçek modelin yalnız bu istemlerdeki davranışıdır, telefon doğrulaması değildir. GitHub Actions'ta APK paketlendikten sonra herkese açık bir depoda arama, dosya listeleme ve ilk dört bayt denetimi yapılır. Elle başlatılan iş akışı veya commit mesajındaki `[resume-test]` ek denetimleri açar. Bu adımlar harici servise bağlıdır. Başarılı derleme tek başına bunların geçtiğini göstermez.

- `KIVRIM_HUB_OK` arama, liste ve GGUF başlığı doğrulandı.
- `KIVRIM_RESUME_OK` küçük bir GGUF aktarımı kesildi, kaydedilen bayttan sürdü ve yayıncının SHA-256 değeri eşleşti.
- `KIVRIM_JNI_OK` Linux üzerinde aynı JNI köprüsü ile model yüklendi, şablon hazırlandı, çıktı üretildi ve bağlam kapatıldı. Yanıtın kalitesi veya Android cihaz hızı ölçülmez.

Aynı commit mesajına `[resume-test]` ile birlikte `[gemma-test]` eklemek 3,62 GB ek indirme başlatır. Bu yalnızca test çalışmasında gerçekleşir. `KIVRIM_GEMMA_FILE` tam dosya ve yayıncı özeti kontrolünü, `KIVRIM_GEMMA_OK` ise Gemma 4 E2B Turkish Legal QA v4 Q5_K_M ile ilk üretim, takip isteğinin hazırlanması ve elle seçilen Gemma 4 düşünme başlangıcını doğrular. `KIVRIM_PROFILE_OK` varsayılan talimatın girdi uzunluğunu değiştirdiğini, düşünme kapanışının motora verildiğini ve sonraki tokenın okunabildiğini doğrular. Yanıt içeriği loglanmaz.

İndirme deneyi geçici dosyayı siler. Model ağırlıkları depoya ve APK’ya konmaz.

## Galaxy S25 Ultra denemesi

`.github/workflows/snapdragon.yml` sabitlenmiş Qualcomm Android imajında NDK 29 ile `kivrim` ve `htp-v79` hedeflerini derler. İmaj sürümü llama.cpp içindeki toolchain.json ile eşleşir. Olağan çalıştırmada aynı iş akışındaki yeni çıktılar kullanılır. Önceki motoru yeniden kullanan tek seferlik CI kısayolu hem Git ağaç kimliğini hem arşiv özetini denetler. Eski derleme çıktıları silinirse kısayolu kullanma.

`snapdragon-v79` arşivindeki `arm64-v8a` klasörünü `app/native/` altına çıkar. `gradle -PkivrimHtp=true --no-daemon testDebugUnitTest assembleRelease` çalıştır. Bu paketin alt sınırı API 34. HTP dosyasının uygulamanın yerel kitaplık dizininde bulunabilmesi için paketleme sırasında dosyaları açtır. Normal ARM64 derlemesi NDK 28 ve API 28 kullanır. İmza anahtarı ve parolayı yerelde tut.

Gerçek cihaz denemesinde bir model aç ve menüden Performans'ı seç. GPU ve NPU seçeneklerini açıp En hızlı ayarı bul'a dokun. Sonuçta etkin düzeni ve tamamlanan satırları kontrol et. Bazı sürücüler hata vermeden CPU üzerinde işlem yapabilir. Bir düzenin seçilmesi donanım kullanımını tek başına kanıtlamaz. Android sistem izlemesi ile yükü incele. İptal, yetersiz RAM ve model değişimi sonrası temiz bağlamı kontrol et. Yeni yüklemede iki deneysel seçeneğin de kapandığını doğrula.
