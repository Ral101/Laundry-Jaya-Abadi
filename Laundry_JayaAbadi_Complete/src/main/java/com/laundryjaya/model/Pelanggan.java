package com.laundryjaya.model;

import com.laundryjaya.enums.StatusPesanan;
import java.util.ArrayList;
import java.util.List;

public class Pelanggan extends User {
    private String alamatDefault;
    private final List<Pesanan> riwayatPesanan = new ArrayList<>();

    public Pelanggan() { this.role = "PELANGGAN"; }
    public Pelanggan(int idUser, String namaLengkap, String email, String passwordHash, String noHP, String alamatDefault) {
        super(idUser, namaLengkap, email, passwordHash, noHP, "PELANGGAN");
        this.alamatDefault = alamatDefault;
    }

    public Pesanan buatPesanan(String idPesanan, LayananLaundry layanan, double berat) {
        Pesanan p = new Pesanan(idPesanan, this, berat);
        DetailPesanan d = new DetailPesanan(1, layanan, berat);
        p.tambahDetail(d);
        riwayatPesanan.add(p);
        return p;
    }

    public List<Pesanan> lihatRiwayatPesanan() { return riwayatPesanan; }

    public StatusPesanan lacakPesanan(String idPesanan) {
        for (Pesanan p : riwayatPesanan) {
            if (p.getIdPesanan().equals(idPesanan)) return p.getStatus();
        }
        return null;
    }

    public void ubahAlamat(String alamat) { this.alamatDefault = alamat; }
    public String getAlamatDefault() { return alamatDefault; }
    public void setAlamatDefault(String alamatDefault) { this.alamatDefault = alamatDefault; }
}
