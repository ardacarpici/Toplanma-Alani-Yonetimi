package tr.edu.dogus.toplanma.gui;

import tr.edu.dogus.toplanma.model.OlayKaydi;
import tr.edu.dogus.toplanma.model.OlayTuru;

import javax.swing.BorderFactory;
import javax.swing.DefaultListCellRenderer;
import javax.swing.DefaultListModel;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.border.EmptyBorder;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Font;
import java.time.format.DateTimeFormatter;
import java.util.List;

public class BildirimPaneli extends JPanel {

    private static final int MAKS_BILDIRIM = 500;
    private static final DateTimeFormatter BICIM = DateTimeFormatter.ofPattern("dd.MM HH:mm");

    private final DefaultListModel<OlayKaydi> model = new DefaultListModel<>();
    private final JList<OlayKaydi> liste = new JList<>(model);
    private final JLabel baslik = new JLabel();

    public BildirimPaneli() {
        super(new BorderLayout());
        setPreferredSize(new Dimension(400, 600));
        setBorder(new EmptyBorder(10, 0, 10, 10));

        baslik.setFont(baslik.getFont().deriveFont(Font.BOLD, 15f));
        baslik.setBorder(new EmptyBorder(0, 4, 8, 0));
        add(baslik, BorderLayout.NORTH);

        liste.setCellRenderer(new OlayHucresi());
        JScrollPane kaydirma = new JScrollPane(liste);
        kaydirma.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        kaydirma.getVerticalScrollBar().setUnitIncrement(16);
        add(kaydirma, BorderLayout.CENTER);
        baslikGuncelle();
    }

    // Veritabanından en yeniden eskiye gelen eski olaylar listeye eklenir
    public void gecmisiYukle(List<OlayKaydi> olaylar) {
        for (OlayKaydi o : olaylar) {
            model.addElement(o);
        }
        baslikGuncelle();
    }

    public void ekle(OlayKaydi olay) {
        model.add(0, olay);
        if (model.size() > MAKS_BILDIRIM) {
            model.removeElementAt(model.size() - 1);
        }
        baslikGuncelle();
    }

    private void baslikGuncelle() {
        baslik.setText("Canlı Bildirimler (" + model.size() + ")");
    }

    static Color turRengi(OlayTuru tur) {
        switch (tur) {
            case STOK_TUKENDI:
                return Renkler.KIRMIZI;
            case KRITIK_STOK:
                return Renkler.TURUNCU;
            case SKT_UYARISI:
                return Renkler.HARDAL;
            case YONLENDIRME:
                return Renkler.MAVI;
            case KAYIP_ESLESME:
                return Renkler.YESIL;
            case PERSONEL_UYARISI:
                return Renkler.MOR;
            default:
                return Renkler.GRI;
        }
    }

    // Her bildirimi renkli başlık, saat ve alt satırda mesaj olacak şekilde çizer
    private static class OlayHucresi extends DefaultListCellRenderer {

        @Override
        public Component getListCellRendererComponent(JList<?> list, Object deger, int indeks,
                                                      boolean secili, boolean odakta) {
            JLabel etiket = (JLabel) super.getListCellRendererComponent(list, deger, indeks, secili, odakta);
            OlayKaydi olay = (OlayKaydi) deger;
            String renk = Renkler.hex(turRengi(olay.getTur()));
            String mesaj = olay.getMesaj().replace("<", "&lt;").replace(">", "&gt;");

            // JLabel HTML destekler; genişlik verilince uzun mesajlar alt satıra kayar
            etiket.setText("<html><body style='width:265px'><b><font color='" + renk + "'>" + olay.getTur()
                    + "</font></b>&nbsp;&nbsp;<font color='gray'>" + olay.getZaman().format(BICIM)
                    + "</font><br>" + mesaj + "</body></html>");
            etiket.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createMatteBorder(0, 4, 1, 0, turRengi(olay.getTur())),
                    new EmptyBorder(6, 8, 6, 6)));
            if (!secili) {
                etiket.setBackground(Color.WHITE);
            }
            return etiket;
        }
    }
}
