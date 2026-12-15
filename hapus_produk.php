<?php

require_once __DIR__ . '/koneksi.php';
require_once __DIR__ . '/upload_helper.php';

requirePostMethod($conn);

$idInput = getPostString('id');

if ($idInput === '') {
    sendJson([
        'success' => false,
        'message' => 'ID produk tidak ditemukan',
    ], $conn);
}

if (!is_numeric($idInput)) {
    sendJson([
        'success' => false,
        'message' => 'ID produk harus berupa angka',
    ], $conn);
}

$id = (int) $idInput;
$existing = fetchSingleRow($conn, 'SELECT gambar FROM produk WHERE id = ?', 'i', [$id]);

$success = executePrepared(
    $conn,
    'DELETE FROM produk WHERE id = ?',
    'i',
    [$id]
);

if ($success && $existing) {
    hapusGambar($existing['gambar'] ?? null);
}

sendJson([
    'success' => $success,
    'message' => $success ? 'Produk berhasil dihapus' : 'Produk gagal dihapus',
], $conn);
