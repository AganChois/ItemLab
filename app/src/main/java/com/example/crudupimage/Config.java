package com.example.crudupimage;

public class Config {
    // Nama folder proyek PHP aktif di C:/xampp/htdocs/
    public static final String FOLDER_NAME = "itemlab";

    // IP Wi-Fi Laptop aktif saat ini:
    public static final String LAPTOP_IP = "192.168.1.6";

    public static String getBaseUrl() {
        return "http://" + LAPTOP_IP + "/" + FOLDER_NAME + "/";
    }

    public static final String BASE_URL = getBaseUrl();
}
