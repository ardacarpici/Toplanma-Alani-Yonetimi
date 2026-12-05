package tr.edu.dogus.toplanma.model;

import tr.edu.dogus.toplanma.exception.GecersizVeriException;

import java.time.LocalDateTime;

public class Afetzede extends Kisi {

    private OncelikDurumu durum;
    private final LocalDateTime kayitZamani;

    public Afetzede(String tcKimlikNo, String ad, String soyad, int yas, String telefon,
                    OncelikDurumu durum) throws GecersizVeriException {
        this(tcKimlikNo, ad, soyad, yas, telefon, durum, LocalDateTime.now());
    }

    public Afetzede(String tcKimlikNo, String ad, String soyad, int yas, String telefon,
                    OncelikDurumu durum, LocalDateTime kayitZamani) throws GecersizVeriException {
        super(tcKimlikNo, ad, soyad, yas, telefon);
        setDurum(durum);
        this.kayitZamani = kayitZamani;
    }

    public OncelikDurumu getDurum() {
        return durum;
    }

    public final void setDurum(OncelikDurumu durum) throws GecersizVeriException {
        if (durum == null) {
            throw new GecersizVeriException("Öncelik durumu seçilmelidir.");
        }
        if (durum == OncelikDurumu.COCUK && getYas() >= 18) {
            throw new GecersizVeriException("18 yaş ve üzeri biri 'Refakatsiz Çocuk' olarak kaydedilemez.");
        }
        if (durum == OncelikDurumu.YASLI && getYas() < 65) {
            throw new GecersizVeriException("'Yaşlı' durumu yalnızca 65 yaş ve üzeri için seçilebilir.");
        }
        this.durum = durum;
    }

    public LocalDateTime getKayitZamani() {
        return kayitZamani;
    }

    public int oncelikPuani() {
        int puan;
        switch (durum) {
            case YARALI:
                puan = 50;
                break;
            case HAMILE:
            case ENGELLI:
                puan = 40;
                break;
            case COCUK:
            case YASLI:
                puan = 30;
                break;
            default:
                puan = 10;
        }

        if (getYas() <= 5 || getYas() >= 75) {
            puan += 15;
        }
        return puan;
    }

    // %90 dolu alanda kalan yerler bu kişilere ayrılır: yaralı, hamile, engelli, refakatsiz çocuk ve yaşlı.
    // Puan sadece listedeki sıralama içindir; kimin öncelikli olduğuna durumu karar verir.
    public boolean oncelikliMi() {
        return durum != OncelikDurumu.NORMAL;
    }

    @Override
    public String getRol() {
        return "Afetzede";
    }
}
