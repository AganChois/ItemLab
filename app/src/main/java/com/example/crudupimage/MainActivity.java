package com.example.crudupimage;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.MenuItem;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.PopupMenu;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout;

import com.android.volley.DefaultRetryPolicy;
import com.android.volley.NoConnectionError;
import com.android.volley.TimeoutError;
import com.android.volley.toolbox.JsonObjectRequest;
import com.android.volley.toolbox.Volley;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.chip.Chip;
import com.google.android.material.floatingactionbutton.ExtendedFloatingActionButton;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;

public class MainActivity extends AppCompatActivity {
    RecyclerView recyclerProduk;
    ExtendedFloatingActionButton btnTambah;
    EditText edtSearch;
    Button btnLogout;
    TextView txtStatusSummary;
    MaterialButton btnSort, btnClearSearch;
    SwipeRefreshLayout swipeRefresh;
    LinearLayout layoutEmpty, layoutLoading;

    // Lab Chips
    Chip chipSemuaLab, chipLabProg, chipLabKom, chipLabAI, chipLabSains, chipLabG4D;

    ArrayList<Produk> produkList;
    ProdukAdapter adapter;
    private String URL_TAMPIL = Config.BASE_URL + "tampil_produk.php";

    private String currentLabFilter = "semua";
    private int currentSortOption = 0; // 0: Nama A-Z, 1: Tahun Terbaru, 2: Jumlah Unit Terbanyak

