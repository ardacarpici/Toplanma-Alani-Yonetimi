package tr.edu.dogus.toplanma.gui;

import tr.edu.dogus.toplanma.exception.GecersizVeriException;
import tr.edu.dogus.toplanma.exception.KapasiteDoluException;
import tr.edu.dogus.toplanma.exception.VeritabaniException;
import tr.edu.dogus.toplanma.model.Afetzede;
import tr.edu.dogus.toplanma.model.OncelikDurumu;
import tr.edu.dogus.toplanma.model.ToplanmaAlani;
import tr.edu.dogus.toplanma.servis.YonetimServisi;
import tr.edu.dogus.toplanma.util.Dogrulama;

import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

public class AfetzedePaneli extends TemelPanel {

    private static final String TUM_ALANLAR = "Tüm alanlar";
    private static final DateTimeFormatter KISA_ZAMAN = DateTimeFormatter.ofPattern("dd.MM HH:mm");

    private final JTextField tcAlani = new JTextField(14);
    private final JTextField adAlani = new JTextField(14);
    private final JTextField soyadAlani = new JTextField(14);
    private final JTextField yasAlani = new JTextField(14);
    private final JTextField telefonAlani = new JTextField(14);
    private final JComboBox<OncelikDurumu> durumKutusu = new JComboBox<>(OncelikDurumu.values());
    private final JComboBox<ToplanmaAlani> alanKutusu = new JComboBox<>();

    private final JComboBox<Object> filtreKutusu = new JComboBox<>();
    private final JTextField aramaAlani = new JTextField(16);
    private final JLabel sayacEtiketi = new JLabel();

    private final DefaultTableModel model = modelOlustur(
            "TC Kimlik No", "Ad Soyad", "Yaş", "Durum", "Puan", "Toplanma Alanı", "Kayıt");
    private final JTable tablo = tabloOlustur(model);
    private final List<Afetzede> gosterilenler = new ArrayList<>();

    public AfetzedePaneli(YonetimServisi servis, AnaPencere pencere) {
        super(servis, pencere);
        add(formuOlustur(), BorderLayout.WEST);
        add(listeyiOlustur(), BorderLayout.CENTER);
    }

