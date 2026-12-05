package tr.edu.dogus.toplanma.gui;

import tr.edu.dogus.toplanma.exception.GecersizVeriException;
import tr.edu.dogus.toplanma.exception.VeritabaniException;
import tr.edu.dogus.toplanma.model.GorevAlani;
import tr.edu.dogus.toplanma.model.Gonullu;
import tr.edu.dogus.toplanma.model.Kisi;
import tr.edu.dogus.toplanma.model.SaglikPersoneli;
import tr.edu.dogus.toplanma.model.ToplanmaAlani;
import tr.edu.dogus.toplanma.servis.YonetimServisi;

import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.util.ArrayList;
import java.util.List;

public class GorevliPaneli extends TemelPanel {

    private static final int DURUM_SUTUNU = 5;

    private final JComboBox<String> tipKutusu = new JComboBox<>(new String[]{"Gönüllü", "Sağlık Personeli"});
    private final JTextField tcAlani = new JTextField(14);
    private final JTextField adAlani = new JTextField(14);
    private final JTextField soyadAlani = new JTextField(14);
    private final JTextField yasAlani = new JTextField(14);
    private final JTextField telefonAlani = new JTextField(14);
    private final JComboBox<GorevAlani> gorevKutusu = new JComboBox<>(GorevAlani.values());
    private final JComboBox<SaglikPersoneli.Unvan> unvanKutusu = new JComboBox<>(SaglikPersoneli.Unvan.values());
    private final JCheckBox nobetKutusu = new JCheckBox("Nöbette başlasın", true);
    private final JComboBox<ToplanmaAlani> formAlanKutusu = new JComboBox<>();

    private final JComboBox<ToplanmaAlani> alanKutusu = new JComboBox<>();
    private final DefaultTableModel model = modelOlustur(
            "TC Kimlik No", "Ad Soyad", "Rol", "Telefon", "Çalışma Saati", "Durum");
    private final JTable tablo = tabloOlustur(model);
    private final List<Kisi> gosterilenler = new ArrayList<>();

    public GorevliPaneli(YonetimServisi servis, AnaPencere pencere) {
        super(servis, pencere);
        add(formuOlustur(), BorderLayout.WEST);
        add(listeyiOlustur(), BorderLayout.CENTER);
    }

