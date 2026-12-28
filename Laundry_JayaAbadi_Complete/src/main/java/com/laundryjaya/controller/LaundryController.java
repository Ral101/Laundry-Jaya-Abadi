package com.laundryjaya.controller;

import com.laundryjaya.enums.StatusPesanan;
import com.laundryjaya.exception.DatabaseConnectionException;
import com.laundryjaya.exception.LaundryException;
import com.laundryjaya.jdbc.DatabaseConfig;
import com.laundryjaya.model.*;
import jakarta.servlet.http.HttpSession;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.SQLIntegrityConstraintViolationException;
import java.sql.Statement;
import java.sql.Types;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.*;

@Controller
public class LaundryController {

    private static final Logger LOG = LoggerFactory.getLogger(LaundryController.class);
    private static final String CURRENT_USER = "currentUser";
    private static final String ERROR = "error";
    private static final String SUKSES = "sukses";
    private static final String LAPORAN = "laporan";
    private static final String LAYANAN_LIST = "layananList";
    private static final String PESANAN_LIST = "pesananList";
    private static final String REDIRECT_LOGIN = "redirect:/login";
    private static final String REDIRECT_SUPERADMIN = "redirect:/superadmin";
    private static final String REDIRECT = "redirect:";
    private static final String ROLE_ADMIN = "ADMIN";
    private static final String ROLE_SUPER_ADMIN = "SUPER_ADMIN";
    private static final String ROLE_PETUGAS = "PETUGAS";
    private static final String ROLE_KURIR = "KURIR";
    private static final String ROLE_PELANGGAN = "PELANGGAN";
    private static final String KOLOM_ID_PESANAN = "id_pesanan";
    private static final String KOLOM_STATUS = "status";

    private final DatabaseConfig dbConfig;
    private final String sandiDemo;
    private final List<Pesanan> daftarPesanan = new ArrayList<>();
    private final List<LayananLaundry> daftarLayanan = new ArrayList<>();
    private final List<Admin> daftarAdmin = new ArrayList<>();
    private final List<PetugasLaundry> daftarPetugas = new ArrayList<>();
    private final List<Kurir> daftarKurir = new ArrayList<>();
    private final Map<String, Pembayaran> mapPembayaran = new HashMap<>();
    private final Map<String, Pengantaran> mapPengantaran = new HashMap<>();

    public LaundryController(DatabaseConfig dbConfig, @Value("${demo.password:}") String sandiDemo) {
        this.dbConfig = dbConfig;
        this.sandiDemo = sandiDemo;
        seedDemoData();
    }

    private void seedDemoData() {
        daftarAdmin.add(new Admin(2, "Admin Operasional", "admin@laundry.id", sandiDemo, "0811000002"));
        daftarPetugas.add(new PetugasLaundry(3, "Petugas Cuci", "petugas@laundry.id", sandiDemo, "0811000003", "Pagi"));
        daftarKurir.add(new Kurir(4, "Kurir Antar", "kurir@laundry.id", sandiDemo, "0811000004", "Motor Beat"));

        daftarLayanan.addAll(findAllLayanan(true));

        // Data transaksi dibaca dari MySQL; data demo di bawah hanya dipakai jika database tidak bisa dibaca
        if (muatDataTransaksi()) return;

        Pelanggan p1 = new Pelanggan(5, "Budi Santoso", "budi@mail.com", sandiDemo, "08123456789", "Jl. Kebon Jeruk No. 12");
        LayananLaundry reguler = daftarLayanan.get(0);
        Pesanan ord1 = p1.buatPesanan(reguler, 3.5);
        ord1.setCatatan("Pisahkan baju putih");
        ord1.setPetugas(daftarPetugas.get(0));
        ord1.setIdPesanan("LJA-1001");
        ord1.setStatus(StatusPesanan.DICUCI);
        daftarPesanan.add(ord1);

        Pembayaran pay1 = new Pembayaran("PAY-1001", ord1.getIdPesanan(), "TRANSFER", ord1.getTotal());
        pay1.proses(ord1.getTotal(), "TRANSFER");
        mapPembayaran.put(ord1.getIdPesanan(), pay1);

        Pengantaran deliv1 = new Pengantaran("DEL-1001", ord1.getIdPesanan(), p1.getAlamatDefault(), "PENGANTARAN");
        deliv1.tetapkanKurir(daftarKurir.get(0));
        mapPengantaran.put(ord1.getIdPesanan(), deliv1);
    }

    private String homePathFor(User user) {
        return switch (user.getRole()) {
            case ROLE_SUPER_ADMIN -> "/superadmin";
            case ROLE_ADMIN -> "/admin";
            case ROLE_PETUGAS -> "/petugas";
            case ROLE_KURIR -> "/kurir";
            default -> "/pelanggan";
        };
    }

    private boolean hasRole(HttpSession session, String expectedRole, Model model, RedirectAttributes ra) {
        User u = (User) session.getAttribute(CURRENT_USER);
        if (u == null) return false;
        if (!expectedRole.equals(u.getRole())) {
            if (ra != null) ra.addFlashAttribute(ERROR, "Akses ditolak untuk peran " + u.getRole() + ".");
            return false;
        }
        if (model != null) {
            model.addAttribute(CURRENT_USER, u);
            model.addAttribute(LAPORAN, new Laporan(daftarPesanan));
        }
        return true;
    }

    @GetMapping("/")
    public String halamanAwal(HttpSession session, Model model) {
        User u = (User) session.getAttribute(CURRENT_USER);
        model.addAttribute(CURRENT_USER, u);
        model.addAttribute("beranda", u != null ? homePathFor(u) : null);
        model.addAttribute(LAYANAN_LIST, daftarLayanan.stream().filter(LayananLaundry::isAktif).toList());
        return "index";
    }

    @GetMapping("/login")
    public String loginPage(HttpSession session) {
        User u = (User) session.getAttribute(CURRENT_USER);
        if (u != null) return REDIRECT + homePathFor(u);
        return "login";
    }

    @PostMapping("/login")
    public String doLogin(@RequestParam String email,
                          @RequestParam String password,
                          HttpSession session,
                          RedirectAttributes ra) {
        User user = authenticate(email, password);
        if (user == null || !user.login(email, password)) {
            ra.addFlashAttribute(ERROR, "Email atau password salah / akun nonaktif.");
            return REDIRECT_LOGIN;
        }
        session.setAttribute(CURRENT_USER, user);
        return REDIRECT + homePathFor(user);
    }

