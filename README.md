# Afet Toplanma Alanı Yönetim Sistemi

Deprem sonrası kurulan toplanma alanlarını tek ekrandan yönetmek için geliştirilmiş bir Java masaüstü uygulaması. Afetzede kaydı, kapasite takibi, en yakın alana otomatik yönlendirme, ihtiyaç stoklarının saatlik takibi, görevli vardiyaları ve kayıp yakını eşleştirmesi yapar.

> Doğuş Üniversitesi · Bilgisayar Programcılığı · Nesne Tabanlı Programlama dersi projesi
> Geliştirenler: **Ardacan Çarpıcı**, **Ali Jiyan Aydar**

![Genel durum ekranı](docs/ekran-goruntuleri/1-genel-durum.png)

## Özellikler

| Özellik | Açıklama |
|---|---|
| Afetzede kaydı | TC kimlik doğrulaması (resmi algoritma), yaş/durum tutarlılık kontrolü, öncelik puanı |
| Akıllı yönlendirme | Alan %90 dolunca kalan yerler öncelikli kişilere (yaralı, hamile, engelli, refakatsiz çocuk, yaşlı) ayrılır; diğerleri Haversine mesafesine göre en yakın uygun alana yönlendirilir. Kural elle taşımada da geçerlidir |
| Stok takibi | Gıda, sağlık ve barınma stokları kişi sayısına göre her saat azalır; kritik, tükendi ve son kullanma tarihi uyarıları. Tarihi geçen gıda dağıtımdan çekilir, gıda sevkiyatı son kullanma tarihiyle girilir |
| Görevliler | Gönüllünün dinlenmeden çalıştığı süre takibi (12 saatte uyarı, "Dinlendi" ile sıfırlanır), yaralı olan ama nöbetçi doktor/paramedik bulunmayan alan uyarısı |
| Kayıp ilanları | İlan açılınca bütün alanlar taranır; kişi sonradan kaydedilirse otomatik bildirim. TC ile eşleşme "kesin" (ilan kapanır), isimle eşleşme "olası" (aynı isimde başka biri olabileceği için ilan, görevli kimliği teyit edene kadar açık kalır). Bulunan kişi sonradan başka alana taşınırsa ilanda güncel alanı görünür |
| Saatlik simülasyon | Başlat/durdur, hız ayarı, rastgele yeni gelişler; aynı uyarı tekrar tekrar verilmez |
| Kalıcı veri | SQLite veritabanı, program kapatılıp açılınca her şey kaldığı yerden devam eder |

## Nasıl Çalıştırılır

### IntelliJ IDEA ile

1. ZIP dosyasını bir klasöre çıkarın. GitHub'dan indiriyorsanız ZIP'i sayfadaki yeşil **Code** düğmesi → **Download ZIP** ile alın.
2. IntelliJ IDEA → **File → Open** → içinde `pom.xml` bulunan proje klasörünü seçin → **Trust Project**. Bu klasörün adı teslim ZIP'inde `ToplanmaAlaniYonetimi`, GitHub'dan indirilen ZIP'te ise `-main` ile biten addır. Bir üst klasörü seçerseniz IntelliJ projeyi tanımaz.
3. Sağ altta Maven bağımlılıkları indirilir (SQLite sürücüsü ve JUnit), internet bağlantısı gerekir. İlk açılışta bir dakika sürebilir.
4. **File → Project Structure → Project → SDK** kısmında **17 veya üzeri** bir JDK seçili olmalı. Yoksa aynı menüden *Download JDK* ile indirin.
5. `src/main/java/tr/edu/dogus/toplanma/Uygulama.java` dosyasını açın, `main` metodunun yanındaki yeşil ▶ düğmesine basın.