    private JPanel formuOlustur() {
        JPanel form = formPaneli("Yeni Görevli");
        formSatiriEkle(form, 0, "Görevli tipi:", tipKutusu);
        formSatiriEkle(form, 1, "TC Kimlik No:", tcAlani);
        formSatiriEkle(form, 2, "Ad:", adAlani);
        formSatiriEkle(form, 3, "Soyad:", soyadAlani);
        formSatiriEkle(form, 4, "Yaş:", yasAlani);
        formSatiriEkle(form, 5, "Telefon:", telefonAlani);
        formSatiriEkle(form, 6, "Görev alanı:", gorevKutusu);
        formSatiriEkle(form, 7, "Ünvan:", unvanKutusu);
        formSatiriEkle(form, 8, "", nobetKutusu);
        formSatiriEkle(form, 9, "Toplanma Alanı:", formAlanKutusu);

        tipKutusu.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                tipeGoreAyarla();
            }
        });
        tipeGoreAyarla();

        JButton ekle = new JButton("Görevli Ekle");
        ekle.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                ekle();
            }
        });
        formButonuEkle(form, 10, ekle);
        formuBitir(form, 11);
        return form;
    }

    private JPanel listeyiOlustur() {
        JPanel panel = new JPanel(new BorderLayout(5, 5));
        JPanel ust = new JPanel(new FlowLayout(FlowLayout.LEFT));
        ust.add(new JLabel("Toplanma Alanı:"));
        ust.add(alanKutusu);
        alanKutusu.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                tabloyuDoldur();
            }
        });
        panel.add(ust, BorderLayout.NORTH);

        tablo.setDefaultRenderer(Object.class, new DurumRenkleyici(DURUM_SUTUNU));
        sutunGenislikleri(tablo, 105, 130, 150, 100, 90, 90);
        panel.add(new JScrollPane(tablo), BorderLayout.CENTER);

        JPanel alt = new JPanel(new FlowLayout(FlowLayout.LEFT));
        JButton nobet = new JButton("Nöbet Durumunu Değiştir");
        nobet.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                nobetDegistir();
            }
        });
        JButton dinlendi = new JButton("Dinlendi (Saati Sıfırla)");
        dinlendi.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                dinlendi();
            }
        });
        JButton cikar = new JButton("Görevden Çıkar");
        cikar.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                cikar();
            }
        });
        alt.add(nobet);
        alt.add(dinlendi);
        alt.add(cikar);
        panel.add(alt, BorderLayout.SOUTH);
        return panel;
    }

    private void tipeGoreAyarla() {
        boolean gonullu = tipKutusu.getSelectedIndex() == 0;
        gorevKutusu.setEnabled(gonullu);
        unvanKutusu.setEnabled(!gonullu);
        nobetKutusu.setEnabled(!gonullu);
    }

    private void ekle() {
        try {
            int yas = tamSayiOku(yasAlani.getText(), "Yaş");
            ToplanmaAlani alan = (ToplanmaAlani) formAlanKutusu.getSelectedItem();
            if (alan == null) {
                hata("Önce bir toplanma alanı tanımlanmalıdır.");
                return;
            }
            Kisi gorevli;
            if (tipKutusu.getSelectedIndex() == 0) {
                gorevli = new Gonullu(tcAlani.getText().trim(), adAlani.getText(), soyadAlani.getText(), yas,
                        telefonAlani.getText(), (GorevAlani) gorevKutusu.getSelectedItem());
            } else {
                SaglikPersoneli personel = new SaglikPersoneli(tcAlani.getText().trim(), adAlani.getText(),
                        soyadAlani.getText(), yas, telefonAlani.getText(),
                        (SaglikPersoneli.Unvan) unvanKutusu.getSelectedItem());
                personel.setNobette(nobetKutusu.isSelected());
                gorevli = personel;
            }
            servis.gorevliEkle(gorevli, alan);
            bilgi(gorevli + " " + alan.getAd() + " alanına eklendi.");
            tcAlani.setText("");
            adAlani.setText("");
            soyadAlani.setText("");
            yasAlani.setText("");
            telefonAlani.setText("");
            alanKutusu.setSelectedItem(alan);
            pencere.tumunuYenile();
        } catch (GecersizVeriException e) {
            hata(e.getMessage());
        } catch (VeritabaniException e) {
            hata("Veritabanı hatası: " + e.getMessage());
        }
    }

    private Kisi seciliGorevli() {
        int satir = tablo.getSelectedRow();
        if (satir < 0 || satir >= gosterilenler.size()) {
            hata("Lütfen tablodan bir görevli seçin.");
            return null;
        }
        return gosterilenler.get(satir);
    }

    private void nobetDegistir() {
        Kisi k = seciliGorevli();
        if (k == null) {
            return;
        }
        if (!(k instanceof SaglikPersoneli)) {
            hata("Nöbet durumu sadece sağlık personeli için değiştirilebilir.");
            return;
        }
        try {
            servis.nobetDurumunuDegistir((SaglikPersoneli) k);
            pencere.tumunuYenile();
        } catch (VeritabaniException e) {
            hata("Veritabanı hatası: " + e.getMessage());
        }
    }

    private void dinlendi() {
        Kisi k = seciliGorevli();
        if (k == null) {
            return;
        }
        if (!(k instanceof Gonullu)) {
            hata("Bu işlem sadece gönüllüler için geçerlidir.");
            return;
        }
        try {
            servis.gonulluDinlendi((Gonullu) k);
            pencere.tumunuYenile();
        } catch (VeritabaniException e) {
            hata("Veritabanı hatası: " + e.getMessage());
        }
    }

    private void cikar() {
        Kisi k = seciliGorevli();
        if (k == null || !onayla(k.getAdSoyad() + " görevden çıkarılsın mı?")) {
            return;
        }
        try {
            servis.gorevliCikar(k.getTcKimlikNo());
            pencere.tumunuYenile();
        } catch (GecersizVeriException e) {
            hata(e.getMessage());
        } catch (VeritabaniException e) {
            hata("Veritabanı hatası: " + e.getMessage());
        }
    }

    private void tabloyuDoldur() {
        int seciliSatir = tablo.getSelectedRow();
        model.setRowCount(0);
        gosterilenler.clear();

        ToplanmaAlani alan = (ToplanmaAlani) alanKutusu.getSelectedItem();
        if (alan == null) {
            return;
        }
        for (Kisi k : alan.getGorevliler()) {
            String saat;
            String durum;
            if (k instanceof Gonullu) {
                Gonullu g = (Gonullu) k;
                saat = g.getCalistigiSaat() + " / " + Gonullu.MAKS_VARDIYA_SAATI;
                if (g.dinlenmeliMi()) {
                    durum = "DİNLENMELİ";
                } else {
                    durum = "Çalışıyor";
                }
            } else {
                saat = "-";
                if (((SaglikPersoneli) k).isNobette()) {
                    durum = "Nöbette";
                } else {
                    durum = "Nöbet dışı";
                }
            }
            model.addRow(new Object[]{k.getTcKimlikNo(), k.getAdSoyad(), k.getRol(), k.getTelefon(), saat, durum});
            gosterilenler.add(k);
        }
        if (seciliSatir >= 0 && seciliSatir < model.getRowCount()) {
            tablo.setRowSelectionInterval(seciliSatir, seciliSatir);
        }
    }

    @Override
    public void yenile() {
        alanKutusunuGuncelle(alanKutusu);
        alanKutusunuGuncelle(formAlanKutusu);
        tabloyuDoldur();
    }
}
