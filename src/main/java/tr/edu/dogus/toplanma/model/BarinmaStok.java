package tr.edu.dogus.toplanma.model;

import tr.edu.dogus.toplanma.exception.GecersizVeriException;

public class BarinmaStok extends Stok {

    // Yeni gelecek afetzedeler için elde tutulması gereken pay (mevcut nüfusun %10'u)
    public static final double YEDEK_ORANI = 0.10;

    private final int kisiKapasitesi;

    public BarinmaStok(String ad, double miktar, String birim, int kisiKapasitesi) throws GecersizVeriException {
        super(ad, miktar, birim);
        if (kisiKapasitesi <= 0) {
            throw new GecersizVeriException("Bir birimin kişi kapasitesi en az 1 olmalıdır.");
        }
        this.kisiKapasitesi = kisiKapasitesi;
    }

    @Override
    public String getKategori() {
        return "Barınma";
    }

    // Çadır ve battaniye saatlik tüketilmez, dağıtıldıkça azalır
    @Override
    public double saatlikTuketim(int kisiSayisi) {
        return 0;
    }

    public int karsilanabilecekKisi() {
        return (int) (getMiktar() * kisiKapasitesi);
    }

    @Override
    public boolean kritikMi(int kisiSayisi) {
        return karsilanabilecekKisi() < kisiSayisi * YEDEK_ORANI;
    }

    public int getKisiKapasitesi() {
        return kisiKapasitesi;
    }
}
