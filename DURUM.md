# Kıvrım • devir notu

## Başlangıç sürümü 0.1.0-dev

- [x] Kotlin ve Jetpack Compose, koyu nane yeşili arayüz, model paneli ve kısa etkileşim animasyonları.
- [x] Tek dosyalı GGUF seçimi, CPU üzerinde llama.cpp JNI bağlantısı, akış, iptal ve ortak token önbelleği için kod.
- [x] Kod istemi, dil etiketi, kopyalama, ilk token ve üretim hızı gösterimi.
- [x] GitHub Actions derleme tanımı, Türkçe test verisi ve hız karşılaştırma aracı.
- [ ] Cihazda ilk model, Kotlin ve Python kod örneği, çevrimdışı takip mesajı ve durdurma.
- [ ] Galaxy S25 Ultra ve PocketPal ölçümleri.

## Doğrulama

Yerel Linux ortamında 8.192 önbellek geçişi ve iki sentetik karşılaştırma testi geçti. TR-30 veri setinde 30 kimlik ve saat beklentileri denetlendi. Bu kontroller dil modeli çalıştırmaz. Android derlemesini ve Kotlin testlerini [Actions](https://github.com/alideniztartma/kivrim/actions/workflows/android.yml) üzerinden aynı kaynak sürümü için kontrol et.

## Sıradaki iş

1. Başarılı derlemenin APK’sını ARM64 cihazda aç. [Kurulum kontrol listesini](docs/KURULUM.md) uygula. Model dosyası dağıtılmıyor.
2. Doğrulanmış cihaz, model, dosya özeti, denenen komutlar ve hız ölçümlerini kaydet. Sohbet içeriği veya kişisel dosya yükleme.
3. Uzun konuşmanın kaydırmasını ve düşük bellek davranışını incele. Ardından [yol haritasına](docs/PLAN.md) geç.
