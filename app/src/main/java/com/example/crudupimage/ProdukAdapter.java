package com.example.crudupimage;
import android.app.AlertDialog;
import android.content.Context;
import android.content.Intent;
import android.graphics.Color;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import com.android.volley.Request;
import com.android.volley.toolbox.StringRequest;
import com.android.volley.toolbox.Volley;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import com.bumptech.glide.Glide;
public class ProdukAdapter
        extends RecyclerView.Adapter<ProdukAdapter.ProdukViewHolder> {
    private Context context;
    private List<Produk> produkList;
    private String URL_HAPUS = Config.BASE_URL + "hapus_produk.php";
    public ProdukAdapter(Context context, List<Produk> produkList) {
        this.context = context;
        this.produkList = produkList;
    }

    public void setFilter(List<Produk> filterList) {
        produkList = filterList;
        notifyDataSetChanged();
    }
    @NonNull
    @Override
    public ProdukViewHolder onCreateViewHolder(
            @NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context)
                .inflate(R.layout.item_produk, parent, false);
        return new ProdukViewHolder(view);
    }
    @Override
    public void onBindViewHolder(
            @NonNull ProdukViewHolder holder, int position) {
        Produk produk = produkList.get(position);
        holder.txtNamaProduk.setText(produk.getNamaProduk());
        holder.txtHarga.setText("Tahun Beli: " + produk.getHarga());
        holder.txtStok.setText("Jumlah Unit: " + produk.getStok());

        try {
            int stokCount = Integer.parseInt(produk.getStok());
            if (stokCount > 0) {
                holder.txtStatus.setText("Tersedia");
                holder.txtStatus.setBackgroundColor(Color.parseColor("#4CAF50")); // Green
            } else {
                holder.txtStatus.setText("Tidak Tersedia");
                holder.txtStatus.setBackgroundColor(Color.parseColor("#F44336")); // Red
            }
        } catch (NumberFormatException e) {
            holder.txtStatus.setText("Tersedia");
        }
        
        String imageUrl = produk.getGambarUrl();
        Log.d("GambarProduk", "URL asli dari DB: " + imageUrl);
        
        if (imageUrl != null && !imageUrl.trim().isEmpty()) {
            if (!imageUrl.startsWith("http")) {
                imageUrl = Config.BASE_URL + imageUrl;
            }
            // Hapus duplikasi "uploads/uploads/" jika terjadi kesalahan di database
            if (imageUrl.contains("uploads/uploads/")) {
                imageUrl = imageUrl.replace("uploads/uploads/", "uploads/");
            }
            Log.d("GambarProduk", "URL final ke Glide: " + imageUrl);
            Glide.with(context)
                    .load(imageUrl)
                    .placeholder(android.R.drawable.ic_menu_gallery)
                    .error(android.R.drawable.ic_menu_report_image)
                    .into(holder.imgProduk);
        } else {
            Log.d("GambarProduk", "URL Kosong, set default.");
            holder.imgProduk.setImageResource(android.R.drawable.ic_menu_gallery);
        }

        holder.btnEdit.setOnClickListener(v -> {
            Intent intent = new Intent(context, AddEditActivity.class);
            intent.putExtra("id", produk.getId());
            intent.putExtra("nama_produk", produk.getNamaProduk());
            intent.putExtra("harga", produk.getHarga());
            intent.putExtra("stok", produk.getStok());
            intent.putExtra("gambar_url", produk.getGambarUrl());
            context.startActivity(intent);
        });
        holder.btnHapus.setOnClickListener(v -> {
            new AlertDialog.Builder(context)
                    .setTitle("Konfirmasi")
                    .setMessage("Hapus produk ini?")
                    .setPositiveButton("Ya", (dialog, which) ->
                            hapusProduk(produk.getId(), position))
                    .setNegativeButton("Batal", null)
                    .show();
        });
    }
    private void hapusProduk(String id, int position) {
        StringRequest request = new StringRequest(
                Request.Method.POST,
                URL_HAPUS,
                response -> {
                    Toast.makeText(context,
                            "Produk berhasil dihapus",
                            Toast.LENGTH_SHORT).show();
                    produkList.remove(position);
                    notifyItemRemoved(position);
                    notifyItemRangeChanged(position, produkList.size());
                },
                error -> Toast.makeText(context,
                        "Gagal hapus: " + error.getMessage(),
                        Toast.LENGTH_SHORT).show()
        ) {
            @Override
            protected Map<String, String> getParams() {
                Map<String, String> params = new HashMap<>();
                params.put("id", id);
                return params;
            }
        };
        Volley.newRequestQueue(context).add(request);
    }
    @Override
    public int getItemCount() {
        return produkList.size();
    }
    public static class ProdukViewHolder extends RecyclerView.ViewHolder {
        TextView txtNamaProduk, txtHarga, txtStok, txtStatus;
        ImageView imgProduk;
        Button btnEdit, btnHapus;
        public ProdukViewHolder(@NonNull View itemView) {
            super(itemView);
            txtNamaProduk = itemView.findViewById(R.id.txtNamaProduk);
            txtHarga = itemView.findViewById(R.id.txtHarga);
            txtStok = itemView.findViewById(R.id.txtStok);
            txtStatus = itemView.findViewById(R.id.txtStatus);
            imgProduk = itemView.findViewById(R.id.imgProduk);
            btnEdit = itemView.findViewById(R.id.btnEdit);
            btnHapus = itemView.findViewById(R.id.btnHapus);
        }
    }
}