    // ================= REGISTER PELANGGAN =================
    @GetMapping("/register")
    public String registerPage(HttpSession session) {
        User u = (User) session.getAttribute(CURRENT_USER);
        if (u != null) return REDIRECT + homePathFor(u);
        return "register";
    }

    @PostMapping("/register")
    public String doRegister(@RequestParam String nama, @RequestParam String email,
                             @RequestParam String password, @RequestParam String noHP,
                             @RequestParam String alamat, RedirectAttributes ra) {
        try {
            if (nama.isBlank() || email.isBlank() || noHP.isBlank() || alamat.isBlank())
                throw new LaundryException("Semua data wajib diisi.");
            if (password.length() < 6)
                throw new LaundryException("Password minimal 6 karakter.");
            // Akun yang mendaftar sendiri selalu berperan Pelanggan
            insertPelanggan(new Pelanggan(0, nama.trim(), email.trim(), password, noHP.trim(), alamat.trim()));
            ra.addFlashAttribute(SUKSES, "Pendaftaran berhasil, silakan masuk.");
            return REDIRECT_LOGIN;
        } catch (LaundryException e) {
            ra.addFlashAttribute(ERROR, e.getMessage());
            return "redirect:/register";
        }
    }

    @PostMapping("/logout")
    public String logout(HttpSession session) {
        User u = (User) session.getAttribute(CURRENT_USER);
        if (u != null) u.logout();
        session.invalidate();
        return REDIRECT_LOGIN;
    }

    // ================= SUPER ADMIN =================
    @GetMapping("/superadmin")
    public String superAdminPage(@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dari,
                                 @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate sampai,
                                 HttpSession session, Model model, RedirectAttributes ra) {
        User u = (User) session.getAttribute(CURRENT_USER);
        if (u == null) return REDIRECT_LOGIN;
        if (!ROLE_SUPER_ADMIN.equals(u.getRole())) {
            ra.addFlashAttribute(ERROR, "Halaman khusus Super Admin.");
            return REDIRECT + homePathFor(u);
        }
        List<Admin> dbAdmins = findAllAdmin();
        if (!dbAdmins.isEmpty()) {
            daftarAdmin.clear();
            daftarAdmin.addAll(dbAdmins);
        }
        model.addAttribute(CURRENT_USER, u);
        model.addAttribute(LAPORAN, saringPeriode(superAdmin(u).lihatLaporanUsaha(), dari, sampai, model));
        model.addAttribute("adminList", daftarAdmin);
        model.addAttribute(PESANAN_LIST, daftarPesanan);
        model.addAttribute("activePage", "superadmin");
        return "role/superadmin";
    }

    @PostMapping("/superadmin/admin")
    public String tambahAdmin(@RequestParam String nama, @RequestParam String email,
                              @RequestParam String password, @RequestParam String noHP,
                              HttpSession session, RedirectAttributes ra) {
        User u = (User) session.getAttribute(CURRENT_USER);
        if (u == null || !ROLE_SUPER_ADMIN.equals(u.getRole())) return REDIRECT_LOGIN;
        Admin baru = new Admin(100 + daftarAdmin.size(), nama, email, password, noHP);
        superAdmin(u).tambahAdmin(baru);
        insertAdmin(baru);
        ra.addFlashAttribute(SUKSES, "Akun Admin " + nama + " ditambahkan.");
        return REDIRECT_SUPERADMIN;
    }

    @PostMapping("/superadmin/admin/toggle")
    public String toggleAdmin(@RequestParam int idAdmin, @RequestParam boolean aktif,
                              HttpSession session, RedirectAttributes ra) {
        User u = (User) session.getAttribute(CURRENT_USER);
        if (u == null || !ROLE_SUPER_ADMIN.equals(u.getRole())) return REDIRECT_LOGIN;
        try {
            if (aktif) superAdmin(u).ubahAdmin(idAdmin);
            else superAdmin(u).nonaktifkanAdmin(idAdmin);
            updateAdminStatus(idAdmin, aktif);
            ra.addFlashAttribute(SUKSES, "Status akun Admin diperbarui.");
        } catch (LaundryException e) {
            ra.addFlashAttribute(ERROR, e.getMessage());
        }
        return REDIRECT_SUPERADMIN;
    }

    @PostMapping("/superadmin/admin/ubah")
    public String ubahInfoAdmin(@RequestParam int idAdmin, @RequestParam String nama, @RequestParam String noHP,
                                HttpSession session, RedirectAttributes ra) {
        User u = (User) session.getAttribute(CURRENT_USER);
        if (u == null || !ROLE_SUPER_ADMIN.equals(u.getRole())) return REDIRECT_LOGIN;
        try {
            if (nama.isBlank() || noHP.isBlank()) throw new LaundryException("Nama dan No. HP wajib diisi.");
            superAdmin(u); // memastikan data terhubung
            Admin target = daftarAdmin.stream().filter(a -> a.getIdUser() == idAdmin).findFirst()
                    .orElseThrow(() -> new LaundryException("Akun Admin tidak ditemukan."));
            updateProfilAdmin(idAdmin, nama.trim(), noHP.trim());
            target.ubahProfil(nama.trim(), noHP.trim());
            ra.addFlashAttribute(SUKSES, "Informasi akun Admin diperbarui.");
        } catch (LaundryException e) {
            ra.addFlashAttribute(ERROR, e.getMessage());
        }
        return REDIRECT_SUPERADMIN;
    }

    // ================= ADMIN =================
    @GetMapping("/admin")
    public String adminPage(@RequestParam(defaultValue = "pesanan") String tab,
                            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dari,
                            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate sampai,
                            HttpSession session, Model model, RedirectAttributes ra) {
        User u = (User) session.getAttribute(CURRENT_USER);
        if (u == null) return REDIRECT_LOGIN;
        if (!ROLE_ADMIN.equals(u.getRole())) {
            ra.addFlashAttribute(ERROR, "Halaman khusus Admin.");
            return REDIRECT + homePathFor(u);
        }
        model.addAttribute(CURRENT_USER, u);
        model.addAttribute(LAPORAN, saringPeriode(admin(u).buatLaporan(), dari, sampai, model));
        model.addAttribute("pelangganList", findUsersByRole(ROLE_PELANGGAN));
        model.addAttribute(LAYANAN_LIST, daftarLayanan);
        model.addAttribute(PESANAN_LIST, daftarPesanan);
        model.addAttribute("petugasList", daftarPetugas);
        model.addAttribute("kurirList", daftarKurir);
        model.addAttribute("mapPembayaran", mapPembayaran);
        model.addAttribute("mapPengantaran", mapPengantaran);
        model.addAttribute("statusValues", StatusPesanan.values());
        model.addAttribute("activeTab", tab);
        return "role/admin";
    }

