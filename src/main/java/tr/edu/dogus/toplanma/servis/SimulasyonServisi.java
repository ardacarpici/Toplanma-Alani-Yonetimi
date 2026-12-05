package tr.edu.dogus.toplanma.servis;

import tr.edu.dogus.toplanma.exception.GecersizVeriException;
import tr.edu.dogus.toplanma.exception.KapasiteDoluException;
import tr.edu.dogus.toplanma.exception.VeritabaniException;
import tr.edu.dogus.toplanma.model.Afetzede;
import tr.edu.dogus.toplanma.model.BarinmaStok;
import tr.edu.dogus.toplanma.model.GidaStok;
import tr.edu.dogus.toplanma.model.Gonullu;
import tr.edu.dogus.toplanma.model.Kisi;
import tr.edu.dogus.toplanma.model.OlayTuru;
import tr.edu.dogus.toplanma.model.Stok;
import tr.edu.dogus.toplanma.model.ToplanmaAlani;
import tr.edu.dogus.toplanma.util.KisiUretici;

import java.time.LocalDate;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;

// Her çağrıldığında sistemi 1 saat ileri alır ve saatlik otomatik kuralları çalıştırır.
// Arayüzdeki zamanlayıcı bu sınıfın birSaatIlerlet() metodunu belirli aralıklarla çağırıyor.
public class SimulasyonServisi {

    public static final int SKT_KONTROL_SAATI = 8;
    public static final int GUN_SONU_RAPOR_SAATI = 20;
    public static final int SAATLIK_MAKS_YENI_GELIS = 3;

    private final YonetimServisi yonetim;
    private final KisiUretici uretici;
    private final Random rastgele;

    // Aynı uyarı her saat tekrar tekrar düşmesin diye verilen uyarılar burada tutuluyor.
    // Durum düzelince (ör. stok eklenince) anahtar silinir, sorun tekrar oluşursa yeniden uyarı verilir.
    private final Set<String> verilenUyarilar = new HashSet<>();

    private boolean yeniGelisAktif = true;
    private int gecenSaat = 0;

    public SimulasyonServisi(YonetimServisi yonetim, long tohum) {
        this.yonetim = yonetim;
        this.uretici = new KisiUretici(tohum);
        this.rastgele = new Random(tohum);
    }

    public void birSaatIlerlet() {
        yonetim.saatiIlerlet();
        gecenSaat++;
        int saat = yonetim.getSimZaman().getHour();
        LocalDate bugun = yonetim.getSimZaman().toLocalDate();

        if (yeniGelisAktif) {
            yeniGelenleriKaydet();
        }

        for (ToplanmaAlani alan : yonetim.getAlanlar()) {
            sktGecenGidalariCek(alan);
            stoklariTuket(alan);
            stokUyarilariniKontrolEt(alan);
            gonulluVardiyalariniKontrolEt(alan);
            saglikPersoneliniKontrolEt(alan);
            dolulukKontrolEt(alan);

            switch (saat) {
                case SKT_KONTROL_SAATI:
                    sonKullanmaTarihleriniKontrolEt(alan, bugun);
                    break;
                case GUN_SONU_RAPOR_SAATI:
                    gunSonuRaporu(alan);
                    break;
                default:
                    break;
            }
        }
    }

    private void yeniGelenleriKaydet() {
        List<ToplanmaAlani> alanlar = yonetim.getAlanlar();
        if (alanlar.isEmpty()) {
            return;
        }
        int gelenSayisi = rastgele.nextInt(SAATLIK_MAKS_YENI_GELIS + 1);
        for (int i = 0; i < gelenSayisi; i++) {
            ToplanmaAlani istenen = alanlar.get(rastgele.nextInt(alanlar.size()));
            try {
                Afetzede yeni = uretici.rastgeleAfetzede(yonetim.getSimZaman());
                yonetim.afetzedeKaydet(yeni, istenen);
                uyar("tum_alanlar_dolu", false, 0, null, null);
            } catch (KapasiteDoluException e) {
                uyar("tum_alanlar_dolu", true, 0, OlayTuru.YONLENDIRME, e.getMessage());
            } catch (GecersizVeriException | VeritabaniException e) {
                // Rastgele üretilen TC'nin çakışması gibi nadir durumlar, bu kişi atlanır
                System.err.println("Simülasyon kaydı atlandı: " + e.getMessage());
            }
        }
    }

    // Son kullanma tarihi geçen gıda o saatten itibaren tüketilmez ve dağıtılmaz, elde kalanı çekilir.
    // Stok sıfırlandığı için hemen ardından "tükendi" uyarısı da düşer ve yeni sevkiyat istenir.
    private void sktGecenGidalariCek(ToplanmaAlani alan) {
        for (Stok stok : alan.getStoklar()) {
            if (stok instanceof GidaStok) {
                yonetim.sktGecenGidayiCek((GidaStok) stok, alan);
            }
        }
    }

    private void stoklariTuket(ToplanmaAlani alan) {
        int kisiSayisi = alan.getKisiSayisi();
        for (Stok stok : alan.getStoklar()) {
            double tuketilen = stok.otomatikTuket(kisiSayisi);
            if (tuketilen > 0) {
                try {
                    yonetim.stokKaydet(stok);
                } catch (VeritabaniException e) {
                    System.err.println(e.getMessage());
                }
            }
        }
    }

