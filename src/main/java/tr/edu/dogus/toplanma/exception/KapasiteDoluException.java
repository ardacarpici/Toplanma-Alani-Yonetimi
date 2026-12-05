package tr.edu.dogus.toplanma.exception;

public class KapasiteDoluException extends Exception {

    private final String alanAdi;

    public KapasiteDoluException(String alanAdi) {
        super(alanAdi + " toplanma alanının kapasitesi dolu.");
        this.alanAdi = alanAdi;
    }

    // Yönlendirilecek hiçbir alan kalmadığında kullanılır
    public KapasiteDoluException() {
        super("Bütün toplanma alanları dolu, yönlendirilecek yer bulunamadı.");
        this.alanAdi = null;
    }

    public String getAlanAdi() {
        return alanAdi;
    }
}
