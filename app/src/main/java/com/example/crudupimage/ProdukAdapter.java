package com.example.crudupimage;
import android.app.AlertDialog;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.drawable.Drawable;
import android.net.Uri;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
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
        
        if (holder.txtKategoriRuangan != null) {
            holder.txtKategoriRuangan.setText("Ruangan: " + produk.getKategoriRuangan());
        }

        if (produk.getId().equals("not_found")) {
            holder.txtHarga.setText("Tahun Beli: -");
            holder.txtStok.setText("Status: Barang tidak tersedia di lab ini");
            holder.txtStatus.setText("Tidak Tersedia");
            holder.txtStatus.setBackgroundColor(Color.parseColor("#EF4444")); // Danger Red
            holder.btnEdit.setVisibility(View.GONE);
            holder.btnHapus.setVisibility(View.GONE);
        } else {
            holder.txtHarga.setText("Tahun Beli: " + produk.getHarga());
            holder.btnEdit.setVisibility(View.VISIBLE);
            holder.btnHapus.setVisibility(View.VISIBLE);

            try {
                int stokCount = Integer.parseInt(produk.getStok());
                if (stokCount > 0) {
                    holder.txtStok.setText("Jumlah Unit: " + produk.getStok());
                    holder.txtStatus.setText("Tersedia");
                    holder.txtStatus.setBackgroundColor(Color.parseColor("#16B86A")); // Accent Green
                } else {
                    holder.txtStok.setText("Jumlah Unit: 0 (Kosong)");
                    holder.txtStatus.setText("Tidak Tersedia");
                    holder.txtStatus.setBackgroundColor(Color.parseColor("#EF4444")); // Danger Red
                }
            } catch (NumberFormatException e) {
                holder.txtStok.setText("Jumlah Unit: " + produk.getStok());
                holder.txtStatus.setText("Tersedia");
                holder.txtStatus.setBackgroundColor(Color.parseColor("#16B86A"));
            }
        }
        
        String namaAlat = produk.getNamaAlat();
        SharedPreferences prefs = context.getSharedPreferences("ImageCache", Context.MODE_PRIVATE);
        String localUriStr = prefs.getString("uri_" + produk.getId(), prefs.getString("uri_" + namaAlat, null));

        if (localUriStr != null && !localUriStr.isEmpty()) {
            Log.d("GambarProduk", "Memuat dari Cache Lokal: " + localUriStr);
            Glide.with(context)
                    .load(Uri.parse(localUriStr))
                    .listener(new com.bumptech.glide.request.RequestListener<Drawable>() {
                        @Override
                        public boolean onLoadFailed(@Nullable com.bumptech.glide.load.engine.GlideException e, Object model, com.bumptech.glide.request.target.Target<Drawable> target, boolean isFirstResource) {
                            Log.e("GlideError", "Gagal load cache lokal, coba load server URL", e);
                            loadFromServer(holder, produk);
                            return true;
                        }

                        @Override
                        public boolean onResourceReady(Drawable resource, Object model, com.bumptech.glide.request.target.Target<Drawable> target, com.bumptech.glide.load.DataSource dataSource, boolean isFirstResource) {
                            return false;
                        }
                    })
                    .placeholder(android.R.drawable.ic_menu_gallery)
                    .error(android.R.drawable.ic_menu_report_image)
                    .into(holder.imgProduk);
        } else {
            loadFromServer(holder, produk);
        }

        if (produk.getId().equals("not_found")) {
            holder.btnEdit.setVisibility(View.GONE);
            holder.btnHapus.setVisibility(View.GONE);
        } else {
            holder.btnEdit.setVisibility(View.VISIBLE);
            holder.btnHapus.setVisibility(View.VISIBLE);
        }

        holder.btnEdit.setOnClickListener(v -> {
            Intent intent = new Intent(context, AddEditActivity.class);
            intent.putExtra("id", produk.getId());
            intent.putExtra("nama_produk", produk.getNamaAlat());
            intent.putExtra("harga", produk.getTahunBeli());
            intent.putExtra("stok", produk.getJumlahUnit());
            intent.putExtra("kategori_ruangan", produk.getKategoriRuangan());
            intent.putExtra("gambar_url", produk.getFotoAlat());
            context.startActivity(intent);
        });
        holder.btnHapus.setOnClickListener(v -> {
            new AlertDialog.Builder(context)
                    .setTitle("Konfirmasi Hapus")
                    .setMessage("Apakah Anda yakin ingin menghapus data alat '" + produk.getNamaAlat() + "'?")
                    .setPositiveButton("Ya, Hapus", (dialog, which) ->
                            hapusProduk(produk.getId(), position))
                    .setNegativeButton("Batal", null)
                    .show();
        });
    }

    private void loadFromServer(ProdukViewHolder holder, Produk produk) {
        String imageUrl = produk.getGambarUrl();
        if (imageUrl != null) {
            imageUrl = imageUrl.trim().replace("\\", "/");
        }
        Log.d("GambarProduk", "URL asli dari DB: " + imageUrl);

        if (imageUrl != null && !imageUrl.isEmpty() && !imageUrl.equals("null") && !imageUrl.equals("undefined")) {
            if (imageUrl.startsWith("content://") || imageUrl.startsWith("file://")) {
                Log.d("GambarProduk", "Local URI detected from DB");
            } else {
                if (imageUrl.startsWith("/")) {
                    imageUrl = imageUrl.substring(1);
                }
                if (imageUrl.startsWith("itemlab_crud/")) {
                    imageUrl = imageUrl.replace("itemlab_crud/", "");
                }
                if (!imageUrl.startsWith("http")) {
                    if (!imageUrl.startsWith("uploads/") && !imageUrl.startsWith("upload/")) {
                        imageUrl = Config.BASE_URL + "uploads/" + imageUrl;
                    } else {
                        imageUrl = Config.BASE_URL + imageUrl;
                    }
                }
                if (imageUrl.contains("uploads/uploads/")) {
                    imageUrl = imageUrl.replace("uploads/uploads/", "uploads/");
                }
            }

            final String finalImageUrl = imageUrl;
            Log.d("GambarProduk", "URL final ke Glide: " + finalImageUrl);
            Glide.with(context)
                    .load(finalImageUrl)
                    .listener(new com.bumptech.glide.request.RequestListener<Drawable>() {
                        @Override
                        public boolean onLoadFailed(@Nullable com.bumptech.glide.load.engine.GlideException e, Object model, com.bumptech.glide.request.target.Target<Drawable> target, boolean isFirstResource) {
                            Log.e("GlideError", "Gagal load gambar dari URL server: " + finalImageUrl, e);
                            holder.imgProduk.setImageResource(android.R.drawable.ic_menu_gallery);
                            return true;
                        }

                        @Override
                        public boolean onResourceReady(Drawable resource, Object model, com.bumptech.glide.request.target.Target<Drawable> target, com.bumptech.glide.load.DataSource dataSource, boolean isFirstResource) {
                            return false;
                        }
                    })
                    .placeholder(android.R.drawable.ic_menu_gallery)
                    .error(android.R.drawable.ic_menu_report_image)
                    .into(holder.imgProduk);
        } else {
            Log.d("GambarProduk", "URL dan Cache Kosong, set default.");
            holder.imgProduk.setImageResource(android.R.drawable.ic_menu_gallery);
        }
    }
    private void hapusProduk(String id, int position) {
        StringRequest request = new StringRequest(
                Request.Method.POST,
                URL_HAPUS,
                response -> {
                    Toast.makeText(context,
                            "Data alat berhasil dihapus",
                            Toast.LENGTH_SHORT).show();
                    produkList.remove(position);
                    notifyItemRemoved(position);
                    notifyItemRangeChanged(position, produkList.size());
                    
                    if (context instanceof MainActivity) {
                        ((MainActivity) context).tampilProduk();
                    }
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
        request.setShouldCache(false);
        Volley.newRequestQueue(context).add(request);
    }
    @Override
    public int getItemCount() {
        return produkList.size();
    }
    public static class ProdukViewHolder extends RecyclerView.ViewHolder {
        TextView txtNamaProduk, txtHarga, txtStok, txtKategoriRuangan, txtStatus;
        ImageView imgProduk;
        Button btnEdit, btnHapus;
        public ProdukViewHolder(@NonNull View itemView) {
            super(itemView);
            txtNamaProduk = itemView.findViewById(R.id.txtNamaProduk);
            txtHarga = itemView.findViewById(R.id.txtHarga);
            txtStok = itemView.findViewById(R.id.txtStok);
            txtKategoriRuangan = itemView.findViewById(R.id.txtKategoriRuangan);
            txtStatus = itemView.findViewById(R.id.txtStatus);
            imgProduk = itemView.findViewById(R.id.imgProduk);
            btnEdit = itemView.findViewById(R.id.btnEdit);
            btnHapus = itemView.findViewById(R.id.btnHapus);
        }
    }
}