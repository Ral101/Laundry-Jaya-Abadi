package com.laundryjaya.model;

import com.laundryjaya.enums.StatusPesanan;
import java.util.ArrayList;
import java.util.List;

public class PetugasLaundry extends User {
    private String shift;
    private final List<Pesanan> antrean = new ArrayList<>();

    public PetugasLaundry() { this.role = "PETUGAS"; }
    public PetugasLaundry(int idUser, String namaLengkap, String email, String passwordHash, String noHP, String shift) {
        super(idUser, namaLengkap, email, passwordHash, noHP, "PETUGAS");
        this.shift = shift;
    }

    public List<Pesanan> lihatAntrean() { return antrean; }
    public void mulaiPengerjaan(Pesanan p) { p.ubahStatus(StatusPesanan.DIPROSES); }
    public void updateTahap(Pesanan p, StatusPesanan status) { p.ubahStatus(status); }
    public void tandaiSiap(Pesanan p) { p.ubahStatus(StatusPesanan.SIAP); }

    public String getShift() { return shift; }
    public void setShift(String shift) { this.shift = shift; }
}
