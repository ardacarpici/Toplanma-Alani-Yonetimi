package tr.edu.dogus.toplanma.gui;

import tr.edu.dogus.toplanma.exception.GecersizVeriException;
import tr.edu.dogus.toplanma.model.ToplanmaAlani;
import tr.edu.dogus.toplanma.servis.YonetimServisi;
import tr.edu.dogus.toplanma.util.Dogrulama;

import javax.swing.BorderFactory;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.ListSelectionModel;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.List;

// Sekmelerdeki bütün panellerin ortak özellikleri: mesaj kutuları, form düzeni, sayı okuma vb.
public abstract class TemelPanel extends JPanel implements Yenilenebilir {

    protected static final DateTimeFormatter ZAMAN_BICIMI = DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm");

    protected final YonetimServisi servis;
    protected final AnaPencere pencere;

    protected TemelPanel(YonetimServisi servis, AnaPencere pencere) {
        super(new BorderLayout(10, 10));
        this.servis = servis;
        this.pencere = pencere;
        setBorder(new EmptyBorder(10, 10, 10, 10));
    }

    protected void hata(String mesaj) {
        JOptionPane.showMessageDialog(this, mesaj, "Hata", JOptionPane.ERROR_MESSAGE);
    }

    protected void bilgi(String mesaj) {
        JOptionPane.showMessageDialog(this, mesaj, "Bilgi", JOptionPane.INFORMATION_MESSAGE);
    }

    protected boolean onayla(String mesaj) {
        int cevap = JOptionPane.showConfirmDialog(this, mesaj, "Onay", JOptionPane.YES_NO_OPTION);
        return cevap == JOptionPane.YES_OPTION;
    }

    protected double sayiOku(String metin, String alanAdi) throws GecersizVeriException {
        if (metin == null || metin.trim().isEmpty()) {
            throw new GecersizVeriException(alanAdi + " boş bırakılamaz.");
        }
        double sayi;
        try {
            sayi = Double.parseDouble(metin.trim().replace(',', '.'));
        } catch (NumberFormatException e) {
            throw new GecersizVeriException(alanAdi + " alanına geçerli bir sayı girilmelidir.");
        }
        if (!Dogrulama.sonluSayiMi(sayi)) {
            throw new GecersizVeriException(alanAdi + " alanına geçerli bir sayı girilmelidir.");
        }
        return sayi;
    }

    protected int tamSayiOku(String metin, String alanAdi) throws GecersizVeriException {
        if (metin == null || metin.trim().isEmpty()) {
            throw new GecersizVeriException(alanAdi + " boş bırakılamaz.");
        }
        try {
            return Integer.parseInt(metin.trim());
        } catch (NumberFormatException e) {
            throw new GecersizVeriException(alanAdi + " alanına tam sayı girilmelidir.");
        }
    }

    // Tarih gg.aa.yyyy biçiminde ve takvimde gerçekten olan bir gün olmalı (31.02.2027 gibi tarihler reddedilir)
    protected LocalDate tarihOku(String metin, String alanAdi) throws GecersizVeriException {
        if (metin == null || metin.trim().isEmpty()) {
            throw new GecersizVeriException(alanAdi + " boş bırakılamaz.");
        }
        try {
            return LocalDate.parse(metin.trim(), Dogrulama.TARIH_BICIMI);
        } catch (DateTimeParseException e) {
            throw new GecersizVeriException(alanAdi + " gg.aa.yyyy biçiminde ve takvimde olan bir tarih olmalıdır (ör. 15.03.2027).");
        }
    }

    // Alan listesi değişmediyse kutu yeniden doldurulmaz, böylece kullanıcının seçimi kaybolmaz
    protected void alanKutusunuGuncelle(JComboBox<ToplanmaAlani> kutu) {
        List<ToplanmaAlani> alanlar = servis.getAlanlar();
        if (kutu.getItemCount() == alanlar.size()) {
            return;
        }
        Object secili = kutu.getSelectedItem();
        kutu.removeAllItems();
        for (ToplanmaAlani alan : alanlar) {
            kutu.addItem(alan);
        }
        if (secili != null) {
            kutu.setSelectedItem(secili);
        }
    }

    protected static DefaultTableModel modelOlustur(String... sutunlar) {
        return new DefaultTableModel(sutunlar, 0) {
            @Override
            public boolean isCellEditable(int satir, int sutun) {
                return false;
            }
        };
    }

    protected static JTable tabloOlustur(DefaultTableModel model) {
        JTable tablo = new JTable(model);
        tablo.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        tablo.setRowHeight(24);
        tablo.getTableHeader().setReorderingAllowed(false);
        tablo.setFillsViewportHeight(true);
        return tablo;
    }

    protected static void sutunGenislikleri(JTable tablo, int... genislikler) {
        for (int i = 0; i < genislikler.length; i++) {
            tablo.getColumnModel().getColumn(i).setPreferredWidth(genislikler[i]);
        }
    }

    protected static JPanel formPaneli(String baslik) {
        JPanel form = new JPanel(new GridBagLayout());
        form.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createTitledBorder(baslik), new EmptyBorder(6, 8, 6, 8)));
        return form;
    }

    protected static void formSatiriEkle(JPanel form, int satir, String etiket, JComponent bilesen) {
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.gridy = satir;
        gbc.insets = new Insets(4, 4, 4, 4);
        gbc.anchor = GridBagConstraints.WEST;

        gbc.gridx = 0;
        form.add(new JLabel(etiket), gbc);

        gbc.gridx = 1;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.weightx = 1;
        form.add(bilesen, gbc);
    }

    protected static void formButonuEkle(JPanel form, int satir, JComponent buton) {
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.gridy = satir;
        gbc.gridx = 0;
        gbc.gridwidth = 2;
        gbc.insets = new Insets(10, 4, 4, 4);
        gbc.fill = GridBagConstraints.HORIZONTAL;
        form.add(buton, gbc);
    }

    // Formun üstte toplanması için en alta boş, esneyen bir satır eklenir
    protected static void formuBitir(JPanel form, int satir) {
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.gridy = satir;
        gbc.weighty = 1;
        form.add(new JLabel(), gbc);
    }
}
