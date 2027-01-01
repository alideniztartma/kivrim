# Çalışma akışı ve karar kaydı

## Neden önce GGUF?

İlk planda LiteRT-LM önce geliyordu. Kullanıcının PocketPal ile hız karşılaştırması ve kendi modellerini çalıştırma isteği nedeniyle aynı GGUF dosyasını kullanabilen llama.cpp ilk sıraya geçti. LiteRT-LM sonraki bir Engine uygulaması olabilir. GGUF ve .litertlm dosyaları birbirinin yerine yüklenmez.

## Veri yolu

1. MainActivity ve Compose bileşenleri ChatModel durumunu izler. Sohbet devam ederken model değişimi kilitlenir.
2. Android dosya seçicisiyle gelen URI, uygulamanın noBackupFilesDir alanına geçici olarak kopyalanır. Dosya imzası ve boyut kontrolü yapılır. Yerel motor açılırsa dosya yeniden adlandırılır. Model kütüphanesinde birden fazla dosya tutulur. Bellekte tek motor çalışır. Başlık kontrolü dosyanın güvenilirliğini kanıtlamaz.
3. Conversation.kt en fazla altı tamamlanmış soru ve yanıt çiftini seçer. Yarım kalan yanıt sonraki isteme eklenmez. Kod modu sadece ilgili isteğe kod biçimi talimatı ekler.
4. Engine.kt tek görev kuyruğunda JNI'yi çağırır. C++ önce modelin gömülü sohbet şablonunu uygular. Bağlam taşarsa en eski çiftleri çıkartır. Tek istek de sığmazsa kısa istek ister.
5. Önceki token dizisinin ortak başlangıcı korunur. Sonraki kısım kırpılamıyorsa bellek sıfırlanır. İptal, girişte en fazla bir parti ve çıkışta bir token sonrasında kontrol edilir. Model açılışındaki tek yerel çağrı kesilemez.
6. Kotlin, parçalanmış UTF-8 metni biriktirir. Ara güncellemeler yaklaşık 40 ms aralıklıdır. Son çıktı beklemeden gönderilir. Kod blokları yatay kaydırılabilir.

## Bilinen sınırlar

- Varsayılan ayarlar CPU, dört iş parçacığı, 4.096 token bağlam, 256 giriş partisi, en çok 2.560 çıkış tokenı. İlk yanıtta açgözlü seçim, yeniden oluşturmada yeni bir rastgele tohum, top-k 40, top-p 0,92 ve sıcaklık 0,7 kullanılır. Varsayılanlar ölçümden sonra değişebilir.
- Her modelin sohbet şablonu, düşünme etiketi ve özel token davranışı aynı değildir. Büyük modeller bellek baskısı yaratabilir. NPU desteği yok.
- Tüm yanıtı yeniden biçimlendirme uzun kodda maliyet oluşturabilir. Profil çıkarmadan karmaşık önbellek ekleme.
- Yeni sohbet düğmesi modelin bağlamını ve önceki giriş dizisini sıfırlar. Bu işlem fiziksel belleğin her kopyasını silme garantisi vermez.

## Model kütüphanesi

ModelStore, gelişigüzel dış dosya yolları kullanmaz. Uzak kimlik repo, kesin revizyon ve dosya yolundan hesaplanır. Yerel içe aktarmaya yeni bir UUID atanır. Önce geçici dosyaya yazılır, boyut ve GGUF başlığı denetlenir. Yayıncı sağladıysa SHA-256 kontrol edilir. Aynı dizinde yeniden adlandırılan .gguf dosyaları listelenir. Kullanıcının seçtiği son model yeniden açılışa kadar saklanır. Motor yüklenemezse önceki etkin modeli tekrar açma denenir.

İlk sürümden kalan current.gguf ve model.txt aynı uygulama veri alanı varsa taşınır. Kaldırılmış uygulamanın verileri geri getirilemez. Ayrı bir test imzası bu geçişi etkileyebilir.

## Aktarım ömrü

