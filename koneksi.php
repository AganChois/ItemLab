<?php

header('Content-Type: application/json; charset=utf-8');

$host = 'localhost';
$user = 'root';
$pass = '';
$db = 'db_crud_android';

/**
 * Mengirim respons JSON, menutup koneksi bila ada, lalu menghentikan skrip.
 */
function sendJson(array $payload, ?mysqli $conn = null): void
{
    if ($conn instanceof mysqli) {
        try {
            mysqli_close($conn);
        } catch (Throwable $ignored) {
        }
    }

    echo json_encode($payload, JSON_UNESCAPED_UNICODE);
    exit;
}

/**
 * Memastikan metode HTTP yang digunakan adalah POST.
 */
function requirePostMethod(?mysqli $conn = null): void
{
    if (($_SERVER['REQUEST_METHOD'] ?? '') !== 'POST') {
        sendJson([
            'success' => false,
            'message' => 'Metode request harus POST',
        ], $conn);
    }
}

/**
 * Mengambil nilai string dari $_POST dengan trim yang aman.
 */
function getPostString(string $key): string
{
    return trim((string) ($_POST[$key] ?? ''));
}

/**
 * Mengambil satu baris data menggunakan prepared statement.
 */
function fetchSingleRow(mysqli $conn, string $sql, string $types, array $params): ?array
{
    $stmt = null;

    try {
        $stmt = mysqli_prepare($conn, $sql);
        if (!$stmt) {
            return null;
        }

        mysqli_stmt_bind_param($stmt, $types, ...$params);
        mysqli_stmt_execute($stmt);

        $result = mysqli_stmt_get_result($stmt);
        $row = $result ? mysqli_fetch_assoc($result) : null;

        if ($result instanceof mysqli_result) {
            mysqli_free_result($result);
        }

        mysqli_stmt_close($stmt);

        return $row ?: null;
    } catch (mysqli_sql_exception $e) {
        if ($stmt instanceof mysqli_stmt) {
            try {
                mysqli_stmt_close($stmt);
            } catch (Throwable $ignored) {
            }
        }

        return null;
    }
}

/**
 * Menjalankan prepared statement DML (INSERT/UPDATE/DELETE) dan mengembalikan status keberhasilan.
 */
function executePrepared(mysqli $conn, string $sql, string $types, array $params): bool
{
    $stmt = null;

    try {
        $stmt = mysqli_prepare($conn, $sql);
        if (!$stmt) {
            return false;
        }

        mysqli_stmt_bind_param($stmt, $types, ...$params);
        $result = mysqli_stmt_execute($stmt);

        mysqli_stmt_close($stmt);

        return $result;
    } catch (mysqli_sql_exception $e) {
        if ($stmt instanceof mysqli_stmt) {
            try {
                mysqli_stmt_close($stmt);
            } catch (Throwable $ignored) {
            }
        }

        return false;
    }
}

try {
    $conn = mysqli_connect($host, $user, $pass, $db);

    if (!$conn) {
        sendJson([
            'success' => false,
            'message' => 'Koneksi database gagal',
        ]);
    }

    mysqli_set_charset($conn, 'utf8mb4');
} catch (mysqli_sql_exception $e) {
    sendJson([
        'success' => false,
        'message' => 'Koneksi database gagal',
    ]);
}
