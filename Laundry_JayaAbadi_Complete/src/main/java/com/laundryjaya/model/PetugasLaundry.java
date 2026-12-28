package com.laundryjaya.model;

import com.laundryjaya.enums.StatusPesanan;
import com.laundryjaya.exception.LaundryException;
import java.util.ArrayList;
import java.util.List;

public class PetugasLaundry extends User {
    private String shift;
    private final List<Pesanan> antrean = new ArrayList<>();

    public PetugasLaundry() { setRole("PETUGAS"); }
    public PetugasLaundry(int idUser, String namaLengkap, String email, String passwordHash, String noHP, String shift) {
        super(idUser, namaLengkap, email, passwordHash, noHP, "PETUGAS");
        this.shift = shift;
    }

    public List<Pesanan> lihatAntrean() { return antrean; }
    public void mulaiPengerjaan(String idPesanan) { cariPesanan(idPesanan).ubahStatus(StatusPesanan.DIPROSES); }
    public void updateTahap(String idPesanan, StatusPesanan status) { cariPesanan(idPesanan).ubahStatus(status); }
    public void tandaiSiap(String idPesanan) { cariPesanan(idPesanan).ubahStatus(StatusPesanan.SIAP); }

    // Petugas hanya boleh mengerjakan pesanan yang ditugaskan kepadanya
    private Pesanan cariPesanan(String idPesanan) {
        return antrean.stream().filter(p -> p.getIdPesanan().equals(idPesanan)).findFirst()
                .orElseThrow(() -> new LaundryException("Pesanan ini bukan tugas Anda."));
    }

    public String getShift() { return shift; }
    public void setShift(String shift) { this.shift = shift; }
}
