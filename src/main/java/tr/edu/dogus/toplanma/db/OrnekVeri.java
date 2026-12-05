package tr.edu.dogus.toplanma.db;

import tr.edu.dogus.toplanma.exception.GecersizVeriException;
import tr.edu.dogus.toplanma.exception.VeritabaniException;
import tr.edu.dogus.toplanma.model.Afetzede;
import tr.edu.dogus.toplanma.model.BarinmaStok;
import tr.edu.dogus.toplanma.model.GidaStok;
import tr.edu.dogus.toplanma.model.GorevAlani;
import tr.edu.dogus.toplanma.model.Gonullu;
import tr.edu.dogus.toplanma.model.KayipIlani;
import tr.edu.dogus.toplanma.model.SaglikPersoneli;
import tr.edu.dogus.toplanma.model.SaglikStok;
import tr.edu.dogus.toplanma.model.ToplanmaAlani;
import tr.edu.dogus.toplanma.util.KisiUretici;

import java.time.LocalDate;
import java.time.LocalDateTime;

// Program ilk kez açıldığında veritabanı boşsa sunumda gösterilecek örnek kayıtları ekler
public class OrnekVeri {

    private final AlanDao alanDao;
    private final AfetzedeDao afetzedeDao;
    private final GorevliDao gorevliDao;
    private final StokDao stokDao;
    private final KayipIlaniDao kayipIlaniDao;
    private final KisiUretici uretici = new KisiUretici(2026);

    public OrnekVeri(Veritabani vt) {
        this.alanDao = new AlanDao(vt);
        this.afetzedeDao = new AfetzedeDao(vt);
        this.gorevliDao = new GorevliDao(vt);
        this.stokDao = new StokDao(vt);
        this.kayipIlaniDao = new KayipIlaniDao(vt);
    }

    public boolean gerekirseYukle() throws VeritabaniException {
        if (alanDao.alanSayisi() > 0) {
            return false;
        }
        try {
            ToplanmaAlani kadikoy = alanOlustur("Yoğurtçu Parkı", "Kadıköy", 120, 40.9837, 29.0305, 70);
            ToplanmaAlani besiktas = alanOlustur("Abbasağa Parkı", "Beşiktaş", 40, 41.0466, 29.0063, 37);
            ToplanmaAlani maltepe = alanOlustur("Maltepe Dolgu Alanı", "Maltepe", 300, 40.9205, 29.1310, 55);
            alanOlustur("Üsküdar Meydanı", "Üsküdar", 150, 41.0260, 29.0150, 20);

            SaglikPersoneli doktor = new SaglikPersoneli(uretici.rastgeleTc(), "Deniz", "Aksoy", 38, "05321112233", SaglikPersoneli.Unvan.DOKTOR);
            doktor.setNobette(true);
            gorevliDao.ekle(doktor, kadikoy.getId());

            // Beşiktaş'ta sadece hemşire var, yaralılar için "doktor/paramedik yok" uyarısı sunumda görülsün diye
            SaglikPersoneli hemsire = new SaglikPersoneli(uretici.rastgeleTc(), "Seda", "Polat", 29, "05332223344", SaglikPersoneli.Unvan.HEMSIRE);
            hemsire.setNobette(true);
            gorevliDao.ekle(hemsire, besiktas.getId());

            SaglikPersoneli paramedik = new SaglikPersoneli(uretici.rastgeleTc(), "Kerem", "Uçar", 33, "05343334455", SaglikPersoneli.Unvan.PARAMEDIK);
            paramedik.setNobette(true);
            gorevliDao.ekle(paramedik, maltepe.getId());

            gorevliDao.ekle(new Gonullu(uretici.rastgeleTc(), "Ece", "Tan", 21, "05354445566", GorevAlani.KAYIT), kadikoy.getId());
            gorevliDao.ekle(new Gonullu(uretici.rastgeleTc(), "Onur", "Bal", 24, "05365556677", GorevAlani.LOJISTIK), kadikoy.getId());
            gorevliDao.ekle(new Gonullu(uretici.rastgeleTc(), "Cem", "Er", 27, "05376667788", GorevAlani.MUTFAK), besiktas.getId());

            // Kadıköy'deki ilk afetzedenin adıyla ilan açılıyor, eşleştirme özelliği sunumda gösterilebilsin diye
            Afetzede aranan = afetzedeDao.alanaGoreGetir(kadikoy.getId()).get(0);
            kayipIlaniDao.ekle(new KayipIlani(aranan.getAdSoyad(), aranan.getTcKimlikNo(), "Gül " + aranan.getSoyad(), "05387778899"));
            kayipIlaniDao.ekle(new KayipIlani("Leyla Akın", null, "Sinan Akın", "05398889900"));
        } catch (GecersizVeriException e) {
            throw new VeritabaniException("Örnek veri oluşturulamadı: " + e.getMessage(), e);
        }
        return true;
    }

    private ToplanmaAlani alanOlustur(String ad, String ilce, int kapasite, double enlem, double boylam,
                                      int kisiSayisi) throws GecersizVeriException, VeritabaniException {
        ToplanmaAlani alan = new ToplanmaAlani(ad, ilce, kapasite, enlem, boylam);
        alanDao.ekle(alan);

        LocalDateTime zaman = LocalDateTime.now().minusHours(kisiSayisi);
        for (int i = 0; i < kisiSayisi; i++) {
            afetzedeDao.ekle(uretici.rastgeleAfetzede(zaman.plusHours(i)), alan.getId());
        }

        // Stok miktarları kişi sayısına göre ayarlandı, bazıları birkaç saat içinde kritik seviyeye düşecek
        LocalDate bugun = LocalDate.now();
        stokDao.ekle(new GidaStok("Su", kisiSayisi * 2.5, "litre", 3, bugun.plusMonths(6)), alan.getId());
        stokDao.ekle(new GidaStok("Ekmek", kisiSayisi * 1.5, "adet", 2, bugun.plusDays(2)), alan.getId());
        stokDao.ekle(new GidaStok("Konserve", kisiSayisi * 3.0, "kutu", 1, bugun.plusYears(1)), alan.getId());
        stokDao.ekle(new SaglikStok("Ağrı Kesici", 40, "kutu", 0.05, false), alan.getId());
        stokDao.ekle(new SaglikStok("Sargı Bezi", 25, "rulo", 0.1, false), alan.getId());
        stokDao.ekle(new BarinmaStok("Çadır", 6, "adet", 5), alan.getId());
        stokDao.ekle(new BarinmaStok("Battaniye", kisiSayisi / 3, "adet", 1), alan.getId());
        return alan;
    }
}
