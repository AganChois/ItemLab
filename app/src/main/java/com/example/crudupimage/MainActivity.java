package com.example.crudupimage;

import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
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
    View btnLogout;
    TextView txtStatusSummary;
    MaterialButton btnSort, btnClearSearch;
    SwipeRefreshLayout swipeRefresh;
    LinearLayout layoutEmpty, layoutLoading;

    ArrayList<Produk> produkList;
    ProdukAdapter adapter;
    private String URL_TAMPIL = Config.BASE_URL + "tampil_produk.php";

    private String currentLabFilter = "semua";
    private int currentSortOption = 0; // 0: Nama A-Z, 1: Tahun Terbaru, 2: Jumlah Unit

    private Handler searchHandler = new Handler(Looper.getMainLooper());
    private Runnable searchRunnable;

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

        if (recyclerProduk != null) {
            recyclerProduk.setLayoutManager(new LinearLayoutManager(this));
        }
        produkList = new ArrayList<>();
        
        if (btnLogout != null) {
            btnLogout.setOnClickListener(v -> {
                new AlertDialog.Builder(this)
                    .setTitle("Keluar")
                    .setMessage("Apakah Anda yakin ingin keluar dari akun?")
                    .setPositiveButton("Keluar", (dialog, which) -> {
                        SharedPreferences prefs = getSharedPreferences("UserPrefs", MODE_PRIVATE);
                        prefs.edit().clear().apply();
                        Intent intent = new Intent(MainActivity.this, LoginActivity.class);
                        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                        startActivity(intent);
                        finish();
                    })
                    .setNegativeButton("Batal", null)
                    .show();
            });
        }

        if (btnTambah != null) {
            btnTambah.setOnClickListener(v -> {
                Intent intent = new Intent(MainActivity.this, AddEditActivity.class);
                intent.putExtra("kategori_ruangan", getCurrentLabDisplayName());
                startActivity(intent);
            });
        }

        if (recyclerProduk != null && btnTambah != null) {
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
        }

        if (edtSearch != null) {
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
        }

        if (btnClearSearch != null && edtSearch != null) {
            btnClearSearch.setOnClickListener(v -> edtSearch.setText(""));
        }

        buildLabChips();

        if (btnSort != null) {
            btnSort.setOnClickListener(v -> showSortMenu(v));
        }

        if (swipeRefresh != null) {
            swipeRefresh.setOnRefreshListener(this::tampilProduk);
        }
    }

    private void showSortMenu(View view) {
        PopupMenu popup = new PopupMenu(this, view);
        popup.getMenu().add(0, 0, 0, "Nama A-Z");
        popup.getMenu().add(0, 1, 1, "Tahun Terbaru");
        popup.getMenu().add(0, 2, 2, "Jumlah Unit (Terbanyak)");
        popup.setOnMenuItemClickListener(item -> {
            currentSortOption = item.getItemId();
            applyFilter();
            return true;
        });
        popup.show();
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
            chipSemua.setChipBackgroundColor(ColorStateList.valueOf(Color.parseColor("#1565C0")));
            chipSemua.setTextColor(Color.parseColor("#FFFFFF"));
        } else {
            chipSemua.setChipBackgroundColor(ColorStateList.valueOf(Color.parseColor("#FFFFFF")));
            chipSemua.setTextColor(Color.parseColor("#546E7A"));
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
                c.setChipBackgroundColor(ColorStateList.valueOf(Color.parseColor("#FFFFFF")));
                c.setTextColor(Color.parseColor("#546E7A"));
            }
            chipSemua.setChecked(true);
            chipSemua.setChipBackgroundColor(ColorStateList.valueOf(Color.parseColor("#1565C0")));
            chipSemua.setTextColor(Color.parseColor("#FFFFFF"));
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
                chip.setChipBackgroundColor(ColorStateList.valueOf(Color.parseColor("#1565C0")));
                chip.setTextColor(Color.parseColor("#FFFFFF"));
            } else {
                chip.setChipBackgroundColor(ColorStateList.valueOf(Color.parseColor("#FFFFFF")));
                chip.setTextColor(Color.parseColor("#546E7A"));
            }
            chip.setLayoutParams(params);

            chip.setOnClickListener(v -> {
                currentLabFilter = labValue;
                for (Chip c : chipList) {
                    c.setChecked(false);
                    c.setChipBackgroundColor(ColorStateList.valueOf(Color.parseColor("#FFFFFF")));
                    c.setTextColor(Color.parseColor("#546E7A"));
                }
                chip.setChecked(true);
                chip.setChipBackgroundColor(ColorStateList.valueOf(Color.parseColor("#1565C0")));
                chip.setTextColor(Color.parseColor("#FFFFFF"));
                applyFilter();
            });

            container.addView(chip);
            chipList.add(chip);
        }

        // 3. Chip "+ Tambah Lab"
        Chip chipAdd = new Chip(this);
        chipAdd.setText("+ Tambah Lab");
        chipAdd.setChipCornerRadius(16f);
        chipAdd.setChipBackgroundColor(ColorStateList.valueOf(Color.parseColor("#E3F2FD")));
        chipAdd.setTextColor(ColorStateList.valueOf(Color.parseColor("#1565C0")));
        chipAdd.setLayoutParams(params);
        chipAdd.setOnClickListener(v -> showAddLabDialog());
        container.addView(chipAdd);
    }

    private void showAddLabDialog() {
        EditText edt = new EditText(this);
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
        String query = (edtSearch != null) ? edtSearch.getText().toString().toLowerCase().trim() : "";
        ArrayList<Produk> filteredList = new ArrayList<>();

        for (Produk item : produkList) {
            String nama = item.getNamaAlat().toLowerCase();
            String tahun = item.getTahunBeli().toLowerCase();
            String ruangan = item.getKategoriRuangan().toLowerCase();

            boolean matchLab = currentLabFilter.equals("semua") || ruangan.contains(currentLabFilter);
            boolean matchQuery = query.isEmpty() || nama.contains(query) || tahun.contains(query) || ruangan.contains(query);

            if (matchLab && matchQuery) {
                filteredList.add(item);
            }
        }

        // Sort items
        Collections.sort(filteredList, new Comparator<Produk>() {
            @Override
            public int compare(Produk p1, Produk p2) {
                if (currentSortOption == 0) { // Nama A-Z
                    return p1.getNamaAlat().compareToIgnoreCase(p2.getNamaAlat());
                } else if (currentSortOption == 1) { // Tahun Terbaru
                    try {
                        int y1 = Integer.parseInt(p1.getTahunBeli());
                        int y2 = Integer.parseInt(p2.getTahunBeli());
                        return Integer.compare(y2, y1);
                    } catch (Exception e) {
                        return 0;
                    }
                } else if (currentSortOption == 2) { // Jumlah Unit (Terbanyak)
                    try {
                        int u1 = Integer.parseInt(p1.getJumlahUnit());
                        int u2 = Integer.parseInt(p2.getJumlahUnit());
                        return Integer.compare(u2, u1);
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

        // Update Summary Text
        String labLabel = getCurrentLabDisplayName();
        String summaryText = String.format("%d alat • %s", filteredList.size(), labLabel);
        if (txtStatusSummary != null) {
            txtStatusSummary.setText(summaryText);
        }

        // Show/Hide Empty State
        View emptyStateView = layoutEmpty;
        if (filteredList.isEmpty()) {
            if (recyclerProduk != null) recyclerProduk.setVisibility(View.GONE);
            if (emptyStateView != null) emptyStateView.setVisibility(View.VISIBLE);
        } else {
            if (recyclerProduk != null) recyclerProduk.setVisibility(View.VISIBLE);
            if (emptyStateView != null) emptyStateView.setVisibility(View.GONE);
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
        if (recyclerProduk != null) recyclerProduk.setVisibility(View.GONE);
        View emptyStateView = layoutEmpty;
        if (emptyStateView != null) emptyStateView.setVisibility(View.GONE);
        if (layoutLoading != null) layoutLoading.setVisibility(View.VISIBLE);

        produkList.clear();
        JsonObjectRequest request = new JsonObjectRequest(
                URL_TAMPIL,
                null,
                response -> {
                    if (layoutLoading != null) layoutLoading.setVisibility(View.GONE);
                    if (swipeRefresh != null) swipeRefresh.setRefreshing(false);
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
                            if (gambarUrl.isEmpty()) gambarUrl = obj.optString("gambar_url", "");
                            if (gambarUrl.isEmpty()) gambarUrl = obj.optString("gambar", "");
                            if (gambarUrl.isEmpty()) gambarUrl = obj.optString("image", "");
                            if (gambarUrl.isEmpty()) gambarUrl = obj.optString("foto", "");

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
                        adapter = new ProdukAdapter(MainActivity.this, produkList);
                        if (recyclerProduk != null) recyclerProduk.setAdapter(adapter);
                        applyFilter();
                    } catch (Exception e) {
                        Toast.makeText(this, "Parsing error: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                    }
                },
                error -> {
                    if (layoutLoading != null) layoutLoading.setVisibility(View.GONE);
                    if (swipeRefresh != null) swipeRefresh.setRefreshing(false);
                    error.printStackTrace();
                    String errMessage;
                    if (error instanceof TimeoutError) {
                        errMessage = "Koneksi Timeout. Pastikan Apache & MySQL di XAMPP sudah di-START!";
                    } else if (error instanceof NoConnectionError) {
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
        request.setRetryPolicy(new DefaultRetryPolicy(
                20000,
                1,
                DefaultRetryPolicy.DEFAULT_BACKOFF_MULT
        ));
        Volley.newRequestQueue(this).add(request);
    }
}
