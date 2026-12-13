package com.example.crudupimage;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.android.volley.toolbox.JsonObjectRequest;
import com.android.volley.toolbox.Volley;
import org.json.JSONArray;
import org.json.JSONObject;
import java.util.ArrayList;
import com.google.android.material.floatingactionbutton.ExtendedFloatingActionButton;

public class MainActivity extends AppCompatActivity {
    RecyclerView recyclerProduk;
    ExtendedFloatingActionButton btnTambah;
    EditText edtSearch;
    Button btnLogout;
    ArrayList<Produk> produkList;
    ProdukAdapter adapter;
    private String URL_TAMPIL = Config.BASE_URL + "tampil_produk.php";
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);
        recyclerProduk = findViewById(R.id.recyclerProduk);
        btnTambah = findViewById(R.id.btnTambah);
        edtSearch = findViewById(R.id.edtSearch);
        btnLogout = findViewById(R.id.btnLogout);
        
        recyclerProduk.setLayoutManager(new LinearLayoutManager(this));
        produkList = new ArrayList<>();
        
        // Log out handler
        btnLogout.setOnClickListener(v -> {
            SharedPreferences prefs = getSharedPreferences("UserPrefs", MODE_PRIVATE);
            prefs.edit().clear().apply();
            startActivity(new Intent(MainActivity.this, LoginActivity.class));
            finish();
        });

        btnTambah.setOnClickListener(v -> {
            Intent intent = new Intent(
                    MainActivity.this,
                    AddEditActivity.class
            );
            startActivity(intent);
        });

        edtSearch.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {}

            @Override
            public void afterTextChanged(Editable s) {
                filter(s.toString());
            }
        });
    }

    private void filter(String text) {
        ArrayList<Produk> filteredList = new ArrayList<>();
        for (Produk item : produkList) {
            if (item.getNamaProduk().toLowerCase().contains(text.toLowerCase())) {
                filteredList.add(item);
            }
        }
        if (adapter != null) {
            adapter.setFilter(filteredList);
        }
    }
    @Override
    protected void onResume() {
        super.onResume();
        tampilProduk();
    }
    private void tampilProduk() {
        produkList.clear();
        JsonObjectRequest request = new JsonObjectRequest(
                URL_TAMPIL,
                null,
                response -> {
                    try {
                        JSONArray array = response.getJSONArray("produk");
                        for (int i = 0; i < array.length(); i++) {
                            JSONObject obj = array.getJSONObject(i);
                            String gambarUrl = obj.optString("gambar_url", "");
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
                                    obj.getString("id"),
                                    obj.getString("nama_produk"),
                                    obj.getString("harga"),
                                    obj.getString("stok"),
                                    gambarUrl
                            );
                            produkList.add(produk);
                        }
                        adapter = new ProdukAdapter(
                                MainActivity.this,
                                produkList
                        );
                        recyclerProduk.setAdapter(adapter);
                    } catch (Exception e) {
                        Toast.makeText(this,
                                "Parsing error: " + e.getMessage(),
                                Toast.LENGTH_SHORT).show();
                    }
                },
                error -> Toast.makeText(this,
                        "Gagal mengambil data: " + error.getMessage(),
                        Toast.LENGTH_SHORT).show()
        );
        Volley.newRequestQueue(this).add(request);
    }
}