    private void stokUyarilariniKontrolEt(ToplanmaAlani alan) {
        int kisiSayisi = alan.getKisiSayisi();
        for (Stok stok : alan.getStoklar()) {
            String anahtar = alan.getId() + "_stok_" + stok.getId();

            if (stok.tukendiMi()) {
                uyar(anahtar + "_bitti", true, alan.getId(), OlayTuru.STOK_TUKENDI,
                        alan.getAd() + ": " + stok.getAd() + " stoğu tükendi! Acil sevkiyat gerekli.");
            } else {
                uyar(anahtar + "_bitti", false, alan.getId(), null, null);
            }

            boolean kritik = !stok.tukendiMi() && stok.kritikMi(kisiSayisi);
            String mesaj;
            if (stok instanceof BarinmaStok) {
                mesaj = String.format("%s: %s yalnızca %d kişiye yetecek kadar kaldı.",
                        alan.getAd(), stok.getAd(), ((BarinmaStok) stok).karsilanabilecekKisi());
            } else {
                mesaj = String.format("%s: %s kritik seviyede (%.1f %s, yaklaşık %.0f saat yeter).",
                        alan.getAd(), stok.getAd(), stok.getMiktar(), stok.getBirim(), stok.kalanSaat(kisiSayisi));
            }
            uyar(anahtar + "_kritik", kritik, alan.getId(), OlayTuru.KRITIK_STOK, mesaj);
        }
    }

    // Sayaç, gönüllünün son dinlenmesinden bu yana kesintisiz çalıştığı saattir. Görevliler sekmesindeki
    // "Dinlendi" düğmesiyle sıfırlanır. 12 saate ulaşınca bir kez uyarı verilir (her gün tekrar etmez).
    private void gonulluVardiyalariniKontrolEt(ToplanmaAlani alan) {
        for (Kisi k : alan.getGorevliler()) {
            if (!(k instanceof Gonullu)) {
                continue;
            }
            Gonullu g = (Gonullu) k;
            g.saatEkle(1);
            uyar("gonullu_" + g.getTcKimlikNo(), g.dinlenmeliMi(), alan.getId(), OlayTuru.PERSONEL_UYARISI,
                    g.getAdSoyad() + " " + g.getCalistigiSaat() + " saattir çalışıyor, dinlenmeye gönderilmeli.");
            try {
                yonetim.gorevliGuncelle(g);
            } catch (VeritabaniException e) {
                System.err.println(e.getMessage());
            }
        }
    }

    private void saglikPersoneliniKontrolEt(ToplanmaAlani alan) {
        int yarali = alan.yaraliSayisi();
        boolean sorunVar = yarali > 0 && !alan.yaraliyaBakacakPersonelVarMi();
        uyar(alan.getId() + "_saglik", sorunVar, alan.getId(), OlayTuru.PERSONEL_UYARISI,
                alan.getAd() + " alanında " + yarali + " yaralı var ancak nöbetçi doktor/paramedik yok!");
    }

    private void dolulukKontrolEt(ToplanmaAlani alan) {
        uyar(alan.getId() + "_doluluk", alan.yonlendirmeGerekliMi(), alan.getId(), OlayTuru.YONLENDIRME,
                String.format("%s %%%.0f doluluğa ulaştı. Yeni gelenler en yakın alana yönlendirilecek.",
                        alan.getAd(), alan.getDolulukOrani() * 100));
    }

    private void sonKullanmaTarihleriniKontrolEt(ToplanmaAlani alan, LocalDate bugun) {
        for (Stok stok : alan.getStoklar()) {
            if (!(stok instanceof GidaStok) || stok.tukendiMi()) {
                continue;
            }
            GidaStok gida = (GidaStok) stok;
            // Tarihi geçenler her saat başında zaten dağıtımdan çekiliyor, burada yalnızca yaklaşanlar uyarılır
            if (gida.sktYaklastiMi(bugun)) {
                yonetim.olayEkle(alan.getId(), OlayTuru.SKT_UYARISI,
                        alan.getAd() + ": " + gida.getAd() + " son kullanma tarihi yaklaşıyor ("
                                + gida.getSonKullanmaTarihi() + "), öncelikli dağıtılmalı.");
            }
        }
    }

    private void gunSonuRaporu(ToplanmaAlani alan) {
        yonetim.olayEkle(alan.getId(), OlayTuru.BILGI, String.format(
                "Gün sonu - %s: %d/%d kişi (%%%.0f), %d yaralı, %d kritik stok.",
                alan.getAd(), alan.getKisiSayisi(), alan.getKapasite(), alan.getDolulukOrani() * 100,
                alan.yaraliSayisi(), alan.kritikStoklar().size()));
    }

    private void uyar(String anahtar, boolean kosul, int alanId, OlayTuru tur, String mesaj) {
        if (kosul) {
            if (!verilenUyarilar.contains(anahtar)) {
                verilenUyarilar.add(anahtar);
                yonetim.olayEkle(alanId, tur, mesaj);
            }
        } else {
            verilenUyarilar.remove(anahtar);
        }
    }

    public boolean isYeniGelisAktif() {
        return yeniGelisAktif;
    }

    public void setYeniGelisAktif(boolean yeniGelisAktif) {
        this.yeniGelisAktif = yeniGelisAktif;
    }

    public int getGecenSaat() {
        return gecenSaat;
    }
}
