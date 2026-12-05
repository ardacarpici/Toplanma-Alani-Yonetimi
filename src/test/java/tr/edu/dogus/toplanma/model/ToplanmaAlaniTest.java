package tr.edu.dogus.toplanma.model;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import tr.edu.dogus.toplanma.exception.GecersizVeriException;
import tr.edu.dogus.toplanma.exception.KapasiteDoluException;
import tr.edu.dogus.toplanma.exception.YetersizStokException;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class ToplanmaAlaniTest {

    private ToplanmaAlani alan;

    @BeforeEach
    void hazirla() throws GecersizVeriException {
        alan = new ToplanmaAlani("Kadıköy Yoğurtçu Parkı", "Kadıköy", 2, 40.9850, 29.0300);
    }

    @Test
    void kapasiteDolunceYeniKisiAlinmaz() throws Exception {
        alan.afetzedeKabulEt(new Afetzede("62601815964", "Ali", "Yılmaz", 30, null, OncelikDurumu.NORMAL));
        alan.afetzedeKabulEt(new Afetzede("18301661332", "Ayşe", "Kaya", 34, null, OncelikDurumu.NORMAL));

        assertTrue(alan.doluMu());
        assertTrue(alan.yonlendirmeGerekliMi());
        assertThrows(KapasiteDoluException.class, () -> alan.afetzedeKabulEt(
                new Afetzede("28609139020", "Hasan", "Demir", 80, null, OncelikDurumu.YASLI)));
    }

    @Test
    void ayniKisiIkiKezKaydedilemez() throws Exception {
        Afetzede a = new Afetzede("62601815964", "Ali", "Yılmaz", 30, null, OncelikDurumu.NORMAL);
        alan.afetzedeKabulEt(a);
        assertThrows(GecersizVeriException.class, () -> alan.afetzedeKabulEt(a));
    }

    @Test
    void sifirKapasiteliAlanOlusturulamaz() {
        assertThrows(GecersizVeriException.class,
                () -> new ToplanmaAlani("Test", "Test", 0, 41, 29));
    }

    @Test
    void listeDisaridanDegistirilemez() {
        assertThrows(UnsupportedOperationException.class, () -> alan.getAfetzedeler().clear());
    }

    @Test
    void oncelikSiralamasiDogru() throws Exception {
        alan.setKapasite(10);
        alan.afetzedeKabulEt(new Afetzede("62601815964", "Ali", "Yılmaz", 30, null, OncelikDurumu.NORMAL));
        alan.afetzedeKabulEt(new Afetzede("28609139020", "Hasan", "Demir", 80, null, OncelikDurumu.YARALI));

        List<Afetzede> sirali = alan.oncelikSirasinaGore();
        assertEquals("Hasan", sirali.get(0).getAd());
    }

    @Test
    void suStoguKritikSeviyeyeDuser() throws Exception {
        alan.setKapasite(100);
        for (String tc : new String[]{"62601815964", "18301661332", "28609139020", "70308246202"}) {
            alan.afetzedeKabulEt(new Afetzede(tc, "Kişi", "Test", 30, null, OncelikDurumu.NORMAL));
        }
        // 4 kişi x 3 litre = günde 12 litre, saatte 0.5 litre. 10 litre = 20 saat yeter
        GidaStok su = new GidaStok("Su", 10, "litre", 3, LocalDate.now().plusMonths(6));
        alan.stokEkle(su);
        assertFalse(su.kritikMi(alan.getKisiSayisi()));

        for (int saat = 0; saat < 10; saat++) {
            su.otomatikTuket(alan.getKisiSayisi());
        }
        assertEquals(5.0, su.getMiktar(), 0.001);
        assertTrue(alan.kritikStoklar().contains(su));
    }

    @Test
    void stokFazlasiDagitilamaz() throws GecersizVeriException {
        SaglikStok sargi = new SaglikStok("Sargı Bezi", 5, "adet", 0.1, false);
        assertThrows(YetersizStokException.class, () -> sargi.dagit(10));
        assertThrows(GecersizVeriException.class, () -> sargi.dagit(-1));
        assertEquals(5, sargi.getMiktar());
    }

    @Test
    void negatifStokOlusturulamaz() {
        assertThrows(GecersizVeriException.class,
                () -> new BarinmaStok("Çadır", -5, "adet", 4));
    }

    @Test
    void mesafeHesabiMantikli() throws GecersizVeriException {
        ToplanmaAlani uskudar = new ToplanmaAlani("Üsküdar Meydanı", "Üsküdar", 500, 41.0260, 29.0150);
        double km = alan.mesafeKm(uskudar);
        assertTrue(km > 4 && km < 6, "Kadıköy-Üsküdar yaklaşık 4,7 km olmalı, bulunan: " + km);
    }

    @Test
    void kayipIlaniTurkceKarakterIleEslesir() throws GecersizVeriException {
        KayipIlani ilan = new KayipIlani("ışık YILMAZ", null, "Mehmet Yılmaz", "05321234567");
        Afetzede a = new Afetzede("62601815964", "IŞIK", "Yılmaz", 30, null, OncelikDurumu.NORMAL);
        assertTrue(ilan.eslesiyorMu(a));
    }
}
