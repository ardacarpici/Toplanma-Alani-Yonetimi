package tr.edu.dogus.toplanma.db;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import tr.edu.dogus.toplanma.exception.VeritabaniException;
import tr.edu.dogus.toplanma.model.*;

import java.io.File;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.Statement;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class VeritabaniTest {

    private File dosya;
    private Veritabani vt;
    private ToplanmaAlani alan;

    @BeforeEach
    void hazirla() throws Exception {
        dosya = File.createTempFile("toplanma_test", ".db");
        vt = new Veritabani(dosya.getAbsolutePath());
        alan = new ToplanmaAlani("Test Parkı", "Kadıköy", 50, 40.98, 29.03);
        new AlanDao(vt).ekle(alan);
    }

    @AfterEach
    void temizle() {
        vt.kapat();
        dosya.delete();
    }

    @Test
    void alanKaydedilipOkunur() throws Exception {
        assertTrue(alan.getId() > 0);
        List<ToplanmaAlani> alanlar = new AlanDao(vt).tumunuGetir();
        assertEquals(1, alanlar.size());
        assertEquals("Test Parkı", alanlar.get(0).getAd());
        assertEquals(50, alanlar.get(0).getKapasite());
    }

    @Test
    void ayniIsimdeIkinciAlanEklenemez() throws Exception {
        ToplanmaAlani ayni = new ToplanmaAlani("Test Parkı", "Üsküdar", 10, 41, 29);
        assertThrows(VeritabaniException.class, () -> new AlanDao(vt).ekle(ayni));
    }

    @Test
    void afetzedeKaydedilipOkunur() throws Exception {
        AfetzedeDao dao = new AfetzedeDao(vt);
        LocalDateTime zaman = LocalDateTime.of(2026, 11, 20, 14, 30);
        dao.ekle(new Afetzede("62601815964", "Ayşe", "Kaya", 70, "05321234567", OncelikDurumu.YASLI, zaman), alan.getId());

        Afetzede okunan = dao.alanaGoreGetir(alan.getId()).get(0);
        assertEquals("Ayşe Kaya", okunan.getAdSoyad());
        assertEquals(OncelikDurumu.YASLI, okunan.getDurum());
        assertEquals(zaman, okunan.getKayitZamani());
    }

    @Test
    void ayniKisiIkiAlandaOlamaz() throws Exception {
        ToplanmaAlani ikinci = new ToplanmaAlani("İkinci Park", "Üsküdar", 10, 41, 29);
        new AlanDao(vt).ekle(ikinci);

        AfetzedeDao dao = new AfetzedeDao(vt);
        dao.ekle(new Afetzede("62601815964", "Ali", "Kaya", 30, null, OncelikDurumu.NORMAL), alan.getId());
        VeritabaniException hata = assertThrows(VeritabaniException.class, () ->
                dao.ekle(new Afetzede("62601815964", "Ali", "Kaya", 30, null, OncelikDurumu.NORMAL), ikinci.getId()));
        assertTrue(hata.getMessage().contains("zaten kayıtlı"));
    }

    @Test
    void stokTurleriDogruSiniftaGeriGelir() throws Exception {
        StokDao dao = new StokDao(vt);
        dao.ekle(new GidaStok("Su", 100, "litre", 3, LocalDate.of(2027, 5, 1)), alan.getId());
        dao.ekle(new SaglikStok("Sargı Bezi", 20, "rulo", 0.1, false), alan.getId());
        dao.ekle(new BarinmaStok("Çadır", 8, "adet", 5), alan.getId());

        List<Stok> stoklar = dao.alanaGoreGetir(alan.getId());
        assertEquals(3, stoklar.size());

        int gida = 0, saglik = 0, barinma = 0;
        for (Stok s : stoklar) {
            if (s instanceof GidaStok) gida++;
            if (s instanceof SaglikStok) saglik++;
            if (s instanceof BarinmaStok) barinma++;
        }
        assertEquals(1, gida);
        assertEquals(1, saglik);
        assertEquals(1, barinma);
    }

    @Test
    void stokMiktariGuncellenir() throws Exception {
        StokDao dao = new StokDao(vt);
        GidaStok su = new GidaStok("Su", 100, "litre", 3, LocalDate.of(2027, 5, 1));
        dao.ekle(su, alan.getId());
        su.dagit(30);
        dao.miktarGuncelle(su);

        assertEquals(70.0, dao.alanaGoreGetir(alan.getId()).get(0).getMiktar(), 0.001);
    }

    @Test
    void gorevlilerTipineGoreOkunur() throws Exception {
        GorevliDao dao = new GorevliDao(vt);
        SaglikPersoneli doktor = new SaglikPersoneli("18301661332", "Deniz", "Aksoy", 38, "05321112233", SaglikPersoneli.Unvan.DOKTOR);
        doktor.setNobette(true);
        dao.ekle(doktor, alan.getId());
        dao.ekle(new Gonullu("28609139020", "Ece", "Tan", 21, "05354445566", GorevAlani.KAYIT), alan.getId());

        List<Kisi> gorevliler = dao.alanaGoreGetir(alan.getId());
        assertEquals(2, gorevliler.size());
        for (Kisi k : gorevliler) {
            if (k instanceof SaglikPersoneli) {
                assertTrue(((SaglikPersoneli) k).isNobette());
            } else {
                assertEquals(GorevAlani.KAYIT, ((Gonullu) k).getGorevAlani());
            }
        }
    }

    @Test
    void alanSilininceBagliKayitlarDaSilinir() throws Exception {
        new AfetzedeDao(vt).ekle(new Afetzede("62601815964", "Ali", "Kaya", 30, null, OncelikDurumu.NORMAL), alan.getId());
        new StokDao(vt).ekle(new BarinmaStok("Çadır", 8, "adet", 5), alan.getId());

        new AlanDao(vt).sil(alan.getId());

        assertTrue(new AfetzedeDao(vt).alanaGoreGetir(alan.getId()).isEmpty());
        assertTrue(new StokDao(vt).alanaGoreGetir(alan.getId()).isEmpty());
    }

    @Test
    void kayipIlaniBulunduOlarakKaydedilir() throws Exception {
        KayipIlaniDao dao = new KayipIlaniDao(vt);
        KayipIlani ilan = new KayipIlani("Ayşe Kaya", null, "Mehmet Kaya", "05321234567");
        dao.ekle(ilan);
        ilan.bulunduOlarakIsaretle("62601815964", "Test Parkı");
        dao.bulunduKaydet(ilan);

        KayipIlani okunan = dao.tumunuGetir().get(0);
        assertTrue(okunan.isBulundu());
        assertEquals("Test Parkı", okunan.getBulunduguAlan());
        assertEquals("62601815964", okunan.getBulunanTc());
    }

    @Test
    void eskiSurumVeritabaniAcilincaEksikSutunEklenir() throws Exception {
        // Önceki sürümde kayip_ilani tablosunda bulunan_tc sütunu yoktu
        File eski = File.createTempFile("eski_surum", ".db");
        try (Connection c = DriverManager.getConnection("jdbc:sqlite:" + eski.getAbsolutePath());
             Statement st = c.createStatement()) {
            st.execute("CREATE TABLE kayip_ilani (id INTEGER PRIMARY KEY AUTOINCREMENT,"
                    + " aranan_ad_soyad TEXT NOT NULL, aranan_tc TEXT, ilan_veren_ad_soyad TEXT NOT NULL,"
                    + " ilan_veren_telefon TEXT NOT NULL, ilan_zamani TEXT NOT NULL,"
                    + " bulundu INTEGER NOT NULL DEFAULT 0, bulundugu_alan TEXT)");
            st.execute("INSERT INTO kayip_ilani (aranan_ad_soyad, aranan_tc, ilan_veren_ad_soyad,"
                    + " ilan_veren_telefon, ilan_zamani, bulundu, bulundugu_alan) VALUES ('Ali Kaya',"
                    + " '62601815964', 'Ayşe Kaya', '05321234567', '2026-12-01T10:00', 1, 'Test Parkı')");
        }

        Veritabani eskiVt = new Veritabani(eski.getAbsolutePath());
        try {
            KayipIlani ilan = new KayipIlaniDao(eskiVt).tumunuGetir().get(0);
            assertTrue(ilan.isBulundu());
            // TC ile açılmış eski ilanda bulunan kişi, aranan kişidir
            assertEquals("62601815964", ilan.getBulunanTc());
        } finally {
            eskiVt.kapat();
            eski.delete();
        }
    }

    @Test
    void olaylarSondanBasaListelenir() throws Exception {
        OlayDao dao = new OlayDao(vt);
        dao.ekle(new OlayKaydi(LocalDateTime.now(), alan.getId(), OlayTuru.BILGI, "ilk"));
        dao.ekle(new OlayKaydi(LocalDateTime.now(), 0, OlayTuru.KRITIK_STOK, "ikinci"));

        List<OlayKaydi> olaylar = dao.sonOlaylar(10);
        assertEquals("ikinci", olaylar.get(0).getMesaj());
        assertEquals(0, olaylar.get(0).getAlanId());
    }

    @Test
    void ornekVeriBirKezYuklenir() throws Exception {
        new AlanDao(vt).sil(alan.getId());
        OrnekVeri ornek = new OrnekVeri(vt);
        assertTrue(ornek.gerekirseYukle());
        assertFalse(ornek.gerekirseYukle());
        assertEquals(4, new AlanDao(vt).alanSayisi());
    }
}
