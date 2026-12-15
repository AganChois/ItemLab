package com.example.crudupimage;

public class Produk {
    private String id;
    private String namaProduk;      // nama_alat
    private String harga;           // tahun_beli
    private String stok;            // jumlah_unit
    private String gambarUrl;       // foto_alat
    private String kategoriRuangan; // kategori_ruangan (Lab Programming, Lab AI, dll)

    public Produk(String id, String namaProduk, String harga, String stok, String gambarUrl) {
        this(id, namaProduk, harga, stok, gambarUrl, "Lab Programming");
    }

    public Produk(String id, String namaProduk, String harga, String stok, String gambarUrl, String kategoriRuangan) {
        this.id = id;
        this.namaProduk = namaProduk;
        this.harga = harga;
        this.stok = stok;
        this.gambarUrl = gambarUrl;
        this.kategoriRuangan = (kategoriRuangan == null || kategoriRuangan.trim().isEmpty()) ? "Lab Programming" : kategoriRuangan;
    }

    public String getId() {
        return id;
    }

    public String getNamaProduk() {
        return namaProduk;
    }

    public String getNamaAlat() {
        return namaProduk;
    }

    public String getHarga() {
        return harga;
    }

    public String getTahunBeli() {
        return harga;
    }

    public String getStok() {
        return stok;
    }

    public String getJumlahUnit() {
        return stok;
    }

    public String getGambarUrl() {
        return gambarUrl;
    }

    public String getFotoAlat() {
        return gambarUrl;
    }

    public String getKategoriRuangan() {
        return kategoriRuangan;
    }
}
