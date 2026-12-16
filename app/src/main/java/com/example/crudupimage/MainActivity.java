package com.example.crudupimage;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.android.volley.toolbox.JsonObjectRequest;
import com.android.volley.toolbox.Volley;
import org.json.JSONArray;
import org.json.JSONObject;
import java.util.ArrayList;
import com.google.android.material.chip.Chip;
import com.google.android.material.floatingactionbutton.ExtendedFloatingActionButton;

public class MainActivity extends AppCompatActivity {
    RecyclerView recyclerProduk;
    ExtendedFloatingActionButton btnTambah;
    EditText edtSearch;
    Button btnLogout;
    TextView txtStatusSummary;

    // Lab Chips
    Chip chipSemuaLab, chipLabProg, chipLabKom, chipLabAI, chipLabSains, chipLabG4D;

    ArrayList<Produk> produkList;
    ProdukAdapter adapter;
    private String URL_TAMPIL = Config.BASE_URL + "tampil_produk.php";

    private String currentLabFilter = "semua";   // semua, lab programming, lab komputer, lab ai, lab sains data, lab ruangan g4d

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);
        recyclerProduk = findViewById(R.id.recyclerProduk);
        btnTambah = findViewById(R.id.btnTambah);
        edtSearch = findViewById(R.id.edtSearch);
        btnLogout = findViewById(R.id.btnLogout);
        txtStatusSummary = findViewById(R.id.txtStatusSummary);

        // Lab Chips
        chipSemuaLab = findViewById(R.id.chipSemuaLab);
        chipLabProg = findViewById(R.id.chipLabProg);
        chipLabKom = findViewById(R.id.chipLabKom);
        chipLabAI = findViewById(R.id.chipLabAI);
        chipLabSains = findViewById(R.id.chipLabSains);
        chipLabG4D = findViewById(R.id.chipLabG4D);

        recyclerProduk.setLayoutManager(new LinearLayoutManager(this));
        produkList = new ArrayList<>();
        
        btnLogout.setOnClickListener(v -> {
            SharedPreferences prefs = getSharedPreferences("UserPrefs", MODE_PRIVATE);
            prefs.edit().clear().apply();
            startActivity(new Intent(MainActivity.this, LoginActivity.class));
            finish();
        });

        btnTambah.setOnClickListener(v -> {
            Intent intent = new Intent(MainActivity.this, AddEditActivity.class);
            startActivity(intent);
        });

        edtSearch.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {}

            @Override
            public void afterTextChanged(Editable s) {
                applyFilter();
            }
        });

        setupChipListeners();
    }

    private void setupChipListeners() {
        // Lab Filter Group
        Chip[] labChips = {chipSemuaLab, chipLabProg, chipLabKom, chipLabAI, chipLabSains, chipLabG4D};
        String[] labValues = {"semua", "lab programming", "lab komputer", "lab ai", "lab sains data", "lab ruangan g4d"};

        for (int i = 0; i < labChips.length; i++) {
            final int index = i;
            labChips[i].setOnClickListener(v -> {
                for (Chip chip : labChips) {
                    chip.setChecked(false);
                }
                labChips[index].setChecked(true);
                currentLabFilter = labValues[index];
                applyFilter();
            });
        }
    }

    private void applyFilter() {
        String query = edtSearch.getText().toString().toLowerCase().trim();
        ArrayList<Produk> filteredList = new ArrayList<>();

        for (Produk item : produkList) {
            String nama = item.getNamaAlat().toLowerCase();
            String tahun = item.getTahunBeli().toLowerCase();
            String ruangan = item.getKategoriRuangan().toLowerCase();

            // Check if item matches current lab filter
            boolean matchLab = currentLabFilter.equals("semua") || ruangan.contains(currentLabFilter);

            // Search query check
            boolean matchQuery = query.isEmpty() ||
                    nama.contains(query) ||
                    tahun.contains(query) ||
                    ruangan.contains(query);

            boolean shouldShow = matchLab && matchQuery;

            if (shouldShow) {
                filteredList.add(item);
            }
        }

        if (adapter != null) {
            adapter.setFilter(filteredList);
        }

        String labLabel = currentLabFilter.equals("semua") ? "Semua Lab" : currentLabFilter.toUpperCase();
        String summaryText;
        if (filteredList.isEmpty() && !query.isEmpty()) {
            summaryText = String.format("Lab: %s | Alat '%s' Tidak Tersedia", labLabel, edtSearch.getText().toString());
        } else {
            summaryText = String.format("Lab: %s | Menampilkan %d alat", labLabel, filteredList.size());
        }

        if (txtStatusSummary != null) {
            txtStatusSummary.setText(summaryText);
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        tampilProduk();
    }

    public void tampilProduk() {
        produkList.clear();
        JsonObjectRequest request = new JsonObjectRequest(
                URL_TAMPIL,
                null,
                response -> {
                    try {
                        JSONArray array = response.getJSONArray("produk");
                        for (int i = 0; i < array.length(); i++) {
                            JSONObject obj = array.getJSONObject(i);

                            String namaAlat = obj.optString("nama_alat", obj.optString("nama_produk", ""));
                            String tahunBeli = obj.optString("tahun_beli", obj.optString("harga", ""));
                            String jumlahUnit = obj.optString("jumlah_unit", obj.optString("stok", ""));

                            String kategoriRuangan = obj.optString("kategori_ruangan",
                                    obj.optString("ruangan_lab",
                                            obj.optString("kategori",
                                                    obj.optString("ruangan", "Lab Programming"))));
                            if (kategoriRuangan.trim().isEmpty()) {
                                kategoriRuangan = "Lab Programming";
                            }

                            String gambarUrl = obj.optString("foto_alat", "");
                            if (gambarUrl.isEmpty()) {
                                gambarUrl = obj.optString("gambar_url", "");
                            }
                            if (gambarUrl.isEmpty()) {
                                gambarUrl = obj.optString("gambar", "");
                            }
                            if (gambarUrl.isEmpty()) {
                                gambarUrl = obj.optString("image", "");
                            }
                            if (gambarUrl.isEmpty()) {
                                gambarUrl = obj.optString("foto", "");
                            }
                            Produk produk = new Produk(
                                    obj.optString("id", String.valueOf(i + 1)),
                                    namaAlat,
                                    tahunBeli,
                                    jumlahUnit,
                                    gambarUrl,
                                    kategoriRuangan
                            );
                            produkList.add(produk);
                        }
                        adapter = new ProdukAdapter(
                                MainActivity.this,
                                produkList
                        );
                        recyclerProduk.setAdapter(adapter);
                        applyFilter();
                    } catch (Exception e) {
                        Toast.makeText(this,
                                "Parsing error: " + e.getMessage(),
                                Toast.LENGTH_SHORT).show();
                    }
                },
                error -> {
                    error.printStackTrace();
                    String errMessage;
                    if (error instanceof com.android.volley.TimeoutError) {
                        errMessage = "Koneksi Timeout. Pastikan Apache & MySQL di XAMPP sudah di-START!";
                    } else if (error instanceof com.android.volley.NoConnectionError) {
                        errMessage = "Tidak dapat terhubung ke XAMPP (10.0.2.2). Cek Apache.";
                    } else if (error.networkResponse != null) {
                        errMessage = "Server Error HTTP " + error.networkResponse.statusCode;
                    } else {
                        errMessage = "Gagal mengambil data dari server XAMPP.";
                    }
                    Toast.makeText(this, errMessage, Toast.LENGTH_LONG).show();
                }
        );
        request.setShouldCache(false);
        request.setRetryPolicy(new com.android.volley.DefaultRetryPolicy(
                20000,
                1,
                com.android.volley.DefaultRetryPolicy.DEFAULT_BACKOFF_MULT
        ));
        Volley.newRequestQueue(this).add(request);
    }
}
