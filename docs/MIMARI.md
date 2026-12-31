# Çalışma akışı ve karar kaydı

## Neden önce GGUF?

İlk planda LiteRT-LM önce geliyordu. Kullanıcının PocketPal ile hız karşılaştırması ve kendi modellerini çalıştırma isteği nedeniyle aynı GGUF dosyasını kullanabilen llama.cpp ilk sıraya geçti. LiteRT-LM sonraki bir Engine uygulaması olabilir. GGUF ve .litertlm dosyaları birbirinin yerine yüklenmez.

## Veri yolu

1. MainActivity ve Compose bileşenleri ChatModel durumunu izler. Sohbet devam ederken model değişimi kilitlenir.
2. Android dosya seçicisiyle gelen URI, uygulamanın noBackupFilesDir alanına geçici olarak kopyalanır. Dosya imzası ve boyut kontrolü yapılır. Yerel motor açılırsa dosya yeniden adlandırılır. Tek model tutulur. Başlık kontrolü dosyanın güvenilirliğini kanıtlamaz.
3. Conversation.kt en fazla altı tamamlanmış soru ve yanıt çiftini seçer. Yarım kalan yanıt sonraki isteme eklenmez. Kod modu sadece ilgili isteğe kod biçimi talimatı ekler.
4. Engine.kt tek görev kuyruğunda JNI'yi çağırır. C++ önce modelin gömülü sohbet şablonunu uygular. Bağlam taşarsa en eski çiftleri çıkartır. Tek istek de sığmazsa kısa istek ister.
5. Önceki token dizisinin ortak başlangıcı korunur. Sonraki kısım kırpılamıyorsa bellek sıfırlanır. İptal, girişte en fazla bir parti ve çıkışta bir token sonrasında kontrol edilir. Model açılışındaki tek yerel çağrı kesilemez.
6. Kotlin, parçalanmış UTF-8 metni biriktirir. Ara güncellemeler yaklaşık 40 ms aralıklıdır. Son çıktı beklemeden gönderilir. Kod blokları yatay kaydırılabilir.

## Bilinen sınırlar

- CPU, dört iş parçacığı, 4.096 token bağlam, 256 giriş partisi, en çok 1.536 çıkış tokenı. Açgözlü seçim kullanılır. Varsayılanlar ölçümden sonra değişebilir.
- Her modelin sohbet şablonu, düşünme etiketi ve özel token davranışı aynı değildir. Büyük modeller bellek baskısı yaratabilir. GPU ve NPU yolları eklenmedi.
- Tüm yanıtı yeniden biçimlendirme uzun kodda maliyet oluşturabilir. Profil çıkarmadan karmaşık önbellek ekleme.
- Kalıcı konuşma veritabanı yok. Yeni sohbet düğmesi modelin bağlamını ve önceki giriş dizisini sıfırlar. Bu işlem fiziksel belleğin her kopyasını silme garantisi vermez.