İlk çalıştırmada proje klasöründe `toplanma.db` oluşur ve içine örnek veriler (İstanbul'dan 4 toplanma alanı, 182 afetzede, görevliler, stoklar) eklenir. **Örnek verilere sıfırdan dönmek için programı kapatıp `toplanma.db` dosyasını silmeniz yeterli.**

### Hazır jar dosyası ile (IntelliJ olmadan)

`ToplanmaAlaniYonetimi.jar` dosyası teslim ZIP'inde proje klasörünün yanında, GitHub'da ise [Releases](https://github.com/ardacarpici/Toplanma-Alani-Yonetimi/releases) bölümünde (v1.0) bulunur. Bilgisayarda Java 17+ kuruluysa dosyaya çift tıklayın veya dosyanın bulunduğu klasörde terminalde:

```
java -jar ToplanmaAlaniYonetimi.jar
```

Kodda değişiklik yaptıktan sonra jar dosyasını yenilemek için proje klasöründe `mvn package` çalıştırın. SQLite sürücüsünü de içeren çalıştırılabilir dosya `target/toplanma-alani-yonetimi-1.0-jar-with-dependencies.jar` adıyla üretilir.

### Testleri çalıştırmak

IntelliJ'de `src/test/java` klasörüne sağ tıklayın → **Run 'All Tests'**. 74 test vardır; bunların çoğu sisteme bilerek hatalı veri girip programın çökmeden doğru hatayı verdiğini kontrol eder (boş ad, negatif yaş, geçersiz TC, dolu alan, fazla stok dağıtımı, sayı yerine "NaN" yazılması, 31.02.2027 gibi takvimde olmayan tarih, tarihi geçmiş gıdanın dağıtılması, aynı isimli farklı kişi, veritabanı bağlantısının kopması vb.).

## Sunumda Gösterim Senaryosu

1. **Genel Durum**: Abbasağa Parkı %90'ın üzerinde (turuncu), Beşiktaş'ta yaralı var ama doktor yok uyarısı.
2. Üstten **Simülasyonu Başlat** → saat ilerler, sağdaki bildirim akışında kritik stok, yönlendirme, vardiya uyarıları düşer.
3. **Afetzedeler** sekmesinde Abbasağa Parkı'na normal durumda bir kişi kaydedin → en yakın alana yönlendirildiği mesajı çıkar. Aynı kişiyi tekrar kaydetmeyi deneyin → hata mesajı.
4. Kişiyi **Leyla Akın** adıyla kaydedin → hazırda bekleyen kayıp ilanı için "olası eşleşme" bildirimi düşer. **Kayıp İlanları** sekmesinde ilanı seçip *Kimlik Teyit Edildi - İlanı Kapat* ile kapatın.
5. **Stoklar** sekmesinde kritik bir stoğa *Sevkiyat Geldi* ile ekleme yapın → uyarı kalkar. Stoktan fazlasını dağıtmayı deneyin → hata mesajı.
6. Yaş alanına harf yazarak kayıt deneyin → program çökmeden uyarı verir.

## Mimari

```
tr.edu.dogus.toplanma
├── Uygulama            → main metodu, tema, başlangıç
├── model               → iş nesneleri (sınıf hiyerarşisi)
├── exception           → özel istisna sınıfları
├── util                → TC doğrulama, Türkçe karakter işlemleri, rastgele kişi üretici
├── db                  → SQLite bağlantısı, tablo başına DAO sınıfları, örnek veri
├── servis              → iş kuralları (YonetimServisi) ve saatlik simülasyon (SimulasyonServisi)
└── gui                 → Swing arayüzü (her sekme ayrı panel sınıfı)
```

Katmanlar tek yönlü bağımlıdır: `gui → servis → db → model`. Model sınıfları veritabanından ve arayüzden habersizdir.

### Nesne yönelimli tasarım

![Sınıf diyagramı](docs/sinif-diyagrami.png)

- **Kalıtım ve soyut sınıflar:** `Kisi` → `Afetzede`, `Gonullu`, `SaglikPersoneli`; `Stok` → `GidaStok`, `SaglikStok`, `BarinmaStok`. GUI tarafında da `TemelPanel` → 6 sekme paneli.
- **Çok biçimlilik:** `getRol()`, `saatlikTuketim()`, `getKategori()` her alt sınıfta farklı çalışır; `BarinmaStok` `kritikMi()` metodunu ezer (override). `ToplanmaAlani` görevlileri tek bir `List<Kisi>` içinde tutar.
- **Kapsülleme:** Bütün alanlar `private`; doğrulama constructor ve setter'larda yapılır. Listeler dışarıya `Collections.unmodifiableList` ile salt okunur verilir.
- **Interface:** `OlayDinleyici` (servis olay ürettiğinde arayüze haber verir), `Yenilenebilir` (paneller).
- **Özel exception'lar:** `GecersizVeriException`, `KapasiteDoluException`, `YetersizStokException`, `VeritabaniException`. Arayüzdeki her işlem `try-catch` ile sarılıdır. Yakalanmayan beklenmedik hatalar için genel bir hata yakalayıcı (`Thread.setDefaultUncaughtExceptionHandler`) kullanıcıya mesaj gösterir.

### Veritabanı

![ER diyagramı](docs/er-diyagrami.png)

Gönüllü ile sağlık personeli tek `gorevli` tablosunda, üç stok türü de tek `stok` tablosunda tutulur. Hangi alt sınıf olduğu `tip`/`kategori` sütunundan anlaşılır ve okunurken `switch` ile doğru nesne oluşturulur. `ON DELETE CASCADE` sayesinde bir alan silinince ona bağlı kayıtlar da silinir; TC birincil anahtar olduğu için aynı kişi iki alana kaydedilemez.

### Saatlik iş kuralları (`SimulasyonServisi.birSaatIlerlet`)

| Ne zaman | Kural |
|---|---|
| Her saat | Stok tüketimi; 12 saatten az yetecek stok için KRİTİK, biten stok için TÜKENDİ uyarısı |
| Her saat | %90 doluluk kontrolü, yaralı var ama nöbetçi doktor/paramedik yok kontrolü |
| Her saat | Gönüllünün kesintisiz çalışma süresi +1; 12 saate ulaşınca bir kez dinlenme uyarısı ("Dinlendi" düğmesiyle sıfırlanır) |
| Her saat | 0–3 arası rastgele yeni afetzede gelişi (kapatılabilir) |
| Her saat | Son kullanma tarihi geçen gıdanın dağıtımdan çekilmesi (imha uyarısı, ardından tükendi uyarısı) |
| 08:00 | Son kullanma tarihine 3 gün veya daha az kalan gıda için uyarı |
| 20:00 | Her alan için gün sonu raporu |

## Kullanılan Teknolojiler

Java 17 · Swing (Nimbus teması) · SQLite (sqlite-jdbc) · JUnit 5 · Maven · IntelliJ IDEA

## Geliştirme Sürecinde Yapay Zekâ Kullanımı

Bu projede ders değerlendirme kriterlerinde belirtildiği şekilde üretken yapay zekâ araçlarından yararlanılmıştır:

- **Claude (Anthropic):** Sınıf hiyerarşisi ve veritabanı tasarımı, kodun yazımı, birim testleri ve hata ayıklama.
- **Claude ile kod incelemesi:** Proje, ders yönergesine göre gözden geçirildi. Mevcut testlerin yakalamadığı mantık hataları (isim benzerliğinin kayıp ilanını kapatması, miktar alanına "NaN" yazılabilmesi, taşımada öncelik kuralının atlanması, gönüllü uyarısının her akşam tekrar etmesi) bulundu, düzeltildi ve her biri için birim testi eklendi.

## Lisans

Eğitim amaçlı geliştirilmiştir.
