package tr.edu.dogus.toplanma.servis;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import tr.edu.dogus.toplanma.db.OrnekVeri;
import tr.edu.dogus.toplanma.db.Veritabani;
import tr.edu.dogus.toplanma.model.*;
import tr.edu.dogus.toplanma.util.KisiUretici;

import java.io.File;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class SimulasyonServisiTest {

    private File dosya;
    private Veritabani vt;
    private YonetimServisi servis;
    private SimulasyonServisi simulasyon;
    private ToplanmaAlani alan;
    private final List<OlayKaydi> olaylar = new ArrayList<>();

    @BeforeEach
    void hazirla() throws Exception {
        dosya = File.createTempFile("simulasyon_test", ".db");
        vt = new Veritabani(dosya.getAbsolutePath());
        // Saat 10:00'dan başlıyor, böylece testlerde 08:00 son kullanma tarihi kontrolüne gelinmiyor
        servis = new YonetimServisi(vt, LocalDateTime.of(2026, 11, 23, 10, 0));
        servis.dinleyiciEkle(new OlayDinleyici() {
            @Override
            public void olayOlustu(OlayKaydi olay) {
                olaylar.add(olay);
            }
        });
        simulasyon = new SimulasyonServisi(servis, 1);
        simulasyon.setYeniGelisAktif(false);

        alan = servis.alanEkle("Test Parkı", "Kadıköy", 100, 40.98, 29.03);
        for (int i = 0; i < 4; i++) {
            String tc = KisiUretici.tcTamamla(String.valueOf(200000000 + i));
            servis.afetzedeKaydet(new Afetzede(tc, "Kişi", "Test", 30, null, OncelikDurumu.NORMAL), alan);
        }
        olaylar.clear();
    }

    @AfterEach
    void temizle() {
        vt.kapat();
        dosya.delete();
    }

    private int olaySay(OlayTuru tur) {
        int sayac = 0;
        for (OlayKaydi o : olaylar) {
            if (o.getTur() == tur) {
                sayac++;
            }
        }
        return sayac;
    }

    @Test
    void zamanHerAdimdaBirSaatIlerler() {
        simulasyon.birSaatIlerlet();
        simulasyon.birSaatIlerlet();
        assertEquals(LocalDateTime.of(2026, 11, 23, 12, 0), servis.getSimZaman());
        assertEquals(2, simulasyon.getGecenSaat());
    }

    @Test
    void stokSaatlikAzalirVeKritikUyarisiSadeceBirKezVerilir() throws Exception {
        // 4 kişi x 3 litre/gün = saatte 0.5 litre. 10 litre 20 saat yeter, 8 saat sonra 12 saatin altına iner
        GidaStok su = new GidaStok("Su", 10, "litre", 3, LocalDate.of(2027, 1, 1));
        servis.stokEkle(su, alan);

        for (int i = 0; i < 7; i++) {
            simulasyon.birSaatIlerlet();
        }
        assertEquals(6.5, su.getMiktar(), 0.001);
        assertEquals(0, olaySay(OlayTuru.KRITIK_STOK));

        for (int i = 0; i < 5; i++) {
            simulasyon.birSaatIlerlet();
        }
        assertEquals(1, olaySay(OlayTuru.KRITIK_STOK));
    }

    @Test
    void stokEkleninceKritikUyarisiSifirlanir() throws Exception {
        GidaStok su = new GidaStok("Su", 5, "litre", 3, LocalDate.of(2027, 1, 1));
        servis.stokEkle(su, alan);
        simulasyon.birSaatIlerlet();
        assertEquals(1, olaySay(OlayTuru.KRITIK_STOK));

        servis.stokArttir(su, 100, alan);
        simulasyon.birSaatIlerlet();
        assertEquals(1, olaySay(OlayTuru.KRITIK_STOK));

        su.dagit(su.getMiktar() - 2);
        simulasyon.birSaatIlerlet();
        assertEquals(2, olaySay(OlayTuru.KRITIK_STOK));
    }

    @Test
    void stokBitinceTukendiUyarisiVerilir() throws Exception {
        servis.stokEkle(new GidaStok("Ekmek", 0.5, "adet", 2, LocalDate.of(2027, 1, 1)), alan);
        simulasyon.birSaatIlerlet();
        simulasyon.birSaatIlerlet();
        assertEquals(1, olaySay(OlayTuru.STOK_TUKENDI));
    }

    @Test
    void yaraliVarDoktorYoksaUyariVerilir() throws Exception {
        servis.afetzedeKaydet(new Afetzede("62601815964", "Hasan", "Demir", 50, null, OncelikDurumu.YARALI), alan);
        simulasyon.birSaatIlerlet();
        assertEquals(1, olaySay(OlayTuru.PERSONEL_UYARISI));

        SaglikPersoneli doktor = new SaglikPersoneli("18301661332", "Deniz", "Aksoy", 38, "05321112233", SaglikPersoneli.Unvan.DOKTOR);
        doktor.setNobette(true);
        servis.gorevliEkle(doktor, alan);
        simulasyon.birSaatIlerlet();
        simulasyon.birSaatIlerlet();
        assertEquals(1, olaySay(OlayTuru.PERSONEL_UYARISI));
    }

    @Test
    void onIkiSaatCalisanGonulluIcinUyariVerilir() throws Exception {
        Gonullu g = new Gonullu("70308246202", "Ece", "Tan", 21, "05354445566", GorevAlani.KAYIT);
        servis.gorevliEkle(g, alan);
        for (int i = 0; i < 11; i++) {
            simulasyon.birSaatIlerlet();
        }
        assertEquals(0, olaySay(OlayTuru.PERSONEL_UYARISI));
        simulasyon.birSaatIlerlet();
        assertEquals(1, olaySay(OlayTuru.PERSONEL_UYARISI));
    }

    @Test
    void sabahSekizdeSktKontrolEdilirGonulluSayaciKendiligindenSifirlanmaz() throws Exception {
        Gonullu g = new Gonullu("70308246202", "Ece", "Tan", 21, "05354445566", GorevAlani.KAYIT);
        servis.gorevliEkle(g, alan);
        servis.stokEkle(new GidaStok("Ekmek", 500, "adet", 2, LocalDate.of(2026, 11, 25)), alan);

        // 10:00'dan ertesi gün 08:00'a 22 saat
        for (int i = 0; i < 22; i++) {
            simulasyon.birSaatIlerlet();
        }
        assertEquals(8, servis.getSimZaman().getHour());
        assertEquals(1, olaySay(OlayTuru.SKT_UYARISI));
        // Gece boyunca dinlenmeden çalışan gönüllünün sayacı sabah kendiliğinden sıfırlanmaz
        assertEquals(22, g.getCalistigiSaat());
        assertTrue(g.dinlenmeliMi());
    }

    @Test
    void gonulluUyarisiHerGunTekrarlanmazDinleninceSifirlanir() throws Exception {
        Gonullu g = new Gonullu("70308246202", "Ece", "Tan", 21, "05354445566", GorevAlani.KAYIT);
        servis.gorevliEkle(g, alan);
        for (int i = 0; i < 36; i++) {
            simulasyon.birSaatIlerlet();
        }
        // 36 saat boyunca dinlenmeyen gönüllü için tek uyarı verilir, her akşam yeniden verilmez
        assertEquals(1, olaySay(OlayTuru.PERSONEL_UYARISI));

        g.vardiyaSifirla(); // Görevliler sekmesindeki "Dinlendi" düğmesi
        for (int i = 0; i < 11; i++) {
            simulasyon.birSaatIlerlet();
        }
        assertEquals(1, olaySay(OlayTuru.PERSONEL_UYARISI));
        simulasyon.birSaatIlerlet();
        assertEquals(2, olaySay(OlayTuru.PERSONEL_UYARISI));
    }

    @Test
    void ornekVeriIleUzunSimulasyonHatasizCalisir() throws Exception {
        vt.kapat();
        dosya.delete();
        vt = new Veritabani(dosya.getAbsolutePath());
        new OrnekVeri(vt).gerekirseYukle();

        servis = new YonetimServisi(vt, LocalDateTime.of(2026, 11, 23, 10, 0));
        servis.dinleyiciEkle(new OlayDinleyici() {
            @Override
            public void olayOlustu(OlayKaydi olay) {
                olaylar.add(olay);
            }
        });
        servis.verileriYukle();
        int baslangic = servis.toplamAfetzedeSayisi();

        simulasyon = new SimulasyonServisi(servis, 42);
        for (int i = 0; i < 72; i++) {
            simulasyon.birSaatIlerlet();
        }

        assertTrue(servis.toplamAfetzedeSayisi() > baslangic);
        assertTrue(olaySay(OlayTuru.KRITIK_STOK) > 0);
        assertTrue(olaySay(OlayTuru.KAYIP_ESLESME) >= 1);
        assertTrue(olaySay(OlayTuru.YONLENDIRME) > 0);
        assertTrue(servis.toplamAfetzedeSayisi() <= servis.toplamKapasite());
    }

    @Test
    void tarihiGecenGidaGeceYarisiDagitimdanCekilir() throws Exception {
        // Simülasyon 23.11.2026 10:00'da başlıyor, ekmeğin son günü bugün
        GidaStok ekmek = new GidaStok("Ekmek", 100, "adet", 2, LocalDate.of(2026, 11, 23));
        servis.stokEkle(ekmek, alan);
        for (int i = 0; i < 13; i++) {
            simulasyon.birSaatIlerlet(); // 23:00'a kadar normal tüketilir
        }
        assertTrue(ekmek.getMiktar() > 90);
        assertEquals(0, olaySay(OlayTuru.STOK_TUKENDI));

        simulasyon.birSaatIlerlet(); // 24.11.2026 00:00
        assertEquals(0, ekmek.getMiktar(), 0.001);
        assertEquals(1, olaySay(OlayTuru.SKT_UYARISI));
        assertEquals(1, olaySay(OlayTuru.STOK_TUKENDI));

        // Sonraki saatlerde aynı ürün için tekrar uyarı verilmez
        simulasyon.birSaatIlerlet();
        assertEquals(1, olaySay(OlayTuru.SKT_UYARISI));
    }
}
