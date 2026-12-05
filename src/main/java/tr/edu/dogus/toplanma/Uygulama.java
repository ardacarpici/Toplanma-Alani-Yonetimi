package tr.edu.dogus.toplanma;

import tr.edu.dogus.toplanma.db.OlayDao;
import tr.edu.dogus.toplanma.db.OrnekVeri;
import tr.edu.dogus.toplanma.db.Veritabani;
import tr.edu.dogus.toplanma.exception.VeritabaniException;
import tr.edu.dogus.toplanma.gui.AnaPencere;
import tr.edu.dogus.toplanma.model.OlayKaydi;
import tr.edu.dogus.toplanma.servis.SimulasyonServisi;
import tr.edu.dogus.toplanma.servis.YonetimServisi;

import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;
import java.awt.Font;
import java.time.LocalDateTime;
import java.util.List;

public class Uygulama
{

    public static final String UYGULAMA_ADI = "Afet Toplanma Alanı Yönetim Sistemi";
    // "Yardım > Hakkında" penceresinde görünür
    public static final String GELISTIRICILER = "Ardacan Çarpıcı, Ali Jiyan Aydar";
    public static final String VERITABANI_DOSYASI = "toplanma.db";

    public static void main(String[] args)
    {
        hataYakalayicisiniKur();
        temayiAyarla();
        // Swing bileşenleri kendi iş parçacığında (Event Dispatch Thread) oluşturulmalıdır
        SwingUtilities.invokeLater(new Runnable() {
            @Override
            public void run() {
                baslat();
            }
        });
    }

    // try-catch bloklarının yakalamadığı beklenmedik bir hata olursa program sessizce bozulmasın:
    // kullanıcıya mesaj gösterilir, ayrıntı konsola yazılır. Arayüz çalışmaya devam eder.
    private static void hataYakalayicisiniKur()
    {
        Thread.setDefaultUncaughtExceptionHandler(new Thread.UncaughtExceptionHandler()
        {
            @Override
            public void uncaughtException(Thread thread, final Throwable hata)
            {
                hata.printStackTrace();
                SwingUtilities.invokeLater(new Runnable() {
                    @Override
                    public void run()
                    {
                        JOptionPane.showMessageDialog(null,
                                "Beklenmeyen bir hata oluştu, son işlem tamamlanamadı:\n" + hata,
                                "Beklenmeyen Hata", JOptionPane.ERROR_MESSAGE);
                    }
                });
            }
        });
    }

    private static void temayiAyarla() {
        try
        {
            for (UIManager.LookAndFeelInfo bilgi : UIManager.getInstalledLookAndFeels()) {
                if ("Nimbus".equals(bilgi.getName())) {
                    UIManager.setLookAndFeel(bilgi.getClassName());
                    UIManager.put("defaultFont", new Font("SansSerif", Font.PLAIN, 13));
                    // Java'nın hazır mesaj kutularında Türkçe düğme yazıları
                    UIManager.put("OptionPane.okButtonText", "Tamam");
                    UIManager.put("OptionPane.cancelButtonText", "İptal");
                    UIManager.put("OptionPane.yesButtonText", "Evet");
                    UIManager.put("OptionPane.noButtonText", "Hayır");
                    break;
                }
            }
        } catch (Exception e)
        {
            System.err.println("Nimbus teması yüklenemedi, varsayılan tema kullanılacak.");
        }
    }

    private static void baslat()
    {
        try
        {
            Veritabani vt = new Veritabani(VERITABANI_DOSYASI);
            new OrnekVeri(vt).gerekirseYukle();

            // Simülasyon saati, program kapatılmadan önceki son olayın zamanından devam eder
            LocalDateTime baslangic = LocalDateTime.now().withMinute(0).withSecond(0).withNano(0);
            List<OlayKaydi> sonOlay = new OlayDao(vt).sonOlaylar(1);
            if (!sonOlay.isEmpty() && sonOlay.get(0).getZaman().isAfter(baslangic)) {
                baslangic = sonOlay.get(0).getZaman();
            }

            YonetimServisi servis = new YonetimServisi(vt, baslangic);
            servis.verileriYukle();
            SimulasyonServisi simulasyon = new SimulasyonServisi(servis, System.currentTimeMillis());

            AnaPencere pencere = new AnaPencere(vt, servis, simulasyon);
            pencere.goster();
        }
        catch (VeritabaniException e)
        {
            JOptionPane.showMessageDialog(null, "Program başlatılamadı:\n" + e.getMessage(),
                    "Hata", JOptionPane.ERROR_MESSAGE);
            System.exit(1);
        }
    }
}
