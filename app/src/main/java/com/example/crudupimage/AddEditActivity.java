package com.example.crudupimage;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.provider.MediaStore;
import android.util.Log;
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
    Button btnSimpan, btnPilihGambar, btnAmbilFoto, btnBatal;
    ImageView imgPreview;
    Uri selectedImageUri;
    Uri cameraImageUri;
    ActivityResultLauncher<Uri> cameraLauncher;
    String id = "";
    boolean isEdit = false;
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
        btnSimpan = findViewById(R.id.btnSimpan);
        btnBatal = findViewById(R.id.btnBatal);
        
        btnBatal.setOnClickListener(v -> finish());

        cameraLauncher = registerForActivityResult(
                new ActivityResultContracts.TakePicture(),
                success -> {
                    if (success && cameraImageUri != null) {
                        selectedImageUri = cameraImageUri;
                        imgPreview.setImageURI(selectedImageUri);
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
            btnSimpan.setText("Update");
            String gambarUrl = getIntent().getStringExtra("gambar_url");
            if (gambarUrl != null && !gambarUrl.isEmpty()) {
                if (!gambarUrl.startsWith("http")) {
                    gambarUrl = Config.BASE_URL + gambarUrl;
                }
                Glide.with(this).load(gambarUrl).into(imgPreview);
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
        Intent intent = new Intent(Intent.ACTION_PICK, MediaStore.Images.Media.EXTERNAL_CONTENT_URI);
        startActivityForResult(intent, PICK_IMAGE_REQUEST);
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
        }
    }

    private boolean validasiInput() {
        if (!isEdit && selectedImageUri == null) {
            Toast.makeText(this, "Pilih atau ambil foto produk terlebih dahulu", Toast.LENGTH_SHORT).show();
            return false;
        }
        if (edtNamaProduk.getText().toString().trim().isEmpty()) {
            edtNamaProduk.setError("Nama produk wajib diisi");
            edtNamaProduk.requestFocus();
            return false;
        }
        if (edtHarga.getText().toString().trim().isEmpty()) {
            edtHarga.setError("Harga wajib diisi");
            edtHarga.requestFocus();
            return false;
        }
        if (edtStok.getText().toString().trim().isEmpty()) {
            edtStok.setError("Stok wajib diisi");
            edtStok.requestFocus();
            return false;
        }
        return true;
    }

    private void uploadProduk() {
        String url = isEdit ? URL_UPDATE : URL_TAMBAH;
        VolleyMultipartRequest request = new VolleyMultipartRequest(Request.Method.POST, url,
                response -> {
                    try {
                        String responseString = new String(response.data);
                        Log.d("ServerResponse", responseString);
                        // Tampilkan selalu pesan asli dari server untuk memudahkan debug
                        Toast.makeText(this, "Respon Server: " + responseString, Toast.LENGTH_LONG).show();
                        
                        if (responseString.toLowerCase().contains("error") || responseString.toLowerCase().contains("gagal")) {
                            // Gagal tapi ditangkap
                        } else {
                            // Berhasil disimpan
                            finish();
                        }
                    } catch (Exception e) {
                        Toast.makeText(this, "Data berhasil disimpan", Toast.LENGTH_SHORT).show();
                        finish();
                    }
                },
                error -> {
                    error.printStackTrace();
                    String message;
                    if (error instanceof NoConnectionError) {
                        message = "Tidak ada koneksi ke server. Periksa IP di Config.java & XAMPP.";
                    } else if (error instanceof TimeoutError) {
                        message = "Koneksi timeout (Waktu habis).";
                    } else if (error.networkResponse != null) {
                        message = "Server error (Code: " + error.networkResponse.statusCode + ").";
                    } else {
                        message = "Gagal: " + (error.getMessage() != null ? error.getMessage() : "Unknown error");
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
                params.put("nama_produk", edtNamaProduk.getText().toString().trim());
                params.put("harga", edtHarga.getText().toString().trim());
                params.put("stok", edtStok.getText().toString().trim());
                return params;
            }
            @Override
            protected Map<String, DataPart> getByteData() {
                Map<String, DataPart> params = new HashMap<>();
                try {
                    if (selectedImageUri != null) {
                        byte[] imageData = getBytesFromUri(selectedImageUri);
                        if (imageData.length > 0) {
                            // Kirim ke beberapa variasi key PHP agar kompatibel dengan backend apapun
                            params.put("gambar_produk", new DataPart("produk.jpg", imageData, "image/jpeg"));
                            params.put("image", new DataPart("produk.jpg", imageData, "image/jpeg"));
                            params.put("foto", new DataPart("produk.jpg", imageData, "image/jpeg"));
                            params.put("gambar", new DataPart("produk.jpg", imageData, "image/jpeg"));
                        }
                    }
                } catch (Exception e) {
                    e.printStackTrace();
                    runOnUiThread(() -> Toast.makeText(AddEditActivity.this, "Gagal memproses gambar: " + e.getMessage(), Toast.LENGTH_LONG).show());
                }
                return params;
            }
        };
        request.setRetryPolicy(new DefaultRetryPolicy(
                30000,
                DefaultRetryPolicy.DEFAULT_MAX_RETRIES,
                DefaultRetryPolicy.DEFAULT_BACKOFF_MULT
        ));
        Volley.newRequestQueue(this).add(request);
    }

    private byte[] getBytesFromUri(Uri uri) throws Exception {
        // Jika uri berasal dari file hasil jepretan kamera (skema 'file')
        // atau melalui FileProvider (skema 'content' tapi tidak memiliki Stream yang valid jika di-cache tertentu)
        // Kita membacanya secara standar dengan openInputStream
        try (InputStream inputStream = getContentResolver().openInputStream(uri);
             ByteArrayOutputStream output = new ByteArrayOutputStream()) {
            if (inputStream == null) {
                throw new IOException("File gambar tidak dapat dibuka: stream null");
            }
            byte[] buffer = new byte[4096];
            int length;
            while ((length = inputStream.read(buffer)) != -1) {
                output.write(buffer, 0, length);
            }
            
            byte[] result = output.toByteArray();
            if (result.length == 0) {
                 throw new IOException("Ukuran file gambar 0 bytes");
            }
            return result;
        }
    }
}
