package com.laundryjaya.model;

import com.laundryjaya.enums.StatusPesanan;
import java.util.Date;
import java.util.List;

public class Laporan {
    private Date periodeAwal;
    private Date periodeAkhir;
    private int jumlahPesanan;
    private int jumlahSelesai;
    private double totalPendapatan;

    public Laporan(List<Pesanan> daftarPesanan) {
        this.periodeAwal = new Date();
        this.periodeAkhir = new Date();
        this.jumlahPesanan = daftarPesanan.size();
        this.jumlahSelesai = hitungPesananSelesai(daftarPesanan);
        this.totalPendapatan = hitungPendapatan(daftarPesanan);
    }

    public double hitungPendapatan(List<Pesanan> daftarPesanan) {
        double total = 0;
        for (Pesanan p : daftarPesanan) {
            if (p.getStatus() != StatusPesanan.DIBATALKAN) {
                total += p.getTotal();
            }
        }
        return total;
    }

    public int hitungPesananSelesai(List<Pesanan> daftarPesanan) {
        int count = 0;
        for (Pesanan p : daftarPesanan) {
            if (p.getStatus() == StatusPesanan.SELESAI) {
                count++;
            }
        }
        return count;
    }

    public String cetakRingkasan() {
        return String.format("Total Pesanan: %d | Selesai: %d | Pendapatan: Rp %,.0f",
                jumlahPesanan, jumlahSelesai, totalPendapatan);
    }

    public Date getPeriodeAwal() { return periodeAwal; }
    public Date getPeriodeAkhir() { return periodeAkhir; }
    public int getJumlahPesanan() { return jumlahPesanan; }
    public int getJumlahSelesai() { return jumlahSelesai; }
    public double getTotalPendapatan() { return totalPendapatan; }
}
