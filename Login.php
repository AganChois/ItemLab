<?php
include 'koneksi.php'; // Sertakan file koneksi database Anda

requirePostMethod($conn);

$username = getPostString('username');
$password = getPostString('password');

if(empty($username) || empty($password)){
    sendJson([
        'success' => false,
        'pesan' => 'Username dan password wajib diisi'
    ], $conn);
}

// Cari user di database
$sql = "SELECT * FROM users WHERE username = ? AND password = ?";
$user = fetchSingleRow($conn, $sql, "ss", [$username, $password]);

if($user){
    sendJson([
        'success' => true,
        'pesan' => 'Login Berhasil'
    ], $conn);
} else {
    sendJson([
        'success' => false,
        'pesan' => 'Username atau password salah'
    ], $conn);
}
?>
