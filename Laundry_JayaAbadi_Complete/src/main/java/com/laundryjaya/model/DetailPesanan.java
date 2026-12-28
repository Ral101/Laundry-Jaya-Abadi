package com.laundryjaya.model;

public class DetailPesanan {
    private int idDetail;
    private LayananLaundry layanan;
    private double jumlah;
    private double hargaSatuan;
    private double subtotal;

    public DetailPesanan() {}
    public DetailPesanan(int idDetail, LayananLaundry layanan, double jumlah) {
        this.idDetail = idDetail;
        this.layanan = layanan;
        this.jumlah = jumlah;
        this.hargaSatuan = layanan.getHargaPerKg();
        this.subtotal = hitungSubtotal();
    }

    public double hitungSubtotal() {
        this.subtotal = this.jumlah * this.hargaSatuan;
        return this.subtotal;
    }

    public double getSubtotal() { return subtotal; }
    public int getIdDetail() { return idDetail; }
    public void setIdDetail(int idDetail) { this.idDetail = idDetail; }
    public LayananLaundry getLayanan() { return layanan; }
    public void setLayanan(LayananLaundry layanan) { this.layanan = layanan; }
    public double getJumlah() { return jumlah; }
    public void setJumlah(double jumlah) { this.jumlah = jumlah; }
    public double getHargaSatuan() { return hargaSatuan; }
    public void setHargaSatuan(double hargaSatuan) { this.hargaSatuan = hargaSatuan; }
}
