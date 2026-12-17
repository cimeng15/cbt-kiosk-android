package com.sekolah.kioskcbt.data

/**
 * Response pengaturan dari backend (lihat [BackendApi.fetchSettings]).
 *
 * Direkonstruksi dari `KioskSettings.java` (compiled from BackendApi.kt).
 *
 * @param exitPassword Password keluar dari server.
 * @param expiresAt    Timestamp (millis) hasil parsing `password_expires_at`.
 * @param isExpired    Flag kedaluwarsa sesuai kata server.
 */
data class KioskSettings(
    val exitPassword: String,
    val expiresAt: Long,
    val isExpired: Boolean,
)

/**
 * Response `GET /api/sesi-ruangan/siswa/{idYayasan}` (lihat [BackendApi.fetchSesiSiswa]).
 *
 * @param terkunci `true` bila siswa sedang punya sesi ujian aktif → kiosk wajib aktif.
 * @param alasan   Kode alasan dari server, mis. `tidak_ada_sesi_hari_ini`.
 */
data class SesiSiswa(
    val nama: String,
    val terkunci: Boolean,
    val alasan: String,
)
