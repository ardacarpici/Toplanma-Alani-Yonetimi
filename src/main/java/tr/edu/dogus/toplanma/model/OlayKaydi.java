package tr.edu.dogus.toplanma.model;

import java.time.LocalDateTime;

public class OlayKaydi {

    private int id;
    private final LocalDateTime zaman;
    private final int alanId;
    private final OlayTuru tur;
    private final String mesaj;

    public OlayKaydi(LocalDateTime zaman, int alanId, OlayTuru tur, String mesaj) {
        this.zaman = zaman;
        this.alanId = alanId;
        this.tur = tur;
        this.mesaj = mesaj;
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public LocalDateTime getZaman() {
        return zaman;
    }

    public int getAlanId() {
        return alanId;
    }

    public OlayTuru getTur() {
        return tur;
    }

    public String getMesaj() {
        return mesaj;
    }

    @Override
    public String toString() {
        return "[" + tur + "] " + mesaj;
    }
}
