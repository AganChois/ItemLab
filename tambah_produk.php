<?php
// Masukkan file koneksi.php
// Pastikan file koneksi.php menginisialisasi variabel $conn
include 'koneksi.php'; 

// 1. Pastikan Request Method adalah POST
requirePostMethod($conn);

// 2. Ambil nilai POST menggunakan fungsi dari koneksi.php
$nama_produk = getPostString('nama_produk');
$harga       = getPostString('harga');
$stok        = getPostString('stok');

// Validasi input form teks tidak boleh kosong
if (empty($nama_produk) || empty($harga) || empty($stok)) {
    sendJson([
        'success' => false,
        'pesan'   => 'Nama produk, harga, dan stok wajib diisi'
    ], $conn);
}

// 3. Deteksi key file gambar yang dikirim dari Android
$file_key = '';
if (isset($_FILES['gambar_produk']) && $_FILES['gambar_produk']['error'] === UPLOAD_ERR_OK) {
    $file_key = 'gambar_produk';
} elseif (isset($_FILES['image']) && $_FILES['image']['error'] === UPLOAD_ERR_OK) {
    $file_key = 'image';
} elseif (isset($_FILES['foto']) && $_FILES['foto']['error'] === UPLOAD_ERR_OK) {
    $file_key = 'foto';
} elseif (isset($_FILES['gambar']) && $_FILES['gambar']['error'] === UPLOAD_ERR_OK) {
    $file_key = 'gambar';
}

if (empty($file_key)) {
    sendJson([
        'success' => false,
        'pesan'   => 'Gambar produk wajib dilampirkan atau terjadi error saat upload'
    ], $conn);
}

// 4. Proses Upload Gambar
$target_dir = "uploads/";

// Buat folder uploads/ jika belum ada
if (!file_exists($target_dir)) {
    mkdir($target_dir, 0777, true);
}

// Buat nama file unik agar tidak bentrok
$file_name = time() . '_' . basename($_FILES[$file_key]['name']);
$target_file = $target_dir . $file_name;

// Pindahkan file gambar dari temp ke folder uploads/
if (move_uploaded_file($_FILES[$file_key]['tmp_name'], $target_file)) {
    $gambar_url = "uploads/" . $file_name;
    
    // 5. Simpan data ke Database 
    // MENGUBAH gambar_url menjadi gambar SESUAI STRUKTUR DATABASE ANDA
    // Pastikan nama tabel Anda adalah 'produk'. Jika bukan, ganti tulisan 'produk' di bawah ini.
    $sql = "INSERT INTO produk (nama_produk, harga, stok, gambar) VALUES ('$nama_produk', '$harga', '$stok', '$gambar_url')";
    
    try {
        $result = mysqli_query($conn, $sql);

        if ($result) {
            sendJson([
                'success' => true,
                'pesan'   => 'Produk berhasil ditambahkan'
            ], $conn);
        } else {
            sendJson([
                'success' => false,
                'pesan'   => 'Gagal DB: ' . mysqli_error($conn)
            ], $conn);
        }
    } catch (mysqli_sql_exception $e) {
        // Menangkap Exception agar tidak crash dan mengirim pesan error ke Android
        sendJson([
            'success' => false,
            'pesan'   => 'SQL Exception: ' . $e->getMessage()
        ], $conn);
    }

} else {
    // Jika gagal memindahkan file
    sendJson([
        'success' => false,
        'pesan'   => 'Gagal memindahkan file upload ke server'
    ], $conn);
}
?>