- Kullanıcı Hugging Face üzerinde arama başlatır, depo ve dosyayı seçer. Oturum içeriği istek gövdesine eklenmez. Model önerileri yerel bir listedir.
- İndirmeyi AndroidX WorkManager üstlenir. Her uzak model revizyonu için tek görev tutulur. Ağ koşulu sağlandığında dataSync türüyle ön planda çalışan görev bildirim oluşturur. Bir seferde bir aktarım diske yazar. Sohbet, farklı bir iş parçacığında çalışır.
- Bir kesintiden sonra kalan dosyanın SHA-256 özeti mevcut parçayla yeniden hesaplanır. HTTP 206 aralığı doğru yerde başlamalıdır. Sunucu tüm dosyayı gönderirse kopya yenilenir. Kullanıcı iptalinde WorkManager görevi sonlandırır. Uygulama gözlemcisi iptal edilmiş parçaları temizler.
- Android sistem kota ve izinlerini dikkate al. Uygulamanın zorla durdurulması veya ağ koşulunun değişmesi aktarımı etkileyebilir. Bildirim izni model dosyasını kullanmak için gerekli değildir.

## Yanıt biçimi

Motor şablonun eklediği açılış etiketini ve özel token olarak gönderilen düşünme sınırlarını tanır. Thinking.kt parçalı gelen etiketleri ayırır. Markdown kod örnekleri korunur. Kapanmamış düşünme bölümleri veya iptal edilen yanıtlar sonraki bağlama girmez. Hızlı ve Düşün komutları modelin desteklediği ölçüde etkili olur.


## Şablon seçimi ve kayıtlar

- `chat_format.h` model açılışında sabitlenmiş llama.cpp sürümünün Jinja yorumlayıcısı ile şablonu derler. Her isteğin değişkenleri ayrı tutulur. Metin girdisi, rol, BOS, EOS, üretim ve varsa düşünme ayarı verilir. Modelden gelen şablonun içeriğini veya hata metnini kayıtlara yazma.
- Otomatik modda önce gömülü şablon denenir. Gemma 4 için metin biçimi özel olarak ele alınır. Diğer durumlarda llama.cpp yerleşik şablonları, özel tokenlar ve mimari bilgisi değerlendirilir. Son seçenek düz metindir. Elle seçim gömülü şablonu atlar. Aynı BOS iki kez eklenmez.
- `History.kt` her sohbeti `noBackupFilesDir/chats` altında ayrı tutar. İlk satır liste bilgileri, ikinci satır soru ve tamamlanan cevap dizisidir. Dosya aynı dizinde geçici ada yazılıp atomik olarak taşınır. Uygulama düzeyinde ek şifreleme yoktur. Liste okunurken mesajlar yüklenmez.
- Soru başında ve üretim bitince birer kayıt yapılır. Geçici sohbette dosya kimliği verilmez. Normal konuşmada düzenleme ve yeniden üretim yeni kimlik alır. Önceki sorular korunur. Düzenlenen tur ve sonraki turlar yeni bağlama taşınmaz. Cihazda açık model değişse bile kayıtlar kullanılabilir.

## 0.4 motor ayarları

- Performance.kt CPU iş parçacığı sayısını ve bağlam sınırını doğrular. 2.048 bağlamda giriş partisi 128, diğerlerinde 256 olur. En eski çiftler atıldıktan sonra bile çıkış için 512 token kalmıyorsa istek reddedilir. Çıkış 2.560 token ve kalan bağlamla sınırlıdır.
- OpenCL kullanımı isteğe bağlıdır. Android NDK derlemesi Khronos başlıklarını kullanır. Python betiği ggml kaynaklarının çağırdığı işlevler için türleri denetlenen bir yükleyici üretir. libOpenCL.so zorunlu bağlantı değildir. Kullanıcı GPU istediğinde cihazın uygulamaya açtığı sürücü aranır. Aygıt seçimi ve bellek ayırma başarısızsa CPU ile yükleme denenir. Sürücünün süreci sonlandırdığı durumlarda uygulama içi kurtarma garantisi yoktur.
- CPU seçiliyse aygıt listesi boş bırakılır. GPU seçimi yeni yüklemede sıfırlanır. Daha önce etkinleştirilmiş bir GPU kullanılarak uygulamanın her açılışta tekrar çökmesini önlemek amaçlanır. Bir yanıt sonundaki PSS değeri uygulama sürecinin anlık ölçümüdür. En yüksek bellek tüketimini veya yalnızca model ağırlıklarını göstermez.

