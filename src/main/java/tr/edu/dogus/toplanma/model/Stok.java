package tr.edu.dogus.toplanma.model;

import tr.edu.dogus.toplanma.exception.GecersizVeriException;
import tr.edu.dogus.toplanma.exception.YetersizStokException;
import tr.edu.dogus.toplanma.util.Dogrulama;

public abstract class Stok {

    public static final double KRITIK_SAAT = 12;

    private int id;
    private final String ad;
    private final String birim;
    private double miktar;

    protected Stok(String ad, double miktar, String birim) throws GecersizVeriException {
        if (Dogrulama.bosMu(ad)) {
            throw new GecersizVeriException("Stok adı boş olamaz.");
        }
        if (Dogrulama.bosMu(birim)) {
            throw new GecersizVeriException("Birim boş olamaz.");
        }
        if (!Dogrulama.sonluSayiMi(miktar)) {
            throw new GecersizVeriException("Stok miktarı geçerli bir sayı olmalıdır.");
        }
        if (miktar < 0) {
            throw new GecersizVeriException("Stok miktarı negatif olamaz.");
        }
        this.ad = ad.trim();
        this.birim = birim.trim();
        this.miktar = miktar;
    }

    public abstract String getKategori();

    public abstract double saatlikTuketim(int kisiSayisi);

    public void ekle(double eklenecek) throws GecersizVeriException {
        if (!Dogrulama.sonluSayiMi(eklenecek)) {
            throw new GecersizVeriException("Eklenecek miktar geçerli bir sayı olmalıdır.");
        }
        if (eklenecek <= 0) {
            throw new GecersizVeriException("Eklenecek miktar sıfırdan büyük olmalıdır.");
        }
        miktar += eklenecek;
    }

    // Elle yapılan dağıtım: yeterli stok yoksa işlem hiç yapılmaz
    public void dagit(double istenen) throws YetersizStokException, GecersizVeriException {
        if (!Dogrulama.sonluSayiMi(istenen)) {
            throw new GecersizVeriException("Dağıtılacak miktar geçerli bir sayı olmalıdır.");
        }
        if (istenen <= 0) {
            throw new GecersizVeriException("Dağıtılacak miktar sıfırdan büyük olmalıdır.");
        }
        if (istenen > miktar) {
            throw new YetersizStokException(ad, istenen, miktar);
        }
        miktar -= istenen;
    }

    // Saatlik otomatik tüketim: stok yetmezse kalan kadarı tüketilir, gerçekte tüketilen miktar döner
    public double otomatikTuket(int kisiSayisi) {
        double ihtiyac = saatlikTuketim(kisiSayisi);
        double tuketilen = Math.min(ihtiyac, miktar);
        miktar -= tuketilen;
        return tuketilen;
    }

    // Veritabanına yazılamayan bir işlemden sonra miktar eski değerine döndürülür,
    // böylece ekranda görünen stok ile veritabanındaki kayıt tutarlı kalır
    public void miktariGeriAl(double oncekiMiktar) {
        if (Dogrulama.sonluSayiMi(oncekiMiktar) && oncekiMiktar >= 0) {
            miktar = oncekiMiktar;
        }
    }

    // Kullanılamaz hale gelen ürünün tamamı stoktan düşülür (ör. son kullanma tarihi geçen gıda).
    // Sadece alt sınıflar kullanabilir, düşülen miktar döner.
    protected double tamaminiDus() {
        double dusulen = miktar;
        miktar = 0;
        return dusulen;
    }

    public double kalanSaat(int kisiSayisi) {
        double tuketim = saatlikTuketim(kisiSayisi);
        if (tuketim <= 0) {
            return Double.POSITIVE_INFINITY;
        }
        return miktar / tuketim;
    }

    public boolean kritikMi(int kisiSayisi) {
        return kalanSaat(kisiSayisi) < KRITIK_SAAT;
    }

    public boolean tukendiMi() {
        return miktar <= 0;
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

    public String getBirim() {
        return birim;
    }

    public double getMiktar() {
        return miktar;
    }

    @Override
    public String toString() {
        return String.format("%s [%s] - %.1f %s", ad, getKategori(), miktar, birim);
    }
}
