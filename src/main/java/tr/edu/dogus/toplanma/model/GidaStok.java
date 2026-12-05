package tr.edu.dogus.toplanma.model;

import tr.edu.dogus.toplanma.exception.GecersizVeriException;
import tr.edu.dogus.toplanma.util.Dogrulama;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

public class GidaStok extends Stok {

    private final double kisiBasiGunluk;
    // Yeni parti geldiğinde değişebilir (partiEkle)
    private LocalDate sonKullanmaTarihi;

    public GidaStok(String ad, double miktar, String birim, double kisiBasiGunluk,
                    LocalDate sonKullanmaTarihi) throws GecersizVeriException {
        super(ad, miktar, birim);
        if (!Dogrulama.sonluSayiMi(kisiBasiGunluk) || kisiBasiGunluk <= 0) {
            throw new GecersizVeriException("Kişi başı günlük miktar sıfırdan büyük olmalıdır.");
        }
        if (sonKullanmaTarihi == null) {
            throw new GecersizVeriException("Gıda ürünleri için son kullanma tarihi zorunludur.");
        }
        this.kisiBasiGunluk = kisiBasiGunluk;
        this.sonKullanmaTarihi = sonKullanmaTarihi;
    }

    @Override
    public String getKategori() {
        return "Gıda";
    }

    @Override
    public double saatlikTuketim(int kisiSayisi) {
        return kisiSayisi * kisiBasiGunluk / 24.0;
    }

    public boolean sktGectiMi(LocalDate bugun) {
        return bugun.isAfter(sonKullanmaTarihi);
    }

    public boolean sktYaklastiMi(LocalDate bugun) {
        long kalanGun = ChronoUnit.DAYS.between(bugun, sonKullanmaTarihi);
        return kalanGun >= 0 && kalanGun <= 3;
    }

    // Son kullanma tarihi geçtiyse elde kalan ürünün tamamı dağıtımdan çekilir (artık tüketilmez, dağıtılmaz).
    // Çekilen miktar döner; tarih geçmediyse 0 döner.
    public double sktGectiyseCek(LocalDate bugun) {
        if (!sktGectiMi(bugun)) {
            return 0;
        }
        return tamaminiDus();
    }

    // Yeni gelen parti stoğa eklenir. Elde ürün kalmadıysa yeni partinin tarihi geçerli olur. Eski ürün hâlâ
    // duruyorsa daha erken olan tarih tutulur, çünkü önce o tüketilmeli ve uyarılar ona göre verilmeli.
    public void partiEkle(double eklenecek, LocalDate partiSkt, LocalDate bugun) throws GecersizVeriException {
        if (partiSkt == null) {
            throw new GecersizVeriException("Gelen gıdanın son kullanma tarihi girilmelidir.");
        }
        if (partiSkt.isBefore(bugun)) {
            throw new GecersizVeriException("Son kullanma tarihi geçmiş ürün stoğa alınamaz.");
        }
        if (sktGectiMi(bugun) && !tukendiMi()) {
            throw new GecersizVeriException(getAd() + " stoğunda tarihi geçmiş ürün var, önce dağıtımdan çekilmelidir.");
        }
        boolean eldeUrunVar = !tukendiMi();
        ekle(eklenecek);
        if (!eldeUrunVar || partiSkt.isBefore(sonKullanmaTarihi)) {
            sonKullanmaTarihi = partiSkt;
        }
    }

    // Veritabanına yazılamayan sevkiyat geri alınır: miktar ve son kullanma tarihi eski haline döner
    public void partiyiGeriAl(double oncekiMiktar, LocalDate oncekiSkt) {
        miktariGeriAl(oncekiMiktar);
        if (oncekiSkt != null) {
            sonKullanmaTarihi = oncekiSkt;
        }
    }

    public double getKisiBasiGunluk() {
        return kisiBasiGunluk;
    }

    public LocalDate getSonKullanmaTarihi() {
        return sonKullanmaTarihi;
    }
}
