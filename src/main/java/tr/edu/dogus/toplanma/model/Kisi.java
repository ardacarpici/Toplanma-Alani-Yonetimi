package tr.edu.dogus.toplanma.model;

import tr.edu.dogus.toplanma.exception.GecersizVeriException;
import tr.edu.dogus.toplanma.util.Dogrulama;

public abstract class Kisi {

    private final String tcKimlikNo;
    private String ad;
    private String soyad;
    private int yas;
    private String telefon;

    protected Kisi(String tcKimlikNo, String ad, String soyad, int yas, String telefon) throws GecersizVeriException {
        if (!Dogrulama.tcKimlikGecerliMi(tcKimlikNo)) {
            throw new GecersizVeriException("Geçersiz TC kimlik numarası: " + tcKimlikNo);
        }
        this.tcKimlikNo = tcKimlikNo;
        setAd(ad);
        setSoyad(soyad);
        setYas(yas);
        setTelefon(telefon);
    }

    public abstract String getRol();

    public String getTcKimlikNo() {
        return tcKimlikNo;
    }

    public String getAd() {
        return ad;
    }

    public final void setAd(String ad) throws GecersizVeriException {
        if (Dogrulama.bosMu(ad)) {
            throw new GecersizVeriException("Ad boş bırakılamaz.");
        }
        this.ad = ad.trim();
    }

    public String getSoyad() {
        return soyad;
    }

    public final void setSoyad(String soyad) throws GecersizVeriException {
        if (Dogrulama.bosMu(soyad)) {
            throw new GecersizVeriException("Soyad boş bırakılamaz.");
        }
        this.soyad = soyad.trim();
    }

    public String getAdSoyad() {
        return ad + " " + soyad;
    }

    public int getYas() {
        return yas;
    }

    public final void setYas(int yas) throws GecersizVeriException {
        if (yas < 0 || yas > 120) {
            throw new GecersizVeriException("Yaş 0 ile 120 arasında olmalıdır.");
        }
        this.yas = yas;
    }

    public String getTelefon() {
        return telefon;
    }

    // Telefon zorunlu değil (enkazdan çıkan birinin telefonu olmayabilir), ama girildiyse doğru formatta olmalı
    public final void setTelefon(String telefon) throws GecersizVeriException {
        if (Dogrulama.bosMu(telefon)) {
            this.telefon = null;
            return;
        }
        String temiz = telefon.replace(" ", "");
        if (!Dogrulama.telefonGecerliMi(temiz)) {
            throw new GecersizVeriException("Telefon 05XXXXXXXXX formatında olmalıdır.");
        }
        this.telefon = temiz;
    }

    @Override
    public String toString() {
        return getAdSoyad() + " (" + getRol() + ")";
    }
}
