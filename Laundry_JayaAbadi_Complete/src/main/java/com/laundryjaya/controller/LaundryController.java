package com.laundryjaya.controller;

import com.laundryjaya.dao.LaundryDAO;
import com.laundryjaya.enums.StatusPesanan;
import com.laundryjaya.exception.InvalidStatusTransitionException;
import com.laundryjaya.model.*;
import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.*;

@Controller
public class LaundryController {

    private final LaundryDAO laundryDAO;
    private final List<Pesanan> daftarPesanan = new ArrayList<>();
    private final List<LayananLaundry> daftarLayanan = new ArrayList<>();
    private final List<Admin> daftarAdmin = new ArrayList<>();
    private final List<PetugasLaundry> daftarPetugas = new ArrayList<>();
    private final List<Kurir> daftarKurir = new ArrayList<>();
    private final Map<String, Pembayaran> mapPembayaran = new HashMap<>();
    private final Map<String, Pengantaran> mapPengantaran = new HashMap<>();

    public LaundryController(LaundryDAO laundryDAO) {
        this.laundryDAO = laundryDAO;
        seedDemoData();
    }

    private void seedDemoData() {
        daftarAdmin.add(new Admin(2, "Admin Operasional", "admin@laundry.id", "123456", "0811000002"));
        daftarPetugas.add(new PetugasLaundry(3, "Petugas Cuci", "petugas@laundry.id", "123456", "0811000003", "Pagi"));
        daftarKurir.add(new Kurir(4, "Kurir Antar", "kurir@laundry.id", "123456", "0811000004", "Motor Beat"));

        daftarLayanan.addAll(laundryDAO.findAllLayanan(true));

        Pelanggan p1 = new Pelanggan(5, "Budi Santoso", "budi@mail.com", "123456", "08123456789", "Jl. Kebon Jeruk No. 12");
        LayananLaundry reguler = daftarLayanan.get(0);
        Pesanan ord1 = p1.buatPesanan("LJA-1001", reguler, 3.5);
        ord1.setCatatan("Pisahkan baju putih");
        ord1.setPetugas(daftarPetugas.get(0));
        ord1.ubahStatus(StatusPesanan.DICUCI);
        daftarPesanan.add(ord1);

        Pembayaran pay1 = new Pembayaran("PAY-1001", ord1.getIdPesanan(), "TRANSFER", ord1.getTotal());
        pay1.proses(ord1.getTotal(), "TRANSFER");
        mapPembayaran.put(ord1.getIdPesanan(), pay1);

        Pengantaran deliv1 = new Pengantaran("DEL-1001", ord1.getIdPesanan(), p1.getAlamatDefault(), "PENGANTARAN");
        deliv1.tetapkanKurir(daftarKurir.get(0));
        mapPengantaran.put(ord1.getIdPesanan(), deliv1);
    }

    @GetMapping("/login")
    public String loginPage() {
        return "login";
    }

    @PostMapping("/login")
    public String doLogin(@RequestParam String email,
                          @RequestParam String password,
                          HttpSession session,
                          RedirectAttributes ra) {
        User user = laundryDAO.authenticate(email, password);
        if (user == null) {
            ra.addFlashAttribute("error", "Email atau password salah / akun nonaktif.");
            return "redirect:/login";
        }
        session.setAttribute("currentUser", user);
        return "redirect:/";
    }

    @PostMapping("/logout")
    public String logout(HttpSession session) {
        session.invalidate();
        return "redirect:/login";
    }

    @GetMapping("/")
    public String dashboard(@RequestParam(required = false) String statusFilter,
                            HttpSession session,
                            Model model) {
        User currentUser = (User) session.getAttribute("currentUser");
        if (currentUser == null) {
            // Default ke mode demo Admin agar tetap langsung bisa dibuka, atau arahkan ke /login
            currentUser = new Admin(2, "Admin Operasional (Demo)", "admin@laundry.id", "123456", "0811000002");
            session.setAttribute("currentUser", currentUser);
        }

        List<Pesanan> filteredPesanan = daftarPesanan;
        if (statusFilter != null && !statusFilter.isBlank() && !"ALL".equals(statusFilter)) {
            StatusPesanan st = StatusPesanan.valueOf(statusFilter);
            filteredPesanan = daftarPesanan.stream().filter(p -> p.getStatus() == st).toList();
        }

        List<Admin> adminsFromDb = laundryDAO.findAllAdmin();
        if (!adminsFromDb.isEmpty()) {
            daftarAdmin.clear();
            daftarAdmin.addAll(adminsFromDb);
        }

        model.addAttribute("currentUser", currentUser);
        model.addAttribute("layananList", daftarLayanan);
        model.addAttribute("pesananList", filteredPesanan);
        model.addAttribute("adminList", daftarAdmin);
        model.addAttribute("petugasList", daftarPetugas);
        model.addAttribute("kurirList", daftarKurir);
        model.addAttribute("mapPembayaran", mapPembayaran);
        model.addAttribute("mapPengantaran", mapPengantaran);
        model.addAttribute("laporan", new Laporan(daftarPesanan));
        model.addAttribute("statusValues", StatusPesanan.values());
        model.addAttribute("statusFilter", statusFilter == null ? "ALL" : statusFilter);
        return "index";
    }

