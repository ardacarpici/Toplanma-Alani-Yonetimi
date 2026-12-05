package tr.edu.dogus.toplanma.gui;

import tr.edu.dogus.toplanma.exception.GecersizVeriException;
import tr.edu.dogus.toplanma.exception.VeritabaniException;
import tr.edu.dogus.toplanma.exception.YetersizStokException;
import tr.edu.dogus.toplanma.model.BarinmaStok;
import tr.edu.dogus.toplanma.model.GidaStok;
import tr.edu.dogus.toplanma.model.SaglikStok;
import tr.edu.dogus.toplanma.model.Stok;
import tr.edu.dogus.toplanma.model.ToplanmaAlani;
import tr.edu.dogus.toplanma.servis.YonetimServisi;
import tr.edu.dogus.toplanma.util.Dogrulama;

import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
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
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

public class StokPaneli extends TemelPanel {

    private static final DateTimeFormatter TARIH_BICIMI = Dogrulama.TARIH_BICIMI;
    private static final int DURUM_SUTUNU = 6;

    private final JComboBox<ToplanmaAlani> alanKutusu = new JComboBox<>();
    private final DefaultTableModel model = modelOlustur(
            "Stok", "Kategori", "Miktar", "Birim", "Ne Kadar Yeter", "SKT", "Durum");
    private final JTable tablo = tabloOlustur(model);
    private final List<Stok> gosterilenler = new ArrayList<>();

