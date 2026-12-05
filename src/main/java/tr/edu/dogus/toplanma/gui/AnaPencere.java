package tr.edu.dogus.toplanma.gui;

import tr.edu.dogus.toplanma.Uygulama;
import tr.edu.dogus.toplanma.db.Veritabani;
import tr.edu.dogus.toplanma.exception.VeritabaniException;
import tr.edu.dogus.toplanma.model.OlayKaydi;
import tr.edu.dogus.toplanma.servis.OlayDinleyici;
import tr.edu.dogus.toplanma.servis.SimulasyonServisi;
import tr.edu.dogus.toplanma.servis.YonetimServisi;

import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JMenu;
import javax.swing.JMenuBar;
import javax.swing.JMenuItem;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JTabbedPane;
import javax.swing.Timer;
import javax.swing.border.EmptyBorder;
import javax.swing.event.ChangeEvent;
import javax.swing.event.ChangeListener;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

public class AnaPencere extends JFrame implements OlayDinleyici {

    private static final String[] HIZ_SECENEKLERI = {"Yavaş (1 saat = 3 sn)", "Normal (1 saat = 1 sn)", "Hızlı (1 saat = 0,3 sn)"};
    private static final int[] HIZLAR_MS = {3000, 1000, 300};
    private static final DateTimeFormatter SAAT_BICIMI =
            DateTimeFormatter.ofPattern("d MMMM yyyy EEEE, HH:mm", Locale.forLanguageTag("tr-TR"));

    private final Veritabani vt;
    private final YonetimServisi servis;
    private final SimulasyonServisi simulasyon;
    private final Timer zamanlayici;

    private final JLabel saatEtiketi = new JLabel();
    private final JLabel gecenEtiketi = new JLabel();
    private final JButton baslatButonu = new JButton("Simülasyonu Başlat");
    private final JComboBox<String> hizKutusu = new JComboBox<>(HIZ_SECENEKLERI);
    private final JCheckBox yeniGelisKutusu = new JCheckBox("Yeni afetzede gelişlerini simüle et", true);

    private final JTabbedPane sekmeler = new JTabbedPane();
    private final BildirimPaneli bildirimPaneli = new BildirimPaneli();

