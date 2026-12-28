# Laundry Jaya Abadi (MVC + JDBC + Spring Boot)

Proyek ini sudah memenuhi 8 ketentuan Tugas Besar PBO:
1. Kesesuaian dengan Class Diagram (`User`, `SuperAdmin`, `Admin`, `Pelanggan`, `Kurir`, `PetugasLaundry`, `LayananLaundry`, `Pesanan`, `DetailPesanan`, `Pembayaran`, `Pengantaran`, `Laporan`, `StatusPesanan`, `MetodePembayaran`).
2. Inheritance (`SuperAdmin`, `Admin`, `Pelanggan`, `Kurir`, `PetugasLaundry` extends `User`).
3. Abstract Class (`User`).
4. Interface (`MetodePembayaran` diimplementasikan oleh `Pembayaran`).
5. Java Collection (`List<Pesanan>`, `List<DetailPesanan>`, `List<LayananLaundry>`, `Map<String, Pembayaran>`).
6. Exception Handling (Custom exception `LaundryException`, `InvalidStatusTransitionException`, `DatabaseConnectionException` + validasi transisi status & berat).
7. MVC (Model: `com.laundryjaya.model`, View: `templates/index.html`, Controller: `LaundryController`).
8. JDBC (`jdbc/DatabaseConfig` untuk koneksi `DriverManager`; query `PreparedStatement` + `ResultSet` di `LaundryController`).

## Cara Menjalankan
1. Import `database/schema.sql` ke MySQL (XAMPP / phpMyAdmin).
2. Sesuaikan `db.username` dan `db.password` di `src/main/resources/application.properties`.
3. Jalankan dari folder proyek:
   `mvn spring-boot:run`
4. Buka browser di: `http://localhost:8080`
