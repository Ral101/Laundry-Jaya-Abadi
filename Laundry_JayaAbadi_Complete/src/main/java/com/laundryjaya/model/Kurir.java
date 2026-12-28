package com.laundryjaya.model;

import java.util.ArrayList;
import java.util.List;

public class Kurir extends User {
    private String kendaraan;
    private final List<Pengantaran> daftarTugas = new ArrayList<>();

    public Kurir() { this.role = "KURIR"; }
    public Kurir(int idUser, String namaLengkap, String email, String passwordHash, String noHP, String kendaraan) {
        super(idUser, namaLengkap, email, passwordHash, noHP, "KURIR");
        this.kendaraan = kendaraan;
    }

    public List<Pengantaran> lihatTugas() { return daftarTugas; }
    public void konfirmasiPenjemputan(Pengantaran p) { p.updateStatus("DIJEMPUT"); }
    public void konfirmasiPengantaran(Pengantaran p) { p.catatWaktuSelesai(); }
    public void ubahStatusAntar(Pengantaran p, String status) { p.updateStatus(status); }

    public String getKendaraan() { return kendaraan; }
    public void setKendaraan(String kendaraan) { this.kendaraan = kendaraan; }
}
