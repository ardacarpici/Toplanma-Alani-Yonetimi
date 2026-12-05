package tr.edu.dogus.toplanma.db;

import tr.edu.dogus.toplanma.exception.GecersizVeriException;
import tr.edu.dogus.toplanma.exception.VeritabaniException;
import tr.edu.dogus.toplanma.model.ToplanmaAlani;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

public class AlanDao {

    private final Veritabani vt;

    public AlanDao(Veritabani vt) {
        this.vt = vt;
    }

    public void ekle(ToplanmaAlani alan) throws VeritabaniException {
        String sql = "INSERT INTO toplanma_alani (ad, ilce, kapasite, enlem, boylam) VALUES (?, ?, ?, ?, ?)";
        // RETURN_GENERATED_KEYS: veritabanının otomatik verdiği id'yi geri almak için
        try (PreparedStatement ps = vt.getBaglanti().prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, alan.getAd());
            ps.setString(2, alan.getIlce());
            ps.setInt(3, alan.getKapasite());
            ps.setDouble(4, alan.getEnlem());
            ps.setDouble(5, alan.getBoylam());
            ps.executeUpdate();

            try (ResultSet rs = ps.getGeneratedKeys()) {
                if (rs.next()) {
                    alan.setId(rs.getInt(1));
                }
            }
        } catch (SQLException e) {
            throw new VeritabaniException("Toplanma alanı kaydedilemedi: " + e.getMessage(), e);
        }
    }

    public void guncelle(ToplanmaAlani alan) throws VeritabaniException {
        String sql = "UPDATE toplanma_alani SET ad = ?, ilce = ?, kapasite = ? WHERE id = ?";
        try (PreparedStatement ps = vt.getBaglanti().prepareStatement(sql)) {
            ps.setString(1, alan.getAd());
            ps.setString(2, alan.getIlce());
            ps.setInt(3, alan.getKapasite());
            ps.setInt(4, alan.getId());
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new VeritabaniException("Toplanma alanı güncellenemedi: " + e.getMessage(), e);
        }
    }

    public void sil(int id) throws VeritabaniException {
        try (PreparedStatement ps = vt.getBaglanti().prepareStatement("DELETE FROM toplanma_alani WHERE id = ?")) {
            ps.setInt(1, id);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new VeritabaniException("Toplanma alanı silinemedi: " + e.getMessage(), e);
        }
    }

    public List<ToplanmaAlani> tumunuGetir() throws VeritabaniException {
        List<ToplanmaAlani> liste = new ArrayList<>();
        String sql = "SELECT * FROM toplanma_alani ORDER BY ad";
        try (PreparedStatement ps = vt.getBaglanti().prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                ToplanmaAlani alan = new ToplanmaAlani(rs.getString("ad"), rs.getString("ilce"),
                        rs.getInt("kapasite"), rs.getDouble("enlem"), rs.getDouble("boylam"));
                alan.setId(rs.getInt("id"));
                liste.add(alan);
            }
        } catch (SQLException e) {
            throw new VeritabaniException("Toplanma alanları okunamadı: " + e.getMessage(), e);
        } catch (GecersizVeriException e) {
            throw new VeritabaniException("Veritabanında hatalı alan kaydı var: " + e.getMessage(), e);
        }
        return liste;
    }

    public int alanSayisi() throws VeritabaniException {
        try (PreparedStatement ps = vt.getBaglanti().prepareStatement("SELECT COUNT(*) FROM toplanma_alani");
             ResultSet rs = ps.executeQuery()) {
            return rs.getInt(1);
        } catch (SQLException e) {
            throw new VeritabaniException("Alan sayısı okunamadı: " + e.getMessage(), e);
        }
    }
}
