package com.laundryjaya.model;

import java.util.List;

public class Admin extends User {
    public Admin() { this.role = "ADMIN"; }
    public Admin(int idUser, String namaLengkap, String email, String passwordHash, String noHP) {
        super(idUser, namaLengkap, email, passwordHash, noHP, "ADMIN");
    }

    public void tambahLayanan(List<LayananLaundry> daftar, LayananLaundry layanan) { daftar.add(layanan); }
    public void ubahLayanan(LayananLaundry layanan, double hargaBaru) { layanan.ubahHarga(hargaBaru); }
    public void nonaktifkanLayanan(LayananLaundry layanan) { layanan.setAktif(false); }
    public Pesanan buatPesanan(String idPesanan, Pelanggan pelanggan, double beratKg) {
        return new Pesanan(idPesanan, pelanggan, beratKg);
    }
    public void tetapkanPetugas(Pesanan pesanan, PetugasLaundry petugas) { pesanan.setPetugas(petugas); }
    public void tetapkanKurir(Pengantaran pengantaran, Kurir kurir) { pengantaran.tetapkanKurir(kurir); }
    public boolean verifikasiPembayaran(Pembayaran pembayaran) {
        pembayaran.tandaiLunas();
        return "LUNAS".equalsIgnoreCase(pembayaran.getStatus());
    }
    public Laporan buatLaporan(List<Pesanan> semuaPesanan) { return new Laporan(semuaPesanan); }
}
