package tr.edu.dogus.toplanma.db;

import tr.edu.dogus.toplanma.exception.GecersizVeriException;
import tr.edu.dogus.toplanma.exception.VeritabaniException;
import tr.edu.dogus.toplanma.model.Afetzede;
import tr.edu.dogus.toplanma.model.OncelikDurumu;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class AfetzedeDao {

    private final Veritabani vt;

    public AfetzedeDao(Veritabani vt) {
        this.vt = vt;
    }

    public void ekle(Afetzede a, int alanId) throws VeritabaniException {
        String sql = "INSERT INTO afetzede (tc_kimlik_no, ad, soyad, yas, telefon, durum, kayit_zamani, alan_id)"
                + " VALUES (?, ?, ?, ?, ?, ?, ?, ?)";
        try (PreparedStatement ps = vt.getBaglanti().prepareStatement(sql)) {
            ps.setString(1, a.getTcKimlikNo());
            ps.setString(2, a.getAd());
            ps.setString(3, a.getSoyad());
            ps.setInt(4, a.getYas());
            ps.setString(5, a.getTelefon());
            ps.setString(6, a.getDurum().name());
            ps.setString(7, a.getKayitZamani().toString());
            ps.setInt(8, alanId);
            ps.executeUpdate();
        } catch (SQLException e) {
            if (e.getMessage() != null && e.getMessage().contains("UNIQUE")) {
                throw new VeritabaniException(a.getTcKimlikNo() + " numaralı kişi başka bir alanda zaten kayıtlı.", e);
            }
            throw new VeritabaniException("Afetzede kaydedilemedi: " + e.getMessage(), e);
        }
    }

    public void guncelle(Afetzede a) throws VeritabaniException {
        String sql = "UPDATE afetzede SET ad = ?, soyad = ?, yas = ?, telefon = ?, durum = ? WHERE tc_kimlik_no = ?";
        try (PreparedStatement ps = vt.getBaglanti().prepareStatement(sql)) {
            ps.setString(1, a.getAd());
            ps.setString(2, a.getSoyad());
            ps.setInt(3, a.getYas());
            ps.setString(4, a.getTelefon());
            ps.setString(5, a.getDurum().name());
            ps.setString(6, a.getTcKimlikNo());
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new VeritabaniException("Afetzede güncellenemedi: " + e.getMessage(), e);
        }
    }

    public void alanDegistir(String tc, int yeniAlanId) throws VeritabaniException {
        try (PreparedStatement ps = vt.getBaglanti().prepareStatement(
                "UPDATE afetzede SET alan_id = ? WHERE tc_kimlik_no = ?")) {
            ps.setInt(1, yeniAlanId);
            ps.setString(2, tc);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new VeritabaniException("Afetzede taşınamadı: " + e.getMessage(), e);
        }
    }

    public void sil(String tc) throws VeritabaniException {
        try (PreparedStatement ps = vt.getBaglanti().prepareStatement("DELETE FROM afetzede WHERE tc_kimlik_no = ?")) {
            ps.setString(1, tc);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new VeritabaniException("Afetzede silinemedi: " + e.getMessage(), e);
        }
    }

    public List<Afetzede> alanaGoreGetir(int alanId) throws VeritabaniException {
        List<Afetzede> liste = new ArrayList<>();
        String sql = "SELECT * FROM afetzede WHERE alan_id = ? ORDER BY kayit_zamani";
        try (PreparedStatement ps = vt.getBaglanti().prepareStatement(sql)) {
            ps.setInt(1, alanId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    liste.add(new Afetzede(
                            rs.getString("tc_kimlik_no"),
                            rs.getString("ad"),
                            rs.getString("soyad"),
                            rs.getInt("yas"),
                            rs.getString("telefon"),
                            OncelikDurumu.valueOf(rs.getString("durum")),
                            LocalDateTime.parse(rs.getString("kayit_zamani"))));
                }
            }
        } catch (SQLException e) {
            throw new VeritabaniException("Afetzedeler okunamadı: " + e.getMessage(), e);
        } catch (GecersizVeriException e) {
            throw new VeritabaniException("Veritabanında hatalı afetzede kaydı var: " + e.getMessage(), e);
        }
        return liste;
    }
}