    // SuperAdmin: Kelola akun Admin
    @PostMapping("/superadmin/admin")
    public String tambahAdmin(@RequestParam String nama,
                              @RequestParam String email,
                              @RequestParam String password,
                              @RequestParam String noHP,
                              HttpSession session,
                              RedirectAttributes ra) {
        User u = (User) session.getAttribute("currentUser");
        if (u == null || !"SUPER_ADMIN".equals(u.getRole())) {
            ra.addFlashAttribute("error", "Hanya Super Admin yang dapat menambah akun Admin.");
            return "redirect:/";
        }
        Admin baru = new Admin(100 + daftarAdmin.size(), nama, email, password, noHP);
        daftarAdmin.add(baru);
        laundryDAO.insertAdmin(baru);
        ra.addFlashAttribute("sukses", "Akun Admin " + nama + " ditambahkan.");
        return "redirect:/";
    }

    @PostMapping("/superadmin/admin/toggle")
    public String toggleAdmin(@RequestParam int idAdmin,
                              @RequestParam boolean aktif,
                              HttpSession session,
                              RedirectAttributes ra) {
        User u = (User) session.getAttribute("currentUser");
        if (u == null || !"SUPER_ADMIN".equals(u.getRole())) {
            ra.addFlashAttribute("error", "Akses ditolak.");
            return "redirect:/";
        }
        daftarAdmin.stream().filter(a -> a.getIdUser() == idAdmin).findFirst().ifPresent(a -> a.setAktif(aktif));
        laundryDAO.updateAdminStatus(idAdmin, aktif);
        ra.addFlashAttribute("sukses", "Status akun Admin diperbarui.");
        return "redirect:/";
    }

