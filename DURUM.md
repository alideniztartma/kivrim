# Kıvrım • devir notu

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
