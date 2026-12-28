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

    private List<Pesanan> daftarPesanan;
    private final List<Pesanan> semuaPesanan;
    private int jumlahDiproses;

    public Laporan(List<Pesanan> daftarPesanan) {
        this.semuaPesanan = daftarPesanan;
        setPeriode(null, null);
    }

    // null berarti tanpa batas; tanggal yang dipakai adalah tanggal masuk pesanan
    public void setPeriode(Date awal, Date akhir) {
        this.periodeAwal = awal;
        this.periodeAkhir = akhir;
        this.daftarPesanan = semuaPesanan.stream()
                .filter(p -> awal == null || !p.getTanggalMasuk().before(awal))
                .filter(p -> akhir == null || !p.getTanggalMasuk().after(akhir))
                .toList();
        this.jumlahPesanan = this.daftarPesanan.size();
        this.jumlahSelesai = hitungPesananSelesai();
        this.jumlahDiproses = hitungPesananDiproses();
        this.totalPendapatan = hitungPendapatan();
    }

    // Masih diproses = belum selesai dan tidak dibatalkan
    public int hitungPesananDiproses() {
        return (int) daftarPesanan.stream()
                .filter(p -> p.getStatus() != StatusPesanan.SELESAI && p.getStatus() != StatusPesanan.DIBATALKAN)
                .count();
    }

    public double hitungPendapatan() {
        double total = 0;
        for (Pesanan p : daftarPesanan) {
            if (p.getStatus() != StatusPesanan.DIBATALKAN) {
                total += p.getTotal();
            }
        }
        return total;
    }

    public int hitungPesananSelesai() {
        int count = 0;
        for (Pesanan p : daftarPesanan) {
            if (p.getStatus() == StatusPesanan.SELESAI) {
                count++;
            }
        }
        return count;
    }

    public String cetakRingkasan() {
        return String.format("Total Pesanan: %d | Selesai: %d | Diproses: %d | Pendapatan: Rp %,.0f",
                jumlahPesanan, jumlahSelesai, jumlahDiproses, totalPendapatan);
    }

    public Date getPeriodeAwal() { return periodeAwal; }
    public Date getPeriodeAkhir() { return periodeAkhir; }
    public int getJumlahPesanan() { return jumlahPesanan; }
    public int getJumlahSelesai() { return jumlahSelesai; }
    public int getJumlahDiproses() { return jumlahDiproses; }
    public double getTotalPendapatan() { return totalPendapatan; }
}
