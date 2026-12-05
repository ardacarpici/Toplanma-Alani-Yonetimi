package tr.edu.dogus.toplanma.gui;

import java.awt.Color;

public final class Renkler {

    public static final Color BASLIK = new Color(0x1F3B57);
    public static final Color YESIL = new Color(0x2E7D32);
    public static final Color TURUNCU = new Color(0xEF6C00);
    public static final Color KIRMIZI = new Color(0xC62828);
    public static final Color MAVI = new Color(0x1565C0);
    public static final Color MOR = new Color(0x6A1B9A);
    public static final Color HARDAL = new Color(0x9E7C00);
    public static final Color GRI = new Color(0x616161);

    public static final Color ACIK_KIRMIZI = new Color(0xFFCDD2);
    public static final Color ACIK_TURUNCU = new Color(0xFFE0B2);
    public static final Color ACIK_SARI = new Color(0xFFF59D);
    public static final Color ACIK_YESIL = new Color(0xC8E6C9);

    private Renkler() {
    }

    public static Color dolulukRengi(double oran) {
        if (oran >= 1.0) {
            return KIRMIZI;
        } else if (oran >= 0.9) {
            return TURUNCU;
        } else if (oran >= 0.7) {
            return HARDAL;
        }
        return YESIL;
    }

    // HTML içinde kullanmak için rengi "#rrggbb" biçimine çevirir
    public static String hex(Color renk) {
        return String.format("#%02x%02x%02x", renk.getRed(), renk.getGreen(), renk.getBlue());
    }
}
