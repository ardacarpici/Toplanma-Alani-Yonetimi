package tr.edu.dogus.toplanma.util;

import tr.edu.dogus.toplanma.exception.GecersizVeriException;
import tr.edu.dogus.toplanma.model.Afetzede;
import tr.edu.dogus.toplanma.model.OncelikDurumu;

import java.time.LocalDateTime;
import java.util.Random;

// Örnek veri ve simülasyondaki "yeni gelen afetzede" kayıtları için rastgele kişi üretir
public class KisiUretici {

    private static final String[] ADLAR = {"Ahmet", "Mehmet", "Ayşe", "Fatma", "Mustafa", "Zeynep", "Emre",
            "Elif", "Hüseyin", "Hatice", "Burak", "Merve", "İbrahim", "Esra", "Murat", "Büşra", "Ömer", "Selin",
            "Yusuf", "Kübra", "Hakan", "Derya", "Serkan", "Gizem", "Tolga", "Aslı"};
    private static final String[] SOYADLAR = {"Yılmaz", "Kaya", "Demir", "Şahin", "Çelik", "Yıldız", "Aydın",
            "Öztürk", "Arslan", "Doğan", "Kılıç", "Aslan", "Çetin", "Koç", "Kurt", "Özdemir", "Erdoğan",
            "Güneş", "Bulut", "Karaca", "Tekin", "Avcı"};

    private final Random rastgele;

    // Sabit tohum (seed) verilirse her çalıştırmada aynı "rastgele" kişiler üretilir
    public KisiUretici(long tohum) {
        this.rastgele = new Random(tohum);
    }

    public Afetzede rastgeleAfetzede(LocalDateTime kayitZamani) throws GecersizVeriException {
        String ad = ADLAR[rastgele.nextInt(ADLAR.length)];
        String soyad = SOYADLAR[rastgele.nextInt(SOYADLAR.length)];
        int yas = 1 + rastgele.nextInt(88);

        OncelikDurumu durum = OncelikDurumu.NORMAL;
        int zar = rastgele.nextInt(100);
        if (zar < 10) {
            durum = OncelikDurumu.YARALI;
        } else if (zar < 15) {
            durum = OncelikDurumu.ENGELLI;
        } else if (zar < 20 && yas >= 18 && yas <= 45) {
            durum = OncelikDurumu.HAMILE;
        } else if (yas >= 65) {
            durum = OncelikDurumu.YASLI;
        } else if (yas < 12 && zar < 30) {
            durum = OncelikDurumu.COCUK;
        }

        String telefon = null;
        if (yas >= 15 && rastgele.nextBoolean()) {
            telefon = "05" + (300000000 + rastgele.nextInt(99999999));
        }
        return new Afetzede(rastgeleTc(), ad, soyad, yas, telefon, durum, kayitZamani);
    }

    public String rastgeleTc() {
        int ilkDokuz = 100000000 + rastgele.nextInt(900000000);
        return tcTamamla(String.valueOf(ilkDokuz));
    }

    // İlk 9 haneden, Dogrulama sınıfındaki algoritmayı uygulayarak 10. ve 11. haneleri hesaplar.
    // Böylece üretilen her numara TC kontrolünden geçer.
    public static String tcTamamla(String ilkDokuz) {
        int[] h = new int[9];
        for (int i = 0; i < 9; i++) {
            h[i] = ilkDokuz.charAt(i) - '0';
        }
        int tekToplam = h[0] + h[2] + h[4] + h[6] + h[8];
        int ciftToplam = h[1] + h[3] + h[5] + h[7];
        int onuncu = ((tekToplam * 7 - ciftToplam) % 10 + 10) % 10;
        int onBirinci = (tekToplam + ciftToplam + onuncu) % 10;
        return ilkDokuz + onuncu + onBirinci;
    }
}
