# Kıvrım • devir notu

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
