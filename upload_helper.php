<?php

/**
 * Mengunggah file gambar ke folder uploads dan mengembalikan nama file baru.
 * Jika tidak ada file baru atau validasi gagal, mengembalikan $oldFile.
 */
function uploadGambar(string $fieldName, ?string $oldFile = null): ?string
{
    if (!isset($_FILES[$fieldName]) || $_FILES[$fieldName]['error'] === UPLOAD_ERR_NO_FILE) {
        return $oldFile;
    }

    if ($_FILES[$fieldName]['error'] !== UPLOAD_ERR_OK) {
        return $oldFile;
    }

    $allowedExt = ['jpg', 'jpeg', 'png', 'webp'];
    $maxSize = 2 * 1024 * 1024; // 2 MB

    $fileName = (string) ($_FILES[$fieldName]['name'] ?? '');
    $tmpName = (string) ($_FILES[$fieldName]['tmp_name'] ?? '');
    $fileSize = (int) ($_FILES[$fieldName]['size'] ?? 0);
    $ext = strtolower(pathinfo($fileName, PATHINFO_EXTENSION));

    if (!in_array($ext, $allowedExt, true)) {
        return $oldFile;
    }

    if ($fileSize <= 0 || $fileSize > $maxSize) {
        return $oldFile;
    }

    $uploadDir = __DIR__ . '/uploads/';
    if (!is_dir($uploadDir) && !mkdir($uploadDir, 0755, true) && !is_dir($uploadDir)) {
        return $oldFile;
    }

    $newName = 'produk_' . time() . '_' . random_int(1000, 9999) . '.' . $ext;
    $target = $uploadDir . $newName;

    if (move_uploaded_file($tmpName, $target)) {
        return $newName;
    }

    return $oldFile;
}

/**
 * Menghapus file gambar produk dari folder uploads jika ada.
 */
function hapusGambar(?string $fileName): void
{
    if (empty($fileName)) {
        return;
    }

    $safeName = basename($fileName);
    $filePath = __DIR__ . '/uploads/' . $safeName;

    if (is_file($filePath)) {
        unlink($filePath);
    }
}
