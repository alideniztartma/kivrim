# Kıvrım

Android telefonunda kendi GGUF modelinle Türkçe sohbet et ve kod yazdır. Kıvrım’ın ilk geliştirme sürümü ARM64 cihazları hedefler. Uygulamada internet izni, hesap veya model indirme servisi yok. Model ağırlıkları APK’ya dahil değildir.

[Android derlemeleri](https://github.com/alideniztartma/kivrim/actions/workflows/android.yml) · [Kurulum](docs/KURULUM.md) · [Geliştirme durumu](DURUM.md) · [Ajanlar için başlangıç](AGENTS.md)

## İlk kullanım

1. Güvendiğin bir kaynaktan cihazına uygun, sohbet şablonlu tek parça bir **GGUF Instruct** modeli edin. İlk deneme için küçük bir Q4 modeli seç. Her mimari ve şablon henüz doğrulanmadı.
2. **GGUF modeli seç** ile dosyayı aç. Uygulama dosyayı kendi alanına kopyalar. Model boyutu kadar ek boş alan gerekir. Son modeli sonraki açılışta yükler.
3. Kısa bir soru gönder. Yanıt gelirken durdurabilir ve yeni bir soru sorabilirsin. Üstteki + düğmesi mevcut sohbeti temizler.
4. Kod için **</>** simgesine dokun. Örneğin “Kotlin ile sayıları sıralayan bir fonksiyon ve iki test yaz.” Modelin üç ters tırnakla ayırdığı kodu yatay kaydırabilir ve kopyalayabilirsin. Kıvrım kodu çalıştırmaz.
5. Model bölümünden uygulamadaki kopyayı silebilirsin. Kaynak dosya değişmez. Seçtiğin yeni dosya doğrulanırken mevcut sohbet kapanır.

## Kapsam

İlk sürüm konuşmayı bellekte tutar. Geçmiş, ajan araçları, takvim, mikrofon, kalıcı kişisel hafıza ve otomasyonlar henüz eklenmedi. Uygulama içindeki kod ve sohbet aynı yerel modeli kullanır. Üretim hızı ile kod kalitesi modele ve cihaza bağlıdır.

Hedef cihaz Galaxy S25 Ultra. [PocketPal karşılaştırma protokolü](docs/PERFORMANS.md) ölçüm koşullarını tanımlar. Yayınlanmış cihaz sonucu yok.

## Kaynaklar

- [Mimari ve kararlar](docs/MIMARI.md)
- [Arayüz ve hareket](docs/TASARIM.md)
- [Yol haritası](docs/PLAN.md)
- [llama.cpp](https://github.com/ggml-org/llama.cpp) motoru ilk derlemede alınır. [Motorun MIT lisansı](https://github.com/ggml-org/llama.cpp/blob/7d9b57b782f3a37bbbae382aa725c459ff0b5705/LICENSE) geçerlidir. Model lisansı her dosya için ayrıca değerlendirilmelidir.
