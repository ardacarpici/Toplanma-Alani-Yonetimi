package tr.edu.dogus.toplanma.gui;

import tr.edu.dogus.toplanma.exception.GecersizVeriException;
import tr.edu.dogus.toplanma.exception.VeritabaniException;
import tr.edu.dogus.toplanma.model.Afetzede;
import tr.edu.dogus.toplanma.model.KayipIlani;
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
import java.util.ArrayList;
import java.util.List;

public class KayipIlaniPaneli extends TemelPanel {

    private static final int DURUM_SUTUNU = 5;

    private final JTextField arananAlani = new JTextField(14);
    private final JTextField arananTcAlani = new JTextField(14);
    private final JTextField ilanVerenAlani = new JTextField(14);
    private final JTextField telefonAlani = new JTextField(14);

    private final DefaultTableModel model = modelOlustur(
            "Aranan Kişi", "Aranan TC", "İlan Veren", "Telefon", "İlan Zamanı", "Durum", "Bulunduğu Alan");
    private final JTable tablo = tabloOlustur(model);
    private final List<KayipIlani> gosterilenler = new ArrayList<>();

    public KayipIlaniPaneli(YonetimServisi servis, AnaPencere pencere) {
        super(servis, pencere);

        JPanel form = formPaneli("Yeni Kayıp İlanı");
        formSatiriEkle(form, 0, "Aranan ad soyad:", arananAlani);
        formSatiriEkle(form, 1, "Aranan TC (biliniyorsa):", arananTcAlani);
        formSatiriEkle(form, 2, "İlan veren ad soyad:", ilanVerenAlani);
        formSatiriEkle(form, 3, "İlan veren telefon:", telefonAlani);

        JButton kaydet = new JButton("İlanı Kaydet ve Ara");
        kaydet.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                kaydet();
            }
        });
        formButonuEkle(form, 4, kaydet);
        formButonuEkle(form, 5, new JLabel("<html><body style='width:230px'><font color='gray'>İlan açıldığında "
                + "bütün alanlardaki kayıtlar taranır. Kişi daha sonra herhangi bir alana kaydedilirse "
                + "sistem otomatik bildirim verir. TC ile yapılan eşleşme kesindir ve ilan kapanır. "
                + "Sadece isimle yapılan eşleşme olasıdır: kimlik teyit edildikten sonra ilan tablodan "
                + "seçilip kapatılır.</font></body></html>"));
        formuBitir(form, 6);
        add(form, BorderLayout.WEST);

        tablo.setDefaultRenderer(Object.class, new DurumRenkleyici(DURUM_SUTUNU));
        sutunGenislikleri(tablo, 105, 95, 95, 105, 100, 130, 135);
        add(new JScrollPane(tablo), BorderLayout.CENTER);

        JPanel alt = new JPanel(new FlowLayout(FlowLayout.LEFT));
        JButton teyit = new JButton("Kimlik Teyit Edildi - İlanı Kapat");
        teyit.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                seciliIlaniTeyitEt();
            }
        });
        alt.add(teyit);
        alt.add(new JLabel("  Olası eşleşmede kişinin kimliği doğrulandıktan sonra kullanın."));
        add(alt, BorderLayout.SOUTH);
    }

    private void kaydet() {
        try {
            KayipIlani ilan = new KayipIlani(arananAlani.getText(), arananTcAlani.getText().trim(),
                    ilanVerenAlani.getText(), telefonAlani.getText().replace(" ", ""));
            ToplanmaAlani bulunan = servis.kayipIlaniEkle(ilan);
            if (bulunan != null && ilan.isBulundu()) {
                bilgi(ilan.getArananAdSoyad() + " bulundu!\n" + bulunan.getAd() + " (" + bulunan.getIlce()
                        + ") toplanma alanında kayıtlı.");
            } else if (bulunan != null) {
                bilgi("Olası eşleşme: " + bulunan.getAd() + " alanında aynı ad soyadla kayıtlı kişi var.\n"
                        + "Kimlik teyit edilene kadar ilan açık kalacak. Teyit edilirse ilanı tablodan seçip\n"
                        + "\"Kimlik Teyit Edildi - İlanı Kapat\" düğmesini kullanın.");
            } else {
                bilgi("İlan kaydedildi.\nKişi henüz hiçbir alanda kayıtlı değil, kaydedildiğinde bildirim verilecek.");
            }
            arananAlani.setText("");
            arananTcAlani.setText("");
            ilanVerenAlani.setText("");
            telefonAlani.setText("");
            pencere.tumunuYenile();
        } catch (GecersizVeriException e) {
            hata(e.getMessage());
        } catch (VeritabaniException e) {
            hata("Veritabanı hatası: " + e.getMessage());
        }
    }

    private void seciliIlaniTeyitEt() {
        int satir = tablo.getSelectedRow();
        if (satir < 0 || satir >= gosterilenler.size()) {
            hata("Lütfen tablodan bir ilan seçin.");
            return;
        }
        KayipIlani ilan = gosterilenler.get(satir);
        if (ilan.isBulundu()) {
            hata("Bu ilan zaten kapatılmış.");
            return;
        }
        List<Afetzede> adaylar = servis.olasiEslesmeler(ilan);
        if (adaylar.isEmpty()) {
            hata("Bu ilanla eşleşen kayıtlı kişi yok. Kişi bir alana kaydedildiğinde bildirim verilecek.");
            return;
        }
        String[] secenekler = new String[adaylar.size()];
        for (int i = 0; i < adaylar.size(); i++) {
            Afetzede a = adaylar.get(i);
            ToplanmaAlani alan = servis.afetzedeninAlani(a.getTcKimlikNo());
            secenekler[i] = a.getAdSoyad() + ", " + a.getYas() + " yaş, TC " + a.getTcKimlikNo() + " - " + alan.getAd();
        }
        Object secim = JOptionPane.showInputDialog(this, "Kimliği teyit edilen kişiyi seçin:", "Eşleşmeyi Teyit Et",
                JOptionPane.QUESTION_MESSAGE, null, secenekler, secenekler[0]);
        Afetzede secilen = null;
        for (int i = 0; i < secenekler.length; i++) {
            if (secenekler[i].equals(secim)) {
                secilen = adaylar.get(i);
            }
        }
        if (secilen == null) {
            return;
        }
        if (!onayla(secilen.getAdSoyad() + " için kimlik teyidi yapıldı mı?\nİlan \"bulundu\" olarak kapatılacak.")) {
            return;
        }
        try {
            servis.ilaniTeyitEtVeKapat(ilan, secilen);
            bilgi("İlan kapatıldı. İlan sahibine haber verilmeli:\n" + ilan.getIlanVerenAdSoyad() + " - "
                    + ilan.getIlanVerenTelefon());
            pencere.tumunuYenile();
        } catch (GecersizVeriException e) {
            hata(e.getMessage());
        } catch (VeritabaniException e) {
            hata("Veritabanı hatası: " + e.getMessage());
        }
    }

    @Override
    public void yenile() {
        int seciliSatir = tablo.getSelectedRow();
        model.setRowCount(0);
        gosterilenler.clear();
        for (KayipIlani ilan : servis.getKayipIlanlari()) {
            String tc = ilan.getArananTc();
            if (tc == null) {
                tc = "-";
            }
            String durum = "Aranıyor";
            String alan = "-";
            if (ilan.isBulundu()) {
                durum = "BULUNDU";
                alan = servis.bulunanKisininAlani(ilan);
            } else {
                int adaySayisi = servis.olasiEslesmeler(ilan).size();
                if (adaySayisi > 0) {
                    durum = "OLASI EŞLEŞME";
                    alan = adaySayisi + " aday, teyit bekliyor";
                }
            }
            model.addRow(new Object[]{ilan.getArananAdSoyad(), tc, ilan.getIlanVerenAdSoyad(),
                    ilan.getIlanVerenTelefon(), ilan.getIlanZamani().format(ZAMAN_BICIMI), durum, alan});
            gosterilenler.add(ilan);
        }
        if (seciliSatir >= 0 && seciliSatir < model.getRowCount()) {
            tablo.setRowSelectionInterval(seciliSatir, seciliSatir);
        }
    }
}
