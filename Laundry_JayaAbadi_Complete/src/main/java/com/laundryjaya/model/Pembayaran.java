package com.laundryjaya.model;

import com.laundryjaya.interfaces.MetodePembayaran;
import java.util.Date;

public class Pembayaran implements MetodePembayaran {
    private String idPembayaran;
    private String idPesanan;
    private String metode;
    private double nominal;
    private String status;
    private Date tanggalBayar;

    public Pembayaran() {}
    public Pembayaran(String idPembayaran, String idPesanan, String metode, double nominal) {
        this.idPembayaran = idPembayaran;
        this.idPesanan = idPesanan;
        this.metode = metode;
        this.nominal = nominal;
        this.status = "BELUM_LUNAS";
        this.tanggalBayar = new Date();
    }

    @Override
    public boolean proses(double nominal, String metode) {
        if (nominal <= 0) return false;
        this.nominal = nominal;
        this.metode = metode;
        this.status = "MENUNGGU_VERIFIKASI";
        this.tanggalBayar = new Date();
        return true;
    }

    @Override
    public boolean verifikasi(String idTransaksi) {
        if (this.idPembayaran != null && this.idPembayaran.equals(idTransaksi)) {
            tandaiLunas();
            return true;
        }
        return false;
    }

    public void tandaiLunas() {
        this.status = "LUNAS";
        this.tanggalBayar = new Date();
    }

    public String getStatus() { return status; }
    public String getIdPembayaran() { return idPembayaran; }
    public void setIdPembayaran(String idPembayaran) { this.idPembayaran = idPembayaran; }
    public String getIdPesanan() { return idPesanan; }
    public void setIdPesanan(String idPesanan) { this.idPesanan = idPesanan; }
    public String getMetode() { return metode; }
    public void setMetode(String metode) { this.metode = metode; }
    public double getNominal() { return nominal; }
    public void setNominal(double nominal) { this.nominal = nominal; }
    public void setStatus(String status) { this.status = status; }
    public Date getTanggalBayar() { return tanggalBayar; }
    public void setTanggalBayar(Date tanggalBayar) { this.tanggalBayar = tanggalBayar; }
}
