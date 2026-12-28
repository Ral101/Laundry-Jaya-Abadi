CREATE DATABASE IF NOT EXISTS db_laundry_jaya;
USE db_laundry_jaya;

CREATE TABLE IF NOT EXISTS layanan_laundry (
    id_layanan INT AUTO_INCREMENT PRIMARY KEY,
    nama VARCHAR(100) NOT NULL,
    deskripsi VARCHAR(255),
    harga_per_kg DOUBLE NOT NULL,
    estimasi_hari INT NOT NULL,
    aktif BOOLEAN DEFAULT TRUE
);

CREATE TABLE IF NOT EXISTS pesanan (
    id_pesanan VARCHAR(30) PRIMARY KEY,
    berat_kg DOUBLE NOT NULL,
    status VARCHAR(40) NOT NULL,
    total DOUBLE NOT NULL,
    catatan VARCHAR(255),
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

INSERT INTO layanan_laundry (nama, deskripsi, harga_per_kg, estimasi_hari, aktif) VALUES
('Cuci Kiloan Reguler', 'Cuci bersih + kering + lipat rapi', 7000, 2, TRUE),
('Cuci & Setrika', 'Cuci bersih + setrika uap wangi', 10000, 2, TRUE),
('Setrika Saja', 'Setrika uap dan packing rapi', 6000, 1, TRUE),
('Laundry Express', 'Layanan kilat 1 hari selesai', 15000, 1, TRUE);
