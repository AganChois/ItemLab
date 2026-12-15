package com.example.crudupimage;
public class Produk {
    private String id;
    private String namaProduk;
    private String harga;
    private String stok;
    private String gambarUrl;
    public Produk(String id, String namaProduk, String harga, String stok, String gambarUrl) {
        this.id = id;
        this.namaProduk = namaProduk;
        this.harga = harga;
        this.stok = stok;
        this.gambarUrl = gambarUrl;
    }
    public String getId() {
        return id;
    }
    public String getNamaProduk() {
        return namaProduk;
    }
    public String getHarga() {
        return harga;
    }
    public String getStok() {
        return stok;
    }
    public String getGambarUrl() {
        return gambarUrl;
    }
}
