package tr.edu.dogus.toplanma.model;

public enum OncelikDurumu {
    NORMAL("Normal"),
    COCUK("Refakatsiz Çocuk"),
    YASLI("Yaşlı"),
    HAMILE("Hamile"),
    ENGELLI("Engelli"),
    YARALI("Yaralı");

    private final String aciklama;

    OncelikDurumu(String aciklama) {
        this.aciklama = aciklama;
    }

    public String getAciklama() {
        return aciklama;
    }

    @Override
    public String toString() {
        return aciklama;
    }
}
