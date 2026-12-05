package tr.edu.dogus.toplanma.gui;

import javax.swing.JTable;
import javax.swing.table.DefaultTableCellRenderer;
import java.awt.Color;
import java.awt.Component;

// Tablodaki satırı, "Durum" sütunundaki yazıya göre renklendirir (ör. KRİTİK satırlar turuncu)
public class DurumRenkleyici extends DefaultTableCellRenderer {

    private final int durumSutunu;

    public DurumRenkleyici(int durumSutunu) {
        this.durumSutunu = durumSutunu;
    }

    @Override
    public Component getTableCellRendererComponent(JTable tablo, Object deger, boolean secili,
                                                   boolean odakta, int satir, int sutun) {
        Component c = super.getTableCellRendererComponent(tablo, deger, secili, odakta, satir, sutun);
        if (!secili) {
            Object durum = tablo.getValueAt(satir, durumSutunu);
            c.setBackground(arkaPlan(String.valueOf(durum)));
            c.setForeground(Color.BLACK);
        }
        return c;
    }

    private Color arkaPlan(String durum) {
        switch (durum) {
            case "TÜKENDİ":
            case "SKT GEÇTİ":
            case "DOLU":
                return Renkler.ACIK_KIRMIZI;
            case "KRİTİK":
            case "DİNLENMELİ":
            case "YÖNLENDİRME":
                return Renkler.ACIK_TURUNCU;
            case "SKT YAKLAŞIYOR":
            case "OLASI EŞLEŞME":
                return Renkler.ACIK_SARI;
            case "BULUNDU":
            case "Nöbette":
                return Renkler.ACIK_YESIL;
            default:
                return Color.WHITE;
        }
    }
}
