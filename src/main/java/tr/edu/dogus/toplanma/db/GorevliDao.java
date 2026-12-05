package tr.edu.dogus.toplanma.db;

import tr.edu.dogus.toplanma.exception.GecersizVeriException;
import tr.edu.dogus.toplanma.exception.VeritabaniException;
import tr.edu.dogus.toplanma.model.GorevAlani;
import tr.edu.dogus.toplanma.model.Gonullu;
import tr.edu.dogus.toplanma.model.Kisi;
import tr.edu.dogus.toplanma.model.SaglikPersoneli;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

// Gönüllü ve sağlık personeli aynı "gorevli" tablosunda tutuluyor, "tip" sütunu hangisi olduğunu belirtiyor
public class GorevliDao {

    private final Veritabani vt;

    public GorevliDao(Veritabani vt) {
        this.vt = vt;
    }

    public void ekle(Kisi kisi, int alanId) throws VeritabaniException {
        String sql = "INSERT INTO gorevli (tc_kimlik_no, tip, ad, soyad, yas, telefon,"
                + " gorev_alani, calistigi_saat, unvan, nobette, alan_id) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
        try (PreparedStatement ps = vt.getBaglanti().prepareStatement(sql)) {
            ps.setString(1, kisi.getTcKimlikNo());
            ps.setString(3, kisi.getAd());
            ps.setString(4, kisi.getSoyad());
            ps.setInt(5, kisi.getYas());
            ps.setString(6, kisi.getTelefon());
            ps.setInt(11, alanId);

            if (kisi instanceof Gonullu) {
                Gonullu g = (Gonullu) kisi;
                ps.setString(2, "GONULLU");
                ps.setString(7, g.getGorevAlani().name());
                ps.setInt(8, g.getCalistigiSaat());
                ps.setString(9, null);
                ps.setInt(10, 0);
            } else if (kisi instanceof SaglikPersoneli) {
                SaglikPersoneli s = (SaglikPersoneli) kisi;
                ps.setString(2, "SAGLIK");
                ps.setString(7, null);
                ps.setInt(8, 0);
                ps.setString(9, s.getUnvan().name());
                ps.setInt(10, s.isNobette() ? 1 : 0);
            } else {
                throw new VeritabaniException("Sadece gönüllü veya sağlık personeli görevli olarak kaydedilebilir.");
            }
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new VeritabaniException("Görevli kaydedilemedi: " + e.getMessage(), e);
        }
    }

    public void guncelle(Kisi kisi) throws VeritabaniException {
        String sql = "UPDATE gorevli SET telefon = ?, gorev_alani = ?, calistigi_saat = ?, nobette = ? WHERE tc_kimlik_no = ?";
        try (PreparedStatement ps = vt.getBaglanti().prepareStatement(sql)) {
            ps.setString(1, kisi.getTelefon());
            if (kisi instanceof Gonullu) {
                Gonullu g = (Gonullu) kisi;
                ps.setString(2, g.getGorevAlani().name());
                ps.setInt(3, g.getCalistigiSaat());
                ps.setInt(4, 0);
            } else {
                SaglikPersoneli s = (SaglikPersoneli) kisi;
                ps.setString(2, null);
                ps.setInt(3, 0);
                ps.setInt(4, s.isNobette() ? 1 : 0);
            }
            ps.setString(5, kisi.getTcKimlikNo());
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new VeritabaniException("Görevli güncellenemedi: " + e.getMessage(), e);
        }
    }

    public void sil(String tc) throws VeritabaniException {
        try (PreparedStatement ps = vt.getBaglanti().prepareStatement("DELETE FROM gorevli WHERE tc_kimlik_no = ?")) {
            ps.setString(1, tc);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new VeritabaniException("Görevli silinemedi: " + e.getMessage(), e);
        }
    }

    public List<Kisi> alanaGoreGetir(int alanId) throws VeritabaniException {
        List<Kisi> liste = new ArrayList<>();
        try (PreparedStatement ps = vt.getBaglanti().prepareStatement("SELECT * FROM gorevli WHERE alan_id = ?")) {
            ps.setInt(1, alanId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    String tc = rs.getString("tc_kimlik_no");
                    String ad = rs.getString("ad");
                    String soyad = rs.getString("soyad");
                    int yas = rs.getInt("yas");
                    String telefon = rs.getString("telefon");

                    String tip = rs.getString("tip");
                    switch (tip) {
                        case "GONULLU":
                            Gonullu g = new Gonullu(tc, ad, soyad, yas, telefon,
                                    GorevAlani.valueOf(rs.getString("gorev_alani")));
                            g.saatEkle(rs.getInt("calistigi_saat"));
                            liste.add(g);
                            break;
                        case "SAGLIK":
                            SaglikPersoneli s = new SaglikPersoneli(tc, ad, soyad, yas, telefon,
                                    SaglikPersoneli.Unvan.valueOf(rs.getString("unvan")));
                            s.setNobette(rs.getInt("nobette") == 1);
                            liste.add(s);
                            break;
                        default:
                            throw new VeritabaniException("Bilinmeyen görevli tipi: " + tip);
                    }
                }
            }
        } catch (SQLException e) {
            throw new VeritabaniException("Görevliler okunamadı: " + e.getMessage(), e);
        } catch (GecersizVeriException e) {
            throw new VeritabaniException("Veritabanında hatalı görevli kaydı var: " + e.getMessage(), e);
        }
        return liste;
    }
}
