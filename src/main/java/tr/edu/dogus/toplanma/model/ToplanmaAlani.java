package tr.edu.dogus.toplanma.model;

import tr.edu.dogus.toplanma.exception.GecersizVeriException;
import tr.edu.dogus.toplanma.exception.KapasiteDoluException;
import tr.edu.dogus.toplanma.util.Dogrulama;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class ToplanmaAlani {

    public static final double YONLENDIRME_ESIGI = 0.90;
    private static final double DUNYA_YARICAPI_KM = 6371.0;

    private int id;
    private String ad;
    private String ilce;
    private int kapasite;
    private final double enlem;
    private final double boylam;

    private final List<Afetzede> afetzedeler = new ArrayList<>();
    private final List<Stok> stoklar = new ArrayList<>();
    private final List<Kisi> gorevliler = new ArrayList<>();

    public ToplanmaAlani(String ad, String ilce, int kapasite, double enlem, double boylam) throws GecersizVeriException {
        if (!Dogrulama.sonluSayiMi(enlem) || !Dogrulama.sonluSayiMi(boylam)
                || enlem < -90 || enlem > 90 || boylam < -180 || boylam > 180) {
            throw new GecersizVeriException("Koordinatlar geçerli aralıkta değil.");
        }
        setAd(ad);
        setIlce(ilce);
        setKapasite(kapasite);
        this.enlem = enlem;
        this.boylam = boylam;
    }

    public void afetzedeKabulEt(Afetzede afetzede) throws KapasiteDoluException, GecersizVeriException {
        if (afetzede == null) {
            throw new GecersizVeriException("Kaydedilecek kişi bilgisi boş.");
        }
        if (afetzedeBul(afetzede.getTcKimlikNo()) != null) {
            throw new GecersizVeriException(afetzede.getTcKimlikNo() + " numaralı kişi bu alanda zaten kayıtlı.");
        }
        if (doluMu()) {
            throw new KapasiteDoluException(ad);
        }
        afetzedeler.add(afetzede);
    }

    public boolean afetzedeCikar(String tcKimlikNo) {
        Afetzede bulunan = afetzedeBul(tcKimlikNo);
        if (bulunan == null) {
            return false;
        }
        return afetzedeler.remove(bulunan);
    }

    public Afetzede afetzedeBul(String tcKimlikNo) {
        for (Afetzede a : afetzedeler) {
            if (a.getTcKimlikNo().equals(tcKimlikNo)) {
                return a;
            }
        }
        return null;
    }

    public List<Afetzede> oncelikSirasinaGore() {
        List<Afetzede> sirali = new ArrayList<>(afetzedeler);
        for (int i = 0; i < sirali.size() - 1; i++) {
            for (int j = 0; j < sirali.size() - 1 - i; j++) {
                Afetzede a = sirali.get(j);
                Afetzede b = sirali.get(j + 1);
                boolean yerDegistir = a.oncelikPuani() < b.oncelikPuani()
                        || (a.oncelikPuani() == b.oncelikPuani() && a.getKayitZamani().isAfter(b.getKayitZamani()));
                if (yerDegistir) {
                    sirali.set(j, b);
                    sirali.set(j + 1, a);
                }
            }
        }
        return sirali;
    }

    public int getKisiSayisi() {
        return afetzedeler.size();
    }

    public int getBosKapasite() {
        return kapasite - afetzedeler.size();
    }

    public double getDolulukOrani() {
        return (double) afetzedeler.size() / kapasite;
    }

    public boolean doluMu() {
        return afetzedeler.size() >= kapasite;
    }

    public boolean yonlendirmeGerekliMi() {
        return getDolulukOrani() >= YONLENDIRME_ESIGI;
    }

    public void gorevliEkle(Kisi kisi) throws GecersizVeriException {
        if (kisi == null) {
            throw new GecersizVeriException("Görevli bilgisi boş.");
        }
        if (kisi instanceof Afetzede) {
            throw new GecersizVeriException("Afetzedeler görevli olarak eklenemez.");
        }
        if (gorevliBul(kisi.getTcKimlikNo()) != null) {
            throw new GecersizVeriException(kisi.getAdSoyad() + " bu alanda zaten görevli.");
        }
        gorevliler.add(kisi);
    }

    public Kisi gorevliBul(String tcKimlikNo) {
        for (Kisi k : gorevliler) {
            if (k.getTcKimlikNo().equals(tcKimlikNo)) {
                return k;
            }
        }
        return null;
    }

    public boolean gorevliCikar(String tcKimlikNo) {
        Kisi bulunan = gorevliBul(tcKimlikNo);
        if (bulunan == null) {
            return false;
        }
        return gorevliler.remove(bulunan);
    }

    public int yaraliSayisi() {
        int sayac = 0;
        for (Afetzede a : afetzedeler) {
            if (a.getDurum() == OncelikDurumu.YARALI) {
                sayac++;
            }
        }
        return sayac;
    }

    public boolean yaraliyaBakacakPersonelVarMi() {
        for (Kisi k : gorevliler) {
            if (k instanceof SaglikPersoneli) {
                SaglikPersoneli personel = (SaglikPersoneli) k;
                if (personel.isNobette() && personel.yaraliyaMudahaleEdebilirMi()) {
                    return true;
                }
            }
        }
        return false;
    }

    public void stokEkle(Stok stok) throws GecersizVeriException {
        if (stok == null) {
            throw new GecersizVeriException("Stok bilgisi boş.");
        }
        if (stokBul(stok.getAd()) != null) {
            throw new GecersizVeriException(stok.getAd() + " bu alanda zaten tanımlı, miktar eklemeyi kullanın.");
        }
        stoklar.add(stok);
    }

    public Stok stokBul(String stokAdi) {
        String aranan = Dogrulama.normalizeEt(stokAdi);
        for (Stok s : stoklar) {
            if (Dogrulama.normalizeEt(s.getAd()).equals(aranan)) {
                return s;
            }
        }
        return null;
    }

    public List<Stok> kritikStoklar() {
        List<Stok> kritikler = new ArrayList<>();
        for (Stok s : stoklar) {
            if (s.kritikMi(getKisiSayisi())) {
                kritikler.add(s);
            }
        }
        return kritikler;
    }

    // Haversine formülü: iki koordinat arasındaki kuş uçuşu mesafeyi dünyanın
    // eğriliğini hesaba katarak km cinsinden bulur. En yakın alana yönlendirmede kullanılıyor.
    public double mesafeKm(ToplanmaAlani diger) {
        double dEnlem = Math.toRadians(diger.enlem - enlem);
        double dBoylam = Math.toRadians(diger.boylam - boylam);
        double a = Math.sin(dEnlem / 2) * Math.sin(dEnlem / 2)
                + Math.cos(Math.toRadians(enlem)) * Math.cos(Math.toRadians(diger.enlem))
                * Math.sin(dBoylam / 2) * Math.sin(dBoylam / 2);
        double c = 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
        return DUNYA_YARICAPI_KM * c;
    }

    // Listeler dışarıya salt okunur verilir, ekleme/silme sadece bu sınıfın metotlarıyla yapılabilir
    public List<Afetzede> getAfetzedeler() {
        return Collections.unmodifiableList(afetzedeler);
    }

    public List<Stok> getStoklar() {
        return Collections.unmodifiableList(stoklar);
    }

    public List<Kisi> getGorevliler() {
        return Collections.unmodifiableList(gorevliler);
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public String getAd() {
        return ad;
    }

    public final void setAd(String ad) throws GecersizVeriException {
        if (Dogrulama.bosMu(ad)) {
            throw new GecersizVeriException("Alan adı boş olamaz.");
        }
        this.ad = ad.trim();
    }

    public String getIlce() {
        return ilce;
    }

    public final void setIlce(String ilce) throws GecersizVeriException {
        if (Dogrulama.bosMu(ilce)) {
            throw new GecersizVeriException("İlçe boş olamaz.");
        }
        this.ilce = ilce.trim();
    }

    public int getKapasite() {
        return kapasite;
    }

    public final void setKapasite(int kapasite) throws GecersizVeriException {
        if (kapasite <= 0) {
            throw new GecersizVeriException("Kapasite sıfırdan büyük olmalıdır.");
        }
        if (kapasite < afetzedeler.size()) {
            throw new GecersizVeriException("Kapasite, alandaki mevcut kişi sayısından (" + afetzedeler.size() + ") az olamaz.");
        }
        this.kapasite = kapasite;
    }

    public double getEnlem() {
        return enlem;
    }

    public double getBoylam() {
        return boylam;
    }

    @Override
    public String toString() {
        return ad + " (" + ilce + ")";
    }
}
