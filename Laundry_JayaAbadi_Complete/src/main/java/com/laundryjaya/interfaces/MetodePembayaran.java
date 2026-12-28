package com.laundryjaya.interfaces;

public interface MetodePembayaran {
    boolean proses(double nominal, String metode);
    boolean verifikasi(String idTransaksi);
}
