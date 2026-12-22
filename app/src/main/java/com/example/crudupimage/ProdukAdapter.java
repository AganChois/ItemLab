package com.example.crudupimage;

import android.app.AlertDialog;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.net.Uri;
import android.text.Spannable;
import android.text.SpannableString;
import android.text.style.ForegroundColorSpan;
import android.text.style.StyleSpan;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.cardview.widget.CardView;
import androidx.recyclerview.widget.RecyclerView;

import com.android.volley.Request;
import com.android.volley.toolbox.StringRequest;
import com.android.volley.toolbox.Volley;
import com.bumptech.glide.Glide;
import com.bumptech.glide.load.DataSource;
import com.bumptech.glide.load.engine.GlideException;
import com.bumptech.glide.request.RequestListener;
import com.bumptech.glide.request.target.Target;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class ProdukAdapter extends RecyclerView.Adapter<ProdukAdapter.ProdukViewHolder> {
    private Context context;
    private List<Produk> produkList;
    private String URL_HAPUS = Config.BASE_URL + "hapus_produk.php";
    private String currentQuery = "";

    public ProdukAdapter(Context context, List<Produk> produkList) {
        this.context = context;
        this.produkList = produkList;
    }

    public void setFilter(List<Produk> filterList, String query) {
        this.produkList = filterList;
        this.currentQuery = query;
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ProdukViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context).inflate(R.layout.item_produk, parent, false);
        return new ProdukViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ProdukViewHolder holder, int position) {
        Produk produk = produkList.get(position);

        if (produk.getId().equals("not_found")) {
            holder.txtNamaProduk.setText(produk.getNamaProduk());
            if (holder.txtHarga != null) holder.txtHarga.setText("Tahun Beli: -");
            if (holder.txtStok != null) holder.txtStok.setText("Status: Barang tidak tersedia di lab ini");
            if (holder.txtStatus != null) {
                holder.txtStatus.setText("Tidak Tersedia");
                holder.txtStatus.setTextColor(Color.parseColor("#C62828"));
                if (holder.cardStatus != null) holder.cardStatus.setCardBackgroundColor(Color.parseColor("#FFEBEE"));
            }
            if (holder.btnEdit != null) holder.btnEdit.setVisibility(View.GONE);
            if (holder.btnHapus != null) holder.btnHapus.setVisibility(View.GONE);
        } else {
            highlightText(holder.txtNamaProduk, produk.getNamaProduk(), currentQuery);
            if (holder.txtHarga != null) highlightText(holder.txtHarga, produk.getHarga(), currentQuery);
            if (holder.txtStok != null) highlightText(holder.txtStok, produk.getStok() + " Unit", currentQuery);
            if (holder.txtKategoriRuangan != null) highlightText(holder.txtKategoriRuangan, produk.getKategoriRuangan(), currentQuery);

            if (holder.btnEdit != null) holder.btnEdit.setVisibility(View.VISIBLE);
            if (holder.btnHapus != null) holder.btnHapus.setVisibility(View.VISIBLE);

            try {
                int stokCount = Integer.parseInt(produk.getStok());
                if (stokCount > 0) {
                    if (holder.txtStatus != null) {
                        holder.txtStatus.setText("Tersedia");
                        holder.txtStatus.setTextColor(Color.parseColor("#2E7D32"));
                        if (holder.cardStatus != null) holder.cardStatus.setCardBackgroundColor(Color.parseColor("#E8F5E9"));
                    }
                } else {
                    if (holder.txtStatus != null) {
                        holder.txtStatus.setText("Tidak Tersedia");
                        holder.txtStatus.setTextColor(Color.parseColor("#C62828"));
                        if (holder.cardStatus != null) holder.cardStatus.setCardBackgroundColor(Color.parseColor("#FFEBEE"));
                    }
                }
            } catch (NumberFormatException e) {
                if (holder.txtStatus != null) {
                    holder.txtStatus.setText("Tersedia");
                    holder.txtStatus.setTextColor(Color.parseColor("#2E7D32"));
                    if (holder.cardStatus != null) holder.cardStatus.setCardBackgroundColor(Color.parseColor("#E8F5E9"));
                }
            }
        }

        String namaAlat = produk.getNamaAlat();
        SharedPreferences prefs = context.getSharedPreferences("ImageCache", Context.MODE_PRIVATE);
        String localUriStr = prefs.getString("uri_" + produk.getId(), prefs.getString("uri_" + namaAlat, null));

        if (localUriStr != null && !localUriStr.isEmpty()) {
            Glide.with(context)
                    .load(Uri.parse(localUriStr))
                    .listener(new RequestListener<Drawable>() {
                        @Override
                        public boolean onLoadFailed(@Nullable GlideException e, Object model, Target<Drawable> target, boolean isFirstResource) {
                            loadFromServer(holder, produk);
                            return true;
                        }

                        @Override
                        public boolean onResourceReady(Drawable resource, Object model, Target<Drawable> target, DataSource dataSource, boolean isFirstResource) {
                            return false;
                        }
                    })
                    .placeholder(android.R.drawable.ic_menu_gallery)
                    .error(android.R.drawable.ic_menu_report_image)
                    .into(holder.imgProduk);
        } else {
            loadFromServer(holder, produk);
        }

        if (holder.btnEdit != null) {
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
        }

        if (holder.btnHapus != null) {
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

        holder.itemView.setOnClickListener(v -> {
            Toast.makeText(context, "Terpilih: " + produk.getNamaAlat(), Toast.LENGTH_SHORT).show();
        });
    }

    private void highlightText(TextView textView, String originalText, String query) {
        if (textView == null) return;
        if (query == null || query.isEmpty()) {
            textView.setText(originalText);
            return;
        }
        String lowerOriginal = originalText.toLowerCase();
        String lowerQuery = query.toLowerCase();
        int start = lowerOriginal.indexOf(lowerQuery);
        if (start < 0) {
            textView.setText(originalText);
            return;
        }
        SpannableString spannable = new SpannableString(originalText);
        while (start >= 0) {
            int end = start + query.length();
            spannable.setSpan(new StyleSpan(Typeface.BOLD), start, end, Spannable.SPAN_EXCLUSIVE_EXCLUSIVE);
            spannable.setSpan(new ForegroundColorSpan(Color.parseColor("#1565C0")), start, end, Spannable.SPAN_EXCLUSIVE_EXCLUSIVE);
            start = lowerOriginal.indexOf(lowerQuery, end);
        }
        textView.setText(spannable);
    }

    private void loadFromServer(ProdukViewHolder holder, Produk produk) {
        String imageUrl = produk.getGambarUrl();
        if (imageUrl != null) {
            imageUrl = imageUrl.trim().replace("\\", "/");
        }

        if (imageUrl != null && !imageUrl.isEmpty() && !imageUrl.equals("null") && !imageUrl.equals("undefined")) {
            if (!imageUrl.startsWith("content://") && !imageUrl.startsWith("file://")) {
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
            Glide.with(context)
                    .load(finalImageUrl)
                    .listener(new RequestListener<Drawable>() {
                        @Override
                        public boolean onLoadFailed(@Nullable GlideException e, Object model, Target<Drawable> target, boolean isFirstResource) {
                            holder.imgProduk.setImageResource(android.R.drawable.ic_menu_gallery);
                            return true;
                        }

                        @Override
                        public boolean onResourceReady(Drawable resource, Object model, Target<Drawable> target, DataSource dataSource, boolean isFirstResource) {
                            return false;
                        }
                    })
                    .placeholder(android.R.drawable.ic_menu_gallery)
                    .error(android.R.drawable.ic_menu_report_image)
                    .into(holder.imgProduk);
        } else {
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
                    if (position < produkList.size()) {
                        produkList.remove(position);
                        notifyItemRemoved(position);
                        notifyItemRangeChanged(position, produkList.size());
                    }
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
        CardView cardStatus;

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
            cardStatus = itemView.findViewById(R.id.cardStatus);
        }
    }
}
