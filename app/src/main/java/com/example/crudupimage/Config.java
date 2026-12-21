package com.example.crudupimage;

import android.os.Build;

public class Config {
    // Nama folder proyek PHP aktif di C:/xampp/htdocs/
    public static final String FOLDER_NAME = "android_crud";

    // IP Wi-Fi Laptop aktif saat ini (192.168.100.144) untuk koneksi dari HP Fisik
    public static final String LAPTOP_IP = "192.168.100.144";

    /**
     * Mendeteksi secara otomatis apakah aplikasi berjalan di Emulator Android Studio
     */
    public static boolean isEmulator() {
        return Build.FINGERPRINT.startsWith("generic")
                || Build.FINGERPRINT.startsWith("unknown")
                || Build.MODEL.contains("google_sdk")
                || Build.MODEL.contains("Emulator")
                || Build.MODEL.contains("Android SDK built for x86")
                || Build.MANUFACTURER.contains("Genymotion")
                || Build.HARDWARE.contains("goldfish")
                || Build.HARDWARE.contains("ranchu")
                || Build.PRODUCT.contains("sdk_gphone")
                || Build.PRODUCT.contains("google_sdk")
                || Build.PRODUCT.contains("sdk")
                || Build.PRODUCT.contains("sdk_x86")
                || Build.PRODUCT.contains("vbox86p")
                || Build.PRODUCT.contains("emulator")
                || Build.PRODUCT.contains("simulator");
    }

    /**
     * Mendapatkan BASE_URL yang tepat secara otomatis:
     * - "http://10.0.2.2/android_crud/" jika di Emulator
     * - "http://192.168.14.79/android_crud/" jika di HP Fisik
     */
    public static String getBaseUrl() {
        String ip = isEmulator() ? "10.0.2.2" : LAPTOP_IP;
        return "http://" + ip + "/" + FOLDER_NAME + "/";
    }

    public static final String BASE_URL = getBaseUrl();
}
