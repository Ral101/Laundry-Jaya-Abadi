package com.laundryjaya.model;

import com.laundryjaya.enums.StatusPesanan;
import com.laundryjaya.exception.InvalidStatusTransitionException;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.List;

public class Pesanan {
    private String idPesanan;
    private Date tanggalMasuk;
    private double beratKg;
    private StatusPesanan status;
    private double total;
    private String catatan;
    private Pelanggan pelanggan;
    private PetugasLaundry petugas;
    private final List<DetailPesanan> details = new ArrayList<>();

    public Pesanan() {
        this.tanggalMasuk = new Date();
        this.status = StatusPesanan.MENUNGGU;
    }

    public Pesanan(String idPesanan, Pelanggan pelanggan, double beratKg) {
        this.idPesanan = idPesanan;
        this.pelanggan = pelanggan;
        this.beratKg = beratKg;
        this.tanggalMasuk = new Date();
        this.status = StatusPesanan.MENUNGGU;
    }

    public double hitungTotal() {
        double sum = 0;
        for (DetailPesanan d : details) {
            sum += d.hitungSubtotal();
        }
        this.total = sum;
        return sum;
    }

    public Date hitungEstimasiSelesai() {
        int maxHari = 2;
        for (DetailPesanan d : details) {
            if (d.getLayanan() != null && d.getLayanan().getEstimasiHari() > maxHari) {
                maxHari = d.getLayanan().getEstimasiHari();
            }
        }
        Calendar cal = Calendar.getInstance();
        cal.setTime(tanggalMasuk != null ? tanggalMasuk : new Date());
        cal.add(Calendar.DATE, maxHari);
        return cal.getTime();
    }

    public boolean validasiTransisiStatus(StatusPesanan target) {
        if (this.status == StatusPesanan.MENUNGGU && target == StatusPesanan.SELESAI) {
            return false; // Tidak boleh loncat langsung ke selesai
        }
        if (this.status == StatusPesanan.SELESAI || this.status == StatusPesanan.DIBATALKAN) {
            return false;
        }
        return true;
    }

    public void ubahStatus(StatusPesanan statusBaru) {
        if (!validasiTransisiStatus(statusBaru)) {
            throw new InvalidStatusTransitionException(
                "Transisi status tidak valid dari " + this.status + " ke " + statusBaru
            );
        }
        this.status = statusBaru;
    }

    public void tambahDetail(DetailPesanan detail) {
        this.details.add(detail);
        hitungTotal();
    }

    public String getIdPesanan() { return idPesanan; }
    public void setIdPesanan(String idPesanan) { this.idPesanan = idPesanan; }
    public Date getTanggalMasuk() { return tanggalMasuk; }
    public void setTanggalMasuk(Date tanggalMasuk) { this.tanggalMasuk = tanggalMasuk; }
    public double getBeratKg() { return beratKg; }
    public void setBeratKg(double beratKg) { this.beratKg = beratKg; }
    public StatusPesanan getStatus() { return status; }
    public void setStatus(StatusPesanan status) { this.status = status; }
    public double getTotal() { return total; }
    public void setTotal(double total) { this.total = total; }
    public String getCatatan() { return catatan; }
    public void setCatatan(String catatan) { this.catatan = catatan; }
    public Pelanggan getPelanggan() { return pelanggan; }
    public void setPelanggan(Pelanggan pelanggan) { this.pelanggan = pelanggan; }
    public PetugasLaundry getPetugas() { return petugas; }
    public void setPetugas(PetugasLaundry petugas) { this.petugas = petugas; }
    public List<DetailPesanan> getDetails() { return details; }
}
