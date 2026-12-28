package com.laundryjaya.model;

import com.laundryjaya.exception.LaundryException;
import java.util.ArrayList;
import java.util.List;

public class Kurir extends User {
    private String kendaraan;
    private final List<Pengantaran> daftarTugas = new ArrayList<>();

    public Kurir() { setRole("KURIR"); }
    public Kurir(int idUser, String namaLengkap, String email, String passwordHash, String noHP, String kendaraan) {
        super(idUser, namaLengkap, email, passwordHash, noHP, "KURIR");
        this.kendaraan = kendaraan;
    }

    public List<Pengantaran> lihatTugas() { return daftarTugas; }
    public void konfirmasiPenjemputan(String idPengantaran) { cariTugas(idPengantaran).updateStatus("DIJEMPUT"); }
    public void konfirmasiPengantaran(String idPengantaran) { cariTugas(idPengantaran).catatWaktuSelesai(); }
    public void ubahStatusAntar(String idPengantaran, String status) { cariTugas(idPengantaran).updateStatus(status); }

    // Kurir hanya boleh mengubah tugas yang ditetapkan kepadanya
    private Pengantaran cariTugas(String idPengantaran) {
        return daftarTugas.stream().filter(d -> d.getIdPengantaran().equals(idPengantaran)).findFirst()
                .orElseThrow(() -> new LaundryException("Tugas ini bukan milik Anda."));
    }

    public String getKendaraan() { return kendaraan; }
    public void setKendaraan(String kendaraan) { this.kendaraan = kendaraan; }
}
