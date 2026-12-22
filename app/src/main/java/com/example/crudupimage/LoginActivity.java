package com.example.crudupimage;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.android.volley.Request;
import com.android.volley.toolbox.StringRequest;
import com.android.volley.toolbox.Volley;

import org.json.JSONException;
import org.json.JSONObject;

import java.util.HashMap;
import java.util.Map;

public class LoginActivity extends AppCompatActivity {
    private EditText edtUsername, edtPassword;
    private Button btnLogin;
    private TextView tvDaftar;
    
    // Ganti dengan endpoint PHP Anda
    private final String URL_LOGIN = Config.BASE_URL + "login.php";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // Cek apakah sudah login sebelumnya
        SharedPreferences prefs = getSharedPreferences("UserPrefs", MODE_PRIVATE);
        if (prefs.getBoolean("isLoggedIn", false)) {
            startActivity(new Intent(this, MainActivity.class));
            finish();
            return;
        }

        setContentView(R.layout.activity_login);

        edtUsername = findViewById(R.id.edtUsername);
        edtPassword = findViewById(R.id.edtPassword);
        btnLogin = findViewById(R.id.btnLogin);
        tvDaftar = findViewById(R.id.tvDaftar);

        // Navigasi ke halaman pendaftaran
        tvDaftar.setOnClickListener(v -> {
            startActivity(new Intent(LoginActivity.this, RegisterActivity.class));
        });

        btnLogin.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                String user = edtUsername.getText().toString().trim();
                String pass = edtPassword.getText().toString().trim();

                if (user.isEmpty() || pass.isEmpty()) {
                    Toast.makeText(LoginActivity.this, "Username dan password harus diisi!", Toast.LENGTH_SHORT).show();
                } else {
                    prosesLogin(user, pass);
                }
            }
        });
    }

    private void prosesLogin(String username, String password) {
        StringRequest request = new StringRequest(Request.Method.POST, URL_LOGIN,
                response -> {
                    try {
                        JSONObject jsonObject = new JSONObject(response);
                        boolean success = jsonObject.getBoolean("success");

                        if (success) {
                            Toast.makeText(LoginActivity.this, "Login Berhasil", Toast.LENGTH_SHORT).show();
                            
                            // Simpan status login
                            SharedPreferences prefs = getSharedPreferences("UserPrefs", MODE_PRIVATE);
                            prefs.edit().putBoolean("isLoggedIn", true).apply();

                            // Pindah ke MainActivity setelah login sukses
                            Intent intent = new Intent(LoginActivity.this, MainActivity.class);
                            startActivity(intent);
                            finish(); // Tutup halaman login agar tidak bisa di-back
                        } else {
                            String pesan = jsonObject.getString("pesan");
                            Toast.makeText(LoginActivity.this, "Gagal: " + pesan, Toast.LENGTH_LONG).show();
                        }
                    } catch (JSONException e) {
                        e.printStackTrace();
                        Toast.makeText(LoginActivity.this, "Error parsing JSON dari server", Toast.LENGTH_SHORT).show();
                    }
                },
                error -> {
                    error.printStackTrace();
                    String errMessage;
                    if (error instanceof com.android.volley.TimeoutError) {
                        errMessage = "Koneksi Timeout. Pastikan Apache & MySQL di XAMPP Control Panel sudah di-START!";
                    } else if (error instanceof com.android.volley.NoConnectionError) {
                        errMessage = "Gagal terhubung ke " + Config.getBaseUrl() + ". Pastikan Apache di XAMPP aktif & Firewall diizinkan.";
                    } else if (error.networkResponse != null) {
                        errMessage = "Server Error HTTP " + error.networkResponse.statusCode;
                    } else if (error.getMessage() != null && !error.getMessage().isEmpty()) {
                        errMessage = error.getMessage();
                    } else {
                        errMessage = "Gagal terhubung ke XAMPP (" + Config.getBaseUrl() + "). Cek Apache & MySQL.";
                    }
                    Toast.makeText(LoginActivity.this, errMessage, Toast.LENGTH_LONG).show();
                }) {
            @Override
            protected Map<String, String> getParams() {
                Map<String, String> params = new HashMap<>();
                params.put("username", username);
                params.put("password", password);
                return params;
            }
        };

        request.setRetryPolicy(new com.android.volley.DefaultRetryPolicy(
                20000,
                1,
                com.android.volley.DefaultRetryPolicy.DEFAULT_BACKOFF_MULT
        ));

        Volley.newRequestQueue(this).add(request);
    }
}
