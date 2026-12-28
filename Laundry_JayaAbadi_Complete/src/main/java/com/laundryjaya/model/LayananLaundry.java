package com.laundryjaya.model;

public class LayananLaundry {
    private int idLayanan;
    private String nama;
    private String deskripsi;
    private double hargaPerKg;
    private int estimasiHari;
    private boolean aktif = true;

    public LayananLaundry() {}
    public LayananLaundry(int idLayanan, String nama, String deskripsi, double hargaPerKg, int estimasiHari) {
        this.idLayanan = idLayanan;
        this.nama = nama;
        this.deskripsi = deskripsi;
        this.hargaPerKg = hargaPerKg;
        this.estimasiHari = estimasiHari;
    }

    public double hitungBiaya(double berat) {
        return berat * hargaPerKg;
    }

    public void ubahHarga(double hargaBaru) {
        if (hargaBaru <= 0) throw new IllegalArgumentException("Harga harus lebih dari 0");
        this.hargaPerKg = hargaBaru;
    }

    public int getIdLayanan() { return idLayanan; }
    public void setIdLayanan(int idLayanan) { this.idLayanan = idLayanan; }
    public String getNama() { return nama; }
    public void setNama(String nama) { this.nama = nama; }
    public String getDeskripsi() { return deskripsi; }
    public void setDeskripsi(String deskripsi) { this.deskripsi = deskripsi; }
    public double getHargaPerKg() { return hargaPerKg; }
    public void setHargaPerKg(double hargaPerKg) { this.hargaPerKg = hargaPerKg; }
    public int getEstimasiHari() { return estimasiHari; }
    public void setEstimasiHari(int estimasiHari) { this.estimasiHari = estimasiHari; }
    public boolean isAktif() { return aktif; }
    public void setAktif(boolean aktif) { this.aktif = aktif; }
}
