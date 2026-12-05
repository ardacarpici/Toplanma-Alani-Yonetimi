package tr.edu.dogus.toplanma.gui;

import tr.edu.dogus.toplanma.model.KayipIlani;
import tr.edu.dogus.toplanma.model.ToplanmaAlani;
import tr.edu.dogus.toplanma.servis.YonetimServisi;

import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.SwingConstants;
import javax.swing.border.EmptyBorder;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Font;
import java.awt.GridLayout;

public class GenelDurumPaneli extends TemelPanel {

    private final JLabel toplamEtiketi = new JLabel();
    private final JLabel dolulukEtiketi = new JLabel();
    private final JLabel yaraliEtiketi = new JLabel();
    private final JLabel stokEtiketi = new JLabel();
    private final JLabel ilanEtiketi = new JLabel();
    private final JPanel kartlar = new JPanel(new GridLayout(0, 2, 12, 12));

    public GenelDurumPaneli(YonetimServisi servis, AnaPencere pencere) {
        super(servis, pencere);

        JPanel ozet = new JPanel(new GridLayout(1, 5, 10, 0));
        ozet.add(ozetKutusu("Toplam Afetzede", toplamEtiketi));
        ozet.add(ozetKutusu("Genel Doluluk", dolulukEtiketi));
        ozet.add(ozetKutusu("Yaralı", yaraliEtiketi));
        ozet.add(ozetKutusu("Kritik / Biten Stok", stokEtiketi));
        ozet.add(ozetKutusu("Aktif Kayıp İlanı", ilanEtiketi));
        add(ozet, BorderLayout.NORTH);

        JPanel sarmalayici = new JPanel(new BorderLayout());
        sarmalayici.add(kartlar, BorderLayout.NORTH);
        JScrollPane kaydirma = new JScrollPane(sarmalayici);
        kaydirma.setBorder(null);
        kaydirma.getVerticalScrollBar().setUnitIncrement(16);
        add(kaydirma, BorderLayout.CENTER);
    }

    private JPanel ozetKutusu(String baslik, JLabel deger) {
        JPanel kutu = new JPanel(new BorderLayout());
        kutu.setBackground(Color.WHITE);
        kutu.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(0xCFD8DC)), new EmptyBorder(8, 10, 8, 10)));

        JLabel b = new JLabel(baslik, SwingConstants.CENTER);
        b.setForeground(Renkler.GRI);
        deger.setHorizontalAlignment(SwingConstants.CENTER);
        deger.setFont(deger.getFont().deriveFont(Font.BOLD, 22f));
        deger.setForeground(Renkler.BASLIK);

        kutu.add(b, BorderLayout.NORTH);
        kutu.add(deger, BorderLayout.CENTER);
        return kutu;
    }

    @Override
    public void yenile() {
        int yarali = 0;
        int kritikStok = 0;
        for (ToplanmaAlani alan : servis.getAlanlar()) {
            yarali += alan.yaraliSayisi();
            kritikStok += alan.kritikStoklar().size();
        }
        int aktifIlan = 0;
        for (KayipIlani ilan : servis.getKayipIlanlari()) {
            if (!ilan.isBulundu()) {
                aktifIlan++;
            }
        }

        int toplam = servis.toplamAfetzedeSayisi();
        int kapasite = servis.toplamKapasite();
        toplamEtiketi.setText(toplam + " / " + kapasite);
        if (kapasite > 0) {
            dolulukEtiketi.setText(String.format("%%%.0f", 100.0 * toplam / kapasite));
        } else {
            dolulukEtiketi.setText("-");
        }
        yaraliEtiketi.setText(String.valueOf(yarali));
        stokEtiketi.setText(String.valueOf(kritikStok));
        stokEtiketi.setForeground(kritikStok > 0 ? Renkler.KIRMIZI : Renkler.BASLIK);
        ilanEtiketi.setText(String.valueOf(aktifIlan));

        kartlar.removeAll();
        for (ToplanmaAlani alan : servis.getAlanlar()) {
            kartlar.add(new AlanKarti(alan));
        }
        kartlar.revalidate();
        kartlar.repaint();
    }
}
