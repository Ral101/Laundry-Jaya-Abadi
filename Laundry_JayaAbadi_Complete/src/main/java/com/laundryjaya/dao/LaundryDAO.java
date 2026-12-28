package com.laundryjaya.dao;

import com.laundryjaya.enums.StatusPesanan;
import com.laundryjaya.model.*;
import org.springframework.stereotype.Repository;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

@Repository
public class LaundryDAO {

    private final DatabaseConfig dbConfig;

    public LaundryDAO(DatabaseConfig dbConfig) {
        this.dbConfig = dbConfig;
    }

    public User authenticate(String email, String password) {
        String sql = "SELECT * FROM users WHERE LOWER(email) = LOWER(?) AND password_hash = ? AND aktif = 1";
        try (Connection conn = dbConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, email);
            ps.setString(2, password);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return mapUser(rs);
                }
            }
        } catch (Exception ignored) {
            // Fallback demo login jika DB belum aktif
            if ("123456".equals(password)) {
                if ("superadmin@laundry.id".equalsIgnoreCase(email))
                    return new SuperAdmin(1, "Super Admin Jaya", email, password, "0811000001");
                if ("admin@laundry.id".equalsIgnoreCase(email))
                    return new Admin(2, "Admin Operasional", email, password, "0811000002");
                if ("petugas@laundry.id".equalsIgnoreCase(email))
                    return new PetugasLaundry(3, "Petugas Cuci", email, password, "0811000003", "Pagi");
                if ("kurir@laundry.id".equalsIgnoreCase(email))
                    return new Kurir(4, "Kurir Antar", email, password, "0811000004", "Motor Beat");
                if ("budi@mail.com".equalsIgnoreCase(email))
                    return new Pelanggan(5, "Budi Santoso", email, password, "08123456789", "Jl. Kebon Jeruk No. 12");
            }
        }
        return null;
    }

    private User mapUser(ResultSet rs) throws SQLException {
        int id = rs.getInt("id_user");
        String nama = rs.getString("nama_lengkap");
        String email = rs.getString("email");
        String pass = rs.getString("password_hash");
        String hp = rs.getString("no_hp");
        String role = rs.getString("role");
        boolean aktif = rs.getBoolean("aktif");

        User user = switch (role) {
            case "SUPER_ADMIN" -> new SuperAdmin(id, nama, email, pass, hp);
            case "ADMIN" -> new Admin(id, nama, email, pass, hp);
            case "PETUGAS" -> new PetugasLaundry(id, nama, email, pass, hp, rs.getString("shift"));
            case "KURIR" -> new Kurir(id, nama, email, pass, hp, rs.getString("kendaraan"));
            default -> new Pelanggan(id, nama, email, pass, hp, rs.getString("alamat_default"));
        };
        user.setAktif(aktif);
        return user;
    }

    public List<Admin> findAllAdmin() {
        List<Admin> list = new ArrayList<>();
        String sql = "SELECT * FROM users WHERE role = 'ADMIN' ORDER BY id_user";
        try (Connection conn = dbConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                Admin a = new Admin(rs.getInt("id_user"), rs.getString("nama_lengkap"),
                        rs.getString("email"), rs.getString("password_hash"), rs.getString("no_hp"));
                a.setAktif(rs.getBoolean("aktif"));
                list.add(a);
            }
        } catch (Exception ignored) {}
        return list;
    }

    public void insertAdmin(Admin admin) {
        String sql = "INSERT INTO users (nama_lengkap, email, password_hash, no_hp, role, aktif) VALUES (?, ?, ?, ?, 'ADMIN', 1)";
        try (Connection conn = dbConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, admin.getNamaLengkap());
            ps.setString(2, admin.getEmail());
            ps.setString(3, admin.getPasswordHash());
            ps.setString(4, admin.getNoHP());
            ps.executeUpdate();
        } catch (SQLException e) {
            System.err.println("[JDBC] insertAdmin: " + e.getMessage());
        }
    }

    public void updateAdminStatus(int idAdmin, boolean aktif) {
        String sql = "UPDATE users SET aktif = ? WHERE id_user = ? AND role = 'ADMIN'";
        try (Connection conn = dbConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setBoolean(1, aktif);
            ps.setInt(2, idAdmin);
            ps.executeUpdate();
        } catch (SQLException e) {
            System.err.println("[JDBC] updateAdminStatus: " + e.getMessage());
        }
    }

    public List<User> findUsersByRole(String role) {
        List<User> list = new ArrayList<>();
        String sql = "SELECT * FROM users WHERE role = ? AND aktif = 1";
        try (Connection conn = dbConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, role);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) list.add(mapUser(rs));
            }
        } catch (Exception ignored) {}
        return list;
    }

    public List<LayananLaundry> findAllLayanan(boolean includeInactive) {
        List<LayananLaundry> list = new ArrayList<>();
        String sql = includeInactive
                ? "SELECT * FROM layanan_laundry ORDER BY id_layanan"
                : "SELECT * FROM layanan_laundry WHERE aktif = 1 ORDER BY id_layanan";
        try (Connection conn = dbConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                LayananLaundry l = new LayananLaundry(
                        rs.getInt("id_layanan"), rs.getString("nama"),
                        rs.getString("deskripsi"), rs.getDouble("harga_per_kg"), rs.getInt("estimasi_hari"));
                l.setAktif(rs.getBoolean("aktif"));
                list.add(l);
            }
        } catch (Exception e) {
            list.add(new LayananLaundry(1, "Cuci Kiloan Reguler", "Cuci bersih + kering + lipat rapi", 7000, 2));
            list.add(new LayananLaundry(2, "Cuci & Setrika", "Cuci bersih + setrika uap wangi", 10000, 2));
            list.add(new LayananLaundry(3, "Setrika Saja", "Setrika uap dan packing rapi", 6000, 1));
            list.add(new LayananLaundry(4, "Laundry Express", "Layanan kilat 1 hari selesai", 15000, 1));
        }
        return list;
    }

    public void insertLayanan(LayananLaundry l) {
        String sql = "INSERT INTO layanan_laundry (nama, deskripsi, harga_per_kg, estimasi_hari, aktif) VALUES (?, ?, ?, ?, 1)";
        try (Connection conn = dbConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, l.getNama());
            ps.setString(2, l.getDeskripsi());
            ps.setDouble(3, l.getHargaPerKg());
            ps.setInt(4, l.getEstimasiHari());
            ps.executeUpdate();
        } catch (SQLException e) {
            System.err.println("[JDBC] insertLayanan: " + e.getMessage());
        }
    }

    public void updateLayanan(int id, double hargaBaru, boolean aktif) {
        String sql = "UPDATE layanan_laundry SET harga_per_kg = ?, aktif = ? WHERE id_layanan = ?";
        try (Connection conn = dbConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setDouble(1, hargaBaru);
            ps.setBoolean(2, aktif);
            ps.setInt(3, id);
            ps.executeUpdate();
        } catch (SQLException e) {
            System.err.println("[JDBC] updateLayanan: " + e.getMessage());
        }
    }

    public void insertPesanan(Pesanan p) {
        String sql = "INSERT INTO pesanan (id_pesanan, id_pelanggan, berat_kg, status, total, catatan) VALUES (?, ?, ?, ?, ?, ?)";
        try (Connection conn = dbConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, p.getIdPesanan());
            ps.setInt(2, p.getPelanggan() != null && p.getPelanggan().getIdUser() > 0 ? p.getPelanggan().getIdUser() : 5);
            ps.setDouble(3, p.getBeratKg());
            ps.setString(4, p.getStatus().name());
            ps.setDouble(5, p.getTotal());
            ps.setString(6, p.getCatatan());
            ps.executeUpdate();
        } catch (SQLException e) {
            System.err.println("[JDBC] insertPesanan: " + e.getMessage());
        }
    }

    public void updateStatusPesanan(String idPesanan, StatusPesanan status) {
        String sql = "UPDATE pesanan SET status = ? WHERE id_pesanan = ?";
        try (Connection conn = dbConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, status.name());
            ps.setString(2, idPesanan);
            ps.executeUpdate();
        } catch (SQLException e) {
            System.err.println("[JDBC] updateStatusPesanan: " + e.getMessage());
        }
    }

    public void assignPetugas(String idPesanan, int idPetugas) {
        String sql = "UPDATE pesanan SET id_petugas = ? WHERE id_pesanan = ?";
        try (Connection conn = dbConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idPetugas);
            ps.setString(2, idPesanan);
            ps.executeUpdate();
        } catch (SQLException e) {
            System.err.println("[JDBC] assignPetugas: " + e.getMessage());
        }
    }

    public void upsertPembayaran(Pembayaran pay) {
        String sql = """
            INSERT INTO pembayaran (id_pembayaran, id_pesanan, metode, nominal, status)
            VALUES (?, ?, ?, ?, ?)
            ON DUPLICATE KEY UPDATE metode = VALUES(metode), nominal = VALUES(nominal), status = VALUES(status)
            """;
        try (Connection conn = dbConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, pay.getIdPembayaran());
            ps.setString(2, pay.getIdPesanan());
            ps.setString(3, pay.getMetode());
            ps.setDouble(4, pay.getNominal());
            ps.setString(5, pay.getStatus());
            ps.executeUpdate();
        } catch (SQLException e) {
            System.err.println("[JDBC] upsertPembayaran: " + e.getMessage());
        }
    }

    public void upsertPengantaran(Pengantaran deliv) {
        String sql = """
            INSERT INTO pengantaran (id_pengantaran, id_pesanan, id_kurir, alamat_tujuan, jenis, status)
            VALUES (?, ?, ?, ?, ?, ?)
            ON DUPLICATE KEY UPDATE id_kurir = VALUES(id_kurir), status = VALUES(status)
            """;
        try (Connection conn = dbConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, deliv.getIdPengantaran());
            ps.setString(2, deliv.getIdPesanan());
            if (deliv.getKurir() != null && deliv.getKurir().getIdUser() > 0) {
                ps.setInt(3, deliv.getKurir().getIdUser());
            } else {
                ps.setNull(3, Types.INTEGER);
            }
            ps.setString(4, deliv.getAlamatTujuan());
            ps.setString(5, deliv.getJenis());
            ps.setString(6, deliv.getStatus());
            ps.executeUpdate();
        } catch (SQLException e) {
            System.err.println("[JDBC] upsertPengantaran: " + e.getMessage());
        }
    }
}