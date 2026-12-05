package tr.edu.dogus.toplanma.db;

import tr.edu.dogus.toplanma.exception.VeritabaniException;
import tr.edu.dogus.toplanma.model.OlayKaydi;
import tr.edu.dogus.toplanma.model.OlayTuru;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class OlayDao {

    private final Veritabani vt;

    public OlayDao(Veritabani vt) {
        this.vt = vt;
    }

    public void ekle(OlayKaydi olay) throws VeritabaniException {
        String sql = "INSERT INTO olay_kaydi (zaman, alan_id, tur, mesaj) VALUES (?, ?, ?, ?)";
        try (PreparedStatement ps = vt.getBaglanti().prepareStatement(sql)) {
            ps.setString(1, olay.getZaman().toString());
            if (olay.getAlanId() > 0) {
                ps.setInt(2, olay.getAlanId());
            } else {
                ps.setNull(2, Types.INTEGER);
            }
            ps.setString(3, olay.getTur().name());
            ps.setString(4, olay.getMesaj());
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new VeritabaniException("Olay kaydedilemedi: " + e.getMessage(), e);
        }
    }

    public List<OlayKaydi> sonOlaylar(int adet) throws VeritabaniException {
        List<OlayKaydi> liste = new ArrayList<>();
        try (PreparedStatement ps = vt.getBaglanti().prepareStatement("SELECT * FROM olay_kaydi ORDER BY id DESC LIMIT ?")) {
            ps.setInt(1, adet);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    OlayKaydi olay = new OlayKaydi(
                            LocalDateTime.parse(rs.getString("zaman")),
                            rs.getInt("alan_id"),
                            OlayTuru.valueOf(rs.getString("tur")),
                            rs.getString("mesaj"));
                    olay.setId(rs.getInt("id"));
                    liste.add(olay);
                }
            }
        } catch (SQLException e) {
            throw new VeritabaniException("Olaylar okunamadı: " + e.getMessage(), e);
        }
        return liste;
    }
}
