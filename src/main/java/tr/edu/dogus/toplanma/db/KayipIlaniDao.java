package tr.edu.dogus.toplanma.db;

import tr.edu.dogus.toplanma.exception.GecersizVeriException;
import tr.edu.dogus.toplanma.exception.VeritabaniException;
import tr.edu.dogus.toplanma.model.KayipIlani;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class KayipIlaniDao {

    private final Veritabani vt;

    public KayipIlaniDao(Veritabani vt) {
        this.vt = vt;
    }

    public void ekle(KayipIlani ilan) throws VeritabaniException {
        String sql = "INSERT INTO kayip_ilani (aranan_ad_soyad, aranan_tc, ilan_veren_ad_soyad,"
                + " ilan_veren_telefon, ilan_zamani) VALUES (?, ?, ?, ?, ?)";
        try (PreparedStatement ps = vt.getBaglanti().prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, ilan.getArananAdSoyad());
            ps.setString(2, ilan.getArananTc());
            ps.setString(3, ilan.getIlanVerenAdSoyad());
            ps.setString(4, ilan.getIlanVerenTelefon());
            ps.setString(5, ilan.getIlanZamani().toString());
            ps.executeUpdate();

            try (ResultSet rs = ps.getGeneratedKeys()) {
                if (rs.next()) {
                    ilan.setId(rs.getInt(1));
                }
            }
        } catch (SQLException e) {
            throw new VeritabaniException("Kayıp ilanı kaydedilemedi: " + e.getMessage(), e);
        }
    }

    public void bulunduKaydet(KayipIlani ilan) throws VeritabaniException {
        try (PreparedStatement ps = vt.getBaglanti().prepareStatement(
                "UPDATE kayip_ilani SET bulundu = 1, bulundugu_alan = ?, bulunan_tc = ? WHERE id = ?")) {
            ps.setString(1, ilan.getBulunduguAlan());
            ps.setString(2, ilan.getBulunanTc());
            ps.setInt(3, ilan.getId());
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new VeritabaniException("Kayıp ilanı güncellenemedi: " + e.getMessage(), e);
        }
    }

    public List<KayipIlani> tumunuGetir() throws VeritabaniException {
        List<KayipIlani> liste = new ArrayList<>();
        try (PreparedStatement ps = vt.getBaglanti().prepareStatement("SELECT * FROM kayip_ilani ORDER BY bulundu, ilan_zamani DESC");
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                KayipIlani ilan = new KayipIlani(
                        rs.getString("aranan_ad_soyad"),
                        rs.getString("aranan_tc"),
                        rs.getString("ilan_veren_ad_soyad"),
                        rs.getString("ilan_veren_telefon"),
                        LocalDateTime.parse(rs.getString("ilan_zamani")));
                ilan.setId(rs.getInt("id"));
                if (rs.getInt("bulundu") == 1) {
                    String bulunanTc = rs.getString("bulunan_tc");
                    // Eski sürümde bulunan kişinin TC'si kaydedilmiyordu; TC ile açılan ilanda bulunan kişi aranan kişidir
                    if (bulunanTc == null) {
                        bulunanTc = ilan.getArananTc();
                    }
                    ilan.bulunduOlarakIsaretle(bulunanTc, rs.getString("bulundugu_alan"));
                }
                liste.add(ilan);
            }
        } catch (SQLException e) {
            throw new VeritabaniException("Kayıp ilanları okunamadı: " + e.getMessage(), e);
        } catch (GecersizVeriException e) {
            throw new VeritabaniException("Veritabanında hatalı ilan kaydı var: " + e.getMessage(), e);
        }
        return liste;
    }
}
