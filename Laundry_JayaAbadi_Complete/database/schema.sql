-- Jika database lama sudah pernah di-import, hapus dulu agar kolom baru ikut terbuat:
-- DROP DATABASE db_laundry_jaya;
CREATE DATABASE IF NOT EXISTS db_laundry_jaya;
USE db_laundry_jaya;

CREATE TABLE IF NOT EXISTS users (
    id_user INT AUTO_INCREMENT PRIMARY KEY,
    nama_lengkap VARCHAR(100) NOT NULL,
    email VARCHAR(100) NOT NULL UNIQUE,
    password_hash VARCHAR(255) NOT NULL,
    no_hp VARCHAR(20),
    role VARCHAR(20) NOT NULL,
    aktif BOOLEAN DEFAULT TRUE,
    shift VARCHAR(20),
    kendaraan VARCHAR(50),
    alamat_default VARCHAR(255)
);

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
    id_pelanggan INT NOT NULL,
    id_petugas INT,
    berat_kg DOUBLE NOT NULL,
    status VARCHAR(40) NOT NULL,
    total DOUBLE NOT NULL,
    catatan VARCHAR(255),
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS detail_pesanan (
    id_pesanan VARCHAR(30) NOT NULL,
    id_detail INT NOT NULL,
    id_layanan INT NOT NULL,
    jumlah DOUBLE NOT NULL,
    harga_satuan DOUBLE NOT NULL,
    PRIMARY KEY (id_pesanan, id_detail)
);

CREATE TABLE IF NOT EXISTS pembayaran (
    id_pembayaran VARCHAR(30) PRIMARY KEY,
    id_pesanan VARCHAR(30) NOT NULL,
    metode VARCHAR(30) NOT NULL,
    nominal DOUBLE NOT NULL,
    status VARCHAR(30) NOT NULL,
    tanggal_bayar TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS pengantaran (
    id_pengantaran VARCHAR(30) PRIMARY KEY,
    id_pesanan VARCHAR(30) NOT NULL,
    id_kurir INT,
    alamat_tujuan VARCHAR(255) NOT NULL,
    jenis VARCHAR(30) NOT NULL,
    status VARCHAR(40) NOT NULL,
    waktu_jadwal TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- Data demo (password semua akun: 123456)
INSERT IGNORE INTO users (id_user, nama_lengkap, email, password_hash, no_hp, role, shift, kendaraan, alamat_default) VALUES
(1, 'Super Admin Jaya', 'superadmin@laundry.id', '123456', '0811000001', 'SUPER_ADMIN', NULL, NULL, NULL),
(2, 'Admin Operasional', 'admin@laundry.id', '123456', '0811000002', 'ADMIN', NULL, NULL, NULL),
(3, 'Petugas Cuci', 'petugas@laundry.id', '123456', '0811000003', 'PETUGAS', 'Pagi', NULL, NULL),
(4, 'Kurir Antar', 'kurir@laundry.id', '123456', '0811000004', 'KURIR', NULL, 'Motor Beat', NULL),
(5, 'Budi Santoso', 'budi@mail.com', '123456', '08123456789', 'PELANGGAN', NULL, NULL, 'Jl. Kebon Jeruk No. 12');

INSERT IGNORE INTO layanan_laundry (id_layanan, nama, deskripsi, harga_per_kg, estimasi_hari, aktif) VALUES
(1, 'Cuci Kiloan Reguler', 'Cuci bersih + kering + lipat rapi', 7000, 2, TRUE),
(2, 'Cuci & Setrika', 'Cuci bersih + setrika uap wangi', 10000, 2, TRUE),
(3, 'Setrika Saja', 'Setrika uap dan packing rapi', 6000, 1, TRUE),
(4, 'Laundry Express', 'Layanan kilat 1 hari selesai', 15000, 1, TRUE);

INSERT IGNORE INTO pesanan (id_pesanan, id_pelanggan, id_petugas, berat_kg, status, total, catatan) VALUES
('LJA-1001', 5, 3, 3.5, 'DICUCI', 24500, 'Pisahkan baju putih');

INSERT IGNORE INTO detail_pesanan (id_pesanan, id_detail, id_layanan, jumlah, harga_satuan) VALUES
('LJA-1001', 1, 1, 3.5, 7000);

INSERT IGNORE INTO pembayaran (id_pembayaran, id_pesanan, metode, nominal, status) VALUES
('PAY-1001', 'LJA-1001', 'TRANSFER', 24500, 'MENUNGGU_VERIFIKASI');

INSERT IGNORE INTO pengantaran (id_pengantaran, id_pesanan, id_kurir, alamat_tujuan, jenis, status) VALUES
('DEL-1001', 'LJA-1001', 4, 'Jl. Kebon Jeruk No. 12', 'PENGANTARAN', 'MENUNGGU_PENJEMPUTAN');
