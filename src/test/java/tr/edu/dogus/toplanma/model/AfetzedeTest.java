package tr.edu.dogus.toplanma.model;

import org.junit.jupiter.api.Test;
import tr.edu.dogus.toplanma.exception.GecersizVeriException;

import static org.junit.jupiter.api.Assertions.*;

class AfetzedeTest {

    @Test
    void gecerliKayitOlusturulur() throws GecersizVeriException {
        Afetzede a = new Afetzede("18301661332", "Ayşe", "Kaya", 34, "0532 123 45 67", OncelikDurumu.HAMILE);
        assertEquals("05321234567", a.getTelefon());
        assertEquals(40, a.oncelikPuani());
    }

    @Test
    void bosAdKabulEdilmez() {
        assertThrows(GecersizVeriException.class,
                () -> new Afetzede("18301661332", "  ", "Kaya", 34, null, OncelikDurumu.NORMAL));
    }

    @Test
    void negatifYasKabulEdilmez() {
        assertThrows(GecersizVeriException.class,
                () -> new Afetzede("18301661332", "Ali", "Kaya", -3, null, OncelikDurumu.NORMAL));
    }

    @Test
    void yetiskinCocukOlarakKaydedilemez() {
        assertThrows(GecersizVeriException.class,
                () -> new Afetzede("18301661332", "Ali", "Kaya", 25, null, OncelikDurumu.COCUK));
    }

    @Test
    void gencKisiYasliOlarakKaydedilemez() {
        assertThrows(GecersizVeriException.class,
                () -> new Afetzede("18301661332", "Ali", "Kaya", 40, null, OncelikDurumu.YASLI));
    }

    @Test
    void hataliTelefonKabulEdilmez() {
        assertThrows(GecersizVeriException.class,
                () -> new Afetzede("18301661332", "Ali", "Kaya", 40, "12345", OncelikDurumu.NORMAL));
    }

    @Test
    void cokYasliYaraliEnYuksekPuaniAlir() throws GecersizVeriException {
        Afetzede a = new Afetzede("28609139020", "Hasan", "Demir", 80, null, OncelikDurumu.YARALI);
        assertEquals(65, a.oncelikPuani());
    }

    @Test
    void gonulluIcinTelefonZorunlu() {
        assertThrows(GecersizVeriException.class,
                () -> new Gonullu("70308246202", "Can", "Öz", 22, "", GorevAlani.LOJISTIK));
    }

    @Test
    void resitOlmayanGonulluOlamaz() {
        assertThrows(GecersizVeriException.class,
                () -> new Gonullu("70308246202", "Can", "Öz", 16, "05551112233", GorevAlani.LOJISTIK));
    }
}