    @PostMapping("/admin/layanan")
    public String tambahLayanan(@RequestParam String nama, @RequestParam String deskripsi,
                                @RequestParam double hargaPerKg, @RequestParam int estimasiHari,
                                HttpSession session, RedirectAttributes ra) {
        if (!hasRole(session, ROLE_ADMIN, null, ra)) return REDIRECT_LOGIN;
        LayananLaundry l = new LayananLaundry(daftarLayanan.size() + 1, nama, deskripsi, hargaPerKg, estimasiHari);
        admin(session).tambahLayanan(l);
        insertLayanan(l);
        ra.addFlashAttribute(SUKSES, "Layanan " + nama + " ditambahkan.");
        return "redirect:/admin?tab=layanan";
    }

    @PostMapping("/admin/layanan/update")
    public String updateLayanan(@RequestParam int idLayanan, @RequestParam String nama,
                                @RequestParam String deskripsi, @RequestParam double hargaBaru,
                                @RequestParam boolean aktif, HttpSession session, RedirectAttributes ra) {
        if (!hasRole(session, ROLE_ADMIN, null, ra)) return REDIRECT_LOGIN;
        try {
            if (nama.isBlank()) throw new LaundryException("Nama layanan wajib diisi.");
            daftarLayanan.stream().filter(x -> x.getIdLayanan() == idLayanan).findFirst().ifPresent(l -> {
                l.ubahHarga(hargaBaru);
                l.setNama(nama.trim());
                l.setDeskripsi(deskripsi.trim());
            });
            if (aktif) admin(session).ubahLayanan(idLayanan);
            else admin(session).nonaktifkanLayanan(idLayanan);
            updateLayanan(idLayanan, nama.trim(), deskripsi.trim(), hargaBaru, aktif);
            ra.addFlashAttribute(SUKSES, "Layanan diperbarui.");
        } catch (LaundryException | IllegalArgumentException e) {
            ra.addFlashAttribute(ERROR, e.getMessage());
        }
        return "redirect:/admin?tab=layanan";
    }

    @PostMapping("/admin/assign-petugas")
    public String assignPetugas(@RequestParam String idPesanan, @RequestParam int idPetugas,
                                HttpSession session, RedirectAttributes ra) {
        if (!hasRole(session, ROLE_ADMIN, null, ra)) return REDIRECT_LOGIN;
        Pesanan p = daftarPesanan.stream().filter(x -> x.getIdPesanan().equals(idPesanan)).findFirst().orElse(null);
        PetugasLaundry pt = daftarPetugas.stream().filter(x -> x.getIdUser() == idPetugas).findFirst().orElse(null);
        if (p != null && pt != null) {
            admin(session).tetapkanPetugas(idPesanan, pt);
            assignPetugas(idPesanan, idPetugas);
            ra.addFlashAttribute(SUKSES, "Petugas " + pt.getNama() + " ditetapkan.");
        }
        return "redirect:/admin?tab=pesanan";
    }

    @PostMapping("/admin/verifikasi-bayar")
    public String verifikasiPembayaran(@RequestParam String idPesanan, HttpSession session, RedirectAttributes ra) {
        if (!hasRole(session, ROLE_ADMIN, null, ra)) return REDIRECT_LOGIN;
        Pembayaran pay = mapPembayaran.get(idPesanan);
        if (pay != null && admin(session).verifikasiPembayaran(idPesanan)) {
            upsertPembayaran(pay);
            ra.addFlashAttribute(SUKSES, "Pembayaran " + pay.getIdPembayaran() + " LUNAS.");
        }
        return "redirect:/admin?tab=pembayaran";
    }

    @PostMapping("/admin/assign-kurir")
    public String assignKurir(@RequestParam String idPesanan, @RequestParam int idKurir,
                              HttpSession session, RedirectAttributes ra) {
        if (!hasRole(session, ROLE_ADMIN, null, ra)) return REDIRECT_LOGIN;
        Pengantaran deliv = mapPengantaran.get(idPesanan);
        Kurir k = daftarKurir.stream().filter(x -> x.getIdUser() == idKurir).findFirst().orElse(null);
        if (deliv != null && k != null) {
            admin(session).tetapkanKurir(deliv.getIdPengantaran(), k);
            upsertPengantaran(deliv);
            ra.addFlashAttribute(SUKSES, "Kurir " + k.getNama() + " ditetapkan.");
        }
        return "redirect:/admin?tab=antar";
    }

    @PostMapping("/admin/petugas")
    public String tambahPetugas(@RequestParam String nama, @RequestParam String email,
                                @RequestParam String password, @RequestParam String noHP,
                                @RequestParam String shift, HttpSession session, RedirectAttributes ra) {
        if (!hasRole(session, ROLE_ADMIN, null, ra)) return REDIRECT_LOGIN;
        try {
            validasiAkunStaf(nama, email, password, noHP, shift);
            PetugasLaundry baru = new PetugasLaundry(0, nama.trim(), email.trim(), password, noHP.trim(), shift.trim());
            insertStaf(baru, baru.getShift(), null); // disimpan dulu agar mendapat ID dari database
            admin(session).tambahPetugas(baru);
            ra.addFlashAttribute(SUKSES, "Petugas " + baru.getNama() + " ditambahkan.");
        } catch (LaundryException e) {
            ra.addFlashAttribute(ERROR, e.getMessage());
        }
        return "redirect:/admin?tab=tim";
    }

    @PostMapping("/admin/kurir")
    public String tambahKurir(@RequestParam String nama, @RequestParam String email,
                              @RequestParam String password, @RequestParam String noHP,
                              @RequestParam String kendaraan, HttpSession session, RedirectAttributes ra) {
        if (!hasRole(session, ROLE_ADMIN, null, ra)) return REDIRECT_LOGIN;
        try {
            validasiAkunStaf(nama, email, password, noHP, kendaraan);
            Kurir baru = new Kurir(0, nama.trim(), email.trim(), password, noHP.trim(), kendaraan.trim());
            insertStaf(baru, null, baru.getKendaraan());
            admin(session).tambahKurir(baru);
            ra.addFlashAttribute(SUKSES, "Kurir " + baru.getNama() + " ditambahkan.");
        } catch (LaundryException e) {
            ra.addFlashAttribute(ERROR, e.getMessage());
        }
        return "redirect:/admin?tab=tim";
    }

