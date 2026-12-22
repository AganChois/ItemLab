package com.example.crudupimage;

import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.android.volley.toolbox.JsonObjectRequest;
import com.android.volley.toolbox.Volley;
import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.google.android.material.chip.Chip;
import com.google.android.material.floatingactionbutton.ExtendedFloatingActionButton;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.Collections;

public class MainActivity extends AppCompatActivity {
    RecyclerView recyclerProduk;
    ExtendedFloatingActionButton btnTambah;
    EditText edtSearch;
    View btnLogout;
    TextView txtStatusSummary;

    ArrayList<Produk> produkList;
    ProdukAdapter adapter;
    private String URL_TAMPIL = Config.BASE_URL + "tampil_produk.php";

    private String currentLabFilter = "semua";   // semua, lab programming, lab komputer, lab ai, lab sains data, lab ruangan g4d
    private String currentStatusFilter = "semua"; // semua, tersedia
    private String currentSortOrder = "nama";     // nama, tahun, stok

    public static ArrayList<String> getLabList(Context context) {
        SharedPreferences prefs = context.getSharedPreferences("LabPrefs", MODE_PRIVATE);
        String savedLabs = prefs.getString("custom_labs", "");
        ArrayList<String> labs = new ArrayList<>();
        
        if (savedLabs.isEmpty()) {
            labs.add("Lab Programming");
            labs.add("Lab Komputer");
            labs.add("Lab AI");
            labs.add("Lab Sains Data");
            labs.add("Lab Ruangan G4D");
            StringBuilder sb = new StringBuilder();
            for (String l : labs) {
                if (sb.length() > 0) sb.append("___");
                sb.append(l);
            }
            prefs.edit().putString("custom_labs", sb.toString()).apply();
        } else {
            String[] custom = savedLabs.split("___");
            for (String c : custom) {
                if (!c.trim().isEmpty() && !labs.contains(c.trim())) {
                    labs.add(c.trim());
                }
            }
        }
        return labs;
    }

    public static void addCustomLab(Context context, String newLab) {
        SharedPreferences prefs = context.getSharedPreferences("LabPrefs", MODE_PRIVATE);
        String savedLabs = prefs.getString("custom_labs", "");
        if (savedLabs.isEmpty()) {
            savedLabs = newLab;
        } else {
            savedLabs += "___" + newLab;
        }
        prefs.edit().putString("custom_labs", savedLabs).apply();
    }

    public static void removeCustomLab(Context context, String labToRemove) {
        SharedPreferences prefs = context.getSharedPreferences("LabPrefs", MODE_PRIVATE);
        String savedLabs = prefs.getString("custom_labs", "");
        if (!savedLabs.isEmpty()) {
            String[] custom = savedLabs.split("___");
            StringBuilder sb = new StringBuilder();
            for (String c : custom) {
                if (!c.trim().equalsIgnoreCase(labToRemove.trim()) && !c.trim().isEmpty()) {
                    if (sb.length() > 0) sb.append("___");
                    sb.append(c.trim());
                }
            }
            prefs.edit().putString("custom_labs", sb.toString()).apply();
        }
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        recyclerProduk = findViewById(R.id.recyclerProduk);
        btnTambah = findViewById(R.id.btnTambah);
        edtSearch = findViewById(R.id.edtSearch);
        btnLogout = findViewById(R.id.btnLogout);
        txtStatusSummary = findViewById(R.id.txtStatusSummary);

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
            intent.putExtra("kategori_ruangan", getCurrentLabDisplayName());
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

        buildLabChips();
    }

    private void buildLabChips() {
        LinearLayout container = findViewById(R.id.labChipContainer);
        if (container == null) return;
        container.removeAllViews();

        ArrayList<String> allLabs = getLabList(this);
        ArrayList<Chip> chipList = new ArrayList<>();

        // 1. Chip "Semua Lab"
        Chip chipSemua = new Chip(this);
        chipSemua.setText("Semua Lab");
        chipSemua.setCheckable(true);
        chipSemua.setChecked(currentLabFilter.equals("semua"));
        chipSemua.setChipCornerRadius(16f);
        chipSemua.setChipStrokeWidth(0f);
        if (currentLabFilter.equals("semua")) {
            chipSemua.setChipBackgroundColor(android.content.res.ColorStateList.valueOf(android.graphics.Color.parseColor("#0969DA")));
            chipSemua.setTextColor(android.graphics.Color.parseColor("#FFFFFF"));
        } else {
            chipSemua.setChipBackgroundColor(android.content.res.ColorStateList.valueOf(android.graphics.Color.parseColor("#FFFFFF")));
            chipSemua.setTextColor(android.graphics.Color.parseColor("#64748B"));
        }
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
        );
        params.setMarginEnd(8);
        chipSemua.setLayoutParams(params);