    public AnaPencere(Veritabani vt, YonetimServisi servis, SimulasyonServisi simulasyon) {
        super(Uygulama.UYGULAMA_ADI);
        this.vt = vt;
        this.servis = servis;
        this.simulasyon = simulasyon;

        // Swing Timer, verilen süre aralıklarla actionPerformed'ı arayüz iş parçacığında çalıştırır.
        // Böylece simülasyon ilerlerken ekran donmaz ve tablolar güvenle güncellenebilir.
        zamanlayici = new Timer(HIZLAR_MS[1], new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                birSaatIlerlet();
            }
        });
        hizKutusu.setSelectedIndex(1);
        hizKutusu.setPrototypeDisplayValue(HIZ_SECENEKLERI[2] + "      ");

        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setMinimumSize(new Dimension(1200, 720));
        setSize(1440, 860);
        setLocationRelativeTo(null);

        setJMenuBar(menuOlustur());
        add(ustBaslikOlustur(), BorderLayout.NORTH);

        sekmeler.addTab("Genel Durum", new GenelDurumPaneli(servis, this));
        sekmeler.addTab("Afetzedeler", new AfetzedePaneli(servis, this));
        sekmeler.addTab("Stoklar", new StokPaneli(servis, this));
        sekmeler.addTab("Görevliler", new GorevliPaneli(servis, this));
        sekmeler.addTab("Kayıp İlanları", new KayipIlaniPaneli(servis, this));
        sekmeler.addTab("Toplanma Alanları", new AlanYonetimPaneli(servis, this));
        sekmeler.addChangeListener(new ChangeListener() {
            @Override
            public void stateChanged(ChangeEvent e) {
                tumunuYenile();
            }
        });

        add(sekmeler, BorderLayout.CENTER);
        add(bildirimPaneli, BorderLayout.EAST);

        try {
            bildirimPaneli.gecmisiYukle(servis.sonOlaylar(100));
        } catch (VeritabaniException e) {
            System.err.println("Eski bildirimler yüklenemedi: " + e.getMessage());
        }
        servis.dinleyiciEkle(this);

        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                zamanlayici.stop();
                AnaPencere.this.vt.kapat();
            }
        });

        tumunuYenile();
    }

    private JMenuBar menuOlustur() {
        JMenuBar cubuk = new JMenuBar();
        JMenu dosya = new JMenu("Dosya");
        JMenuItem cikis = new JMenuItem("Çıkış");
        cikis.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                dispatchEvent(new WindowEvent(AnaPencere.this, WindowEvent.WINDOW_CLOSING));
            }
        });
        dosya.add(cikis);

        JMenu yardim = new JMenu("Yardım");
        JMenuItem hakkinda = new JMenuItem("Hakkında");
        hakkinda.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                JOptionPane.showMessageDialog(AnaPencere.this,
                        Uygulama.UYGULAMA_ADI + "\n\n"
                                + "Doğuş Üniversitesi - Bilgisayar Programcılığı\n"
                                + "Nesne Tabanlı Programlama Dersi Projesi\n\n"
                                + "Geliştirenler: " + Uygulama.GELISTIRICILER,
                        "Hakkında", JOptionPane.INFORMATION_MESSAGE);
            }
        });
        yardim.add(hakkinda);

        cubuk.add(dosya);
        cubuk.add(yardim);
        return cubuk;
    }

    private JPanel ustBaslikOlustur() {
        JPanel ust = new JPanel(new BorderLayout());
        ust.setBackground(Renkler.BASLIK);
        ust.setBorder(new EmptyBorder(10, 16, 10, 16));

        JPanel sol = new JPanel(new GridLayout(2, 1));
        sol.setOpaque(false);
        JLabel baslik = new JLabel("Afet Toplanma Alanı Yönetim Sistemi");
        baslik.setFont(baslik.getFont().deriveFont(Font.BOLD, 20f));
        baslik.setForeground(Color.WHITE);
        saatEtiketi.setForeground(new Color(0xBBDEFB));
        saatEtiketi.setFont(saatEtiketi.getFont().deriveFont(14f));
        sol.add(baslik);
        sol.add(saatEtiketi);
        ust.add(sol, BorderLayout.WEST);

        JPanel sag = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 4));
        sag.setOpaque(false);

        gecenEtiketi.setForeground(Color.WHITE);
        yeniGelisKutusu.setOpaque(false);
        yeniGelisKutusu.setForeground(Color.WHITE);
        yeniGelisKutusu.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                simulasyon.setYeniGelisAktif(yeniGelisKutusu.isSelected());
            }
        });

        hizKutusu.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                int ms = HIZLAR_MS[hizKutusu.getSelectedIndex()];
                zamanlayici.setDelay(ms);
                zamanlayici.setInitialDelay(ms);
            }
        });

        baslatButonu.setFont(baslatButonu.getFont().deriveFont(Font.BOLD));
        baslatButonu.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                baslatDurdur();
            }
        });

        JButton adimButonu = new JButton("+1 Saat");
        adimButonu.setToolTipText("Simülasyonu elle bir saat ilerletir");
        adimButonu.addActionListener(new ActionListener() {
            @Override
            public void actionPerformed(ActionEvent e) {
                birSaatIlerlet();
            }
        });

        sag.add(gecenEtiketi);
        sag.add(yeniGelisKutusu);
        sag.add(hizKutusu);
        sag.add(adimButonu);
        sag.add(baslatButonu);
        ust.add(sag, BorderLayout.EAST);

        return ust;
    }

    public void goster() {
        setExtendedState(JFrame.MAXIMIZED_BOTH);
        setVisible(true);
    }

    private void baslatDurdur() {
        if (zamanlayici.isRunning()) {
            zamanlayici.stop();
            baslatButonu.setText("Simülasyonu Başlat");
        } else {
            zamanlayici.start();
            baslatButonu.setText("Simülasyonu Durdur");
        }
    }

    private void birSaatIlerlet() {
        try {
            simulasyon.birSaatIlerlet();
        } catch (RuntimeException e) {
            // Beklenmeyen bir hata her saniye tekrar etmesin diye simülasyon durdurulur,
            // hata mesajını genel hata yakalayıcı gösterir
            if (zamanlayici.isRunning()) {
                baslatDurdur();
            }
            throw e;
        }
        tumunuYenile();
    }

    // Sadece görünen sekme yenilenir, diğerleri açıldıklarında yenilenir (gereksiz işlem yapılmasın diye)
    public void tumunuYenile() {
        saatEtiketi.setText("Simülasyon zamanı: " + servis.getSimZaman().format(SAAT_BICIMI));
        gecenEtiketi.setText("Geçen: " + simulasyon.getGecenSaat() + " saat   ");
        Yenilenebilir gorunen = (Yenilenebilir) sekmeler.getSelectedComponent();
        if (gorunen != null) {
            gorunen.yenile();
        }
    }

    @Override
    public void olayOlustu(OlayKaydi olay) {
        bildirimPaneli.ekle(olay);
    }
}