    private void validasiAkunStaf(String nama, String email, String password, String noHP, String keterangan) {
        if (nama.isBlank() || email.isBlank() || noHP.isBlank() || keterangan.isBlank())
            throw new LaundryException("Semua data wajib diisi.");
        if (password.length() < 6)
            throw new LaundryException("Password minimal 6 karakter.");
    }

    @PostMapping("/admin/pesanan")
    public String catatPesananLangsung(@RequestParam int idPelanggan,
                                       @RequestParam(defaultValue = "") String nama, @RequestParam(defaultValue = "") String email,
                                       @RequestParam(defaultValue = "") String password, @RequestParam(defaultValue = "") String noHP,
                                       @RequestParam(defaultValue = "") String alamat, @RequestParam int idLayanan,
                                       @RequestParam double beratKg, @RequestParam String metodeBayar,
                                       @RequestParam(defaultValue = "") String catatan,
                                       @RequestParam(defaultValue = "false") boolean antar,
                                       HttpSession session, RedirectAttributes ra) {
        if (!hasRole(session, ROLE_ADMIN, null, ra)) return REDIRECT_LOGIN;
        try {
            if (beratKg <= 0) throw new LaundryException("Berat harus > 0 kg.");
            LayananLaundry layanan = daftarLayanan.stream().filter(l -> l.getIdLayanan() == idLayanan && l.isAktif())
                    .findFirst().orElseThrow(() -> new LaundryException("Layanan tidak tersedia."));
            if (antar && idPelanggan == 0 && alamat.isBlank())
                throw new LaundryException("Alamat wajib diisi untuk antar ke rumah.");

            Pelanggan pelanggan;
            if (idPelanggan == 0) { // pelanggan baru: dibuatkan akun
                validasiAkunStaf(nama, email, password, noHP, "-");
                pelanggan = new Pelanggan(0, nama.trim(), email.trim(), password, noHP.trim(), alamat.trim());
                insertPelanggan(pelanggan);
            } else {
                pelanggan = (Pelanggan) findUsersByRole(ROLE_PELANGGAN).stream().filter(x -> x.getIdUser() == idPelanggan)
                        .findFirst().orElseThrow(() -> new LaundryException("Pelanggan tidak ditemukan."));
            }

            String tujuan = alamat.isBlank() ? pelanggan.getAlamatDefault() : alamat.trim();
            if (antar && (tujuan == null || tujuan.isBlank()))
                throw new LaundryException("Alamat wajib diisi untuk antar ke rumah.");

            int nomor = nomorBerikutnya();
            Pesanan pesanan = admin(session).buatPesanan(pelanggan);
            pesanan.setIdPesanan("LJA-" + nomor);
            pesanan.setBeratKg(beratKg);
            pesanan.setCatatan(catatan);
            pesanan.tambahDetail(new DetailPesanan(1, layanan, beratKg));
            pesanan.ubahStatus(StatusPesanan.DITERIMA_LAUNDRY); // cucian sudah ada di tempat
            daftarPesanan.add(pesanan);
            insertPesanan(pesanan);
            insertDetail(pesanan);

            Pembayaran pay = new Pembayaran("PAY-" + nomor, pesanan.getIdPesanan(), metodeBayar, pesanan.getTotal());
            pay.proses(pesanan.getTotal(), metodeBayar);
            mapPembayaran.put(pesanan.getIdPesanan(), pay);
            upsertPembayaran(pay);

            if (antar) {
                Pengantaran deliv = new Pengantaran("DEL-" + nomor, pesanan.getIdPesanan(), tujuan, "PENGANTARAN");
                mapPengantaran.put(pesanan.getIdPesanan(), deliv);
                upsertPengantaran(deliv);
            }
            ra.addFlashAttribute(SUKSES, "Pesanan " + pesanan.getIdPesanan() + " untuk " + pelanggan.getNama() + " dicatat.");
        } catch (LaundryException e) {
            ra.addFlashAttribute(ERROR, e.getMessage());
        }
        return "redirect:/admin?tab=pesanan";
    }

    // ================= PETUGAS LAUNDRY =================
    @GetMapping("/petugas")
    public String petugasPage(HttpSession session, Model model, RedirectAttributes ra) {
        User u = (User) session.getAttribute(CURRENT_USER);
        if (u == null) return REDIRECT_LOGIN;
        if (!ROLE_PETUGAS.equals(u.getRole())) {
            ra.addFlashAttribute(ERROR, "Halaman khusus Petugas Laundry.");
            return REDIRECT + homePathFor(u);
        }
        model.addAttribute(CURRENT_USER, u);
        model.addAttribute(PESANAN_LIST, petugas(u).lihatAntrean());
        return "role/petugas";
    }

    @PostMapping("/petugas/status")
    public String updateStatusPetugas(@RequestParam String idPesanan, @RequestParam StatusPesanan statusBaru,
                                      HttpSession session, RedirectAttributes ra) {
        User u = (User) session.getAttribute(CURRENT_USER);
        if (u == null || !ROLE_PETUGAS.equals(u.getRole())) return REDIRECT_LOGIN;
        try {
            PetugasLaundry petugas = petugas(u);
            switch (statusBaru) {
                case DIPROSES -> petugas.mulaiPengerjaan(idPesanan);
                case SIAP -> petugas.tandaiSiap(idPesanan);
                default -> petugas.updateTahap(idPesanan, statusBaru);
            }
            updateStatusPesanan(idPesanan, statusBaru);
            ra.addFlashAttribute(SUKSES, "Tahap " + idPesanan + " diubah ke " + statusBaru);
        } catch (LaundryException e) {
            ra.addFlashAttribute(ERROR, e.getMessage());
        }
        return "redirect:/petugas";
    }

