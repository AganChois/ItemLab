package com.example.crudupimage;

import android.os.Bundle;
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

public class RegisterActivity extends AppCompatActivity {
    private EditText edtRegUsername, edtRegPassword;
    private Button btnRegister;
    private TextView tvLogin;

    private final String URL_REGISTER = Config.BASE_URL + "register.php";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_register);

        edtRegUsername = findViewById(R.id.edtRegUsername);
        edtRegPassword = findViewById(R.id.edtRegPassword);
        btnRegister = findViewById(R.id.btnRegister);
        tvLogin = findViewById(R.id.tvLogin);

        // Kembali ke halaman Login
        tvLogin.setOnClickListener(v -> finish());

        btnRegister.setOnClickListener(v -> {
            String user = edtRegUsername.getText().toString().trim();
            String pass = edtRegPassword.getText().toString().trim();

            if (user.isEmpty() || pass.isEmpty()) {
                Toast.makeText(RegisterActivity.this, "Username dan password wajib diisi!", Toast.LENGTH_SHORT).show();
            } else {
                prosesRegister(user, pass);
            }
        });
    }

    private void prosesRegister(String username, String password) {
        StringRequest request = new StringRequest(Request.Method.POST, URL_REGISTER,
                response -> {
                    try {
                        JSONObject jsonObject = new JSONObject(response);
                        boolean success = jsonObject.getBoolean("success");
                        String pesan = jsonObject.getString("pesan");

                        if (success) {
                            Toast.makeText(RegisterActivity.this, "Pendaftaran Berhasil! Silakan Login.", Toast.LENGTH_LONG).show();
                            finish(); // Tutup halaman register dan kembali ke login
                        } else {
                            Toast.makeText(RegisterActivity.this, "Gagal: " + pesan, Toast.LENGTH_LONG).show();
                        }
                    } catch (JSONException e) {
                        Toast.makeText(RegisterActivity.this, "Parsing error: " + e.getMessage(), Toast.LENGTH_SHORT).show();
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
                    Toast.makeText(RegisterActivity.this, errMessage, Toast.LENGTH_LONG).show();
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
