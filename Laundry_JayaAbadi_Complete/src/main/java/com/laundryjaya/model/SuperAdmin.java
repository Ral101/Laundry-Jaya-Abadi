package com.laundryjaya.model;

import java.util.ArrayList;
import java.util.List;

public class SuperAdmin extends User {
    public SuperAdmin() { this.role = "SUPER_ADMIN"; }
    public SuperAdmin(int idUser, String namaLengkap, String email, String passwordHash, String noHP) {
        super(idUser, namaLengkap, email, passwordHash, noHP, "SUPER_ADMIN");
    }

    public void tambahAdmin(List<Admin> daftarAdmin, Admin admin) { daftarAdmin.add(admin); }
    public void ubahAdmin(Admin admin, String namaBaru, String noHPBaru) { admin.ubahProfil(namaBaru, noHPBaru); }
    public void nonaktifkanAdmin(Admin admin) { admin.setAktif(false); }
    public Laporan lihatLaporanUsaha(List<Pesanan> semuaPesanan) { return new Laporan(semuaPesanan); }
}