    // ================= KURIR =================
    @GetMapping("/kurir")
    public String kurirPage(HttpSession session, Model model, RedirectAttributes ra) {
        User u = (User) session.getAttribute(CURRENT_USER);
        if (u == null) return REDIRECT_LOGIN;
        if (!ROLE_KURIR.equals(u.getRole())) {
            ra.addFlashAttribute(ERROR, "Halaman khusus Kurir.");
            return REDIRECT + homePathFor(u);
        }
        model.addAttribute(CURRENT_USER, u);
        Map<String, Pengantaran> tugas = new LinkedHashMap<>();
        kurir(u).lihatTugas().forEach(d -> tugas.put(d.getIdPesanan(), d));
        model.addAttribute("mapPengantaran", tugas);
        return "role/kurir";
    }

    @PostMapping("/kurir/update")
    public String updateKurir(@RequestParam String idPesanan, @RequestParam String statusAntar,
                              HttpSession session, RedirectAttributes ra) {
        User u = (User) session.getAttribute(CURRENT_USER);
        if (u == null || !ROLE_KURIR.equals(u.getRole())) return REDIRECT_LOGIN;
        Pengantaran deliv = mapPengantaran.get(idPesanan);
        if (deliv != null) {
            try {
                Kurir kurir = kurir(u);
                String id = deliv.getIdPengantaran();
                switch (statusAntar) {
                    case "DIJEMPUT" -> kurir.konfirmasiPenjemputan(id);
                    case "SELESAI" -> kurir.konfirmasiPengantaran(id);
                    default -> kurir.ubahStatusAntar(id, statusAntar);
                }
                upsertPengantaran(deliv);
                ra.addFlashAttribute(SUKSES, "Status antar " + idPesanan + " -> " + deliv.getStatus());
            } catch (LaundryException e) {
                ra.addFlashAttribute(ERROR, e.getMessage());
            }
        }
        return "redirect:/kurir";
    }

    // ================= PELANGGAN =================
    @GetMapping("/pelanggan")
    public String pelangganPage(HttpSession session, Model model, RedirectAttributes ra) {
        User u = (User) session.getAttribute(CURRENT_USER);
        if (u == null) return REDIRECT_LOGIN;
        if (!ROLE_PELANGGAN.equals(u.getRole())) {
            ra.addFlashAttribute(ERROR, "Halaman khusus Pelanggan.");
            return REDIRECT + homePathFor(u);
        }
        model.addAttribute(CURRENT_USER, u);
        model.addAttribute(LAYANAN_LIST, daftarLayanan.stream().filter(LayananLaundry::isAktif).toList());
        model.addAttribute(PESANAN_LIST, pelanggan(u).lihatRiwayatPesanan());
        model.addAttribute("mapPembayaran", mapPembayaran);
        return "role/pelanggan";
    }

    @PostMapping("/pelanggan/pesanan")
    public String buatPesananPelanggan(@RequestParam String noHP, @RequestParam String alamat,
                                         @RequestParam int idLayanan, @RequestParam double beratKg,
                                         @RequestParam(defaultValue = "") String catatan,
                                         @RequestParam(defaultValue = "TRANSFER") String metodeBayar,
                                         HttpSession session, RedirectAttributes ra) {
        User u = (User) session.getAttribute(CURRENT_USER);
        if (u == null || !ROLE_PELANGGAN.equals(u.getRole())) return REDIRECT_LOGIN;
        try {
            if (beratKg <= 0) throw new IllegalArgumentException("Berat harus > 0 kg.");
            LayananLaundry dipilih = daftarLayanan.stream().filter(l -> l.getIdLayanan() == idLayanan)
                    .findFirst().orElse(daftarLayanan.get(0));
            int nomor = nomorBerikutnya();
            String idBaru = "LJA-" + nomor;
            Pelanggan p = pelanggan(u);
            p.ubahProfil(p.getNama(), noHP);
            p.ubahAlamat(alamat);
            Pesanan ord = p.buatPesanan(dipilih, beratKg);
            ord.setIdPesanan(idBaru);
            ord.setCatatan(catatan);
            daftarPesanan.add(ord);
            insertPesanan(ord);
            insertDetail(ord);

            Pembayaran pay = new Pembayaran("PAY-" + nomor, idBaru, metodeBayar, ord.getTotal());
            pay.proses(ord.getTotal(), metodeBayar);
            mapPembayaran.put(idBaru, pay);
            upsertPembayaran(pay);

            Pengantaran deliv = new Pengantaran("DEL-" + nomor, idBaru, alamat, "PENJEMPUTAN");
            mapPengantaran.put(idBaru, deliv);
            upsertPengantaran(deliv);

            ra.addFlashAttribute(SUKSES, "Pesanan " + idBaru + " berhasil dibuat.");
        } catch (Exception e) {
            ra.addFlashAttribute(ERROR, e.getMessage());
        }
        return "redirect:/pelanggan";
    }

    // ================= HUBUNGKAN DATA KE OBJEK PENGGUNA =================
    private SuperAdmin superAdmin(User u) {
        SuperAdmin s = (SuperAdmin) u;
        s.hubungkanData(daftarAdmin, daftarPesanan);
        return s;
    }

    private Admin admin(User u) {
        Admin a = (Admin) u;
        a.hubungkanData(daftarLayanan, daftarPesanan, mapPembayaran, mapPengantaran, daftarPetugas, daftarKurir);
        return a;
    }

    private Admin admin(HttpSession session) {
        return admin((User) session.getAttribute(CURRENT_USER));
    }

    private Pelanggan pelanggan(User u) {
        Pelanggan p = (Pelanggan) u;
        p.lihatRiwayatPesanan().clear();
        daftarPesanan.stream().filter(x -> x.getPelanggan().getIdUser() == p.getIdUser())
                .forEach(p.lihatRiwayatPesanan()::add);
        return p;
    }

    private PetugasLaundry petugas(User u) {
        PetugasLaundry pt = (PetugasLaundry) u;
        pt.lihatAntrean().clear();
        daftarPesanan.stream().filter(x -> x.getPetugas() != null && x.getPetugas().getIdUser() == pt.getIdUser())
                .forEach(pt.lihatAntrean()::add);
        return pt;
    }

    private Kurir kurir(User u) {
        Kurir k = (Kurir) u;
        k.lihatTugas().clear();
        mapPengantaran.values().stream().filter(d -> d.getKurir() != null && d.getKurir().getIdUser() == k.getIdUser())
                .sorted(Comparator.comparing(Pengantaran::getIdPengantaran))
                .forEach(k.lihatTugas()::add);
        return k;
    }

