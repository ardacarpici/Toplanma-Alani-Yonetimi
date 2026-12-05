package tr.edu.dogus.toplanma.servis;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import tr.edu.dogus.toplanma.db.Veritabani;
import tr.edu.dogus.toplanma.exception.GecersizVeriException;
import tr.edu.dogus.toplanma.exception.KapasiteDoluException;
import tr.edu.dogus.toplanma.exception.VeritabaniException;
import tr.edu.dogus.toplanma.exception.YetersizStokException;
import tr.edu.dogus.toplanma.model.*;
import tr.edu.dogus.toplanma.util.KisiUretici;

import java.io.File;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class YonetimServisiTest {

    private File dosya;
    private Veritabani vt;
    private YonetimServisi servis;
    private ToplanmaAlani kadikoy;
    private ToplanmaAlani uskudar;
    private ToplanmaAlani maltepe;
    private final List<OlayKaydi> olaylar = new ArrayList<>();
    private int tcNo = 100000000;

    @BeforeEach
    void hazirla() throws Exception {
        dosya = File.createTempFile("servis_test", ".db");
        vt = new Veritabani(dosya.getAbsolutePath());
        servis = new YonetimServisi(vt, LocalDateTime.of(2026, 11, 23, 9, 0));
        servis.dinleyiciEkle(new OlayDinleyici() {
            @Override
            public void olayOlustu(OlayKaydi olay) {
                olaylar.add(olay);
            }
        });
        kadikoy = servis.alanEkle("Yoğurtçu Parkı", "Kadıköy", 10, 40.9837, 29.0305);
        uskudar = servis.alanEkle("Üsküdar Meydanı", "Üsküdar", 10, 41.0260, 29.0150);
        maltepe = servis.alanEkle("Maltepe Dolgu Alanı", "Maltepe", 10, 40.9205, 29.1310);
        olaylar.clear();
    }

    @AfterEach
    void temizle() {
        vt.kapat();
        dosya.delete();
    }

    private Afetzede kisi(OncelikDurumu durum) throws GecersizVeriException {
        tcNo++;
        int yas = 30;
        if (durum == OncelikDurumu.YASLI) {
            yas = 70;
        }
        return new Afetzede(KisiUretici.tcTamamla(String.valueOf(tcNo)), "Kişi", "No" + tcNo, yas, null, durum);
    }

    private void doldur(ToplanmaAlani alan, int adet) throws Exception {
        for (int i = 0; i < adet; i++) {
            servis.afetzedeKaydet(kisi(OncelikDurumu.NORMAL), alan);
        }
    }

    @Test
    void bosAlanaNormalKayitYapilir() throws Exception {
        ToplanmaAlani yerlestigi = servis.afetzedeKaydet(kisi(OncelikDurumu.NORMAL), kadikoy);
        assertSame(kadikoy, yerlestigi);
        assertEquals(1, kadikoy.getKisiSayisi());
    }

    @Test
    void yuzdeDoksanDoluAlandanNormalKisiEnYakinAlanaYonlendirilir() throws Exception {
        doldur(kadikoy, 9);
        ToplanmaAlani yerlestigi = servis.afetzedeKaydet(kisi(OncelikDurumu.NORMAL), kadikoy);

        // Kadıköy'e Üsküdar (~4.7 km) Maltepe'den (~10 km) daha yakın
        assertSame(uskudar, yerlestigi);
        assertEquals(OlayTuru.YONLENDIRME, olaylar.get(olaylar.size() - 1).getTur());
    }

    @Test
    void yuzdeDoksanDoluAlanaOncelikliKisiKabulEdilir() throws Exception {
        doldur(kadikoy, 9);
        ToplanmaAlani yerlestigi = servis.afetzedeKaydet(kisi(OncelikDurumu.YARALI), kadikoy);
        assertSame(kadikoy, yerlestigi);
        assertTrue(kadikoy.doluMu());
    }

    @Test
    void enYakinAlanDaDoluysaBirSonrakineGider() throws Exception {
        doldur(kadikoy, 9);
        doldur(uskudar, 9);
        ToplanmaAlani yerlestigi = servis.afetzedeKaydet(kisi(OncelikDurumu.NORMAL), kadikoy);
        assertSame(maltepe, yerlestigi);
    }

    @Test
    void butunAlanlarDoluysaHataVerir() throws Exception {
        doldur(kadikoy, 9);
        doldur(uskudar, 9);
        doldur(maltepe, 9);
        assertThrows(KapasiteDoluException.class, () -> servis.afetzedeKaydet(kisi(OncelikDurumu.NORMAL), kadikoy));
    }

    @Test
    void ayniKisiFarkliAlanaKaydedilemez() throws Exception {
        Afetzede a = kisi(OncelikDurumu.NORMAL);
        servis.afetzedeKaydet(a, kadikoy);
        GecersizVeriException hata = assertThrows(GecersizVeriException.class, () -> servis.afetzedeKaydet(a, uskudar));
        assertTrue(hata.getMessage().contains("Yoğurtçu Parkı"));
    }

    @Test
    void ayniIsimdeAlanEklenemez() {
        assertThrows(GecersizVeriException.class, () -> servis.alanEkle("YOĞURTÇU PARKI", "Kadıköy", 5, 41, 29));
    }

    @Test
    void ilanAcildiktanSonraGelenKisiOlasiEslesmeOlarakBildirilirTeyitleKapanir() throws Exception {
        servis.kayipIlaniEkle(new KayipIlani("Ayşe Işık", null, "Mehmet Işık", "05321234567"));
        Afetzede ayse = new Afetzede("62601815964", "AYŞE", "IŞIK", 30, null, OncelikDurumu.NORMAL);
        servis.afetzedeKaydet(ayse, uskudar);

        KayipIlani ilan = servis.getKayipIlanlari().get(0);
        // Sadece isimle yapılan eşleşme kesin değildir, ilan görevli teyidine kadar açık kalır
        assertFalse(ilan.isBulundu());
        assertEquals(OlayTuru.KAYIP_ESLESME, olaylar.get(olaylar.size() - 1).getTur());
        assertTrue(olaylar.get(olaylar.size() - 1).getMesaj().startsWith("Olası eşleşme"));
        assertEquals(1, servis.olasiEslesmeler(ilan).size());

        servis.ilaniTeyitEtVeKapat(ilan, ayse);
        assertTrue(ilan.isBulundu());
        assertEquals("Üsküdar Meydanı", ilan.getBulunduguAlan());
        assertThrows(GecersizVeriException.class, () -> servis.ilaniTeyitEtVeKapat(ilan, ayse));
    }

    @Test
    void ayniIsimliBaskaKisiIlaniKapatmaz() throws Exception {
        servis.kayipIlaniEkle(new KayipIlani("Ahmet Yılmaz", null, "Ayşe Yılmaz", "05321234567"));
        servis.afetzedeKaydet(new Afetzede("62601815964", "Ahmet", "Yılmaz", 70, null, OncelikDurumu.YASLI), kadikoy);
        olaylar.clear();

        // Aranan asıl kişi (aynı isimde bir çocuk) sonradan gelince yine bildirim verilmeli
        servis.afetzedeKaydet(new Afetzede("18301661332", "Ahmet", "Yılmaz", 8, null, OncelikDurumu.COCUK), uskudar);
        assertEquals(1, olaylar.size());
        assertEquals(OlayTuru.KAYIP_ESLESME, olaylar.get(0).getTur());
        assertEquals(2, servis.olasiEslesmeler(servis.getKayipIlanlari().get(0)).size());
    }

    @Test
    void eslesmeyenKisiIleIlanKapatilamaz() throws Exception {
        servis.kayipIlaniEkle(new KayipIlani("Zeynep Kaya", null, "Ali Kaya", "05321234567"));
        Afetzede baskasi = new Afetzede("62601815964", "Elif", "Kaya", 30, null, OncelikDurumu.NORMAL);
        servis.afetzedeKaydet(baskasi, kadikoy);
        KayipIlani ilan = servis.getKayipIlanlari().get(0);
        assertThrows(GecersizVeriException.class, () -> servis.ilaniTeyitEtVeKapat(ilan, baskasi));
        assertFalse(ilan.isBulundu());
    }

    @Test
    void kayitliKisiIcinIlanAcilincaHemenBulunur() throws Exception {
        Afetzede ali = new Afetzede("18301661332", "Ali", "Demir", 40, null, OncelikDurumu.NORMAL);
        servis.afetzedeKaydet(ali, maltepe);

        ToplanmaAlani bulunan = servis.kayipIlaniEkle(new KayipIlani("Ali Demir", "18301661332", "Veli Demir", "05551234567"));
        assertSame(maltepe, bulunan);
        assertTrue(olaylar.get(olaylar.size() - 1).getMesaj().startsWith("Kesin eşleşme"));
    }

    @Test
    void tasimaVeAyrilmaCalisir() throws Exception {
        Afetzede a = kisi(OncelikDurumu.NORMAL);
        servis.afetzedeKaydet(a, kadikoy);
        servis.afetzedeTasi(a.getTcKimlikNo(), maltepe);
        assertSame(maltepe, servis.afetzedeninAlani(a.getTcKimlikNo()));

        servis.afetzedeAyrildi(a.getTcKimlikNo());
        assertNull(servis.afetzedeninAlani(a.getTcKimlikNo()));
        assertThrows(GecersizVeriException.class, () -> servis.afetzedeAyrildi(a.getTcKimlikNo()));
    }

    @Test
    void tasimaIleOncelikKuraliAsilamaz() throws Exception {
        doldur(kadikoy, 9);
        Afetzede normal = kisi(OncelikDurumu.NORMAL);
        servis.afetzedeKaydet(normal, uskudar);
        // %90 dolu alana normal kişi kayıtla giremediği gibi taşımayla da giremez
        assertThrows(GecersizVeriException.class, () -> servis.afetzedeTasi(normal.getTcKimlikNo(), kadikoy));
        assertSame(uskudar, servis.afetzedeninAlani(normal.getTcKimlikNo()));

        Afetzede yarali = kisi(OncelikDurumu.YARALI);
        servis.afetzedeKaydet(yarali, uskudar);
        servis.afetzedeTasi(yarali.getTcKimlikNo(), kadikoy);
        assertSame(kadikoy, servis.afetzedeninAlani(yarali.getTcKimlikNo()));
    }

    @Test
    void sayiOlmayanMiktarStoguBozmaz() throws Exception {
        GidaStok su = new GidaStok("Su", 10, "litre", 3, LocalDate.of(2027, 1, 1));
        servis.stokEkle(su, kadikoy);
        assertThrows(GecersizVeriException.class, () -> servis.stokArttir(su, Double.NaN, kadikoy));
        assertThrows(GecersizVeriException.class, () -> servis.stokArttir(su, Double.POSITIVE_INFINITY, kadikoy));
        assertThrows(GecersizVeriException.class, () -> servis.stokDagit(su, Double.NaN, kadikoy));
        assertEquals(10, su.getMiktar(), 0.001);
        assertThrows(GecersizVeriException.class,
                () -> new GidaStok("Ekmek", Double.NaN, "adet", 2, LocalDate.of(2027, 1, 1)));
        assertThrows(GecersizVeriException.class,
                () -> servis.alanEkle("Hatalı Alan", "Kadıköy", 10, Double.NaN, 29.0));
    }

    @Test
    void yetersizStokDagitilamaz() throws Exception {
        GidaStok su = new GidaStok("Su", 10, "litre", 3, LocalDate.of(2027, 1, 1));
        servis.stokEkle(su, kadikoy);
        assertThrows(YetersizStokException.class, () -> servis.stokDagit(su, 50, kadikoy));
        assertThrows(GecersizVeriException.class, () -> servis.stokEkle(new GidaStok("su", 5, "litre", 3, LocalDate.of(2027, 1, 1)), kadikoy));
    }

    @Test
    void kapasiteMevcutKisidenAzaDusurulemez() throws Exception {
        doldur(kadikoy, 5);
        assertThrows(GecersizVeriException.class, () -> servis.kapasiteGuncelle(kadikoy, 3));
        assertEquals(10, kadikoy.getKapasite());
    }

    @Test
    void verilerVeritabanindanAynenGeriYuklenir() throws Exception {
        doldur(kadikoy, 4);
        servis.gorevliEkle(new Gonullu("70308246202", "Ece", "Tan", 21, "05354445566", GorevAlani.KAYIT), uskudar);
        servis.stokEkle(new BarinmaStok("Çadır", 5, "adet", 4), maltepe);

        YonetimServisi yeni = new YonetimServisi(vt, LocalDateTime.now());
        yeni.verileriYukle();
        assertEquals(3, yeni.getAlanlar().size());
        assertEquals(4, yeni.toplamAfetzedeSayisi());

        int gorevli = 0;
        int stok = 0;
        for (ToplanmaAlani alan : yeni.getAlanlar()) {
            gorevli += alan.getGorevliler().size();
            stok += alan.getStoklar().size();
        }
        assertEquals(1, gorevli);
        assertEquals(1, stok);
    }

    @Test
    void aramaTcVeIsimleCalisir() throws Exception {
        servis.afetzedeKaydet(new Afetzede("62601815964", "Işıl", "Yıldız", 30, null, OncelikDurumu.NORMAL), kadikoy);
        assertEquals(1, servis.afetzedeAra("ışıl").size());
        assertEquals(1, servis.afetzedeAra("626018").size());
        assertEquals(0, servis.afetzedeAra("   ").size());
    }

    private int olasiEslesmeBildirimiSay() throws Exception {
        int sayac = 0;
        for (OlayKaydi o : servis.sonOlaylar(500)) {
            if (o.getMesaj().startsWith("Olası eşleşme")) {
                sayac++;
            }
        }
        return sayac;
    }

    @Test
    void olasiEslesmeBildirimiHerAcilistaTekrarlanmaz() throws Exception {
        servis.kayipIlaniEkle(new KayipIlani("Leyla Akın", null, "Sinan Akın", "05321234567"));
        servis.afetzedeKaydet(new Afetzede("62601815964", "Leyla", "Akın", 30, null, OncelikDurumu.NORMAL), uskudar);
        assertEquals(1, olasiEslesmeBildirimiSay());

        // Programı üç kez kapatıp açmak gibi: her açılışta veriler veritabanından yeniden yüklenir
        YonetimServisi yeni = null;
        for (int i = 0; i < 3; i++) {
            yeni = new YonetimServisi(vt, LocalDateTime.of(2026, 11, 23, 9, 0));
            yeni.verileriYukle();
        }
        assertEquals(1, olasiEslesmeBildirimiSay());
        // İlan açık kalır, aday teyit için listelenmeye devam eder
        assertFalse(yeni.getKayipIlanlari().get(0).isBulundu());
        assertEquals(1, yeni.olasiEslesmeler(yeni.getKayipIlanlari().get(0)).size());

        // Açılıştan sonra aynı isimle gelen yeni bir kişi ise yine bildirilir
        yeni.afetzedeKaydet(new Afetzede("18301661332", "Leyla", "Akın", 8, null, OncelikDurumu.NORMAL),
                yeni.getAlanlar().get(0));
        assertEquals(2, olasiEslesmeBildirimiSay());
    }

    @Test
    void yuzdeDoksanDoluAlanaRefakatsizCocukVeYasliDaKabulEdilir() throws Exception {
        doldur(kadikoy, 9);
        Afetzede cocuk = new Afetzede("62601815964", "Ali", "Kaya", 9, null, OncelikDurumu.COCUK);
        Afetzede yasli = new Afetzede("18301661332", "Ayşe", "Kaya", 70, null, OncelikDurumu.YASLI);
        Afetzede normal = kisi(OncelikDurumu.NORMAL);

        // İkisinin de puanı 30, ama öncelikli durumdalar; başka alana yönlendirilmezler
        assertTrue(servis.kabulEdebilirMi(kadikoy, yasli));
        assertFalse(servis.kabulEdebilirMi(kadikoy, normal));
        assertSame(kadikoy, servis.afetzedeKaydet(cocuk, kadikoy));
    }

    @Test
    void tarihiGecmisGidaDagitilamazVeStogaAlinamaz() throws Exception {
        // Simülasyon 23.11.2026 09:00'da; son günü bugün olan ekmek henüz dağıtılabilir
        GidaStok ekmek = new GidaStok("Ekmek", 50, "adet", 2, LocalDate.of(2026, 11, 23));
        servis.stokEkle(ekmek, kadikoy);
        servis.stokDagit(ekmek, 10, kadikoy);

        for (int i = 0; i < 15; i++) {
            servis.saatiIlerlet(); // 24.11.2026 00:00, ekmeğin tarihi geçti
        }
        assertThrows(GecersizVeriException.class, () -> servis.stokDagit(ekmek, 5, kadikoy));
        assertThrows(GecersizVeriException.class, () -> servis.stokArttir(ekmek, 5, kadikoy));
        assertEquals(40, ekmek.getMiktar(), 0.001);
        assertThrows(GecersizVeriException.class, () -> servis.stokEkle(
                new GidaStok("Süt", 20, "litre", 1, LocalDate.of(2026, 11, 20)), kadikoy));
    }

    @Test
    void gidaSevkiyatiTarihiGecmisUrunuCekipYeniTarihiKaydeder() throws Exception {
        GidaStok ekmek = new GidaStok("Ekmek", 50, "adet", 2, LocalDate.of(2026, 11, 23));
        servis.stokEkle(ekmek, kadikoy);
        for (int i = 0; i < 15; i++) {
            servis.saatiIlerlet(); // 24.11.2026 00:00
        }

        servis.gidaSevkiyatiEkle(ekmek, 100, LocalDate.of(2026, 11, 27), kadikoy);
        // Tarihi geçen 50 ekmek yenisiyle karışmadan çekildi
        assertEquals(100, ekmek.getMiktar(), 0.001);
        assertEquals(LocalDate.of(2026, 11, 27), ekmek.getSonKullanmaTarihi());
        int sktUyarisi = 0;
        for (OlayKaydi o : olaylar) {
            if (o.getTur() == OlayTuru.SKT_UYARISI && o.getMesaj().contains("dağıtımdan çekildi")) {
                sktUyarisi++;
            }
        }
        assertEquals(1, sktUyarisi);

        // Elde ürün dururken daha geç tarihli parti gelirse erken tarih korunur (önce o tüketilmeli)
        servis.gidaSevkiyatiEkle(ekmek, 30, LocalDate.of(2026, 12, 10), kadikoy);
        assertEquals(130, ekmek.getMiktar(), 0.001);
        assertEquals(LocalDate.of(2026, 11, 27), ekmek.getSonKullanmaTarihi());

        // Tarihi geçmiş parti ve tarihsiz sevkiyat kabul edilmez, stok bozulmaz
        assertThrows(GecersizVeriException.class,
                () -> servis.gidaSevkiyatiEkle(ekmek, 10, LocalDate.of(2026, 11, 20), kadikoy));
        assertThrows(GecersizVeriException.class, () -> servis.gidaSevkiyatiEkle(ekmek, 10, null, kadikoy));
        assertEquals(130, ekmek.getMiktar(), 0.001);

        // Yeni tarih veritabanına da yazıldı
        YonetimServisi yeni = new YonetimServisi(vt, LocalDateTime.of(2026, 11, 24, 0, 0));
        yeni.verileriYukle();
        GidaStok okunan = null;
        for (ToplanmaAlani a : yeni.getAlanlar()) {
            if (a.getAd().equals("Yoğurtçu Parkı")) {
                okunan = (GidaStok) a.stokBul("Ekmek");
            }
        }
        assertEquals(LocalDate.of(2026, 11, 27), okunan.getSonKullanmaTarihi());
        assertEquals(130, okunan.getMiktar(), 0.001);
    }

    @Test
    void bulunanKisiTasininVeyaAyrilincaIlandakiAlanGuncelKalir() throws Exception {
        servis.kayipIlaniEkle(new KayipIlani("Leyla Akın", null, "Sinan Akın", "05321234567"));
        Afetzede leyla = new Afetzede("62601815964", "Leyla", "Akın", 30, null, OncelikDurumu.NORMAL);
        servis.afetzedeKaydet(leyla, uskudar);
        KayipIlani ilan = servis.getKayipIlanlari().get(0);
        servis.ilaniTeyitEtVeKapat(ilan, leyla);
        assertEquals("Üsküdar Meydanı", servis.bulunanKisininAlani(ilan));

        servis.afetzedeTasi(leyla.getTcKimlikNo(), maltepe);
        assertEquals("Maltepe Dolgu Alanı", servis.bulunanKisininAlani(ilan));

        // Program kapatılıp açılınca da kimin bulunduğu bilinir
        YonetimServisi yeni = new YonetimServisi(vt, LocalDateTime.of(2026, 11, 23, 9, 0));
        yeni.verileriYukle();
        assertEquals("Maltepe Dolgu Alanı", yeni.bulunanKisininAlani(yeni.getKayipIlanlari().get(0)));

        servis.afetzedeAyrildi(leyla.getTcKimlikNo());
        assertEquals("Alandan ayrıldı", servis.bulunanKisininAlani(ilan));
    }

    @Test
    void veritabaniHatasindaStokDegisiklikleriGeriAlinir() throws Exception {
        GidaStok su = new GidaStok("Su", 10, "litre", 3, LocalDate.of(2027, 1, 1));
        BarinmaStok cadir = new BarinmaStok("Çadır", 5, "adet", 4);
        servis.stokEkle(su, kadikoy);
        servis.stokEkle(cadir, kadikoy);
        olaylar.clear();

        vt.kapat(); // veritabanı bağlantısı koptu
        assertThrows(VeritabaniException.class, () -> servis.stokArttir(cadir, 3, kadikoy));
        assertThrows(VeritabaniException.class, () -> servis.stokDagit(cadir, 2, kadikoy));
        assertThrows(VeritabaniException.class,
                () -> servis.gidaSevkiyatiEkle(su, 20, LocalDate.of(2026, 12, 15), kadikoy));

        // Ekranda görünen değerler veritabanındakiyle aynı kalmalı, olmamış işlem için bildirim düşmemeli
        assertEquals(5, cadir.getMiktar(), 0.001);
        assertEquals(10, su.getMiktar(), 0.001);
        assertEquals(LocalDate.of(2027, 1, 1), su.getSonKullanmaTarihi());
        assertTrue(olaylar.isEmpty());
    }

    @Test
    void veritabaniHatasindaGorevliDegisiklikleriGeriAlinir() throws Exception {
        SaglikPersoneli doktor = new SaglikPersoneli("18301661332", "Deniz", "Aksoy", 38, "05321112233",
                SaglikPersoneli.Unvan.DOKTOR);
        doktor.setNobette(true);
        Gonullu gonullu = new Gonullu("70308246202", "Ece", "Tan", 21, "05354445566", GorevAlani.KAYIT);
        servis.gorevliEkle(doktor, kadikoy);
        servis.gorevliEkle(gonullu, kadikoy);

        gonullu.saatEkle(9);
        servis.nobetDurumunuDegistir(doktor);
        servis.gonulluDinlendi(gonullu);
        assertFalse(doktor.isNobette());
        assertEquals(0, gonullu.getCalistigiSaat());

        gonullu.saatEkle(5);
        vt.kapat();
        assertThrows(VeritabaniException.class, () -> servis.nobetDurumunuDegistir(doktor));
        assertThrows(VeritabaniException.class, () -> servis.gonulluDinlendi(gonullu));
        assertFalse(doktor.isNobette());
        assertEquals(5, gonullu.getCalistigiSaat());
    }

    @Test
    void kaydedilemeyenKisiIcinYonlendirmeBildirimiVerilmez() throws Exception {
        doldur(kadikoy, 9);
        Afetzede normal = kisi(OncelikDurumu.NORMAL);
        olaylar.clear();

        vt.kapat();
        assertThrows(VeritabaniException.class, () -> servis.afetzedeKaydet(normal, kadikoy));
        // Kişi hiçbir alana yerleşmediyse "yönlendirildi" bildirimi de düşmemeli
        assertTrue(olaylar.isEmpty());
        assertNull(servis.afetzedeninAlani(normal.getTcKimlikNo()));
    }

    @Test
    void dagitimBildirimAkisinaDuser() throws Exception {
        GidaStok su = new GidaStok("Su", 10, "litre", 3, LocalDate.of(2027, 1, 1));
        servis.stokEkle(su, kadikoy);
        servis.stokDagit(su, 4, kadikoy);

        OlayKaydi son = olaylar.get(olaylar.size() - 1);
        assertEquals(OlayTuru.BILGI, son.getTur());
        assertEquals(kadikoy.getId(), son.getAlanId());
        assertTrue(son.getMesaj().contains("Su dağıtıldı"));
        assertEquals(6, su.getMiktar(), 0.001);
    }
}
