package com.laundryjaya.model;

import com.laundryjaya.exception.LaundryException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class Admin extends User {
    // Data yang dikelola, dihubungkan oleh Controller
    private List<LayananLaundry> daftarLayanan = new ArrayList<>();
    private List<Pesanan> daftarPesanan = new ArrayList<>();
    private Map<String, Pembayaran> mapPembayaran = new HashMap<>();
    private Map<String, Pengantaran> mapPengantaran = new HashMap<>();
    private List<PetugasLaundry> daftarPetugas = new ArrayList<>();
    private List<Kurir> daftarKurir = new ArrayList<>();

    public Admin() { setRole("ADMIN"); }
    public Admin(int idUser, String namaLengkap, String email, String passwordHash, String noHP) {
        super(idUser, namaLengkap, email, passwordHash, noHP, "ADMIN");
    }

    public void hubungkanData(List<LayananLaundry> daftarLayanan, List<Pesanan> daftarPesanan,
                              Map<String, Pembayaran> mapPembayaran, Map<String, Pengantaran> mapPengantaran,
                              List<PetugasLaundry> daftarPetugas, List<Kurir> daftarKurir) {
        this.daftarLayanan = daftarLayanan;
        this.daftarPesanan = daftarPesanan;
        this.mapPembayaran = mapPembayaran;
        this.mapPengantaran = mapPengantaran;
        this.daftarPetugas = daftarPetugas;
        this.daftarKurir = daftarKurir;
    }

    public void tambahPetugas(PetugasLaundry petugas) { daftarPetugas.add(petugas); }
    public void tambahKurir(Kurir kurir) { daftarKurir.add(kurir); }

    public void tambahLayanan(LayananLaundry layanan) { daftarLayanan.add(layanan); }
    public void ubahLayanan(int idLayanan) { cariLayanan(idLayanan).setAktif(true); } // harga diubah lewat ubahHarga()
    public void nonaktifkanLayanan(int idLayanan) { cariLayanan(idLayanan).setAktif(false); }

    public Pesanan buatPesanan(Pelanggan pelanggan) {
        Pesanan pesanan = new Pesanan();
        pesanan.setPelanggan(pelanggan);
        return pesanan;
    }

    public void tetapkanPetugas(String idPesanan, PetugasLaundry petugas) {
        daftarPesanan.stream().filter(p -> p.getIdPesanan().equals(idPesanan)).findFirst()
                .orElseThrow(() -> new LaundryException("Pesanan tidak ditemukan."))
                .setPetugas(petugas);
    }

    public void tetapkanKurir(String idPengantaran, Kurir kurir) {
        mapPengantaran.values().stream().filter(d -> d.getIdPengantaran().equals(idPengantaran)).findFirst()
                .orElseThrow(() -> new LaundryException("Tugas antar-jemput tidak ditemukan."))
                .tetapkanKurir(kurir);
    }

    public boolean verifikasiPembayaran(String idPesanan) {
        Pembayaran pembayaran = mapPembayaran.get(idPesanan);
        return pembayaran != null && pembayaran.verifikasi(pembayaran.getIdPembayaran());
    }

    public Laporan buatLaporan() { return new Laporan(daftarPesanan); }

    private LayananLaundry cariLayanan(int idLayanan) {
        return daftarLayanan.stream().filter(l -> l.getIdLayanan() == idLayanan).findFirst()
                .orElseThrow(() -> new LaundryException("Layanan tidak ditemukan."));
    }
}
