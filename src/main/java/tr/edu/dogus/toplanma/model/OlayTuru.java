package tr.edu.dogus.toplanma.model;

public enum OlayTuru {
    BILGI("Bilgi"),
    KRITIK_STOK("Kritik Stok"),
    STOK_TUKENDI("Stok Tükendi"),
    SKT_UYARISI("SKT Uyarısı"),
    YONLENDIRME("Yönlendirme"),
    KAYIP_ESLESME("Kayıp Eşleşmesi"),
    PERSONEL_UYARISI("Personel Uyarısı");

    private final String aciklama;

    OlayTuru(String aciklama) {
        this.aciklama = aciklama;
    }

    @Override
    public String toString() {
        return aciklama;
    }
}
