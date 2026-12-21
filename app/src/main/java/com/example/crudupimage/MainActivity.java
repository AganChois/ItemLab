package com.example.crudupimage;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.EditText;
import android.widget.ImageView;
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
    ImageView imgFilterTuneIcon;

    // Lab Chips
    Chip chipSemuaLab, chipLabProg, chipLabKom, chipLabAI, chipLabSains, chipLabG4D;

    ArrayList<Produk> produkList;
    ProdukAdapter adapter;
    private String URL_TAMPIL = Config.BASE_URL + "tampil_produk.php";

    private String currentLabFilter = "semua";   // semua, lab programming, lab komputer, lab ai, lab sains data, lab ruangan g4d
    private String currentStatusFilter = "semua"; // semua, tersedia, tidak_tersedia
    private String currentSortOrder = "nama";     // nama, tahun, stok

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        recyclerProduk = findViewById(R.id.recyclerProduk);
        btnTambah = findViewById(R.id.btnTambah);
        edtSearch = findViewById(R.id.edtSearch);
        btnLogout = findViewById(R.id.btnLogout);
        txtStatusSummary = findViewById(R.id.txtStatusSummary);
        imgFilterTuneIcon = findViewById(R.id.imgFilterTuneIcon);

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
            intent.putExtra("kategori_ruangan", getCurrentLabDisplayName());
            startActivity(intent);
        });

        if (imgFilterTuneIcon != null) {
            imgFilterTuneIcon.setOnClickListener(v -> showFilterBottomSheet());
        }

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
        Chip[] labChips = {chipSemuaLab, chipLabProg, chipLabKom, chipLabAI, chipLabSains, chipLabG4D};
        String[] labValues = {"semua", "lab programming", "lab komputer", "lab ai", "lab sains data", "lab ruangan g4d"};

        for (int i = 0; i < labChips.length; i++) {
            final int index = i;
            labChips[i].setOnClickListener(v -> {
                for (Chip chip : labChips) {
                    chip.setChecked(false);
                    chip.setChipBackgroundColor(android.content.res.ColorStateList.valueOf(android.graphics.Color.parseColor("#FFFFFF")));
                    chip.setTextColor(android.graphics.Color.parseColor("#64748B"));
                }
                labChips[index].setChecked(true);
                labChips[index].setChipBackgroundColor(android.content.res.ColorStateList.valueOf(android.graphics.Color.parseColor("#0969DA")));
                labChips[index].setTextColor(android.graphics.Color.parseColor("#FFFFFF"));
                currentLabFilter = labValues[index];
                applyFilter();
            });
        }
    }

    private void showFilterBottomSheet() {
        BottomSheetDialog bottomSheetDialog = new BottomSheetDialog(this);
        View dialogView = getLayoutInflater().inflate(R.layout.dialog_filter_option, null);
        bottomSheetDialog.setContentView(dialogView);

        Chip chipStatusSemua = dialogView.findViewById(R.id.chipStatusSemua);
        Chip chipStatusTersedia = dialogView.findViewById(R.id.chipStatusTersedia);
        Chip chipStatusTidakTersedia = dialogView.findViewById(R.id.chipStatusTidakTersedia);

        Chip chipSortNama = dialogView.findViewById(R.id.chipSortNama);
        Chip chipSortTahun = dialogView.findViewById(R.id.chipSortTahun);
        Chip chipSortStok = dialogView.findViewById(R.id.chipSortStok);

        View btnResetFilter = dialogView.findViewById(R.id.btnResetFilter);
        View btnApplyFilter = dialogView.findViewById(R.id.btnApplyFilter);

        // Pre-select current status filter
        if (currentStatusFilter.equals("tersedia")) {
            if (chipStatusTersedia != null) chipStatusTersedia.setChecked(true);
        } else if (currentStatusFilter.equals("tidak_tersedia")) {
            if (chipStatusTidakTersedia != null) chipStatusTidakTersedia.setChecked(true);
        } else {
            if (chipStatusSemua != null) chipStatusSemua.setChecked(true);
        }

        // Pre-select current sort order
        if (currentSortOrder.equals("tahun")) {
            if (chipSortTahun != null) chipSortTahun.setChecked(true);
        } else if (currentSortOrder.equals("stok")) {
            if (chipSortStok != null) chipSortStok.setChecked(true);
        } else {
            if (chipSortNama != null) chipSortNama.setChecked(true);
        }

        if (btnResetFilter != null) {
            btnResetFilter.setOnClickListener(v -> {
                currentStatusFilter = "semua";
                currentSortOrder = "nama";
                bottomSheetDialog.dismiss();
                applyFilter();
                Toast.makeText(this, "Filter direset ke tampilan standar", Toast.LENGTH_SHORT).show();
            });
        }

        if (btnApplyFilter != null) {
            btnApplyFilter.setOnClickListener(v -> {
                if (chipStatusTersedia != null && chipStatusTersedia.isChecked()) {
                    currentStatusFilter = "tersedia";
                } else if (chipStatusTidakTersedia != null && chipStatusTidakTersedia.isChecked()) {
                    currentStatusFilter = "tidak_tersedia";
                } else {
                    currentStatusFilter = "semua";
                }

                if (chipSortTahun != null && chipSortTahun.isChecked()) {
                    currentSortOrder = "tahun";
                } else if (chipSortStok != null && chipSortStok.isChecked()) {
                    currentSortOrder = "stok";
                } else {
                    currentSortOrder = "nama";
                }

                bottomSheetDialog.dismiss();
                applyFilter();
                Toast.makeText(this, "Filter & Pengurutan diterapkan", Toast.LENGTH_SHORT).show();
            });
        }

        bottomSheetDialog.show();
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

            // Status filter check
            boolean matchStatus = true;
            try {
                int stokCount = Integer.parseInt(item.getJumlahUnit());
                if (currentStatusFilter.equals("tersedia")) {
                    matchStatus = stokCount > 0;
                } else if (currentStatusFilter.equals("tidak_tersedia")) {
                    matchStatus = stokCount <= 0;
                }
            } catch (Exception ignored) {}

            boolean shouldShow = matchLab && matchQuery && matchStatus;

            if (shouldShow) {
                filteredList.add(item);
            }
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

        String labLabel = currentLabFilter.equals("semua") ? "Semua Lab" : currentLabFilter.toUpperCase();
        String summaryText;
        if (filteredList.isEmpty() && !query.isEmpty()) {
            summaryText = String.format("Lab: %s  |  Alat '%s' Tidak Ditemukan", labLabel, edtSearch.getText().toString());
        } else {
            summaryText = String.format("Lab: %s  |  Menampilkan %d alat", labLabel, filteredList.size());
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
        if (currentLabFilter.equals("lab komputer")) {
            return "Lab Komputer";
        } else if (currentLabFilter.equals("lab ai")) {
            return "Lab AI";
        } else if (currentLabFilter.equals("lab sains data")) {
            return "Lab Sains Data";
        } else if (currentLabFilter.equals("lab ruangan g4d")) {
            return "Lab Ruangan G4D";
        } else {
            return "Lab Programming";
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
