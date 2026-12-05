package tr.edu.dogus.toplanma.gui;

import tr.edu.dogus.toplanma.exception.GecersizVeriException;
import tr.edu.dogus.toplanma.exception.VeritabaniException;
import tr.edu.dogus.toplanma.model.ToplanmaAlani;
import tr.edu.dogus.toplanma.servis.YonetimServisi;

import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.util.List;

public class AlanYonetimPaneli extends TemelPanel {

    private static final int DURUM_SUTUNU = 7;

    private final JTextField adAlani = new JTextField(14);
    private final JTextField ilceAlani = new JTextField(14);
    private final JTextField kapasiteAlani = new JTextField(14);
    private final JTextField enlemAlani = new JTextField(14);
    private final JTextField boylamAlani = new JTextField(14);

    private final DefaultTableModel model = modelOlustur(
            "Alan", "İlçe", "Kapasite", "Kişi", "Doluluk", "Görevli", "Yaralı", "Durum", "En Yakın Alan");
    private final JTable tablo = tabloOlustur(model);

    public AlanYonetimPaneli(YonetimServisi servis, AnaPencere pencere) {
        super(servis, pencere);

        JPanel form = formPaneli("Yeni Toplanma Alanı");
        formSatiriEkle(form, 0, "Alan adı:", adAlani);
        formSatiriEkle(form, 1, "İlçe:", ilceAlani);
        formSatiriEkle(form, 2, "Kapasite (kişi):", kapasiteAlani);
        formSatiriEkle(form, 3, "Enlem:", enlemAlani);
        formSatiriEkle(form, 4, "Boylam:", boylamAlani);
        JButton ekle = new JButton("Alanı Ekle");
        ekle.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                ekle();
            }
        });
        formButonuEkle(form, 5, ekle);
        formButonuEkle(form, 6, new JLabel("<html><body style='width:210px'><font color='gray'>Koordinatları "
                + "Google Haritalar'da konuma sağ tıklayarak alabilirsiniz (ör. 40.9837, 29.0305). "
                + "Yönlendirmede en yakın alan bu koordinatlarla hesaplanır.</font></body></html>"));
        formuBitir(form, 7);
        add(form, BorderLayout.WEST);

        tablo.setDefaultRenderer(Object.class, new DurumRenkleyici(DURUM_SUTUNU));
        sutunGenislikleri(tablo, 150, 80, 65, 50, 60, 55, 50, 90, 200);
        add(new JScrollPane(tablo), BorderLayout.CENTER);

        JPanel alt = new JPanel(new FlowLayout(FlowLayout.LEFT));
        JButton kapasite = new JButton("Seçili Alanın Kapasitesini Güncelle");
        kapasite.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                kapasiteGuncelle();
            }
        });
        alt.add(kapasite);
        add(alt, BorderLayout.SOUTH);
    }

    private void ekle() {
        try {
            int kapasite = tamSayiOku(kapasiteAlani.getText(), "Kapasite");
            double enlem = sayiOku(enlemAlani.getText(), "Enlem");
            double boylam = sayiOku(boylamAlani.getText(), "Boylam");
            ToplanmaAlani alan = servis.alanEkle(adAlani.getText(), ilceAlani.getText(), kapasite, enlem, boylam);
            bilgi(alan.getAd() + " eklendi.");
            adAlani.setText("");
            ilceAlani.setText("");
            kapasiteAlani.setText("");
            enlemAlani.setText("");
            boylamAlani.setText("");
            pencere.tumunuYenile();
        } catch (GecersizVeriException e) {
            hata(e.getMessage());
        } catch (VeritabaniException e) {
            hata("Veritabanı hatası: " + e.getMessage());
        }
    }

    private void kapasiteGuncelle() {
        int satir = tablo.getSelectedRow();
        if (satir < 0) {
            hata("Lütfen tablodan bir alan seçin.");
            return;
        }
        ToplanmaAlani alan = servis.getAlanlar().get(satir);
        String girilen = JOptionPane.showInputDialog(this, alan.getAd() + " için yeni kapasite:", alan.getKapasite());
        if (girilen == null) {
            return;
        }
        try {
            servis.kapasiteGuncelle(alan, tamSayiOku(girilen, "Kapasite"));
            pencere.tumunuYenile();
        } catch (GecersizVeriException e) {
            hata(e.getMessage());
        } catch (VeritabaniException e) {
            hata("Veritabanı hatası: " + e.getMessage());
        }
    }

    private String enYakinAlan(ToplanmaAlani alan, List<ToplanmaAlani> alanlar) {
        ToplanmaAlani enYakin = null;
        double enKisa = Double.MAX_VALUE;
        for (ToplanmaAlani diger : alanlar) {
            if (diger == alan) {
                continue;
            }
            double mesafe = alan.mesafeKm(diger);
            if (mesafe < enKisa) {
                enKisa = mesafe;
                enYakin = diger;
            }
        }
        if (enYakin == null) {
            return "-";
        }
        return String.format("%s (%.1f km)", enYakin.getAd(), enKisa);
    }

    @Override
    public void yenile() {
        int seciliSatir = tablo.getSelectedRow();
        model.setRowCount(0);
        List<ToplanmaAlani> alanlar = servis.getAlanlar();
        for (ToplanmaAlani alan : alanlar) {
            String durum = "Normal";
            if (alan.doluMu()) {
                durum = "DOLU";
            } else if (alan.yonlendirmeGerekliMi()) {
                durum = "YÖNLENDİRME";
            }
            model.addRow(new Object[]{alan.getAd(), alan.getIlce(), alan.getKapasite(), alan.getKisiSayisi(),
                    String.format("%%%.0f", alan.getDolulukOrani() * 100), alan.getGorevliler().size(),
                    alan.yaraliSayisi(), durum, enYakinAlan(alan, alanlar)});
        }
        if (seciliSatir >= 0 && seciliSatir < model.getRowCount()) {
            tablo.setRowSelectionInterval(seciliSatir, seciliSatir);
        }
    }
}
