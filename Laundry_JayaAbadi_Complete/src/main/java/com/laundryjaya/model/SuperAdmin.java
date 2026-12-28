package com.laundryjaya.model;

import com.laundryjaya.exception.LaundryException;
import java.util.ArrayList;
import java.util.List;

public class SuperAdmin extends User {
    // Data yang dikelola, dihubungkan oleh Controller
    private List<Admin> daftarAdmin = new ArrayList<>();
    private List<Pesanan> daftarPesanan = new ArrayList<>();

    public SuperAdmin() { setRole("SUPER_ADMIN"); }
    public SuperAdmin(int idUser, String namaLengkap, String email, String passwordHash, String noHP) {
        super(idUser, namaLengkap, email, passwordHash, noHP, "SUPER_ADMIN");
    }

    public void hubungkanData(List<Admin> daftarAdmin, List<Pesanan> daftarPesanan) {
        this.daftarAdmin = daftarAdmin;
        this.daftarPesanan = daftarPesanan;
    }

    public void tambahAdmin(Admin admin) { daftarAdmin.add(admin); }
    public void ubahAdmin(int idAdmin) { cariAdmin(idAdmin).setAktif(true); } // mengaktifkan kembali akun
    public void nonaktifkanAdmin(int idAdmin) { cariAdmin(idAdmin).setAktif(false); }
    public Laporan lihatLaporanUsaha() { return new Laporan(daftarPesanan); }

    private Admin cariAdmin(int idAdmin) {
        return daftarAdmin.stream().filter(a -> a.getIdUser() == idAdmin).findFirst()
                .orElseThrow(() -> new LaundryException("Akun Admin tidak ditemukan."));
    }
}
