package tr.edu.dogus.toplanma.model;

import tr.edu.dogus.toplanma.exception.GecersizVeriException;
import tr.edu.dogus.toplanma.util.Dogrulama;

public class SaglikStok extends Stok {

    // Günde kaç kişiden birinin bu malzemeye ihtiyaç duyduğu (ör. 0.2 = her 5 kişiden biri)
    private final double gunlukKullanimOrani;
    private final boolean receteli;

    public SaglikStok(String ad, double miktar, String birim, double gunlukKullanimOrani,
                      boolean receteli) throws GecersizVeriException {
        super(ad, miktar, birim);
        if (!Dogrulama.sonluSayiMi(gunlukKullanimOrani) || gunlukKullanimOrani <= 0 || gunlukKullanimOrani > 1) {
            throw new GecersizVeriException("Kullanım oranı 0 ile 1 arasında olmalıdır.");
        }
        this.gunlukKullanimOrani = gunlukKullanimOrani;
        this.receteli = receteli;
    }

    @Override
    public String getKategori() {
        return "Sağlık";
    }

    @Override
    public double saatlikTuketim(int kisiSayisi) {
        return kisiSayisi * gunlukKullanimOrani / 24.0;
    }

    public double getGunlukKullanimOrani() {
        return gunlukKullanimOrani;
    }

    public boolean isReceteli() {
        return receteli;
    }
}
