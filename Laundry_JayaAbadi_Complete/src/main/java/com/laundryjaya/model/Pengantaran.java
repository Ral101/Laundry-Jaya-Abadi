package com.laundryjaya.model;

import java.util.Date;

public class Pengantaran {
    private String idPengantaran;
    private String idPesanan;
    private String alamatTujuan;
    private String jenis; // PENJEMPUTAN / PENGANTARAN
    private String status;
    private Date waktuJadwal;
    private Kurir kurir;

    public Pengantaran() {}
    public Pengantaran(String idPengantaran, String idPesanan, String alamatTujuan, String jenis) {
        this.idPengantaran = idPengantaran;
        this.idPesanan = idPesanan;
        this.alamatTujuan = alamatTujuan;
        this.jenis = jenis;
        this.status = "MENUNGGU_PENJEMPUTAN";
        this.waktuJadwal = new Date();
    }

    public void tetapkanKurir(Kurir kurir) { this.kurir = kurir; }
    public void updateStatus(String status) { this.status = status; }
    public void catatWaktuSelesai() {
        this.status = "SELESAI";
        this.waktuJadwal = new Date();
    }

    public String getIdPengantaran() { return idPengantaran; }
    public void setIdPengantaran(String idPengantaran) { this.idPengantaran = idPengantaran; }
    public String getIdPesanan() { return idPesanan; }
    public void setIdPesanan(String idPesanan) { this.idPesanan = idPesanan; }
    public String getAlamatTujuan() { return alamatTujuan; }
    public void setAlamatTujuan(String alamatTujuan) { this.alamatTujuan = alamatTujuan; }
    public String getJenis() { return jenis; }
    public void setJenis(String jenis) { this.jenis = jenis; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public Date getWaktuJadwal() { return waktuJadwal; }
    public void setWaktuJadwal(Date waktuJadwal) { this.waktuJadwal = waktuJadwal; }
    public Kurir getKurir() { return kurir; }
    public void setKurir(Kurir kurir) { this.kurir = kurir; }
}
