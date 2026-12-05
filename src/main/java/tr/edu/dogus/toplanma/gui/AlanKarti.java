package tr.edu.dogus.toplanma.gui;

import tr.edu.dogus.toplanma.model.ToplanmaAlani;

import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.border.EmptyBorder;
import java.awt.Color;
import java.awt.Component;
import java.awt.Font;

// Genel durum ekranında her toplanma alanı için gösterilen özet kart
public class AlanKarti extends JPanel {

    public AlanKarti(ToplanmaAlani alan) {
        setLayout(new BoxLayout(this, BoxLayout.Y_AXIS));
        setBackground(Color.WHITE);

        double oran = alan.getDolulukOrani();
        Color renk = Renkler.dolulukRengi(oran);
        setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, 6, 1, 1, renk),
                new EmptyBorder(10, 12, 10, 12)));

        JLabel baslik = new JLabel(alan.getAd());
        baslik.setFont(baslik.getFont().deriveFont(Font.BOLD, 16f));
        ekle(baslik);

        JLabel ilce = new JLabel(alan.getIlce());
        ilce.setForeground(Renkler.GRI);
        ekle(ilce);
        ekle(new JLabel(" "));

        DolulukCubugu cubuk = new DolulukCubugu(oran);
        cubuk.setAlignmentX(Component.LEFT_ALIGNMENT);
        cubuk.setMaximumSize(new java.awt.Dimension(Integer.MAX_VALUE, 22));
        add(cubuk);
        ekle(new JLabel(" "));

        ekle(new JLabel("Kişi: " + alan.getKisiSayisi() + " / " + alan.getKapasite()
                + "     Boş yer: " + Math.max(0, alan.getBosKapasite())));
        ekle(new JLabel("Yaralı: " + alan.yaraliSayisi() + "     Görevli: " + alan.getGorevliler().size()));

        int kritik = alan.kritikStoklar().size();
        JLabel stok = new JLabel("Kritik stok: " + kritik);
        if (kritik > 0) {
            stok.setForeground(Renkler.KIRMIZI);
            stok.setFont(stok.getFont().deriveFont(Font.BOLD));
        }
        ekle(stok);

        JLabel durum = new JLabel(durumMetni(alan));
        durum.setForeground(renk);
        durum.setFont(durum.getFont().deriveFont(Font.BOLD));
        ekle(durum);

        if (alan.yaraliSayisi() > 0 && !alan.yaraliyaBakacakPersonelVarMi()) {
            JLabel uyari = new JLabel("! Yaralılar için nöbetçi doktor/paramedik yok");
            uyari.setForeground(Renkler.MOR);
            ekle(uyari);
        }
    }

    private void ekle(JLabel etiket) {
        etiket.setAlignmentX(Component.LEFT_ALIGNMENT);
        add(etiket);
    }

    private String durumMetni(ToplanmaAlani alan) {
        if (alan.doluMu()) {
            return "DOLU - yeni gelenler yönlendiriliyor";
        } else if (alan.yonlendirmeGerekliMi()) {
            return "Yönlendirme aktif - yalnızca öncelikli kişiler alınıyor";
        }
        return "Kabul açık";
    }
}
