package com.laundryjaya.model;

import com.laundryjaya.enums.StatusPesanan;
import java.util.ArrayList;
import java.util.List;

public class Pelanggan extends User {
    private String alamatDefault;
    private final List<Pesanan> riwayatPesanan = new ArrayList<>();

    public Pelanggan() { setRole("PELANGGAN"); }
    public Pelanggan(int idUser, String namaLengkap, String email, String passwordHash, String noHP, String alamatDefault) {
        super(idUser, namaLengkap, email, passwordHash, noHP, "PELANGGAN");
        this.alamatDefault = alamatDefault;
    }

    public Pesanan buatPesanan(LayananLaundry layanan, double berat) {
        Pesanan p = new Pesanan(null, this, berat); // ID diberikan oleh sistem
        DetailPesanan d = new DetailPesanan(1, layanan, berat);
        p.tambahDetail(d);
        riwayatPesanan.add(p);
        return p;
    }

    public List<Pesanan> lihatRiwayatPesanan() { return riwayatPesanan; }

    public StatusPesanan lacakPesanan(String idPesanan) {
        for (Pesanan p : riwayatPesanan) {
            if (idPesanan.equals(p.getIdPesanan())) return p.getStatus();
        }
        return null;
    }

    public void ubahAlamat(String alamat) { this.alamatDefault = alamat; }
    public String getAlamatDefault() { return alamatDefault; }
    public void setAlamatDefault(String alamatDefault) { this.alamatDefault = alamatDefault; }
}
