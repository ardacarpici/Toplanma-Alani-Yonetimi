package tr.edu.dogus.toplanma.util;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class DogrulamaTest {

    @Test
    void gecerliTcKabulEdilir() {
        assertTrue(Dogrulama.tcKimlikGecerliMi("10000000146"));
        assertTrue(Dogrulama.tcKimlikGecerliMi("62601815964"));
    }

    @Test
    void hataliTcReddedilir() {
        assertFalse(Dogrulama.tcKimlikGecerliMi(null));
        assertFalse(Dogrulama.tcKimlikGecerliMi(""));
        assertFalse(Dogrulama.tcKimlikGecerliMi("12345678901"));
        assertFalse(Dogrulama.tcKimlikGecerliMi("01234567890"));
        assertFalse(Dogrulama.tcKimlikGecerliMi("1000000014"));
        assertFalse(Dogrulama.tcKimlikGecerliMi("1000000014a"));
    }

    @Test
    void telefonFormatiKontrolEdilir() {
        assertTrue(Dogrulama.telefonGecerliMi("05321234567"));
        assertFalse(Dogrulama.telefonGecerliMi("5321234567"));
        assertFalse(Dogrulama.telefonGecerliMi("0532123456a"));
    }

    @Test
    void turkceKarakterlerDogruKucultulur() {
        assertEquals("ışık ilgin", Dogrulama.normalizeEt("  IŞIK İLGİN "));
    }

    @Test
    void sayiOlmayanDegerlerSonluKabulEdilmez() {
        assertTrue(Dogrulama.sonluSayiMi(3.5));
        assertTrue(Dogrulama.sonluSayiMi(0));
        assertFalse(Dogrulama.sonluSayiMi(Double.NaN));
        assertFalse(Dogrulama.sonluSayiMi(Double.POSITIVE_INFINITY));
        assertFalse(Dogrulama.sonluSayiMi(Double.parseDouble("-Infinity")));
    }

    @Test
    void takvimdeOlmayanTarihReddedilir() {
        assertTrue(Dogrulama.tarihGecerliMi("15.03.2027"));
        assertTrue(Dogrulama.tarihGecerliMi("29.02.2028"));
        // Eskiden 31.02.2027 sessizce 28.02.2027 olarak kaydediliyordu
        assertFalse(Dogrulama.tarihGecerliMi("31.02.2027"));
        assertFalse(Dogrulama.tarihGecerliMi("29.02.2027"));
        assertFalse(Dogrulama.tarihGecerliMi("31.04.2027"));
        assertFalse(Dogrulama.tarihGecerliMi("2027-03-15"));
        assertFalse(Dogrulama.tarihGecerliMi(""));
        assertFalse(Dogrulama.tarihGecerliMi(null));
    }
}
