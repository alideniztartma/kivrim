# Derleme ve ilk deneme

## Geliştirme ortamı

JDK 17, Gradle 8.11.1, Android SDK 35, Build Tools 35.0.0, NDK 28.1.13356709 ve CMake 3.22.1 kullan. Paket kimliği `me.alideniz.kivrim`. Minimum Android API 28, hedef ABI arm64-v8a. Gradle Wrapper henüz depoda yok. Android Studio'da bu Gradle dağıtımını seç veya aynı sürümün komut satırını kullan.

```sh
sdkmanager "platforms;android-35" "build-tools;35.0.0" "ndk;28.1.13356709" "cmake;3.22.1"
gradle --no-daemon testDebugUnitTest assembleDebug
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

SDK yolunu ANDROID_HOME veya yerel local.properties ile sağla. İlk derleme Gradle bağımlılıklarını ve CMake üzerinden sabitlenmiş llama.cpp kaynağını indirir. Uygulamanın çalışması için sunucu gerekmez. Yerel motor kaynağı için CMake argümanlarına `-DFETCHCONTENT_SOURCE_DIR_LLAMA_SRC=/absolute/path/to/llama.cpp` eklenebilir. Kaynak sürümünü CMakeLists.txt ile eşleştir.

GitHub Actions'ta başarılı çalışmanın **kivrim-arm64-debug** arşivini aç. APK test imzası kullanır. 0.1.0 ve 0.2.0 deneme APK’larında test sertifikaları farklıdır. Eski APK kuruluysa kaynak dosyanın uygulama dışında durduğunu kontrol ettikten sonra eski uygulamayı kaldırıp yeni sürümü kur. Güncelleme uyuşmazlığında kaldırma uygulama verilerini siler, orijinal GGUF dosyanı koru.

## Fiziksel cihaz kontrolü

- [ ] Modeli önceden telefona al. Uçak modunda ilk açılışta izin isteyen gereksiz ekran olmamalı.
- [ ] Yanlış dosya, yarım GGUF, yetersiz alan ve desteklenmeyen şablon hatasını kontrol et.
- [ ] Türkçe karakterler ve emojiler bölünmeden görünmeli. Arka arkaya iki soru ve bir takip sorusu gönder.
- [ ] Üretimi durdurup hemen yeni istek gönder. Eski yanıt yeni mesaja karışmamalı.
- [ ] Kod modunda girintiyi ve kopyalanan içeriği karşılaştır. Yatay kaydırma ve klavye ile uzun satırları incele.
- [ ] Ekranı döndür, uygulamayı arka plana al ve aç. İşletim sistemi süreci kapatırsa yeni sohbet başlaması beklenir.
- [ ] Model seçimini değiştir, uygulamayı yeniden aç ve kopyayı sil. Kaynak dosya korunmalı.
- [ ] Uçak modunda yalnız yerel sohbet ve içe aktarmayı dene. İndirmeler için INTERNET ve dataSync izinleri kullanılır.
- [ ] Bildirim izni kabul ve ret durumlarında indirme başlat. Uygulamadan çık, ekranı kilitle, geri dön ve ilerlemeyi denetle. Zorla durdurmayı ayrı kaydet.
- [ ] İnternet bağlantısını kes ve geri getir. Uyumlu depoda aktarımın kaldığı yerden sürdüğünü kontrol et. İptal edilen dosya kitaplığa eklenmemeli.
- [ ] İki farklı model indir ve birini seç. Diğerinde Kullan seçeneğine basınca önceki konuşma korunmalı. Yalnız bir motor çalışmalı.
- [ ] Düşünme destekli modelde üç modu dene. Kod örneği içindeki etiketlerin korunmasını ve yarım yanıtın sonraki isteğe eklenmemesini denetle.
- [ ] Sol menüyü sürükle, kapat, karşılama ekranında ilk mesajı gönder. Arka plansız şerit ve başlık sola yerleşmeli.

## Canlı testler

Standart birim testleri ağ kullanmaz. GitHub Actions'ta APK paketlendikten sonra herkese açık bir depoda arama, dosya listeleme ve ilk dört bayt denetimi yapılır. Elle başlatılan iş akışı veya commit mesajındaki `[resume-test]` ek denetimleri açar. Bu adımlar harici servise bağlıdır. Başarılı derleme tek başına bunların geçtiğini göstermez.

- `KIVRIM_HUB_OK` arama, liste ve GGUF başlığı doğrulandı.
- `KIVRIM_RESUME_OK` küçük bir GGUF aktarımı kesildi, kaydedilen bayttan sürdü ve yayıncının SHA-256 değeri eşleşti.
- `KIVRIM_JNI_OK` Linux üzerinde aynı JNI köprüsü ile model yüklendi, şablon hazırlandı, çıktı üretildi ve bağlam kapatıldı. Yanıtın kalitesi veya Android cihaz hızı ölçülmez.

İndirme deneyi geçici dosyayı siler. Model ağırlıkları depoya ve APK’ya konmaz.