    private Laporan saringPeriode(Laporan laporan, LocalDate dari, LocalDate sampai, Model model) {
        if (dari != null && sampai != null && dari.isAfter(sampai)) {
            model.addAttribute(ERROR, "Tanggal awal tidak boleh setelah tanggal akhir.");
            return laporan;
        }
        ZoneId zona = ZoneId.systemDefault();
        laporan.setPeriode(
                dari == null ? null : Date.from(dari.atStartOfDay(zona).toInstant()),
                sampai == null ? null : Date.from(sampai.plusDays(1).atStartOfDay(zona).toInstant().minusMillis(1)));
        model.addAttribute("dari", dari);
        model.addAttribute("sampai", sampai);
        return laporan;
    }

    // Nomor terbesar yang sudah ada + 1, supaya ID tidak bentrok dengan data di database
    private int nomorBerikutnya() {
        return daftarPesanan.stream()
                .mapToInt(p -> Integer.parseInt(p.getIdPesanan().substring("LJA-".length())))
                .max().orElse(1000) + 1;
    }

    // ================= JDBC =================
    private boolean muatDataTransaksi() {
        Map<Integer, User> pelanggan = new HashMap<>();
        Map<Integer, User> petugas = new HashMap<>();
        Map<Integer, User> kurir = new HashMap<>();
        List<Pesanan> pesanan = new ArrayList<>();
        Map<String, Pembayaran> pembayaran = new HashMap<>();
        Map<String, Pengantaran> pengantaran = new HashMap<>();

        try (Connection conn = dbConfig.getConnection()) {
            try (PreparedStatement ps = conn.prepareStatement("SELECT * FROM users");
                 ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    User user = mapUser(rs);
                    switch (user.getRole()) {
                        case ROLE_PELANGGAN -> pelanggan.put(user.getIdUser(), user);
                        case ROLE_PETUGAS -> petugas.put(user.getIdUser(), user);
                        case ROLE_KURIR -> kurir.put(user.getIdUser(), user);
                        default -> { /* admin tidak punya data transaksi */ }
                    }
                }
            }

            try (PreparedStatement ps = conn.prepareStatement("SELECT * FROM pesanan ORDER BY created_at, id_pesanan");
                 ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Pelanggan pemilik = (Pelanggan) pelanggan.get(rs.getInt("id_pelanggan"));
                    if (pemilik == null) continue;
                    Pesanan p = new Pesanan(rs.getString(KOLOM_ID_PESANAN), pemilik, rs.getDouble("berat_kg"));
                    p.setStatus(StatusPesanan.valueOf(rs.getString(KOLOM_STATUS)));
                    p.setTotal(rs.getDouble("total"));
                    p.setCatatan(rs.getString("catatan"));
                    p.setTanggalMasuk(rs.getTimestamp("created_at"));
                    p.setPetugas((PetugasLaundry) petugas.get(rs.getInt("id_petugas")));
                    pesanan.add(p);
                }
            }

