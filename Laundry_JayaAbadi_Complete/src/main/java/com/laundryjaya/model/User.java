package com.laundryjaya.model;

public abstract class User {
    protected int idUser;
    protected String namaLengkap;
    protected String email;
    protected String passwordHash;
    protected String noHP;
    protected boolean aktif = true;
    protected String role;

    public User() {}

    public User(int idUser, String namaLengkap, String email, String passwordHash, String noHP, String role) {
        this.idUser = idUser;
        this.namaLengkap = namaLengkap;
        this.email = email;
        this.passwordHash = passwordHash;
        this.noHP = noHP;
        this.role = role;
        this.aktif = true;
    }

    public boolean login(String email, String password) {
        return this.email != null && this.email.equalsIgnoreCase(email)
                && this.passwordHash != null && this.passwordHash.equals(password)
                && this.aktif;
    }

    public void logout() {
        // Session dibersihkan di Controller
    }

    public void ubahProfil(String nama, String noHP) {
        this.namaLengkap = nama;
        this.noHP = noHP;
    }

    public String getNama() { return namaLengkap; }
    public boolean isAktif() { return aktif; }
    public void setAktif(boolean aktif) { this.aktif = aktif; }

    public int getIdUser() { return idUser; }
    public void setIdUser(int idUser) { this.idUser = idUser; }
    public String getNamaLengkap() { return namaLengkap; }
    public void setNamaLengkap(String namaLengkap) { this.namaLengkap = namaLengkap; }
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    public String getPasswordHash() { return passwordHash; }
    public void setPasswordHash(String passwordHash) { this.passwordHash = passwordHash; }
    public String getNoHP() { return noHP; }
    public void setNoHP(String noHP) { this.noHP = noHP; }
    public String getRole() { return role; }
    public void setRole(String role) { this.role = role; }
}
