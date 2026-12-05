package tr.edu.dogus.toplanma.db;

import tr.edu.dogus.toplanma.exception.VeritabaniException;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

public class Veritabani {

    private static final String[] TABLOLAR = {
            "CREATE TABLE IF NOT EXISTS toplanma_alani ("
                    + " id INTEGER PRIMARY KEY AUTOINCREMENT,"
                    + " ad TEXT NOT NULL UNIQUE,"
                    + " ilce TEXT NOT NULL,"
                    + " kapasite INTEGER NOT NULL CHECK (kapasite > 0),"
                    + " enlem REAL NOT NULL,"
                    + " boylam REAL NOT NULL)",

            "CREATE TABLE IF NOT EXISTS afetzede ("
                    + " tc_kimlik_no TEXT PRIMARY KEY,"
                    + " ad TEXT NOT NULL,"
                    + " soyad TEXT NOT NULL,"
                    + " yas INTEGER NOT NULL,"
                    + " telefon TEXT,"
                    + " durum TEXT NOT NULL,"
                    + " kayit_zamani TEXT NOT NULL,"
                    + " alan_id INTEGER NOT NULL REFERENCES toplanma_alani(id) ON DELETE CASCADE)",

            "CREATE TABLE IF NOT EXISTS gorevli ("
                    + " tc_kimlik_no TEXT PRIMARY KEY,"
                    + " tip TEXT NOT NULL CHECK (tip IN ('GONULLU', 'SAGLIK')),"
                    + " ad TEXT NOT NULL,"
                    + " soyad TEXT NOT NULL,"
                    + " yas INTEGER NOT NULL,"
                    + " telefon TEXT,"
                    + " gorev_alani TEXT,"
                    + " calistigi_saat INTEGER DEFAULT 0,"
                    + " unvan TEXT,"
                    + " nobette INTEGER DEFAULT 0,"
                    + " alan_id INTEGER NOT NULL REFERENCES toplanma_alani(id) ON DELETE CASCADE)",

            "CREATE TABLE IF NOT EXISTS stok ("
                    + " id INTEGER PRIMARY KEY AUTOINCREMENT,"
                    + " alan_id INTEGER NOT NULL REFERENCES toplanma_alani(id) ON DELETE CASCADE,"
                    + " kategori TEXT NOT NULL CHECK (kategori IN ('GIDA', 'SAGLIK', 'BARINMA')),"
                    + " ad TEXT NOT NULL,"
                    + " birim TEXT NOT NULL,"
                    + " miktar REAL NOT NULL CHECK (miktar >= 0),"
                    + " kisi_basi_gunluk REAL,"
                    + " son_kullanma_tarihi TEXT,"
                    + " kullanim_orani REAL,"
                    + " receteli INTEGER,"
                    + " kisi_kapasitesi INTEGER,"
                    + " UNIQUE (alan_id, ad))",

            "CREATE TABLE IF NOT EXISTS kayip_ilani ("
                    + " id INTEGER PRIMARY KEY AUTOINCREMENT,"
                    + " aranan_ad_soyad TEXT NOT NULL,"
                    + " aranan_tc TEXT,"
                    + " ilan_veren_ad_soyad TEXT NOT NULL,"
                    + " ilan_veren_telefon TEXT NOT NULL,"
                    + " ilan_zamani TEXT NOT NULL,"
                    + " bulundu INTEGER NOT NULL DEFAULT 0,"
                    + " bulundugu_alan TEXT,"
                    + " bulunan_tc TEXT)",

            "CREATE TABLE IF NOT EXISTS olay_kaydi ("
                    + " id INTEGER PRIMARY KEY AUTOINCREMENT,"
                    + " zaman TEXT NOT NULL,"
                    + " alan_id INTEGER REFERENCES toplanma_alani(id) ON DELETE SET NULL,"
                    + " tur TEXT NOT NULL,"
                    + " mesaj TEXT NOT NULL)"
    };

    private final Connection baglanti;

    public Veritabani(String dosyaYolu) throws VeritabaniException {
        try {
            baglanti = DriverManager.getConnection("jdbc:sqlite:" + dosyaYolu);
            // try-with-resources: parantez içinde açılan nesne blok bitince otomatik kapatılır
            try (Statement st = baglanti.createStatement()) {
                // SQLite yabancı anahtar (FOREIGN KEY) kontrolünü varsayılan olarak kapalı tutar,
                // her bağlantıda açılmazsa ON DELETE CASCADE gibi kurallar çalışmaz
                st.execute("PRAGMA foreign_keys = ON");
                for (String sql : TABLOLAR) {
                    st.execute(sql);
                }
                // Önceki sürümle oluşturulmuş veritabanı dosyalarında bu sütun yok, açılırken eklenir
                sutunYoksaEkle(st, "kayip_ilani", "bulunan_tc", "TEXT");
            }
        } catch (SQLException e) {
            throw new VeritabaniException("Veritabanı açılamadı: " + e.getMessage(), e);
        }
    }

    // CREATE TABLE IF NOT EXISTS var olan tabloya yeni sütun eklemez. Bu yüzden sütun tabloda yoksa
    // ALTER TABLE ile eklenir; varsa hiçbir şey yapılmaz, eski kayıtlar korunur.
    private static void sutunYoksaEkle(Statement st, String tablo, String sutun, String tip) throws SQLException {
        try (ResultSet rs = st.executeQuery("PRAGMA table_info(" + tablo + ")")) {
            while (rs.next()) {
                if (sutun.equalsIgnoreCase(rs.getString("name"))) {
                    return;
                }
            }
        }
        st.execute("ALTER TABLE " + tablo + " ADD COLUMN " + sutun + " " + tip);
    }

    public Connection getBaglanti() {
        return baglanti;
    }

    public void kapat() {
        try {
            if (baglanti != null && !baglanti.isClosed()) {
                baglanti.close();
            }
        } catch (SQLException e) {
            System.err.println("Bağlantı kapatılırken hata: " + e.getMessage());
        }
    }
}