## 0.4.1 ve 0.5

- History yedeği, sürüm alanı kivrim=1 olan bir JSON nesnesidir. Uygulama dosya seçicisini kullanır. Tüm kayıtları ve kimlikleri yazmadan önce doğrular, mevcut kimlikleri atlar. Yazma hatasında yeni eklenen dosyaları geri almayı dener. Sınır 8 MiB ve 2.000 sohbettir.
- ModelProfile, SharedPreferences içinde etkin modelin kimliğine göre saklanır. Talimat değişirse model ağırlıklarını yeniden yüklemeden bağlam temizlenir. Şablon sistem rolünü düşürürse talimat kalan ilk kullanıcı mesajıyla birleştirilir. Eski ON değeri MEDIUM olarak okunur.
- Düzey ayarı destekleyen Jinja şablonlarında enable_thinking ve reasoning_effort üzerinden iletilir. ChatML uyumluluk komutlarını yalnız gerekli yollarda ekle. Otomatik mod kararı şablona bırakır. Düşük, Orta ve Yüksek sınırları 128, 512 ve 1.536 tokendır. Çıkış sınırından 256 token düşülerek hedef daraltılır. Açık düşünme bloğunda sınır gelirse motor endThought ile kapanışı bağlama da işler. Kapanış tokenları toplam bütçeden düşer. Etiketsiz metinden gizli bir düşünme süresi çıkarılamaz.
- Görev taslağı ayrı bir istekle üretilir. Sohbet geçmişini almaz. En çok 320 token kullanır. Ayrıştırıcı yalnızca izin verilen dört tür ve beş alanı kabul eder. Model çıktısında URI, paket adı veya yürütülecek kod alınmaz. Saat ve tarih telefonun yerel zaman dilimindedir. Belirsiz veya atlanmış yerel saatler reddedilir.
- PhoneTools, takvim okuma izni verilmişse yalnızca zaman aralığı, uygunluk ve etkinlik durumunu sorgular. Model bu verileri almaz. Takvime yazma yetkisi yoktur. ACTION_INSERT ile kullanıcıya düzenleme ekranı açılır. Saat istekleri onayla sistem uygulamasına aktarılır. WorkManager bildirimleri çevrimdışı çalışır ve gecikebilir. Onaylanan hatırlatmanın başlığı iş verisinde saklanır. Sohbeti silmek planlanan işi iptal etmez.

## 0.6 deneysel motoru

- `Performance` yalnız iş parçacığı ve bağlamı saklar. NPU ve GPU seçimi oturuma aittir. Yeni JNI imzasında son iki alan GPU ve NPU istekleridir. `GgufEngine` gerçek açılış sonucunu iki ayrı bayrakla okur.
- Hexagon ve OpenCL kayıtları ilk istekten önce yapılmaz. İki aygıt birlikte seçildiğinde katmanlar eşit oranla dağıtılır. HTP ve OpenCL sürücülerini yükleme sırasında hata dönerse tek hızlandırıcı, ardından CPU denenir. İşlem sonlandıran yerel sürücü hataları Kotlin tarafından yakalanamaz.
- `SpeedTrial.kt` seçili düzenleri tek JNI kuyruğunda dener. İstenen aygıt açılmazsa yanlış adla sonuç kaydetmez. Ham çıktı ve istemler geçmişe yazılmaz. Test bittiğinde veya iptal edildiğinde model yeniden açılır. Karşılaştırma profilleme değildir.
