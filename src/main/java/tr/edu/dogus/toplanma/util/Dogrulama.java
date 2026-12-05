package tr.edu.dogus.toplanma.util;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;
import java.util.Locale;

public final class Dogrulama {

    private static final Locale TR = Locale.forLanguageTag("tr-TR");

    // gg.aa.yyyy biçimi. STRICT kipte 31.02.2027 gibi takvimde olmayan bir gün sessizce 28.02.2027'ye
    // çevrilmez, hata verir. STRICT kipte yıl için "yyyy" yerine "uuuu" yazılmalıdır.
    public static final DateTimeFormatter TARIH_BICIMI =
            DateTimeFormatter.ofPattern("dd.MM.uuuu").withResolverStyle(ResolverStyle.STRICT);

    private Dogrulama() {
    }

    public static boolean bosMu(String metin) {
        return metin == null || metin.trim().isEmpty();
    }

    public static boolean sadeceRakamMi(String metin) {
        if (metin == null || metin.isEmpty()) {
            return false;
        }
        for (int i = 0; i < metin.length(); i++) {
            if (!Character.isDigit(metin.charAt(i))) {
                return false;
            }
        }
        return true;
    }

    // TC kimlik numarasının resmi kontrol algoritması:
    // 10. hane = (tek sıradaki ilk 5 hanenin toplamı * 7 - çift sıradaki ilk 4 hanenin toplamı) mod 10
    // 11. hane = ilk 10 hanenin toplamı mod 10
    public static boolean tcKimlikGecerliMi(String tc) {
        if (tc == null || tc.length() != 11 || !sadeceRakamMi(tc) || tc.charAt(0) == '0') {
            return false;
        }

        int[] h = new int[11];
        for (int i = 0; i < 11; i++) {
            h[i] = tc.charAt(i) - '0'; // karakteri sayıya çevirir ('7' - '0' = 7)
        }

        int tekToplam = h[0] + h[2] + h[4] + h[6] + h[8];
        int ciftToplam = h[1] + h[3] + h[5] + h[7];

        // Java'da negatif sayının modu negatif çıkabildiği için +10 ekleyip tekrar mod alınıyor
        int onuncu = ((tekToplam * 7 - ciftToplam) % 10 + 10) % 10;
        if (onuncu != h[9]) {
            return false;
        }

        int ilkOnToplam = 0;
        for (int i = 0; i < 10; i++) {
            ilkOnToplam += h[i];
        }
        return ilkOnToplam % 10 == h[10];
    }

    // Java "NaN" ve "Infinity" yazılarını da double sayı olarak kabul eder; bunlar miktar olarak geçersizdir
    public static boolean sonluSayiMi(double sayi) {
        return !Double.isNaN(sayi) && !Double.isInfinite(sayi);
    }

    public static boolean telefonGecerliMi(String telefon) {
        return telefon != null && telefon.length() == 11
                && telefon.startsWith("05") && sadeceRakamMi(telefon);
    }

    public static boolean tarihGecerliMi(String metin) {
        if (bosMu(metin)) {
            return false;
        }
        try {
            LocalDate.parse(metin.trim(), TARIH_BICIMI);
            return true;
        } catch (DateTimeParseException e) {
            return false;
        }
    }

    // Türkçe'de "I" küçülünce "ı", "İ" küçülünce "i" olur. Locale verilmezse
    // "IŞIK" -> "işik" gibi yanlış dönüşümler olur ve isim karşılaştırmaları tutmaz.
    public static String normalizeEt(String metin) {
        if (metin == null) {
            return "";
        }
        return metin.trim().toLowerCase(TR);
    }
}
