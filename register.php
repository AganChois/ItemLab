<?php
include 'koneksi.php'; // Hubungkan dengan file koneksi database Anda

requirePostMethod($conn);

$username = getPostString('username');
$password = getPostString('password');

if(empty($username) || empty($password)){
    sendJson([
        'success' => false,
        'pesan' => 'Username dan password wajib diisi'
    ], $conn);
}

// Cek apakah username sudah ada
$sql_cek = "SELECT id FROM users WHERE username = ?";
$user_exist = fetchSingleRow($conn, $sql_cek, "s", [$username]);

if($user_exist){
    sendJson([
        'success' => false,
        'pesan' => 'Username sudah terdaftar! Pilih username lain.'
    ], $conn);
}

// Insert user baru ke database
$sql_insert = "INSERT INTO users (username, password) VALUES (?, ?)";
$isSuccess = executePrepared($conn, $sql_insert, "ss", [$username, $password]);

if($isSuccess){
    sendJson([
        'success' => true,
        'pesan' => 'Pendaftaran Berhasil'
    ], $conn);
} else {
    sendJson([
        'success' => false,
        'pesan' => 'Gagal mendaftarkan akun'
    ], $conn);
}
?>
