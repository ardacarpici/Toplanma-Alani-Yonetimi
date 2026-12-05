package tr.edu.dogus.toplanma.db;

import tr.edu.dogus.toplanma.exception.GecersizVeriException;
import tr.edu.dogus.toplanma.exception.VeritabaniException;
import tr.edu.dogus.toplanma.model.BarinmaStok;
import tr.edu.dogus.toplanma.model.GidaStok;
import tr.edu.dogus.toplanma.model.SaglikStok;
import tr.edu.dogus.toplanma.model.Stok;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Types;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

// Üç stok türü tek tabloda tutuluyor. Her tür kendi sütunlarını dolduruyor, diğerleri NULL kalıyor.
public class StokDao {

    private final Veritabani vt;

    public StokDao(Veritabani vt) {
        this.vt = vt;
    }

    public void ekle(Stok stok, int alanId) throws VeritabaniException {
        String sql = "INSERT INTO stok (alan_id, kategori, ad, birim, miktar, kisi_basi_gunluk,"
                + " son_kullanma_tarihi, kullanim_orani, receteli, kisi_kapasitesi) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
        try (PreparedStatement ps = vt.getBaglanti().prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, alanId);
            ps.setString(3, stok.getAd());
            ps.setString(4, stok.getBirim());
            ps.setDouble(5, stok.getMiktar());

            // Kullanılmayan sütunlara NULL yazmak için setNull kullanılıyor
            for (int i = 6; i <= 10; i++) {
                ps.setNull(i, Types.NULL);
            }

            if (stok instanceof GidaStok) {
                GidaStok g = (GidaStok) stok;
                ps.setString(2, "GIDA");
                ps.setDouble(6, g.getKisiBasiGunluk());
                ps.setString(7, g.getSonKullanmaTarihi().toString());
            } else if (stok instanceof SaglikStok) {
                SaglikStok s = (SaglikStok) stok;
                ps.setString(2, "SAGLIK");
                ps.setDouble(8, s.getGunlukKullanimOrani());
                ps.setInt(9, s.isReceteli() ? 1 : 0);
            } else if (stok instanceof BarinmaStok) {
                BarinmaStok b = (BarinmaStok) stok;
                ps.setString(2, "BARINMA");
                ps.setInt(10, b.getKisiKapasitesi());
            } else {
                throw new VeritabaniException("Bilinmeyen stok türü.");
            }
            ps.executeUpdate();

            try (ResultSet rs = ps.getGeneratedKeys()) {
                if (rs.next()) {
                    stok.setId(rs.getInt(1));
                }
            }
        } catch (SQLException e) {
            throw new VeritabaniException("Stok kaydedilemedi: " + e.getMessage(), e);
        }
    }

    public void miktarGuncelle(Stok stok) throws VeritabaniException {
        try (PreparedStatement ps = vt.getBaglanti().prepareStatement("UPDATE stok SET miktar = ? WHERE id = ?")) {
            ps.setDouble(1, stok.getMiktar());
            ps.setInt(2, stok.getId());
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new VeritabaniException("Stok miktarı güncellenemedi: " + e.getMessage(), e);
        }
    }

    // Gıda sevkiyatında miktarla birlikte son kullanma tarihi de değişebilir
    public void gidaPartisiKaydet(GidaStok gida) throws VeritabaniException {
        try (PreparedStatement ps = vt.getBaglanti().prepareStatement(
                "UPDATE stok SET miktar = ?, son_kullanma_tarihi = ? WHERE id = ?")) {
            ps.setDouble(1, gida.getMiktar());
            ps.setString(2, gida.getSonKullanmaTarihi().toString());
            ps.setInt(3, gida.getId());
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new VeritabaniException("Gıda stoğu güncellenemedi: " + e.getMessage(), e);
        }
    }

    public void sil(int id) throws VeritabaniException {
        try (PreparedStatement ps = vt.getBaglanti().prepareStatement("DELETE FROM stok WHERE id = ?")) {
            ps.setInt(1, id);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new VeritabaniException("Stok silinemedi: " + e.getMessage(), e);
        }
    }

    public List<Stok> alanaGoreGetir(int alanId) throws VeritabaniException {
        List<Stok> liste = new ArrayList<>();
        try (PreparedStatement ps = vt.getBaglanti().prepareStatement("SELECT * FROM stok WHERE alan_id = ? ORDER BY kategori, ad")) {
            ps.setInt(1, alanId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    String ad = rs.getString("ad");
                    String birim = rs.getString("birim");
                    double miktar = rs.getDouble("miktar");

                    Stok stok;
                    String kategori = rs.getString("kategori");
                    switch (kategori) {
                        case "GIDA":
                            stok = new GidaStok(ad, miktar, birim, rs.getDouble("kisi_basi_gunluk"),
                                    LocalDate.parse(rs.getString("son_kullanma_tarihi")));
                            break;
                        case "SAGLIK":
                            stok = new SaglikStok(ad, miktar, birim, rs.getDouble("kullanim_orani"),
                                    rs.getInt("receteli") == 1);
                            break;
                        case "BARINMA":
                            stok = new BarinmaStok(ad, miktar, birim, rs.getInt("kisi_kapasitesi"));
                            break;
                        default:
                            throw new VeritabaniException("Bilinmeyen stok kategorisi: " + kategori);
                    }
                    stok.setId(rs.getInt("id"));
                    liste.add(stok);
                }
            }
        } catch (SQLException e) {
            throw new VeritabaniException("Stoklar okunamadı: " + e.getMessage(), e);
        } catch (GecersizVeriException e) {
            throw new VeritabaniException("Veritabanında hatalı stok kaydı var: " + e.getMessage(), e);
        }
        return liste;
    }
}
