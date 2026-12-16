<?php

require_once __DIR__ . '/koneksi.php';

$scheme = (!empty($_SERVER['HTTPS']) && $_SERVER['HTTPS'] !== 'off') ? 'https' : 'http';
$host = $_SERVER['HTTP_HOST'] ?? 'localhost';
$basePath = rtrim(str_replace('\\', '/', dirname($_SERVER['SCRIPT_NAME'] ?? '')), '/');
$uploadBaseUrl = $scheme . '://' . $host . $basePath . '/uploads/';

try {
    $query = mysqli_query($conn, 'SELECT * FROM produk ORDER BY id DESC');

    if (!$query) {
        sendJson([
            'success' => false,
            'message' => 'Gagal mengambil data produk',
        ], $conn);
    }

    $data = [];
    while ($row = mysqli_fetch_assoc($query)) {
        $row['gambar_url'] = !empty($row['gambar']) ? $uploadBaseUrl . $row['gambar'] : '';
        $data[] = $row;
    }

    mysqli_free_result($query);

    sendJson([
        'success' => true,
        'produk' => $data,
    ], $conn);
} catch (mysqli_sql_exception $e) {
    sendJson([
        'success' => false,
        'message' => 'Gagal mengambil data produk',
    ], $conn);
}
