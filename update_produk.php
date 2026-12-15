<?php

require_once __DIR__ . '/koneksi.php';
require_once __DIR__ . '/upload_helper.php';

requirePostMethod($conn);

$idInput = getPostString('id');
$namaProduk = getPostString('nama_produk');
$hargaInput = getPostString('harga');
$stokInput = getPostString('stok');

if ($idInput === '' || $namaProduk === '' || $hargaInput === '' || $stokInput === '') {
    sendJson([
        'success' => false,
        'message' => 'Data tidak lengkap',
    ], $conn);
}

if (!is_numeric($idInput) || !is_numeric($hargaInput) || !is_numeric($stokInput)) {
    sendJson([
        'success' => false,
        'message' => 'ID, harga, dan stok harus berupa angka',
    ], $conn);
}

$id = (int) $idInput;
$existing = fetchSingleRow($conn, 'SELECT gambar FROM produk WHERE id = ?', 'i', [$id]);
$gambarLama = $existing['gambar'] ?? null;
$gambar = uploadGambar('gambar_produk', $gambarLama) ?? '';

$success = executePrepared(
    $conn,
    'UPDATE produk SET nama_produk = ?, harga = ?, stok = ?, gambar = ? WHERE id = ?',
    'siisi',
    [$namaProduk, (int) $hargaInput, (int) $stokInput, $gambar, $id]
);

if ($success) {
    if (!empty($gambarLama) && $gambar !== $gambarLama) {
        hapusGambar($gambarLama);
    }
} elseif ($gambar !== '' && $gambar !== $gambarLama) {
    hapusGambar($gambar);
}

sendJson([
    'success' => $success,
    'message' => $success ? 'Produk berhasil diupdate' : 'Produk gagal diupdate',
], $conn);