    // Admin: CRUD Layanan Laundry
    @PostMapping("/layanan")
    public String tambahLayanan(@RequestParam String nama,
                                @RequestParam String deskripsi,
                                @RequestParam double hargaPerKg,
                                @RequestParam int estimasiHari,
                                RedirectAttributes ra) {
        try {
            if (hargaPerKg <= 0) throw new IllegalArgumentException("Harga harus > 0.");
            LayananLaundry l = new LayananLaundry(daftarLayanan.size() + 1, nama, deskripsi, hargaPerKg, estimasiHari);
            daftarLayanan.add(l);
            laundryDAO.insertLayanan(l);
            ra.addFlashAttribute("sukses", "Layanan " + nama + " ditambahkan.");
        } catch (Exception e) {
            ra.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/";
    }

    @PostMapping("/layanan/update")
    public String updateLayanan(@RequestParam int idLayanan,
                                @RequestParam double hargaBaru,
                                @RequestParam boolean aktif,
                                RedirectAttributes ra) {
        try {
            LayananLaundry l = daftarLayanan.stream()
                    .filter(item -> item.getIdLayanan() == idLayanan)
                    .findFirst().orElseThrow();
            l.ubahHarga(hargaBaru);
            l.setAktif(aktif);
            laundryDAO.updateLayanan(idLayanan, hargaBaru, aktif);
            ra.addFlashAttribute("sukses", "Layanan " + l.getNama() + " diperbarui.");
        } catch (Exception e) {
            ra.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/";
    }

    // Pelanggan / Admin: Buat Pesanan
    @PostMapping("/pesanan")
    public String buatPesanan(@RequestParam String namaPelanggan,
                              @RequestParam String noHP,
                              @RequestParam(defaultValue = "Jl. Utama") String alamat,
                              @RequestParam int idLayanan,
                              @RequestParam double beratKg,
                              @RequestParam(required = false, defaultValue = "") String catatan,
                              @RequestParam(defaultValue = "CASH") String metodeBayar,
                              HttpSession session,
                              RedirectAttributes ra) {
        try {
            if (beratKg <= 0) throw new IllegalArgumentException("Berat cucian harus > 0 kg.");
            LayananLaundry dipilih = daftarLayanan.stream()
                    .filter(l -> l.getIdLayanan() == idLayanan)
                    .findFirst().orElse(daftarLayanan.get(0));

            User current = (User) session.getAttribute("currentUser");
            int idPelanggan = (current != null && "PELANGGAN".equals(current.getRole())) ? current.getIdUser() : 5;

            String idBaru = "LJA-" + (1001 + daftarPesanan.size());
            Pelanggan pelanggan = new Pelanggan(idPelanggan, namaPelanggan, "-", "-", noHP, alamat);
            Pesanan pesanan = pelanggan.buatPesanan(idBaru, dipilih, beratKg);
            pesanan.setCatatan(catatan);
            daftarPesanan.add(pesanan);
            laundryDAO.insertPesanan(pesanan);

            Pembayaran pay = new Pembayaran("PAY-" + (1001 + daftarPesanan.size()), idBaru, metodeBayar, pesanan.getTotal());
            pay.proses(pesanan.getTotal(), metodeBayar);
            mapPembayaran.put(idBaru, pay);
            laundryDAO.upsertPembayaran(pay);

            Pengantaran deliv = new Pengantaran("DEL-" + (1001 + daftarPesanan.size()), idBaru, alamat, "PENJEMPUTAN");
            mapPengantaran.put(idBaru, deliv);
            laundryDAO.upsertPengantaran(deliv);

            ra.addFlashAttribute("sukses", "Pesanan " + idBaru + " berhasil dibuat.");
        } catch (Exception e) {
            ra.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/";
    }

    // Petugas / Admin: Update Tahap Pengerjaan
    @PostMapping("/pesanan/status")
    public String updateStatus(@RequestParam String idPesanan,
                               @RequestParam StatusPesanan statusBaru,
                               RedirectAttributes ra) {
        try {
            Pesanan target = daftarPesanan.stream()
                    .filter(p -> p.getIdPesanan().equals(idPesanan))
                    .findFirst().orElseThrow(() -> new NoSuchElementException("Pesanan tidak ditemukan."));
            target.ubahStatus(statusBaru);
            laundryDAO.updateStatusPesanan(idPesanan, statusBaru);
            ra.addFlashAttribute("sukses", "Status " + idPesanan + " diubah ke " + statusBaru);
        } catch (InvalidStatusTransitionException | NoSuchElementException e) {
            ra.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/";
    }

    // Admin: Tetapkan Petugas Laundry
    @PostMapping("/pesanan/petugas")
    public String assignPetugas(@RequestParam String idPesanan,
                                @RequestParam int idPetugas,
                                RedirectAttributes ra) {
        Pesanan p = daftarPesanan.stream().filter(x -> x.getIdPesanan().equals(idPesanan)).findFirst().orElse(null);
        PetugasLaundry pt = daftarPetugas.stream().filter(x -> x.getIdUser() == idPetugas).findFirst().orElse(null);
        if (p != null && pt != null) {
            p.setPetugas(pt);
            laundryDAO.assignPetugas(idPesanan, idPetugas);
            ra.addFlashAttribute("sukses", "Petugas " + pt.getNama() + " ditetapkan ke " + idPesanan);
        }
        return "redirect:/";
    }

    // Admin: Verifikasi Pembayaran Manual
    @PostMapping("/pembayaran/verifikasi")
    public String verifikasiPembayaran(@RequestParam String idPesanan, RedirectAttributes ra) {
        Pembayaran pay = mapPembayaran.get(idPesanan);
        if (pay != null) {
            pay.tandaiLunas();
            laundryDAO.upsertPembayaran(pay);
            ra.addFlashAttribute("sukses", "Pembayaran " + pay.getIdPembayaran() + " diverifikasi LUNAS.");
        }
        return "redirect:/";
    }

    // Admin / Kurir: Tetapkan Kurir & Update Status Antar-Jemput
    @PostMapping("/pengantaran/update")
    public String updatePengantaran(@RequestParam String idPesanan,
                                    @RequestParam(required = false) Integer idKurir,
                                    @RequestParam String statusAntar,
                                    RedirectAttributes ra) {
        Pengantaran deliv = mapPengantaran.get(idPesanan);
        if (deliv != null) {
            if (idKurir != null) {
                daftarKurir.stream().filter(k -> k.getIdUser() == idKurir).findFirst().ifPresent(deliv::tetapkanKurir);
            }
            if ("SELESAI".equals(statusAntar)) {
                deliv.catatWaktuSelesai();
            } else {
                deliv.updateStatus(statusAntar);
            }
            laundryDAO.upsertPengantaran(deliv);
            ra.addFlashAttribute("sukses", "Pengantaran " + idPesanan + " diperbarui ke " + deliv.getStatus());
        }
        return "redirect:/";
    }
}