    private Handler searchHandler = new Handler(Looper.getMainLooper());
    private Runnable searchRunnable;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);
        
        recyclerProduk = findViewById(R.id.recyclerProduk);
        btnTambah = findViewById(R.id.btnTambah);
        edtSearch = findViewById(R.id.edtSearch);
        btnLogout = findViewById(R.id.btnLogout);
        txtStatusSummary = findViewById(R.id.txtStatusSummary);
        btnSort = findViewById(R.id.btnSort);
        btnClearSearch = findViewById(R.id.btnClearSearch);
        swipeRefresh = findViewById(R.id.swipeRefresh);
        layoutEmpty = findViewById(R.id.layoutEmpty);
        layoutLoading = findViewById(R.id.layoutLoading);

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
            new AlertDialog.Builder(this)
                .setTitle("Keluar")
                .setMessage("Apakah Anda yakin ingin keluar?")
                .setPositiveButton("Ya", (dialog, which) -> {
                    SharedPreferences prefs = getSharedPreferences("UserPrefs", MODE_PRIVATE);
                    prefs.edit().clear().apply();
                    startActivity(new Intent(MainActivity.this, LoginActivity.class));
                    finish();
                })
                .setNegativeButton("Batal", null)
                .show();
        });

        btnTambah.setOnClickListener(v -> {
            Intent intent = new Intent(MainActivity.this, AddEditActivity.class);
            startActivity(intent);
        });
        
        recyclerProduk.addOnScrollListener(new RecyclerView.OnScrollListener() {
            @Override
            public void onScrolled(@NonNull RecyclerView recyclerView, int dx, int dy) {
                if (dy > 0 && btnTambah.isExtended()) {
                    btnTambah.shrink();
                } else if (dy < 0 && !btnTambah.isExtended()) {
                    btnTambah.extend();
                }
            }
        });

        edtSearch.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {}

            @Override
            public void afterTextChanged(Editable s) {
                if (searchRunnable != null) {
                    searchHandler.removeCallbacks(searchRunnable);
                }
                searchRunnable = () -> applyFilter();
                searchHandler.postDelayed(searchRunnable, 300);
            }
        });

        btnClearSearch.setOnClickListener(v -> edtSearch.setText(""));

        setupChipListeners();
        
        btnSort.setOnClickListener(v -> showSortMenu(v));

        swipeRefresh.setOnRefreshListener(this::tampilProduk);
    }

    private void showSortMenu(View view) {
        PopupMenu popup = new PopupMenu(this, view);
        popup.getMenu().add(0, 0, 0, "Nama A-Z");
        popup.getMenu().add(0, 1, 1, "Tahun Terbaru");
        popup.getMenu().add(0, 2, 2, "Jumlah Unit");
        popup.setOnMenuItemClickListener(item -> {
            currentSortOption = item.getItemId();
            applyFilter();
            return true;
        });
        popup.show();
    }

    private void setupChipListeners() {
        Chip[] labChips = {chipSemuaLab, chipLabProg, chipLabKom, chipLabAI, chipLabSains, chipLabG4D};
        String[] labValues = {"semua", "lab programming", "lab komputer", "lab ai", "lab sains data", "lab ruangan g4d"};
        String[] labLabels = {"Semua Lab", "Lab Programming", "Lab Komputer", "Lab AI", "Lab Sains Data", "Lab Ruangan G4D"};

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

            boolean matchLab = currentLabFilter.equals("semua") || ruangan.contains(currentLabFilter);

            boolean matchQuery = query.isEmpty() ||
                    nama.contains(query) ||
                    tahun.contains(query) ||
                    ruangan.contains(query);

            if (matchLab && matchQuery) {
                filteredList.add(item);
            }
        }

        // Apply Sorting
        Collections.sort(filteredList, new Comparator<Produk>() {
            @Override
            public int compare(Produk p1, Produk p2) {
                if (currentSortOption == 0) { // Nama A-Z
                    return p1.getNamaAlat().compareToIgnoreCase(p2.getNamaAlat());
                } else if (currentSortOption == 1) { // Tahun Terbaru
                    try {
                        int y1 = Integer.parseInt(p1.getTahunBeli());
                        int y2 = Integer.parseInt(p2.getTahunBeli());
                        return Integer.compare(y2, y1); // Descending
                    } catch (Exception e) {
                        return 0;
                    }
                } else if (currentSortOption == 2) { // Jumlah Unit (Terbanyak)
                    try {
                        int u1 = Integer.parseInt(p1.getJumlahUnit());
                        int u2 = Integer.parseInt(p2.getJumlahUnit());
                        return Integer.compare(u2, u1); // Descending
                    } catch (Exception e) {
                        return 0;
                    }
                }
                return 0;
            }
        });

        if (adapter != null) {
            adapter.setFilter(filteredList, query);
        }

        // Show/hide empty state
        if (filteredList.isEmpty()) {
            recyclerProduk.setVisibility(View.GONE);
            layoutEmpty.setVisibility(View.VISIBLE);
        } else {
            recyclerProduk.setVisibility(View.VISIBLE);
            layoutEmpty.setVisibility(View.GONE);
        }

        String labLabel = "Semua Lab";
        if (!currentLabFilter.equals("semua")) {
            Chip[] labChips = {chipSemuaLab, chipLabProg, chipLabKom, chipLabAI, chipLabSains, chipLabG4D};
            for (Chip chip : labChips) {
                if (chip.isChecked()) {
                    labLabel = chip.getText().toString();
                    break;
                }
            }
        }

        String summaryText = String.format("%d alat • %s", filteredList.size(), labLabel);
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
        recyclerProduk.setVisibility(View.GONE);
        layoutEmpty.setVisibility(View.GONE);
        layoutLoading.setVisibility(View.VISIBLE);

        produkList.clear();
        JsonObjectRequest request = new JsonObjectRequest(
                URL_TAMPIL,
                null,
                response -> {
                    layoutLoading.setVisibility(View.GONE);
                    swipeRefresh.setRefreshing(false);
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
                    layoutLoading.setVisibility(View.GONE);
                    swipeRefresh.setRefreshing(false);
                    error.printStackTrace();
                    String errMessage;
                    if (error instanceof TimeoutError) {
                        errMessage = "Koneksi Timeout. Pastikan Apache & MySQL di XAMPP sudah di-START!";
                    } else if (error instanceof NoConnectionError) {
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
        request.setRetryPolicy(new DefaultRetryPolicy(
                20000,
                1,
                DefaultRetryPolicy.DEFAULT_BACKOFF_MULT
        ));
        Volley.newRequestQueue(this).add(request);
    }
}
