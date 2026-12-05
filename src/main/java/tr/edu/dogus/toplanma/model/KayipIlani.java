package tr.edu.dogus.toplanma.model;

import tr.edu.dogus.toplanma.exception.GecersizVeriException;
import tr.edu.dogus.toplanma.util.Dogrulama;

import java.time.LocalDateTime;

public class KayipIlani {

    private int id;
    private final String arananAdSoyad;
    private final String arananTc;
    private final String ilanVerenAdSoyad;
    private final String ilanVerenTelefon;
    private final LocalDateTime ilanZamani;
    private boolean bulundu;
    private String bulunduguAlan;
    // Bulunan kişinin (TC ile eşleşen ya da kimliği teyit edilen) TC'si. Kişi sonradan başka alana
    // taşınır veya alandan ayrılırsa güncel durumu bu numarayla bulunur.
    private String bulunanTc;

    public KayipIlani(String arananAdSoyad, String arananTc, String ilanVerenAdSoyad,
                      String ilanVerenTelefon) throws GecersizVeriException {
        this(arananAdSoyad, arananTc, ilanVerenAdSoyad, ilanVerenTelefon, LocalDateTime.now());
    }

    public KayipIlani(String arananAdSoyad, String arananTc, String ilanVerenAdSoyad,
                      String ilanVerenTelefon, LocalDateTime ilanZamani) throws GecersizVeriException {
        if (Dogrulama.bosMu(arananAdSoyad)) {
            throw new GecersizVeriException("Aranan kişinin adı soyadı girilmelidir.");
        }
        if (!Dogrulama.bosMu(arananTc) && !Dogrulama.tcKimlikGecerliMi(arananTc)) {
            throw new GecersizVeriException("Aranan kişinin TC numarası geçersiz.");
        }
        if (Dogrulama.bosMu(ilanVerenAdSoyad)) {
            throw new GecersizVeriException("İlan veren kişinin adı girilmelidir.");
        }
        if (!Dogrulama.telefonGecerliMi(ilanVerenTelefon)) {
            throw new GecersizVeriException("Ulaşılabilmeniz için geçerli bir telefon girmelisiniz.");
        }
        this.arananAdSoyad = arananAdSoyad.trim();
        if (Dogrulama.bosMu(arananTc)) {
            this.arananTc = null;
        } else {
            this.arananTc = arananTc;
        }
        this.ilanVerenAdSoyad = ilanVerenAdSoyad.trim();
        this.ilanVerenTelefon = ilanVerenTelefon;
        this.ilanZamani = ilanZamani;
    }

    // TC biliniyorsa kesin eşleşme, bilinmiyorsa ad soyad karşılaştırılır
    public boolean eslesiyorMu(Afetzede afetzede) {
        if (bulundu || afetzede == null) {
            return false;
        }
        if (arananTc != null) {
            return arananTc.equals(afetzede.getTcKimlikNo());
        }
        return Dogrulama.normalizeEt(arananAdSoyad).equals(Dogrulama.normalizeEt(afetzede.getAdSoyad()));
    }

    public boolean tcIleMiAraniyor() {
        return arananTc != null;
    }

    public void bulunduOlarakIsaretle(String bulunanTc, String alanAdi) {
        this.bulundu = true;
        this.bulunanTc = bulunanTc;
        this.bulunduguAlan = alanAdi;
    }

    // Veritabanına yazılamazsa "bulundu" işareti geri alınır, bellek ile veritabanı tutarlı kalır
    public void bulunduIsaretiniGeriAl() {
        this.bulundu = false;
        this.bulunduguAlan = null;
        this.bulunanTc = null;
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public String getArananAdSoyad() {
        return arananAdSoyad;
    }

    public String getArananTc() {
        return arananTc;
    }

    public String getIlanVerenAdSoyad() {
        return ilanVerenAdSoyad;
    }

    public String getIlanVerenTelefon() {
        return ilanVerenTelefon;
    }

    public LocalDateTime getIlanZamani() {
        return ilanZamani;
    }

    public boolean isBulundu() {
        return bulundu;
    }

    public String getBulunduguAlan() {
        return bulunduguAlan;
    }

    public String getBulunanTc() {
        return bulunanTc;
    }
}