            try (PreparedStatement ps = conn.prepareStatement("SELECT * FROM pembayaran");
                 ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Pembayaran pay = new Pembayaran(rs.getString("id_pembayaran"), rs.getString(KOLOM_ID_PESANAN),
                            rs.getString("metode"), rs.getDouble("nominal"));
                    pay.setStatus(rs.getString(KOLOM_STATUS));
                    pay.setTanggalBayar(rs.getTimestamp("tanggal_bayar"));
                    pembayaran.put(pay.getIdPesanan(), pay);
                }
            }

            try (PreparedStatement ps = conn.prepareStatement("SELECT * FROM pengantaran");
                 ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Pengantaran deliv = new Pengantaran(rs.getString("id_pengantaran"), rs.getString(KOLOM_ID_PESANAN),
                            rs.getString("alamat_tujuan"), rs.getString("jenis"));
                    deliv.setStatus(rs.getString(KOLOM_STATUS));
                    deliv.setWaktuJadwal(rs.getTimestamp("waktu_jadwal"));
                    deliv.setKurir((Kurir) kurir.get(rs.getInt("id_kurir")));
                    pengantaran.put(deliv.getIdPesanan(), deliv);
                }
            }
        } catch (SQLException | DatabaseConnectionException e) {
            LOG.error("[JDBC] muatDataTransaksi", e);
            return false;
        }

        muatDetail(pesanan);
        daftarPetugas.clear();
        petugas.values().stream().filter(User::isAktif).forEach(u -> daftarPetugas.add((PetugasLaundry) u));
        daftarKurir.clear();
        kurir.values().stream().filter(User::isAktif).forEach(u -> daftarKurir.add((Kurir) u));
        daftarPesanan.addAll(pesanan);
        mapPembayaran.putAll(pembayaran);
        mapPengantaran.putAll(pengantaran);
        return true;
    }

    private void muatDetail(List<Pesanan> pesanan) {
        String sql = "SELECT * FROM detail_pesanan ORDER BY id_pesanan, id_detail";
        try (Connection conn = dbConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                String idPesanan = rs.getString(KOLOM_ID_PESANAN);
                int idLayanan = rs.getInt("id_layanan");
                Pesanan p = pesanan.stream().filter(x -> x.getIdPesanan().equals(idPesanan)).findFirst().orElse(null);
                LayananLaundry l = daftarLayanan.stream().filter(x -> x.getIdLayanan() == idLayanan).findFirst().orElse(null);
                if (p == null || l == null) continue;
                DetailPesanan d = new DetailPesanan(rs.getInt("id_detail"), l, rs.getDouble("jumlah"));
                d.setHargaSatuan(rs.getDouble("harga_satuan"));
                p.tambahDetail(d);
            }
        } catch (SQLException | DatabaseConnectionException e) {
            LOG.error("[JDBC] muatDetail", e);
        }
    }

    private void insertDetail(Pesanan p) {
        String sql = "INSERT INTO detail_pesanan (id_pesanan, id_detail, id_layanan, jumlah, harga_satuan) VALUES (?, ?, ?, ?, ?)";
        try (Connection conn = dbConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            for (DetailPesanan d : p.getDetails()) {
                ps.setString(1, p.getIdPesanan());
                ps.setInt(2, d.getIdDetail());
                ps.setInt(3, d.getLayanan().getIdLayanan());
                ps.setDouble(4, d.getJumlah());
                ps.setDouble(5, d.getHargaSatuan());
                ps.executeUpdate();
            }
        } catch (SQLException e) {
            LOG.error("[JDBC] insertDetail", e);
        }
    }

    private void insertPelanggan(Pelanggan p) {
        String sql = "INSERT INTO users (nama_lengkap, email, password_hash, no_hp, role, aktif, alamat_default) VALUES (?, ?, ?, ?, 'PELANGGAN', 1, ?)";
        try (Connection conn = dbConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, p.getNamaLengkap());
            ps.setString(2, p.getEmail());
            ps.setString(3, p.getPasswordHash());
            ps.setString(4, p.getNoHP());
            ps.setString(5, p.getAlamatDefault());
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) p.setIdUser(keys.getInt(1));
            }
        } catch (SQLIntegrityConstraintViolationException e) {
            throw new LaundryException("Email sudah terdaftar.");
        } catch (SQLException e) {
            LOG.error("[JDBC] insertPelanggan", e);
            throw new LaundryException("Pendaftaran gagal disimpan ke database.");
        }
    }

    private void insertStaf(User staf, String shift, String kendaraan) {
        String sql = "INSERT INTO users (nama_lengkap, email, password_hash, no_hp, role, aktif, shift, kendaraan) VALUES (?, ?, ?, ?, ?, 1, ?, ?)";
        try (Connection conn = dbConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, staf.getNamaLengkap());
            ps.setString(2, staf.getEmail());
            ps.setString(3, staf.getPasswordHash());
            ps.setString(4, staf.getNoHP());
            ps.setString(5, staf.getRole());
            ps.setString(6, shift);
            ps.setString(7, kendaraan);
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) staf.setIdUser(keys.getInt(1));
            }
        } catch (SQLIntegrityConstraintViolationException e) {
            throw new LaundryException("Email sudah terdaftar.");
        } catch (SQLException e) {
            LOG.error("[JDBC] insertStaf", e);
            throw new LaundryException("Akun gagal disimpan ke database.");
        }
    }

    private void updateProfilAdmin(int idAdmin, String nama, String noHP) {
        String sql = "UPDATE users SET nama_lengkap = ?, no_hp = ? WHERE id_user = ? AND role = 'ADMIN'";
        try (Connection conn = dbConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, nama);
            ps.setString(2, noHP);
            ps.setInt(3, idAdmin);
            ps.executeUpdate();
        } catch (SQLException e) {
            LOG.error("[JDBC] updateProfilAdmin", e);
            throw new LaundryException("Perubahan gagal disimpan ke database.");
        }
    }

    private User authenticate(String email, String password) {
        String sql = "SELECT * FROM users WHERE LOWER(email) = LOWER(?) AND password_hash = ? AND aktif = 1";
        try (Connection conn = dbConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, email);
            ps.setString(2, password);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return mapUser(rs);
                }
            }
        } catch (SQLException | DatabaseConnectionException e) {
            LOG.error("[JDBC] authenticate", e);
            // Fallback demo login jika DB belum aktif; kosongkan demo.password untuk mematikannya
            if (!sandiDemo.isEmpty() && sandiDemo.equals(password)) {
                if ("superadmin@laundry.id".equalsIgnoreCase(email))
                    return new SuperAdmin(1, "Super Admin Jaya", email, password, "0811000001");
                if ("admin@laundry.id".equalsIgnoreCase(email))
                    return new Admin(2, "Admin Operasional", email, password, "0811000002");
                if ("petugas@laundry.id".equalsIgnoreCase(email))
                    return new PetugasLaundry(3, "Petugas Cuci", email, password, "0811000003", "Pagi");
                if ("kurir@laundry.id".equalsIgnoreCase(email))
                    return new Kurir(4, "Kurir Antar", email, password, "0811000004", "Motor Beat");
                if ("budi@mail.com".equalsIgnoreCase(email))
                    return new Pelanggan(5, "Budi Santoso", email, password, "08123456789", "Jl. Kebon Jeruk No. 12");
            }
        }
        return null;
    }

    private User mapUser(ResultSet rs) throws SQLException {
        int id = rs.getInt("id_user");
        String nama = rs.getString("nama_lengkap");
        String email = rs.getString("email");
        String pass = rs.getString("password_hash");
        String hp = rs.getString("no_hp");
        String role = rs.getString("role");
        boolean aktif = rs.getBoolean("aktif");

        User user = switch (role) {
            case ROLE_SUPER_ADMIN -> new SuperAdmin(id, nama, email, pass, hp);
            case ROLE_ADMIN -> new Admin(id, nama, email, pass, hp);
            case ROLE_PETUGAS -> new PetugasLaundry(id, nama, email, pass, hp, rs.getString("shift"));
            case ROLE_KURIR -> new Kurir(id, nama, email, pass, hp, rs.getString("kendaraan"));
            default -> new Pelanggan(id, nama, email, pass, hp, rs.getString("alamat_default"));
        };
        user.setAktif(aktif);
        return user;
    }

    private List<Admin> findAllAdmin() {
        List<Admin> list = new ArrayList<>();
        String sql = "SELECT * FROM users WHERE role = 'ADMIN' ORDER BY id_user";
        try (Connection conn = dbConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                Admin a = new Admin(rs.getInt("id_user"), rs.getString("nama_lengkap"),
                        rs.getString("email"), rs.getString("password_hash"), rs.getString("no_hp"));
                a.setAktif(rs.getBoolean("aktif"));
                list.add(a);
            }
        } catch (SQLException | DatabaseConnectionException e) {
            LOG.error("[JDBC] findAllAdmin", e);
        }
        return list;
    }

    private void insertAdmin(Admin admin) {
        String sql = "INSERT INTO users (nama_lengkap, email, password_hash, no_hp, role, aktif) VALUES (?, ?, ?, ?, 'ADMIN', 1)";
        try (Connection conn = dbConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, admin.getNamaLengkap());
            ps.setString(2, admin.getEmail());
            ps.setString(3, admin.getPasswordHash());
            ps.setString(4, admin.getNoHP());
            ps.executeUpdate();
        } catch (SQLException e) {
            LOG.error("[JDBC] insertAdmin", e);
        }
    }

    private void updateAdminStatus(int idAdmin, boolean aktif) {
        String sql = "UPDATE users SET aktif = ? WHERE id_user = ? AND role = 'ADMIN'";
        try (Connection conn = dbConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setBoolean(1, aktif);
            ps.setInt(2, idAdmin);
            ps.executeUpdate();
        } catch (SQLException e) {
            LOG.error("[JDBC] updateAdminStatus", e);
        }
    }

    private List<User> findUsersByRole(String role) {
        List<User> list = new ArrayList<>();
        String sql = "SELECT * FROM users WHERE role = ? AND aktif = 1";
        try (Connection conn = dbConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, role);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) list.add(mapUser(rs));
            }
        } catch (SQLException | DatabaseConnectionException e) {
            LOG.error("[JDBC] findUsersByRole", e);
        }
        return list;
    }

    private List<LayananLaundry> findAllLayanan(boolean includeInactive) {
        List<LayananLaundry> list = new ArrayList<>();
        String sql = includeInactive
                ? "SELECT * FROM layanan_laundry ORDER BY id_layanan"
                : "SELECT * FROM layanan_laundry WHERE aktif = 1 ORDER BY id_layanan";
        try (Connection conn = dbConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                LayananLaundry l = new LayananLaundry(
                        rs.getInt("id_layanan"), rs.getString("nama"),
                        rs.getString("deskripsi"), rs.getDouble("harga_per_kg"), rs.getInt("estimasi_hari"));
                l.setAktif(rs.getBoolean("aktif"));
                list.add(l);
            }
        } catch (SQLException | DatabaseConnectionException e) {
            LOG.error("[JDBC] findAllLayanan, memakai layanan demo", e);
            list.add(new LayananLaundry(1, "Cuci Kiloan Reguler", "Cuci bersih + kering + lipat rapi", 7000, 2));
            list.add(new LayananLaundry(2, "Cuci & Setrika", "Cuci bersih + setrika uap wangi", 10000, 2));
            list.add(new LayananLaundry(3, "Setrika Saja", "Setrika uap dan packing rapi", 6000, 1));
            list.add(new LayananLaundry(4, "Laundry Express", "Layanan kilat 1 hari selesai", 15000, 1));
        }
        return list;
    }

    private void insertLayanan(LayananLaundry l) {
        String sql = "INSERT INTO layanan_laundry (nama, deskripsi, harga_per_kg, estimasi_hari, aktif) VALUES (?, ?, ?, ?, 1)";
        try (Connection conn = dbConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, l.getNama());
            ps.setString(2, l.getDeskripsi());
            ps.setDouble(3, l.getHargaPerKg());
            ps.setInt(4, l.getEstimasiHari());
            ps.executeUpdate();
        } catch (SQLException e) {
            LOG.error("[JDBC] insertLayanan", e);
        }
    }

    private void updateLayanan(int id, String nama, String deskripsi, double hargaBaru, boolean aktif) {
        String sql = "UPDATE layanan_laundry SET harga_per_kg = ?, aktif = ?, nama = ?, deskripsi = ? WHERE id_layanan = ?";
        try (Connection conn = dbConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setDouble(1, hargaBaru);
            ps.setBoolean(2, aktif);
            ps.setString(3, nama);
            ps.setString(4, deskripsi);
            ps.setInt(5, id);
            ps.executeUpdate();
        } catch (SQLException e) {
            LOG.error("[JDBC] updateLayanan", e);
        }
    }

    private void insertPesanan(Pesanan p) {
        String sql = "INSERT INTO pesanan (id_pesanan, id_pelanggan, berat_kg, status, total, catatan) VALUES (?, ?, ?, ?, ?, ?)";
        try (Connection conn = dbConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, p.getIdPesanan());
            ps.setInt(2, p.getPelanggan() != null && p.getPelanggan().getIdUser() > 0 ? p.getPelanggan().getIdUser() : 5);
            ps.setDouble(3, p.getBeratKg());
            ps.setString(4, p.getStatus().name());
            ps.setDouble(5, p.getTotal());
            ps.setString(6, p.getCatatan());
            ps.executeUpdate();
        } catch (SQLException e) {
            LOG.error("[JDBC] insertPesanan", e);
        }
    }

    private void updateStatusPesanan(String idPesanan, StatusPesanan status) {
        String sql = "UPDATE pesanan SET status = ? WHERE id_pesanan = ?";
        try (Connection conn = dbConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, status.name());
            ps.setString(2, idPesanan);
            ps.executeUpdate();
        } catch (SQLException e) {
            LOG.error("[JDBC] updateStatusPesanan", e);
        }
    }

    private void assignPetugas(String idPesanan, int idPetugas) {
        String sql = "UPDATE pesanan SET id_petugas = ? WHERE id_pesanan = ?";
        try (Connection conn = dbConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, idPetugas);
            ps.setString(2, idPesanan);
            ps.executeUpdate();
        } catch (SQLException e) {
            LOG.error("[JDBC] assignPetugas", e);
        }
    }

    private void upsertPembayaran(Pembayaran pay) {
        String sql = """
            INSERT INTO pembayaran (id_pembayaran, id_pesanan, metode, nominal, status)
            VALUES (?, ?, ?, ?, ?)
            ON DUPLICATE KEY UPDATE metode = VALUES(metode), nominal = VALUES(nominal), status = VALUES(status)
            """;
        try (Connection conn = dbConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, pay.getIdPembayaran());
            ps.setString(2, pay.getIdPesanan());
            ps.setString(3, pay.getMetode());
            ps.setDouble(4, pay.getNominal());
            ps.setString(5, pay.getStatus());
            ps.executeUpdate();
        } catch (SQLException e) {
            LOG.error("[JDBC] upsertPembayaran", e);
        }
    }

    private void upsertPengantaran(Pengantaran deliv) {
        String sql = """
            INSERT INTO pengantaran (id_pengantaran, id_pesanan, id_kurir, alamat_tujuan, jenis, status)
            VALUES (?, ?, ?, ?, ?, ?)
            ON DUPLICATE KEY UPDATE id_kurir = VALUES(id_kurir), status = VALUES(status)
            """;
        try (Connection conn = dbConfig.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, deliv.getIdPengantaran());
            ps.setString(2, deliv.getIdPesanan());
            if (deliv.getKurir() != null && deliv.getKurir().getIdUser() > 0) {
                ps.setInt(3, deliv.getKurir().getIdUser());
            } else {
                ps.setNull(3, Types.INTEGER);
            }
            ps.setString(4, deliv.getAlamatTujuan());
            ps.setString(5, deliv.getJenis());
            ps.setString(6, deliv.getStatus());
            ps.executeUpdate();
        } catch (SQLException e) {
            LOG.error("[JDBC] upsertPengantaran", e);
        }
    }
}
