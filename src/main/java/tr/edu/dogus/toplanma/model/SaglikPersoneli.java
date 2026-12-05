package tr.edu.dogus.toplanma.model;

import tr.edu.dogus.toplanma.exception.GecersizVeriException;

public class SaglikPersoneli extends Kisi {

    public enum Unvan {
        DOKTOR("Doktor"),
        HEMSIRE("Hemşire"),
        PARAMEDIK("Paramedik"),
        ECZACI("Eczacı");

        private final String aciklama;

        Unvan(String aciklama) {
            this.aciklama = aciklama;
        }

        @Override
        public String toString() {
            return aciklama;
        }
    }

    private final Unvan unvan;
    private boolean nobette;

    public SaglikPersoneli(String tcKimlikNo, String ad, String soyad, int yas, String telefon,
                           Unvan unvan) throws GecersizVeriException {
        super(tcKimlikNo, ad, soyad, yas, telefon);
        if (unvan == null) {
            throw new GecersizVeriException("Ünvan seçilmelidir.");
        }
        if (yas < 20) {
            throw new GecersizVeriException("Sağlık personeli 20 yaşından küçük olamaz.");
        }
        this.unvan = unvan;
    }

    public Unvan getUnvan() {
        return unvan;
    }

    public boolean isNobette() {
        return nobette;
    }

    public void setNobette(boolean nobette) {
        this.nobette = nobette;
    }

    // Ağır yaralıya yalnızca doktor ve paramedik müdahale edebilir
    public boolean yaraliyaMudahaleEdebilirMi() {
        return unvan == Unvan.DOKTOR || unvan == Unvan.PARAMEDIK;
    }

    @Override
    public String getRol() {
        return unvan.toString();
    }
}
