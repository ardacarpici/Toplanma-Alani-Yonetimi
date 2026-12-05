package tr.edu.dogus.toplanma.model;

public enum GorevAlani {
    ARAMA_KURTARMA("Arama Kurtarma"),
    LOJISTIK("Lojistik"),
    MUTFAK("Mutfak"),
    PSIKOSOSYAL("Psikososyal Destek"),
    KAYIT("Kayıt Masası");

    private final String aciklama;

    GorevAlani(String aciklama) {
        this.aciklama = aciklama;
    }

    @Override
    public String toString() {
        return aciklama;
    }
}