        chipSemua.setOnClickListener(v -> {
            currentLabFilter = "semua";
            for (Chip c : chipList) {
                c.setChecked(false);
                c.setChipBackgroundColor(android.content.res.ColorStateList.valueOf(android.graphics.Color.parseColor("#FFFFFF")));
                c.setTextColor(android.graphics.Color.parseColor("#64748B"));
            }
            chipSemua.setChecked(true);
            chipSemua.setChipBackgroundColor(android.content.res.ColorStateList.valueOf(android.graphics.Color.parseColor("#0969DA")));
            chipSemua.setTextColor(android.graphics.Color.parseColor("#FFFFFF"));
            applyFilter();
        });
        container.addView(chipSemua);
        chipList.add(chipSemua);

        // 2. Chip for each Lab
        for (String labName : allLabs) {
            Chip chip = new Chip(this);
            chip.setText(labName);
            chip.setCheckable(true);
            String labValue = labName.toLowerCase();
            boolean isSelected = currentLabFilter.equals(labValue);
            chip.setChecked(isSelected);
            chip.setChipCornerRadius(16f);
            chip.setChipStrokeWidth(0f);
            if (isSelected) {
                chip.setChipBackgroundColor(android.content.res.ColorStateList.valueOf(android.graphics.Color.parseColor("#0969DA")));
                chip.setTextColor(android.graphics.Color.parseColor("#FFFFFF"));
            } else {
                chip.setChipBackgroundColor(android.content.res.ColorStateList.valueOf(android.graphics.Color.parseColor("#FFFFFF")));
                chip.setTextColor(android.graphics.Color.parseColor("#64748B"));
            }
            chip.setLayoutParams(params);

            chip.setOnClickListener(v -> {
                currentLabFilter = labValue;
                for (Chip c : chipList) {
                    c.setChecked(false);
                    c.setChipBackgroundColor(android.content.res.ColorStateList.valueOf(android.graphics.Color.parseColor("#FFFFFF")));
                    c.setTextColor(android.graphics.Color.parseColor("#64748B"));
                }
                chip.setChecked(true);
                chip.setChipBackgroundColor(android.content.res.ColorStateList.valueOf(android.graphics.Color.parseColor("#0969DA")));
                chip.setTextColor(android.graphics.Color.parseColor("#FFFFFF"));
                applyFilter();
            });

            container.addView(chip);
            chipList.add(chip);
        }

