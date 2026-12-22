package com.example.crudupimage;

import android.annotation.SuppressLint;
import android.content.Intent;
import android.content.SharedPreferences;
import android.net.Uri;
import android.os.Bundle;
import android.provider.MediaStore;
import android.util.Log;
import android.widget.ArrayAdapter;
import android.widget.AutoCompleteTextView;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.Toast;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.FileProvider;

import com.android.volley.DefaultRetryPolicy;
import com.android.volley.NoConnectionError;
import com.android.volley.Request;
import com.android.volley.TimeoutError;
import com.android.volley.toolbox.Volley;
import com.bumptech.glide.Glide;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.util.HashMap;
import java.util.Map;

public class AddEditActivity extends AppCompatActivity {
    private static final int PICK_IMAGE_REQUEST = 100;
    EditText edtNamaProduk, edtHarga, edtStok;
    AutoCompleteTextView actKategoriRuangan;
    Button btnSimpan, btnPilihGambar, btnAmbilFoto, btnBatal;
    ImageView imgPreview;
    Uri selectedImageUri;
    Uri cameraImageUri;
    ActivityResultLauncher<Uri> cameraLauncher;
    ActivityResultLauncher<String> galleryLauncher;
    String id = "";
    boolean isEdit = false;
    private String selectedLab = "Lab Programming";
    private byte[] compressedImageBytes = null;
    private final String URL_TAMBAH = Config.BASE_URL + "tambah_produk.php";
    private final String URL_UPDATE = Config.BASE_URL + "update_produk.php";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_add_edit);

        imgPreview = findViewById(R.id.imgPreview);
        btnPilihGambar = findViewById(R.id.btnPilihGambar);
        btnAmbilFoto = findViewById(R.id.btnAmbilFoto);
        edtNamaProduk = findViewById(R.id.edtNamaProduk);
        edtHarga = findViewById(R.id.edtHarga);
        edtStok = findViewById(R.id.edtStok);
        actKategoriRuangan = findViewById(R.id.actKategoriRuangan);
        btnSimpan = findViewById(R.id.btnSimpan);
        btnBatal = findViewById(R.id.btnBatal);
        
        btnBatal.setOnClickListener(v -> finish());

        // Set pilihan dropdown kategori ruangan lab (disamakan persis dengan daftar lab di beranda)
        java.util.ArrayList<String> labList = MainActivity.getLabList(this);
        String[] pilihanLab = labList.toArray(new String[0]);
        ArrayAdapter<String> adapterLab = new ArrayAdapter<>(this, android.R.layout.simple_dropdown_item_1line, pilihanLab);
        actKategoriRuangan.setAdapter(adapterLab);
        actKategoriRuangan.setInputType(android.text.InputType.TYPE_NULL);
        actKategoriRuangan.setOnItemClickListener((parent, view, position, id) -> {
            selectedLab = adapterLab.getItem(position);
            actKategoriRuangan.setText(selectedLab, false);
            Log.d("LabSelection", "User memilih lab: " + selectedLab);
        });

        galleryLauncher = registerForActivityResult(
                new ActivityResultContracts.GetContent(),
                uri -> {
                    if (uri != null) {
                        selectedImageUri = uri;
                        imgPreview.setImageURI(selectedImageUri);
                        try {
                            compressedImageBytes = getBytesFromUri(selectedImageUri);
                            String nama = edtNamaProduk.getText().toString().trim();
                            if (!nama.isEmpty()) {
                                saveImageToInternalCache(selectedImageUri, nama);
                            }
                            if (!id.isEmpty()) {
                                saveImageToInternalCache(selectedImageUri, id);
                            }
                        } catch (Exception e) {
                            e.printStackTrace();
                        }
                    }
                }
        );

        cameraLauncher = registerForActivityResult(
                new ActivityResultContracts.TakePicture(),
                success -> {
                    if (success && cameraImageUri != null) {
                        selectedImageUri = cameraImageUri;
                        imgPreview.setImageURI(selectedImageUri);
                        try {
                            compressedImageBytes = getBytesFromUri(selectedImageUri);
                            String nama = edtNamaProduk.getText().toString().trim();
                            if (!nama.isEmpty()) {
                                saveImageToInternalCache(selectedImageUri, nama);
                            }
                            if (!id.isEmpty()) {
                                saveImageToInternalCache(selectedImageUri, id);
                            }
                        } catch (Exception e) {
                            e.printStackTrace();
                        }
                        Toast.makeText(this, "Foto berhasil diambil", Toast.LENGTH_SHORT).show();
                    } else {
                        Toast.makeText(this, "Pengambilan foto dibatalkan", Toast.LENGTH_SHORT).show();
                    }
                }
        );

        if (getIntent().hasExtra("id")) {
            isEdit = true;
            id = getIntent().getStringExtra("id");
            edtNamaProduk.setText(getIntent().getStringExtra("nama_produk"));
            edtHarga.setText(getIntent().getStringExtra("harga"));
            edtStok.setText(getIntent().getStringExtra("stok"));

            String kategori = getIntent().getStringExtra("kategori_ruangan");
            if (kategori != null && !kategori.trim().isEmpty()) {
                selectedLab = kategori;
                actKategoriRuangan.setText(selectedLab, false);
            } else {
                selectedLab = "Lab Programming";
                actKategoriRuangan.setText(selectedLab, false);
            }

            btnSimpan.setText("Update");
            String gambarUrl = getIntent().getStringExtra("gambar_url");
            if (gambarUrl != null && !gambarUrl.isEmpty()) {
                if (!gambarUrl.startsWith("http")) {
                    gambarUrl = Config.BASE_URL + gambarUrl;
                }
                Glide.with(this).load(gambarUrl).into(imgPreview);
            }
        } else {
            String kategori = getIntent().getStringExtra("kategori_ruangan");
            if (kategori != null && !kategori.trim().isEmpty()) {
                selectedLab = kategori;
                actKategoriRuangan.setText(selectedLab, false);
            } else {
                selectedLab = "Lab Programming";
                actKategoriRuangan.setText(selectedLab, false);
            }
        }

        btnPilihGambar.setOnClickListener(v -> pilihGambar());
        btnAmbilFoto.setOnClickListener(v -> ambilFoto());
        btnSimpan.setOnClickListener(v -> {
            if (validasiInput()) {
                uploadProduk();
            }
        });
    }

    private void pilihGambar() {
        try {
            Intent intent = new Intent(Intent.ACTION_PICK);
            intent.setDataAndType(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, "image/*");
            startActivityForResult(intent, PICK_IMAGE_REQUEST);
        } catch (Exception e) {
            galleryLauncher.launch("image/*");
        }
    }

    private void ambilFoto() {
        try {
            // Gunakan external cache dir agar kamera punya akses untuk menulis file
            File file = File.createTempFile("produk_", ".jpg", getExternalCacheDir());
            cameraImageUri = FileProvider.getUriForFile(this, getPackageName() + ".provider", file);
            cameraLauncher.launch(cameraImageUri);
        } catch (Exception e) {
            Toast.makeText(this, "Kamera gagal dibuka: " + e.getMessage(), Toast.LENGTH_LONG).show();
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, @Nullable Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == PICK_IMAGE_REQUEST && resultCode == RESULT_OK && data != null) {
            selectedImageUri = data.getData();
            imgPreview.setImageURI(selectedImageUri);
            try {
                compressedImageBytes = getBytesFromUri(selectedImageUri);
                String nama = edtNamaProduk.getText().toString().trim();
                if (!nama.isEmpty()) {
                    saveImageToInternalCache(selectedImageUri, nama);
                }
                if (!id.isEmpty()) {
                    saveImageToInternalCache(selectedImageUri, id);
                }
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
    }

    private boolean validasiInput() {
        if (!isEdit && selectedImageUri == null) {
            Toast.makeText(this, "Pilih atau ambil foto alat terlebih dahulu", Toast.LENGTH_SHORT).show();
            return false;
        }
        if (!isEdit && selectedImageUri != null && (compressedImageBytes == null || compressedImageBytes.length == 0)) {
            try {
                compressedImageBytes = getBytesFromUri(selectedImageUri);
            } catch (Exception e) {
                e.printStackTrace();
                Toast.makeText(this, "Gagal membaca file gambar: " + e.getMessage(), Toast.LENGTH_LONG).show();
                return false;
            }
        }
        if (edtNamaProduk.getText().toString().trim().isEmpty()) {
            edtNamaProduk.setError("Nama alat laboratorium wajib diisi");
            edtNamaProduk.requestFocus();
            return false;
        }
        if (edtHarga.getText().toString().trim().isEmpty()) {
            edtHarga.setError("Tahun pembelian wajib diisi");
            edtHarga.requestFocus();
            return false;
        }
        String stokStr = edtStok.getText().toString().trim();
        if (stokStr.isEmpty()) {
            edtStok.setError("Jumlah unit wajib diisi");
            edtStok.requestFocus();
            return false;
        }
        try {
            int stokVal = Integer.parseInt(stokStr);
            if (stokVal <= 0) {
                edtStok.setError("Jumlah unit harus lebih dari 0 (tidak boleh 0)");
                edtStok.requestFocus();
                return false;
            }
        } catch (NumberFormatException e) {
            edtStok.setError("Jumlah unit harus berupa angka yang valid");
            edtStok.requestFocus();
            return false;
        }
        return true;
    }

    private void saveImageToInternalCache(Uri sourceUri, String identifier) {
        if (sourceUri == null || identifier == null || identifier.isEmpty()) return;
        try {
            File cacheFile = new File(getCacheDir(), "prod_img_" + identifier.replaceAll("[^a-zA-Z0-9]", "_") + ".jpg");
            try (InputStream in = getContentResolver().openInputStream(sourceUri)) {
                if (in == null) return;
                try (java.io.OutputStream out = new java.io.FileOutputStream(cacheFile)) {
                    byte[] buffer = new byte[4096];
                    int read;
                    while ((read = in.read(buffer)) != -1) {
                        out.write(buffer, 0, read);
                    }
                }
            }
            Uri persistentUri = Uri.fromFile(cacheFile);
            SharedPreferences prefs = getSharedPreferences("ImageCache", MODE_PRIVATE);
            prefs.edit().putString("uri_" + identifier, persistentUri.toString()).apply();
            Log.d("ImageCache", "Saved persistent cache for " + identifier + ": " + persistentUri);
        } catch (Exception e) {
            e.printStackTrace();
            Log.e("ImageCache", "Failed to save persistent image cache", e);
        }
    }

    private void uploadProduk() {
        String url = isEdit ? URL_UPDATE : URL_TAMBAH;
        
        VolleyMultipartRequest request = new VolleyMultipartRequest(
                Request.Method.POST,
                url,
                response -> {
                    String resString = new String(response.data);
                    Log.d("ServerResponse", resString);
                    Toast.makeText(this, "Server: " + resString, Toast.LENGTH_LONG).show();
                    if (resString.toLowerCase().contains("error") || resString.toLowerCase().contains("gagal")) {
                        Log.e("ServerUpdateError", resString);
                    } else {
                        String nama = edtNamaProduk.getText().toString().trim();
                        if (selectedImageUri != null) {
                            saveImageToInternalCache(selectedImageUri, nama);
                            if (!id.isEmpty()) {
                                saveImageToInternalCache(selectedImageUri, id);
                            }
                        }
                        finish();
                    }
                },
                error -> {
                    error.printStackTrace();
                    String message;
                    if (error instanceof TimeoutError) {
                        message = "Koneksi Timeout. Pastikan Apache & MySQL di XAMPP sudah di-START!";
                    } else if (error instanceof NoConnectionError) {
                        message = "Gagal terhubung ke " + Config.getBaseUrl() + ". Cek Apache XAMPP & Wi-Fi.";
                    } else if (error.networkResponse != null) {
                        message = "Server error (Code: " + error.networkResponse.statusCode + ").";
                    } else {
                        message = "Gagal: " + (error.getMessage() != null ? error.getMessage() : "Cek koneksi XAMPP (" + Config.getBaseUrl() + ")");
                    }
                    Toast.makeText(this, message, Toast.LENGTH_LONG).show();
                }
        ) {
            @Override
            protected Map<String, String> getParams() {
                Map<String, String> params = new HashMap<>();
                if (isEdit) {
                    params.put("id", id);
                }
                String nama = edtNamaProduk.getText().toString().trim();
                String tahun = edtHarga.getText().toString().trim();
                String jumlah = edtStok.getText().toString().trim();
                
                if (selectedLab == null || selectedLab.trim().isEmpty()) {
                    selectedLab = "Lab Programming";
                }

                params.put("nama_alat", nama);
                params.put("tahun_beli", tahun);
                params.put("jumlah_unit", jumlah);
                params.put("kategori_ruangan", selectedLab);
                params.put("ruangan_lab", selectedLab);

                params.put("nama_produk", nama);
                params.put("harga", tahun);
                params.put("stok", jumlah);
                params.put("kategori", selectedLab);
                params.put("ruangan", selectedLab);

                if (compressedImageBytes != null && compressedImageBytes.length > 0) {
                    String base64Image = android.util.Base64.encodeToString(compressedImageBytes, android.util.Base64.NO_WRAP);
                    params.put("foto_alat", base64Image);
                    params.put("gambar", base64Image);
                }

                Log.d("UploadParams", "Nama: " + nama + ", Lab: " + selectedLab);
                return params;
            }

            @Override
            protected Map<String, DataPart> getByteData() {
                Map<String, DataPart> params = new HashMap<>();
                if (compressedImageBytes != null && compressedImageBytes.length > 0) {
                    String fileName = "alat_" + System.currentTimeMillis() + ".jpg";
                    // Kirim 1 key file gambar ("foto_alat") agar server tidak memproses file berulang kali
                    params.put("foto_alat", new DataPart(fileName, compressedImageBytes, "image/jpeg"));
                }
                return params;
            }
        };
        request.setShouldCache(false);
        request.setRetryPolicy(new DefaultRetryPolicy(
                30000,
                DefaultRetryPolicy.DEFAULT_MAX_RETRIES,
                DefaultRetryPolicy.DEFAULT_BACKOFF_MULT
        ));
        Volley.newRequestQueue(this).add(request);
    }

    @SuppressLint({"WrongThread", "NewApi"})
    private byte[] getBytesFromUri(Uri uri) throws Exception {
        try (InputStream inputStream = getContentResolver().openInputStream(uri)) {
            if (inputStream == null) {
                throw new IOException("File gambar tidak dapat dibuka: stream null");
            }
            
            android.graphics.BitmapFactory.Options options = new android.graphics.BitmapFactory.Options();
            options.inJustDecodeBounds = true;
            android.graphics.BitmapFactory.decodeStream(inputStream, null, options);
            inputStream.close();
            
            InputStream inputStream2 = getContentResolver().openInputStream(uri);
            if (inputStream2 == null) {
                throw new IOException("File gambar tidak dapat dibuka: stream null");
            }

            int scaleFactor = 1;
            int width = options.outWidth;
            int height = options.outHeight;
            int maxDimension = 600;

            if (width > maxDimension || height > maxDimension) {
                int halfWidth = width / 2;
                int halfHeight = height / 2;
                while ((halfWidth / scaleFactor) >= maxDimension && (halfHeight / scaleFactor) >= maxDimension) {
                    scaleFactor *= 2;
                }
            }

            options.inJustDecodeBounds = false;
            options.inSampleSize = scaleFactor;
            
            android.graphics.Bitmap bitmap = android.graphics.BitmapFactory.decodeStream(inputStream2, null, options);
            inputStream2.close();

            if (bitmap == null) {
                throw new IOException("Gagal mendecode gambar dari URI");
            }

            ByteArrayOutputStream output = new ByteArrayOutputStream();
            bitmap.compress(android.graphics.Bitmap.CompressFormat.JPEG, 60, output);
            byte[] result = output.toByteArray();
            if (result.length == 0) {
                 throw new IOException("Ukuran file gambar 0 bytes");
            }
            Log.d("ImageCompress", "Compressed image size: " + (result.length / 1024) + " KB");
            return result;
        }
    }
}