    public StokPaneli(YonetimServisi servis, AnaPencere pencere) {
        super(servis, pencere);

        JPanel ust = new JPanel(new FlowLayout(FlowLayout.LEFT));
        ust.add(new JLabel("Toplanma Alanı:"));
        ust.add(alanKutusu);
        alanKutusu.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                tabloyuDoldur();
            }
        });
        add(ust, BorderLayout.NORTH);

        tablo.setDefaultRenderer(Object.class, new DurumRenkleyici(DURUM_SUTUNU));
        sutunGenislikleri(tablo, 130, 80, 70, 60, 110, 90, 120);
        add(new JScrollPane(tablo), BorderLayout.CENTER);

        JPanel alt = new JPanel(new FlowLayout(FlowLayout.LEFT));
        JButton sevkiyat = new JButton("Sevkiyat Geldi (+)");
        sevkiyat.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                sevkiyatEkle();
            }
        });
        JButton dagit = new JButton("Dağıtım Yap (-)");
        dagit.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                dagitimYap();
            }
        });
        JButton yeni = new JButton("Yeni Stok Kalemi Tanımla");
        yeni.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                yeniStokTanimla();
            }
        });
        alt.add(sevkiyat);
        alt.add(dagit);
        alt.add(yeni);
        alt.add(new JLabel("  Stoklar her saat kişi sayısına göre azalır, 12 saatten az yetecek stok KRİTİK sayılır."));
        add(alt, BorderLayout.SOUTH);
    }

    private ToplanmaAlani seciliAlan() {
        return (ToplanmaAlani) alanKutusu.getSelectedItem();
    }

    private Stok seciliStok() {
        int satir = tablo.getSelectedRow();
        if (satir < 0 || satir >= gosterilenler.size()) {
            hata("Lütfen tablodan bir stok seçin.");
            return null;
        }
        return gosterilenler.get(satir);
    }

    private void sevkiyatEkle() {
        Stok stok = seciliStok();
        if (stok == null) {
            return;
        }
        if (stok instanceof GidaStok) {
            gidaSevkiyatiEkle((GidaStok) stok);
            return;
        }
        String girilen = JOptionPane.showInputDialog(this, stok.getAd() + " için gelen miktar (" + stok.getBirim() + "):");
        if (girilen == null) {
            return;
        }
        try {
            servis.stokArttir(stok, sayiOku(girilen, "Miktar"), seciliAlan());
            pencere.tumunuYenile();
        } catch (GecersizVeriException e) {
            hata(e.getMessage());
        } catch (VeritabaniException e) {
            hata("Veritabanı hatası: " + e.getMessage());
        }
    }

    // Gıda sevkiyatında miktarla birlikte gelen ürünün son kullanma tarihi de sorulur
    private void gidaSevkiyatiEkle(GidaStok gida) {
        JTextField miktar = new JTextField(14);
        JTextField skt = new JTextField(14);
        JPanel form = formPaneli(gida.getAd() + " sevkiyatı");
        formSatiriEkle(form, 0, "Gelen miktar (" + gida.getBirim() + "):", miktar);
        formSatiriEkle(form, 1, "SKT gg.aa.yyyy:", skt);

        int cevap = JOptionPane.showConfirmDialog(this, form, "Sevkiyat Geldi", JOptionPane.OK_CANCEL_OPTION,
                JOptionPane.PLAIN_MESSAGE);
        if (cevap != JOptionPane.OK_OPTION) {
            return;
        }
        try {
            servis.gidaSevkiyatiEkle(gida, sayiOku(miktar.getText(), "Miktar"),
                    tarihOku(skt.getText(), "Son kullanma tarihi"), seciliAlan());
            pencere.tumunuYenile();
        } catch (GecersizVeriException e) {
            hata(e.getMessage());
        } catch (VeritabaniException e) {
            hata("Veritabanı hatası: " + e.getMessage());
        }
    }

    private void dagitimYap() {
        Stok stok = seciliStok();
        if (stok == null) {
            return;
        }
        String girilen = JOptionPane.showInputDialog(this, stok.getAd() + " için dağıtılacak miktar (" + stok.getBirim() + "):");
        if (girilen == null) {
            return;
        }
        try {
            servis.stokDagit(stok, sayiOku(girilen, "Miktar"), seciliAlan());
            pencere.tumunuYenile();
        } catch (GecersizVeriException e) {
            hata(e.getMessage());
        } catch (YetersizStokException e) {
            hata(e.getMessage());
        } catch (VeritabaniException e) {
            hata("Veritabanı hatası: " + e.getMessage());
        }
    }

    private void yeniStokTanimla() {
        final ToplanmaAlani alan = seciliAlan();
        if (alan == null) {
            hata("Önce bir toplanma alanı seçin.");
            return;
        }
        final JComboBox<String> kategori = new JComboBox<>(new String[]{"Gıda", "Sağlık", "Barınma"});
        JTextField ad = new JTextField(14);
        JTextField birim = new JTextField(14);
        JTextField miktar = new JTextField(14);
        final JTextField kisiBasi = new JTextField(14);
        final JTextField skt = new JTextField(servis.getSimZaman().toLocalDate().plusMonths(3).format(TARIH_BICIMI), 14);
        final JTextField kullanimOrani = new JTextField(14);
        final JCheckBox receteli = new JCheckBox("Reçeteli ilaç");
        final JTextField kisiKapasitesi = new JTextField(14);

        JPanel form = formPaneli(alan.getAd() + " için yeni stok");
        formSatiriEkle(form, 0, "Kategori:", kategori);
        formSatiriEkle(form, 1, "Stok adı:", ad);
        formSatiriEkle(form, 2, "Birim (litre, adet...):", birim);
        formSatiriEkle(form, 3, "Başlangıç miktarı:", miktar);
        formSatiriEkle(form, 4, "Kişi başı günlük (Gıda):", kisiBasi);
        formSatiriEkle(form, 5, "SKT gg.aa.yyyy (Gıda):", skt);
        formSatiriEkle(form, 6, "Günlük kullanım oranı 0-1 (Sağlık):", kullanimOrani);
        formSatiriEkle(form, 7, "", receteli);
        formSatiriEkle(form, 8, "Bir birim kaç kişilik (Barınma):", kisiKapasitesi);

        ActionListener kategoriDegisti = new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                int secim = kategori.getSelectedIndex();
                kisiBasi.setEnabled(secim == 0);
                skt.setEnabled(secim == 0);
                kullanimOrani.setEnabled(secim == 1);
                receteli.setEnabled(secim == 1);
                kisiKapasitesi.setEnabled(secim == 2);
            }
        };
        kategori.addActionListener(kategoriDegisti);
        kategoriDegisti.actionPerformed(null);

        int cevap = JOptionPane.showConfirmDialog(this, form, "Yeni Stok Kalemi", JOptionPane.OK_CANCEL_OPTION,
                JOptionPane.PLAIN_MESSAGE);
        if (cevap != JOptionPane.OK_OPTION) {
            return;
        }

        try {
            double baslangic = sayiOku(miktar.getText(), "Başlangıç miktarı");
            Stok stok;
            switch (kategori.getSelectedIndex()) {
                case 0:
                    LocalDate tarih = tarihOku(skt.getText(), "Son kullanma tarihi");
                    stok = new GidaStok(ad.getText(), baslangic, birim.getText(),
                            sayiOku(kisiBasi.getText(), "Kişi başı günlük miktar"), tarih);
                    break;
                case 1:
                    stok = new SaglikStok(ad.getText(), baslangic, birim.getText(),
                            sayiOku(kullanimOrani.getText(), "Kullanım oranı"), receteli.isSelected());
                    break;
                default:
                    stok = new BarinmaStok(ad.getText(), baslangic, birim.getText(),
                            tamSayiOku(kisiKapasitesi.getText(), "Kişi kapasitesi"));
            }
            servis.stokEkle(stok, alan);
            pencere.tumunuYenile();
        } catch (GecersizVeriException e) {
            hata(e.getMessage());
        } catch (VeritabaniException e) {
            hata("Veritabanı hatası: " + e.getMessage());
        }
    }

    private String yeterlilik(Stok stok, int kisiSayisi) {
        if (stok instanceof BarinmaStok) {
            return ((BarinmaStok) stok).karsilanabilecekKisi() + " kişilik";
        }
        double saat = stok.kalanSaat(kisiSayisi);
        if (Double.isInfinite(saat)) {
            return "-";
        } else if (saat >= 48) {
            return String.format("~%.1f gün", saat / 24);
        }
        return String.format("~%.0f saat", saat);
    }

    private String durum(Stok stok, int kisiSayisi, LocalDate bugun) {
        if (stok.tukendiMi()) {
            return "TÜKENDİ";
        }
        if (stok instanceof GidaStok) {
            GidaStok gida = (GidaStok) stok;
            if (gida.sktGectiMi(bugun)) {
                return "SKT GEÇTİ";
            }
            if (stok.kritikMi(kisiSayisi)) {
                return "KRİTİK";
            }
            if (gida.sktYaklastiMi(bugun)) {
                return "SKT YAKLAŞIYOR";
            }
            return "Normal";
        }
        if (stok.kritikMi(kisiSayisi)) {
            return "KRİTİK";
        }
        return "Normal";
    }

    private void tabloyuDoldur() {
        int seciliSatir = tablo.getSelectedRow();
        model.setRowCount(0);
        gosterilenler.clear();

        ToplanmaAlani alan = seciliAlan();
        if (alan == null) {
            return;
        }
        int kisi = alan.getKisiSayisi();
        LocalDate bugun = servis.getSimZaman().toLocalDate();
        for (Stok s : alan.getStoklar()) {
            String skt = "-";
            if (s instanceof GidaStok) {
                skt = ((GidaStok) s).getSonKullanmaTarihi().format(TARIH_BICIMI);
            }
            model.addRow(new Object[]{s.getAd(), s.getKategori(), String.format("%.1f", s.getMiktar()),
                    s.getBirim(), yeterlilik(s, kisi), skt, durum(s, kisi, bugun)});
            gosterilenler.add(s);
        }
        if (seciliSatir >= 0 && seciliSatir < model.getRowCount()) {
            tablo.setRowSelectionInterval(seciliSatir, seciliSatir);
        }
    }

    @Override
    public void yenile() {
        alanKutusunuGuncelle(alanKutusu);
        tabloyuDoldur();
    }
}
