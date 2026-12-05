package tr.edu.dogus.toplanma.model;

import tr.edu.dogus.toplanma.exception.GecersizVeriException;

public class Gonullu extends Kisi {

    public static final int MAKS_VARDIYA_SAATI = 12;

    private GorevAlani gorevAlani;
    private int calistigiSaat;

    public Gonullu(String tcKimlikNo, String ad, String soyad, int yas, String telefon,
                   GorevAlani gorevAlani) throws GecersizVeriException {
        super(tcKimlikNo, ad, soyad, yas, telefon);
        if (yas < 18) {
            throw new GecersizVeriException("Gönüllüler 18 yaşından büyük olmalıdır.");
        }
        if (getTelefon() == null) {
            throw new GecersizVeriException("Gönüllüler için telefon numarası zorunludur.");
        }
        setGorevAlani(gorevAlani);
    }

    public GorevAlani getGorevAlani() {
        return gorevAlani;
    }

    public final void setGorevAlani(GorevAlani gorevAlani) throws GecersizVeriException {
        if (gorevAlani == null) {
            throw new GecersizVeriException("Görev alanı seçilmelidir.");
        }
        this.gorevAlani = gorevAlani;
    }

    public int getCalistigiSaat() {
        return calistigiSaat;
    }

    public void saatEkle(int saat) {
        if (saat > 0) {
            calistigiSaat += saat;
        }
    }

    public void vardiyaSifirla() {
        calistigiSaat = 0;
    }

    public boolean dinlenmeliMi() {
        return calistigiSaat >= MAKS_VARDIYA_SAATI;
    }

    @Override
    public String getRol() {
        return "Gönüllü - " + gorevAlani;
    }
}
