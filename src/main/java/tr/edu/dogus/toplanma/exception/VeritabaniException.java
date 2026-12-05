package tr.edu.dogus.toplanma.exception;

public class VeritabaniException extends Exception {

    public VeritabaniException(String mesaj) {
        super(mesaj);
    }

    public VeritabaniException(String mesaj, Throwable sebep) {
        super(mesaj, sebep);
    }
}