    private JPanel formuOlustur() {
        JPanel form = formPaneli("Yeni Afetzede Kaydı");
        formSatiriEkle(form, 0, "TC Kimlik No:", tcAlani);
        formSatiriEkle(form, 1, "Ad:", adAlani);
        formSatiriEkle(form, 2, "Soyad:", soyadAlani);
        formSatiriEkle(form, 3, "Yaş:", yasAlani);
        formSatiriEkle(form, 4, "Telefon:", telefonAlani);
        formSatiriEkle(form, 5, "Durum:", durumKutusu);
        formSatiriEkle(form, 6, "Toplanma Alanı:", alanKutusu);

        JButton kaydet = new JButton("Kaydet");
        kaydet.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                kaydet();
            }
        });
        formButonuEkle(form, 7, kaydet);

        JButton temizle = new JButton("Formu Temizle");
        temizle.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                formuTemizle();
            }
        });
        formButonuEkle(form, 8, temizle);

        JLabel not = new JLabel("<html><body style='width:210px'><font color='gray'>Seçilen alan %90 doluysa "
                + "öncelikli olmayan kişiler en yakın uygun alana otomatik yönlendirilir. "
                + "Telefon zorunlu değildir.</font></body></html>");
        formButonuEkle(form, 9, not);
        formuBitir(form, 10);
        return form;
    }

    private JPanel listeyiOlustur() {
        JPanel panel = new JPanel(new BorderLayout(5, 5));

        JPanel ust = new JPanel(new FlowLayout(FlowLayout.LEFT));
        ust.add(new JLabel("Alan:"));
        ust.add(filtreKutusu);
        ust.add(new JLabel("   Ara (ad veya TC):"));
        ust.add(aramaAlani);
        ust.add(sayacEtiketi);
        panel.add(ust, BorderLayout.NORTH);

        filtreKutusu.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                tabloyuDoldur();
            }
        });
        aramaAlani.getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent e) {
                tabloyuDoldur();
            }

            @Override
            public void removeUpdate(DocumentEvent e) {
                tabloyuDoldur();
            }

            @Override
            public void changedUpdate(DocumentEvent e) {
                tabloyuDoldur();
            }
        });

        sutunGenislikleri(tablo, 105, 140, 40, 115, 45, 150, 90);
        panel.add(new JScrollPane(tablo), BorderLayout.CENTER);

        JPanel alt = new JPanel(new FlowLayout(FlowLayout.LEFT));
        JButton tasi = new JButton("Başka Alana Taşı");
        tasi.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                seciliyiTasi();
            }
        });
        JButton ayrildi = new JButton("Alandan Ayrıldı");
        ayrildi.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                seciliAyrildi();
            }
        });
        JButton durumDegistir = new JButton("Durumunu Güncelle");
        durumDegistir.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                seciliDurumGuncelle();
            }
        });
        alt.add(tasi);
        alt.add(ayrildi);
        alt.add(durumDegistir);
        alt.add(new JLabel("  Öncelik puanı yüksek olan üstte."));
        panel.add(alt, BorderLayout.SOUTH);
        return panel;
    }

    private void kaydet() {
        try {
            int yas = tamSayiOku(yasAlani.getText(), "Yaş");
            ToplanmaAlani istenen = (ToplanmaAlani) alanKutusu.getSelectedItem();
            if (istenen == null) {
                hata("Önce bir toplanma alanı tanımlanmalıdır.");
                return;
            }
            Afetzede a = new Afetzede(tcAlani.getText().trim(), adAlani.getText(), soyadAlani.getText(), yas,
                    telefonAlani.getText(), (OncelikDurumu) durumKutusu.getSelectedItem(), servis.getSimZaman());

            ToplanmaAlani yerlestigi = servis.afetzedeKaydet(a, istenen);
            if (yerlestigi == istenen) {
                bilgi(a.getAdSoyad() + " " + yerlestigi.getAd() + " alanına kaydedildi.");
            } else {
                bilgi(istenen.getAd() + " alanı dolu olduğu için " + a.getAdSoyad() + "\nen yakın uygun alan olan "
                        + yerlestigi.getAd() + " alanına yönlendirildi.\n(Mesafe: "
                        + String.format("%.1f km", istenen.mesafeKm(yerlestigi)) + ")");
            }
            formuTemizle();
            pencere.tumunuYenile();
        } catch (GecersizVeriException e) {
            hata(e.getMessage());
        } catch (KapasiteDoluException e) {
            hata(e.getMessage());
        } catch (VeritabaniException e) {
            hata("Veritabanı hatası: " + e.getMessage());
        }
    }

    private void formuTemizle() {
        tcAlani.setText("");
        adAlani.setText("");
        soyadAlani.setText("");
        yasAlani.setText("");
        telefonAlani.setText("");
        durumKutusu.setSelectedIndex(0);
        tcAlani.requestFocus();
    }

    private Afetzede seciliAfetzede() {
        int satir = tablo.getSelectedRow();
        if (satir < 0 || satir >= gosterilenler.size()) {
            return null;
        }
        return gosterilenler.get(satir);
    }

    private void seciliyiTasi() {
        Afetzede a = seciliAfetzede();
        if (a == null) {
            hata("Lütfen tablodan bir kişi seçin.");
            return;
        }
        Object hedef = JOptionPane.showInputDialog(this, a.getAdSoyad() + " hangi alana taşınsın?", "Alan Değiştir",
                JOptionPane.QUESTION_MESSAGE, null, servis.getAlanlar().toArray(), null);
        if (hedef == null) {
            return;
        }
        try {
            servis.afetzedeTasi(a.getTcKimlikNo(), (ToplanmaAlani) hedef);
            pencere.tumunuYenile();
        } catch (GecersizVeriException e) {
            hata(e.getMessage());
        } catch (KapasiteDoluException e) {
            hata(e.getMessage());
        } catch (VeritabaniException e) {
            hata("Veritabanı hatası: " + e.getMessage());
        }
    }

    private void seciliAyrildi() {
        Afetzede a = seciliAfetzede();
        if (a == null) {
            hata("Lütfen tablodan bir kişi seçin.");
            return;
        }
        if (!onayla(a.getAdSoyad() + " alandan ayrıldı olarak işaretlensin mi? Kayıt silinecek.")) {
            return;
        }
        try {
            servis.afetzedeAyrildi(a.getTcKimlikNo());
            pencere.tumunuYenile();
        } catch (GecersizVeriException e) {
            hata(e.getMessage());
        } catch (VeritabaniException e) {
            hata("Veritabanı hatası: " + e.getMessage());
        }
    }

    private void seciliDurumGuncelle() {
        Afetzede a = seciliAfetzede();
        if (a == null) {
            hata("Lütfen tablodan bir kişi seçin.");
            return;
        }
        Object yeni = JOptionPane.showInputDialog(this, a.getAdSoyad() + " için yeni durum:", "Durum Güncelle",
                JOptionPane.QUESTION_MESSAGE, null, OncelikDurumu.values(), a.getDurum());
        if (yeni == null) {
            return;
        }
        OncelikDurumu eski = a.getDurum();
        try {
            a.setDurum((OncelikDurumu) yeni);
            servis.afetzedeGuncelle(a);
            pencere.tumunuYenile();
        } catch (GecersizVeriException e) {
            hata(e.getMessage());
        } catch (VeritabaniException e) {
            try {
                a.setDurum(eski);
            } catch (GecersizVeriException ignored) {
                // eski durum zaten geçerliydi
            }
            hata("Veritabanı hatası: " + e.getMessage());
        }
    }

    private void filtreKutusunuGuncelle() {
        List<ToplanmaAlani> alanlar = servis.getAlanlar();
        if (filtreKutusu.getItemCount() == alanlar.size() + 1) {
            return;
        }
        Object secili = filtreKutusu.getSelectedItem();
        filtreKutusu.removeAllItems();
        filtreKutusu.addItem(TUM_ALANLAR);
        for (ToplanmaAlani alan : alanlar) {
            filtreKutusu.addItem(alan);
        }
        if (secili != null) {
            filtreKutusu.setSelectedItem(secili);
        }
    }

    private void tabloyuDoldur() {
        Afetzede onceSecili = seciliAfetzede();
        model.setRowCount(0);
        gosterilenler.clear();

        String aranan = Dogrulama.normalizeEt(aramaAlani.getText());
        Object filtre = filtreKutusu.getSelectedItem();

        for (ToplanmaAlani alan : servis.getAlanlar()) {
            if (filtre instanceof ToplanmaAlani && filtre != alan) {
                continue;
            }
            for (Afetzede a : alan.oncelikSirasinaGore()) {
                boolean uyuyor = aranan.isEmpty()
                        || a.getTcKimlikNo().startsWith(aranan)
                        || Dogrulama.normalizeEt(a.getAdSoyad()).contains(aranan);
                if (!uyuyor) {
                    continue;
                }
                model.addRow(new Object[]{a.getTcKimlikNo(), a.getAdSoyad(), a.getYas(), a.getDurum(),
                        a.oncelikPuani(), alan.getAd(), a.getKayitZamani().format(KISA_ZAMAN)});
                gosterilenler.add(a);
            }
        }
        sayacEtiketi.setText("   " + gosterilenler.size() + " kişi");

        if (onceSecili != null) {
            int indeks = gosterilenler.indexOf(onceSecili);
            if (indeks >= 0) {
                tablo.setRowSelectionInterval(indeks, indeks);
            }
        }
    }

    @Override
    public void yenile() {
        alanKutusunuGuncelle(alanKutusu);
        filtreKutusunuGuncelle();
        tabloyuDoldur();
    }
}
