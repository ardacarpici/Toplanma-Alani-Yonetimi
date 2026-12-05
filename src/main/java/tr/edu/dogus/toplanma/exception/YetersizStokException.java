package tr.edu.dogus.toplanma.exception;

public class YetersizStokException extends Exception {

    public YetersizStokException(String stokAdi, double istenen, double mevcut) {
        super(String.format("%s için yetersiz stok. İstenen: %.1f, mevcut: %.1f", stokAdi, istenen, mevcut));
    }
}
