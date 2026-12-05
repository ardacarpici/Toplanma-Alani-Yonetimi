package tr.edu.dogus.toplanma.servis;

import tr.edu.dogus.toplanma.db.AfetzedeDao;
import tr.edu.dogus.toplanma.db.AlanDao;
import tr.edu.dogus.toplanma.db.GorevliDao;
import tr.edu.dogus.toplanma.db.KayipIlaniDao;
import tr.edu.dogus.toplanma.db.OlayDao;
import tr.edu.dogus.toplanma.db.StokDao;
import tr.edu.dogus.toplanma.db.Veritabani;
import tr.edu.dogus.toplanma.exception.GecersizVeriException;
import tr.edu.dogus.toplanma.exception.KapasiteDoluException;
import tr.edu.dogus.toplanma.exception.VeritabaniException;
import tr.edu.dogus.toplanma.exception.YetersizStokException;
import tr.edu.dogus.toplanma.model.Afetzede;
import tr.edu.dogus.toplanma.model.GidaStok;
import tr.edu.dogus.toplanma.model.Gonullu;
import tr.edu.dogus.toplanma.model.KayipIlani;
import tr.edu.dogus.toplanma.model.Kisi;
import tr.edu.dogus.toplanma.model.OlayKaydi;
import tr.edu.dogus.toplanma.model.OlayTuru;
import tr.edu.dogus.toplanma.model.SaglikPersoneli;
import tr.edu.dogus.toplanma.model.Stok;
import tr.edu.dogus.toplanma.model.ToplanmaAlani;
import tr.edu.dogus.toplanma.util.Dogrulama;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class YonetimServisi {

    private final AlanDao alanDao;
    private final AfetzedeDao afetzedeDao;
    private final GorevliDao gorevliDao;
    private final StokDao stokDao;
    private final KayipIlaniDao kayipIlaniDao;
    private final OlayDao olayDao;

    private final List<ToplanmaAlani> alanlar = new ArrayList<>();
    private final List<KayipIlani> kayipIlanlari = new ArrayList<>();
    private final List<OlayDinleyici> dinleyiciler = new ArrayList<>();

    // İsimle yapılan (olası) eşleşmeler ilanı kapatmaz. Aynı kişi için aynı bildirim tekrar verilmesin diye
    // bildirilen ilan-kişi çiftleri burada tutulur.
    private final Set<String> bildirilenOlasiEslesmeler = new HashSet<>();

    private LocalDateTime simZaman;

    public YonetimServisi(Veritabani vt, LocalDateTime baslangicZamani) {
        this.alanDao = new AlanDao(vt);
        this.afetzedeDao = new AfetzedeDao(vt);
        this.gorevliDao = new GorevliDao(vt);
        this.stokDao = new StokDao(vt);
        this.kayipIlaniDao = new KayipIlaniDao(vt);
        this.olayDao = new OlayDao(vt);
        this.simZaman = baslangicZamani;
    }

    public void verileriYukle() throws VeritabaniException {
        alanlar.clear();
        kayipIlanlari.clear();
        try {
            for (ToplanmaAlani alan : alanDao.tumunuGetir()) {
                for (Afetzede a : afetzedeDao.alanaGoreGetir(alan.getId())) {
                    alan.afetzedeKabulEt(a);
                }
                for (Kisi k : gorevliDao.alanaGoreGetir(alan.getId())) {
                    alan.gorevliEkle(k);
                }
                for (Stok s : stokDao.alanaGoreGetir(alan.getId())) {
                    alan.stokEkle(s);
                }
                alanlar.add(alan);
            }
        } catch (GecersizVeriException | KapasiteDoluException e) {
            throw new VeritabaniException("Kayıtlar yüklenirken tutarsızlık bulundu: " + e.getMessage(), e);
        }
        kayipIlanlari.addAll(kayipIlaniDao.tumunuGetir());

        // Açılışta ilanlar mevcut kayıtlarla karşılaştırılır. TC ile kesinleşen ilan kapatılır (kapanış veritabanına
        // yazıldığı için sonraki açılışlarda tekrar bildirilmez). İsimle yapılan olası eşleşmeler ise ilk fark
        // edildiklerinde zaten bildirilmişti; her açılışta yeniden bildirilmez, sadece "bildirildi" olarak işaretlenir.
        // Bu ilanlar Kayıp İlanları sekmesinde "OLASI EŞLEŞME" olarak görünmeye devam eder.
        for (KayipIlani ilan : kayipIlanlari) {
            ilanIcinAlanlardaAra(ilan, false);
        }
    }

    // ---------------- Toplanma alanları ----------------

    public ToplanmaAlani alanEkle(String ad, String ilce, int kapasite, double enlem, double boylam)
            throws GecersizVeriException, VeritabaniException {
        for (ToplanmaAlani a : alanlar) {
            if (Dogrulama.normalizeEt(a.getAd()).equals(Dogrulama.normalizeEt(ad))) {
                throw new GecersizVeriException(ad + " adında bir alan zaten var.");
            }
        }
        ToplanmaAlani alan = new ToplanmaAlani(ad, ilce, kapasite, enlem, boylam);
        alanDao.ekle(alan);
        alanlar.add(alan);
        olayEkle(alan.getId(), OlayTuru.BILGI, alan.getAd() + " toplanma alanı sisteme eklendi.");
        return alan;
    }

    public void kapasiteGuncelle(ToplanmaAlani alan, int yeniKapasite) throws GecersizVeriException, VeritabaniException {
        int eski = alan.getKapasite();
        alan.setKapasite(yeniKapasite);
        try {
            alanDao.guncelle(alan);
        } catch (VeritabaniException e) {
            alan.setKapasite(eski);
            throw e;
        }
        olayEkle(alan.getId(), OlayTuru.BILGI, alan.getAd() + " kapasitesi " + eski + " -> " + yeniKapasite + " olarak güncellendi.");
    }

    // ---------------- Afetzede işlemleri ----------------

    public ToplanmaAlani afetzedeKaydet(Afetzede afetzede, ToplanmaAlani istenenAlan)
            throws GecersizVeriException, KapasiteDoluException, VeritabaniException {
        if (afetzede == null || istenenAlan == null) {
            throw new GecersizVeriException("Kişi ve toplanma alanı seçilmelidir.");
        }
        ToplanmaAlani kayitliOlduguAlan = afetzedeninAlani(afetzede.getTcKimlikNo());
        if (kayitliOlduguAlan != null) {
            throw new GecersizVeriException(afetzede.getAdSoyad() + " zaten " + kayitliOlduguAlan.getAd() + " alanında kayıtlı.");
        }

        ToplanmaAlani hedef = istenenAlan;
        if (!kabulEdebilirMi(istenenAlan, afetzede)) {
            hedef = enYakinUygunAlan(istenenAlan, afetzede);
        }

        afetzedeDao.ekle(afetzede, hedef.getId());
        hedef.afetzedeKabulEt(afetzede);
        // Bildirim kişi gerçekten kaydedildikten sonra verilir; kayıt başarısız olursa "yönlendirildi" denmez
        if (hedef != istenenAlan) {
            olayEkle(istenenAlan.getId(), OlayTuru.YONLENDIRME, String.format(
                    "%s, %s alanı %%%.0f dolu olduğu için %.1f km uzaktaki %s alanına yönlendirildi.",
                    afetzede.getAdSoyad(), istenenAlan.getAd(), istenenAlan.getDolulukOrani() * 100,
                    istenenAlan.mesafeKm(hedef), hedef.getAd()));
        }
        afetzedeIcinIlanlardaAra(afetzede, hedef);
        return hedef;
    }

    public boolean kabulEdebilirMi(ToplanmaAlani alan, Afetzede afetzede) {
        if (alan.doluMu()) {
            return false;
        }
        if (!alan.yonlendirmeGerekliMi()) {
            return true;
        }
        // Doluluk %90'ı geçen alanda kalan yerler sadece öncelikli durumdaki kişilere verilir
        return afetzede.oncelikliMi();
    }

    public ToplanmaAlani enYakinUygunAlan(ToplanmaAlani kaynak, Afetzede afetzede) throws KapasiteDoluException {
        ToplanmaAlani enYakin = null;
        double enKisaMesafe = Double.MAX_VALUE;
        for (ToplanmaAlani aday : alanlar) {
            if (aday == kaynak || !kabulEdebilirMi(aday, afetzede)) {
                continue;
            }
            double mesafe = kaynak.mesafeKm(aday);
            if (mesafe < enKisaMesafe) {
                enKisaMesafe = mesafe;
                enYakin = aday;
            }
        }
        if (enYakin == null) {
            throw new KapasiteDoluException();
        }
        return enYakin;
    }

    public void afetzedeAyrildi(String tc) throws GecersizVeriException, VeritabaniException {
        ToplanmaAlani alan = afetzedeninAlani(tc);
        if (alan == null) {
            throw new GecersizVeriException(tc + " numaralı kayıt bulunamadı.");
        }
        Afetzede a = alan.afetzedeBul(tc);
        afetzedeDao.sil(tc);
        alan.afetzedeCikar(tc);
        olayEkle(alan.getId(), OlayTuru.BILGI, a.getAdSoyad() + " alandan ayrıldı.");
    }

    public void afetzedeTasi(String tc, ToplanmaAlani hedef)
            throws GecersizVeriException, KapasiteDoluException, VeritabaniException {
        ToplanmaAlani kaynak = afetzedeninAlani(tc);
        if (kaynak == null) {
            throw new GecersizVeriException(tc + " numaralı kayıt bulunamadı.");
        }
        if (hedef == null) {
            throw new GecersizVeriException("Taşınacak alan seçilmelidir.");
        }
        if (kaynak == hedef) {
            throw new GecersizVeriException("Kişi zaten bu alanda.");
        }
        if (hedef.doluMu()) {
            throw new KapasiteDoluException(hedef.getAd());
        }
        Afetzede a = kaynak.afetzedeBul(tc);
        // Kayıttaki kural taşımada da geçerli: %90'ı geçen alanda kalan yerler öncelikli kişilere ayrılmıştır
        if (!kabulEdebilirMi(hedef, a)) {
            throw new GecersizVeriException(String.format("%s %%%.0f dolu, kalan yerler öncelikli kişilere "
                    + "(yaralı, hamile, engelli, refakatsiz çocuk, yaşlı) ayrılmıştır.", hedef.getAd(), hedef.getDolulukOrani() * 100));
        }
        afetzedeDao.alanDegistir(tc, hedef.getId());
        kaynak.afetzedeCikar(tc);
        hedef.afetzedeKabulEt(a);
        olayEkle(hedef.getId(), OlayTuru.BILGI, a.getAdSoyad() + " " + kaynak.getAd() + " alanından " + hedef.getAd() + " alanına taşındı.");
    }

    public void afetzedeGuncelle(Afetzede a) throws VeritabaniException {
        afetzedeDao.guncelle(a);
    }

    public ToplanmaAlani afetzedeninAlani(String tc) {
        for (ToplanmaAlani alan : alanlar) {
            if (alan.afetzedeBul(tc) != null) {
                return alan;
            }
        }
        return null;
    }

    // TC'nin başıyla ya da ad soyadın bir kısmıyla bütün alanlarda arama yapar
    public List<Afetzede> afetzedeAra(String aranan) {
        List<Afetzede> sonuc = new ArrayList<>();
        if (Dogrulama.bosMu(aranan)) {
            return sonuc;
        }
        String metin = Dogrulama.normalizeEt(aranan);
        for (ToplanmaAlani alan : alanlar) {
            for (Afetzede a : alan.getAfetzedeler()) {
                if (a.getTcKimlikNo().startsWith(metin) || Dogrulama.normalizeEt(a.getAdSoyad()).contains(metin)) {
                    sonuc.add(a);
                }
            }
        }
        return sonuc;
    }

    // ---------------- Görevli işlemleri ----------------

    public void gorevliEkle(Kisi gorevli, ToplanmaAlani alan) throws GecersizVeriException, VeritabaniException {
        for (ToplanmaAlani a : alanlar) {
            if (a.gorevliBul(gorevli.getTcKimlikNo()) != null) {
                throw new GecersizVeriException(gorevli.getAdSoyad() + " zaten " + a.getAd() + " alanında görevli.");
            }
        }
        if (gorevli instanceof Afetzede) {
            throw new GecersizVeriException("Afetzedeler görevli olarak eklenemez.");
        }
        gorevliDao.ekle(gorevli, alan.getId());
        alan.gorevliEkle(gorevli);
        olayEkle(alan.getId(), OlayTuru.BILGI, gorevli + " " + alan.getAd() + " alanında göreve başladı.");
    }

    public void gorevliGuncelle(Kisi gorevli) throws VeritabaniException {
        gorevliDao.guncelle(gorevli);
    }

    // Veritabanına yazılamazsa değişiklik bellekte de geri alınır, ekran ile kayıt tutarlı kalır
    public void nobetDurumunuDegistir(SaglikPersoneli personel) throws VeritabaniException {
        personel.setNobette(!personel.isNobette());
        try {
            gorevliDao.guncelle(personel);
        } catch (VeritabaniException e) {
            personel.setNobette(!personel.isNobette());
            throw e;
        }
    }

    public void gonulluDinlendi(Gonullu gonullu) throws VeritabaniException {
        int oncekiSaat = gonullu.getCalistigiSaat();
        gonullu.vardiyaSifirla();
        try {
            gorevliDao.guncelle(gonullu);
        } catch (VeritabaniException e) {
            gonullu.saatEkle(oncekiSaat);
            throw e;
        }
    }

    public void gorevliCikar(String tc) throws GecersizVeriException, VeritabaniException {
        for (ToplanmaAlani alan : alanlar) {
            Kisi k = alan.gorevliBul(tc);
            if (k != null) {
                gorevliDao.sil(tc);
                alan.gorevliCikar(tc);
                olayEkle(alan.getId(), OlayTuru.BILGI, k + " görevden ayrıldı.");
                return;
            }
        }
        throw new GecersizVeriException(tc + " numaralı görevli bulunamadı.");
    }

    // ---------------- Stok işlemleri ----------------

    public void stokEkle(Stok stok, ToplanmaAlani alan) throws GecersizVeriException, VeritabaniException {
        if (stok instanceof GidaStok && ((GidaStok) stok).sktGectiMi(simZaman.toLocalDate())) {
            throw new GecersizVeriException("Son kullanma tarihi geçmiş ürün stoğa alınamaz.");
        }
        if (alan.stokBul(stok.getAd()) != null) {
            throw new GecersizVeriException(stok.getAd() + " bu alanda zaten var, miktar eklemeyi kullanın.");
        }
        stokDao.ekle(stok, alan.getId());
        alan.stokEkle(stok);
    }

    public void stokArttir(Stok stok, double miktar, ToplanmaAlani alan) throws GecersizVeriException, VeritabaniException {
        // Tarihi geçmiş gıdaya eklenen yeni ürün de tarihi geçmiş sayılırdı; gıda sevkiyatı tarihiyle girilmeli
        if (stok instanceof GidaStok && ((GidaStok) stok).sktGectiMi(simZaman.toLocalDate())) {
            throw new GecersizVeriException(stok.getAd() + " son kullanma tarihi geçmiş. Yeni gelen ürünü "
                    + "son kullanma tarihiyle birlikte girin.");
        }
        double oncekiMiktar = stok.getMiktar();
        stok.ekle(miktar);
        try {
            stokDao.miktarGuncelle(stok);
        } catch (VeritabaniException e) {
            stok.miktariGeriAl(oncekiMiktar);
            throw e;
        }
        olayEkle(alan.getId(), OlayTuru.BILGI, String.format("%s alanına %.1f %s %s ulaştı.",
                alan.getAd(), miktar, stok.getBirim(), stok.getAd()));
    }

    // Gıda sevkiyatında gelen partinin son kullanma tarihi de girilir. Stokta tarihi geçmiş ürün kaldıysa
    // önce o dağıtımdan çekilir, böylece yeni gelen ürünle karışmaz.
    public void gidaSevkiyatiEkle(GidaStok gida, double miktar, LocalDate skt, ToplanmaAlani alan)
            throws GecersizVeriException, VeritabaniException {
        sktGecenGidayiCek(gida, alan);
        double oncekiMiktar = gida.getMiktar();
        LocalDate oncekiSkt = gida.getSonKullanmaTarihi();
        gida.partiEkle(miktar, skt, simZaman.toLocalDate());
        try {
            stokDao.gidaPartisiKaydet(gida);
        } catch (VeritabaniException e) {
            gida.partiyiGeriAl(oncekiMiktar, oncekiSkt);
            throw e;
        }
        olayEkle(alan.getId(), OlayTuru.BILGI, String.format("%s alanına %.1f %s %s ulaştı (SKT: %s).",
                alan.getAd(), miktar, gida.getBirim(), gida.getAd(), skt));
    }

    // Son kullanma tarihi geçen gıdanın elde kalanı dağıtımdan çekilir ve olay olarak kaydedilir.
    // Saatlik simülasyon ve gıda sevkiyatı bu metodu kullanır. Çekilen miktar döner.
    public double sktGecenGidayiCek(GidaStok gida, ToplanmaAlani alan) {
        double cekilen = gida.sktGectiyseCek(simZaman.toLocalDate());
        if (cekilen > 0) {
            try {
                stokDao.miktarGuncelle(gida);
            } catch (VeritabaniException e) {
                System.err.println(e.getMessage());
            }
            olayEkle(alan.getId(), OlayTuru.SKT_UYARISI, String.format(
                    "%s: %s son kullanma tarihi (%s) geçtiği için dağıtımdan çekildi. %.1f %s imha edilmeli.",
                    alan.getAd(), gida.getAd(), gida.getSonKullanmaTarihi(), cekilen, gida.getBirim()));
        }
        return cekilen;
    }

    public void stokDagit(Stok stok, double miktar, ToplanmaAlani alan)
            throws GecersizVeriException, YetersizStokException, VeritabaniException {
        if (stok instanceof GidaStok && ((GidaStok) stok).sktGectiMi(simZaman.toLocalDate())) {
            throw new GecersizVeriException(stok.getAd() + " son kullanma tarihi geçtiği için dağıtılamaz.");
        }
        double oncekiMiktar = stok.getMiktar();
        stok.dagit(miktar);
        try {
            stokDao.miktarGuncelle(stok);
        } catch (VeritabaniException e) {
            stok.miktariGeriAl(oncekiMiktar);
            throw e;
        }
        olayEkle(alan.getId(), OlayTuru.BILGI, String.format("%s alanında %.1f %s %s dağıtıldı.",
                alan.getAd(), miktar, stok.getBirim(), stok.getAd()));
    }

    public void stokKaydet(Stok stok) throws VeritabaniException {
        stokDao.miktarGuncelle(stok);
    }

    // ---------------- Kayıp ilanları ----------------

    public ToplanmaAlani kayipIlaniEkle(KayipIlani ilan) throws VeritabaniException {
        kayipIlaniDao.ekle(ilan);
        kayipIlanlari.add(0, ilan);
        olayEkle(0, OlayTuru.BILGI, ilan.getArananAdSoyad() + " için kayıp ilanı açıldı.");
        return ilanIcinAlanlardaAra(ilan, true);
    }

    // TC ile aranan kişi bulunursa ilan kapanır. Sadece isimle aranan kişide aynı isimde birden fazla kişi
    // olabileceği için ilan açık kalır ve her aday için "olası eşleşme" bildirimi verilir.
    private ToplanmaAlani ilanIcinAlanlardaAra(KayipIlani ilan, boolean olasiEslesmeyiBildir) {
        if (ilan.isBulundu()) {
            return null;
        }
        ToplanmaAlani ilkBulunan = null;
        for (ToplanmaAlani alan : alanlar) {
            for (Afetzede a : alan.getAfetzedeler()) {
                if (ilan.eslesiyorMu(a)) {
                    eslesmeyiKaydet(ilan, a, alan, olasiEslesmeyiBildir);
                    if (ilkBulunan == null) {
                        ilkBulunan = alan;
                    }
                    if (ilan.isBulundu()) {
                        return alan;
                    }
                }
            }
        }
        return ilkBulunan;
    }

    private void afetzedeIcinIlanlardaAra(Afetzede afetzede, ToplanmaAlani alan) {
        for (KayipIlani ilan : kayipIlanlari) {
            if (ilan.eslesiyorMu(afetzede)) {
                eslesmeyiKaydet(ilan, afetzede, alan, true);
            }
        }
    }

    private void eslesmeyiKaydet(KayipIlani ilan, Afetzede afetzede, ToplanmaAlani alan, boolean olasiEslesmeyiBildir) {
        if (ilan.tcIleMiAraniyor()) {
            ilan.bulunduOlarakIsaretle(afetzede.getTcKimlikNo(), alan.getAd());
            try {
                kayipIlaniDao.bulunduKaydet(ilan);
            } catch (VeritabaniException e) {
                System.err.println(e.getMessage());
            }
            olayEkle(alan.getId(), OlayTuru.KAYIP_ESLESME, String.format(
                    "Kesin eşleşme (TC): %s, %s alanında. İlan sahibi %s aranmalı (%s).",
                    afetzede.getAdSoyad(), alan.getAd(), ilan.getIlanVerenAdSoyad(), ilan.getIlanVerenTelefon()));
            return;
        }
        String anahtar = ilan.getId() + "_" + afetzede.getTcKimlikNo();
        boolean yeniEslesme = bildirilenOlasiEslesmeler.add(anahtar);
        if (!yeniEslesme || !olasiEslesmeyiBildir) {
            return;
        }
        olayEkle(alan.getId(), OlayTuru.KAYIP_ESLESME, String.format(
                "Olası eşleşme (ad soyad): %s (%d yaş), %s alanında. Kimlik teyidi yapılmalı, teyit edilirse "
                        + "ilan Kayıp İlanları sekmesinden kapatılmalı. İlan sahibi: %s (%s).",
                afetzede.getAdSoyad(), afetzede.getYas(), alan.getAd(), ilan.getIlanVerenAdSoyad(),
                ilan.getIlanVerenTelefon()));
    }

    // Bir ilanla eşleşen, alanlarda kayıtlı bütün kişiler (görevli teyit ekranında listelenir)
    public List<Afetzede> olasiEslesmeler(KayipIlani ilan) {
        List<Afetzede> adaylar = new ArrayList<>();
        for (ToplanmaAlani alan : alanlar) {
            for (Afetzede a : alan.getAfetzedeler()) {
                if (ilan.eslesiyorMu(a)) {
                    adaylar.add(a);
                }
            }
        }
        return adaylar;
    }

    // Görevli kişinin kimliğini teyit ettikten sonra ilan "bulundu" olarak kapatılır
    public void ilaniTeyitEtVeKapat(KayipIlani ilan, Afetzede afetzede) throws GecersizVeriException, VeritabaniException {
        if (ilan == null || afetzede == null) {
            throw new GecersizVeriException("İlan ve eşleşen kişi seçilmelidir.");
        }
        if (ilan.isBulundu()) {
            throw new GecersizVeriException("Bu ilan zaten kapatılmış.");
        }
        if (!ilan.eslesiyorMu(afetzede)) {
            throw new GecersizVeriException(afetzede.getAdSoyad() + " bu ilanda aranan kişiyle eşleşmiyor.");
        }
        ToplanmaAlani alan = afetzedeninAlani(afetzede.getTcKimlikNo());
        if (alan == null) {
            throw new GecersizVeriException(afetzede.getAdSoyad() + " hiçbir alanda kayıtlı değil.");
        }
        ilan.bulunduOlarakIsaretle(afetzede.getTcKimlikNo(), alan.getAd());
        try {
            kayipIlaniDao.bulunduKaydet(ilan);
        } catch (VeritabaniException e) {
            ilan.bulunduIsaretiniGeriAl();
            throw e;
        }
        olayEkle(alan.getId(), OlayTuru.KAYIP_ESLESME, String.format(
                "Teyit edildi: %s, %s alanında bulundu. İlan sahibi %s aranmalı (%s).",
                afetzede.getAdSoyad(), alan.getAd(), ilan.getIlanVerenAdSoyad(), ilan.getIlanVerenTelefon()));
    }

    // Kapanmış ilanda bulunan kişinin şu an bulunduğu alan. Kişi sonradan başka alana taşındıysa yeni alanı,
    // alandan ayrıldıysa "Alandan ayrıldı" döner. Bulunan kişinin kaydedilmediği eski ilanlarda
    // kişinin bulunduğu sıradaki alan gösterilir.
    public String bulunanKisininAlani(KayipIlani ilan) {
        if (!ilan.isBulundu()) {
            return null;
        }
        if (ilan.getBulunanTc() == null) {
            return ilan.getBulunduguAlan();
        }
        ToplanmaAlani simdiki = afetzedeninAlani(ilan.getBulunanTc());
        if (simdiki == null) {
            return "Alandan ayrıldı";
        }
        return simdiki.getAd();
    }

    // ---------------- Olaylar ve zaman ----------------

    public void dinleyiciEkle(OlayDinleyici dinleyici) {
        dinleyiciler.add(dinleyici);
    }

    public void olayEkle(int alanId, OlayTuru tur, String mesaj) {
        OlayKaydi olay = new OlayKaydi(simZaman, alanId, tur, mesaj);
        try {
            olayDao.ekle(olay);
        } catch (VeritabaniException e) {
            // Olay kaydının veritabanına yazılamaması programı durdurmamalı, ekranda yine gösterilir
            System.err.println(e.getMessage());
        }
        for (OlayDinleyici d : dinleyiciler) {
            d.olayOlustu(olay);
        }
    }

    public List<OlayKaydi> sonOlaylar(int adet) throws VeritabaniException {
        return olayDao.sonOlaylar(adet);
    }

    void saatiIlerlet() {
        simZaman = simZaman.plusHours(1);
    }

    public LocalDateTime getSimZaman() {
        return simZaman;
    }

    public List<ToplanmaAlani> getAlanlar() {
        return Collections.unmodifiableList(alanlar);
    }

    public List<KayipIlani> getKayipIlanlari() {
        return Collections.unmodifiableList(kayipIlanlari);
    }

    public int toplamAfetzedeSayisi() {
        int toplam = 0;
        for (ToplanmaAlani alan : alanlar) {
            toplam += alan.getKisiSayisi();
        }
        return toplam;
    }

    public int toplamKapasite() {
        int toplam = 0;
        for (ToplanmaAlani alan : alanlar) {
            toplam += alan.getKapasite();
        }
        return toplam;
    }
}