        // 3. Chip "+ Tambah Lab"
        Chip chipAdd = new Chip(this);
        chipAdd.setText("+ Tambah Lab");
        chipAdd.setChipCornerRadius(16f);
        chipAdd.setChipBackgroundColor(android.content.res.ColorStateList.valueOf(android.graphics.Color.parseColor("#E8F2FF")));
        chipAdd.setTextColor(android.content.res.ColorStateList.valueOf(android.graphics.Color.parseColor("#0969DA")));
        chipAdd.setLayoutParams(params);
        chipAdd.setOnClickListener(v -> showAddLabDialog());
        container.addView(chipAdd);
    }

    private void showAddLabDialog() {
        android.widget.EditText edt = new android.widget.EditText(this);
        edt.setHint("Nama Lab Baru (Cth: Lab Robotik)");
        edt.setPadding(40, 30, 40, 30);
        
        new android.app.AlertDialog.Builder(this)
                .setTitle("Tambah Kategori Lab Baru")
                .setView(edt)
                .setPositiveButton("Simpan", (dialog, which) -> {
                    String name = edt.getText().toString().trim();
                    if (!name.isEmpty()) {
                        addCustomLab(this, name);
                        currentLabFilter = name.toLowerCase();
                        buildLabChips();
                        applyFilter();
                        Toast.makeText(this, "Lab '" + name + "' berhasil ditambahkan", Toast.LENGTH_SHORT).show();
                    } else {
                        Toast.makeText(this, "Nama lab tidak boleh kosong", Toast.LENGTH_SHORT).show();
                    }
                })
                .setNegativeButton("Batal", null)
                .show();
    }

    private void applyFilter() {
        String query = edtSearch.getText().toString().toLowerCase().trim();
        ArrayList<Produk> filteredList = new ArrayList<>();

        for (Produk item : produkList) {
            String nama = item.getNamaAlat().toLowerCase();
            String tahun = item.getTahunBeli().toLowerCase();
            String ruangan = item.getKategoriRuangan().toLowerCase();

            boolean matchLab = currentLabFilter.equals("semua") || ruangan.contains(currentLabFilter);

            // Search query check
            boolean matchQuery = query.isEmpty() ||
                    nama.contains(query) ||
                    tahun.contains(query) ||
                    ruangan.contains(query);

            // Status filter check
            boolean matchStatus = true;
            try {
                int stokCount = Integer.parseInt(item.getJumlahUnit());
                if (currentStatusFilter.equals("tersedia")) {
                    matchStatus = stokCount > 0;
                }
            } catch (Exception ignored) {}

            boolean shouldShow = matchLab && matchQuery && matchStatus;

            if (shouldShow) {
                filteredList.add(item);
            }
        }

        // Jika melakukan pencarian dan barang tidak ditemukan di database, 
        // tampilkan secara otomatis sebagai "Tidak Tersedia" tanpa harus input stok 0 di DB.
        if (filteredList.isEmpty() && !query.isEmpty()) {
            Produk notFoundItem = new Produk(
                    "not_found",
                    edtSearch.getText().toString().trim(),
                    "-",
                    "0",
                    "",
                    getCurrentLabDisplayName()
            );
            filteredList.add(notFoundItem);
        }

        // Sorting
        if (currentSortOrder.equals("tahun")) {
            Collections.sort(filteredList, (p1, p2) -> p2.getTahunBeli().compareTo(p1.getTahunBeli()));
        } else if (currentSortOrder.equals("stok")) {
            Collections.sort(filteredList, (p1, p2) -> {
                int s1 = 0, s2 = 0;
                try { s1 = Integer.parseInt(p1.getJumlahUnit()); } catch (Exception ignored) {}
                try { s2 = Integer.parseInt(p2.getJumlahUnit()); } catch (Exception ignored) {}
                return Integer.compare(s2, s1);
            });
        } else {
            Collections.sort(filteredList, (p1, p2) -> p1.getNamaAlat().compareToIgnoreCase(p2.getNamaAlat()));
        }

        if (adapter != null) {
            adapter.setFilter(filteredList);
        }

        String summaryText;
        if (filteredList.isEmpty() && !query.isEmpty()) {
            summaryText = String.format("Alat '%s' Tidak Ditemukan", edtSearch.getText().toString());
        } else {
            summaryText = String.format("Menampilkan %d alat inventaris", filteredList.size());
        }

        if (txtStatusSummary != null) {
            txtStatusSummary.setText(summaryText);
        }

        View emptyStateContainer = findViewById(R.id.emptyStateContainer);
        if (filteredList.isEmpty()) {
            if (emptyStateContainer != null) {
                emptyStateContainer.setVisibility(android.view.View.VISIBLE);
            }
            if (recyclerProduk != null) {
                recyclerProduk.setVisibility(android.view.View.GONE);
            }
        } else {
            if (emptyStateContainer != null) {
                emptyStateContainer.setVisibility(android.view.View.GONE);
            }
            if (recyclerProduk != null) {
                recyclerProduk.setVisibility(android.view.View.VISIBLE);
            }
        }
    }

    private String getCurrentLabDisplayName() {
        if (currentLabFilter.equals("semua")) {
            return "Semua Lab";
        }
        String[] words = currentLabFilter.split(" ");
        StringBuilder sb = new StringBuilder();
        for (String w : words) {
            if (!w.isEmpty()) {
                if (sb.length() > 0) sb.append(" ");
                if (w.equalsIgnoreCase("g4d") || w.equalsIgnoreCase("ai")) {
                    sb.append(w.toUpperCase());
                } else {
                    sb.append(Character.toUpperCase(w.charAt(0))).append(w.substring(1));
                }
            }
        }
        return sb.toString();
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
                        errMessage = "Gagal terhubung ke XAMPP (" + Config.getBaseUrl() + "). Cek Wi-Fi & XAMPP.";
                    } else if (error.networkResponse != null) {
                        errMessage = "Server Error HTTP " + error.networkResponse.statusCode;
                    } else {
                        errMessage = "Gagal mengambil data dari server XAMPP (" + Config.getBaseUrl() + ").";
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
