# CBT Kiosk Android (CBT SMKDT)

Aplikasi **Kiosk Browser untuk ujian CBT (Computer Based Test)** sekolah. Perangkat
Android dikunci dalam mode kiosk saat ujian berlangsung — siswa hanya bisa mengakses
halaman ujian, tidak bisa keluar, membuka aplikasi lain, atau menekan tombol navigasi.

Siswa login sekali dengan **ID yayasan** (disimpan lokal). Tombol "Start Ujian" hanya
aktif saat sesi ruang siswa itu dibuka di portal. Selama sesi masih aktif, keluar dari
kiosk butuh password pengawas dari backend; setelah sesi berakhir, exit tanpa password.
Kiosk tidak pernah lepas sendiri, jadi siswa yang telat tetap bisa melanjutkan ujian.

> Package: `com.sekolah.kioskcbt` · Min SDK 26 (Android 8.0) · Target SDK 34 (Android 14)

---

## Fitur

- **Splash / bootstrap** — cek config + refresh password exit dari API saat startup.
- **Login siswa** — ID yayasan divalidasi ke API sesi-ruangan, disimpan sebagai profil.
- **Dashboard** — profil siswa, status server & sesi (dicek tiap 20 detik), tombol
  "Start Ujian" hanya aktif bila sesi dibuka; tombol Keluar untuk ganti akun.
- **Exit sesuai sesi** — tombol exit cek API sesi: berakhir → keluar langsung; masih aktif
  atau server tidak terjangkau → minta password pengawas. Exit tidak me-logout profil.
- **Kiosk mode terkunci** — WebView fullscreen dengan banyak layer anti-escape.
- **Password exit** — dipakai saat sesi masih aktif, maks 3 percobaan, password dari backend
  (kosong/kedaluwarsa saat ujian dimulai = harus menunggu sesi berakhir).
- **Zoom (pinch-to-zoom)** dan **pull-to-refresh** di halaman ujian.
- **Anti screenshot** (`FLAG_SECURE`).

## Arsitektur

Tiga Activity dengan alur linear:

```
MainActivity (Splash) ─▶ SetupActivity ─────────────────────▶ KioskActivity (Exam Lock)
                          │ profil null? → LoginScreen          │
                          │ profil ada?  → DashboardScreen      │ tombol exit → cek sesi:
                          │   Start aktif bila terkunci=true    │  berakhir    ─▶ Setup (tanpa password)
                          └─────────────────────────────────────┘  masih aktif ─▶ password ─▶ Setup
```

### Struktur source

```
app/src/main/java/com/sekolah/kioskcbt/
├── KioskApp.kt                    # Application singleton
├── MainActivity.kt                # Splash + refresh password dari API
├── data/
│   ├── AppConfig.kt               # URL API terpusat
│   ├── BackendApi.kt              # HTTP client (HttpURLConnection)
│   ├── ConfigStore.kt             # SharedPreferences + activity log
│   ├── KioskConfig.kt             # Data class config lokal
│   └── KioskSettings.kt           # Data class response API
├── security/
│   ├── LockTaskManager.kt         # Lock Task Mode handler
│   └── KioskDeviceAdminReceiver.kt
├── webview/
│   └── KioskWebView.kt            # WebView terkunci (zoom + anti-back)
├── setup/
│   └── SetupActivity.kt
├── kiosk/
│   └── KioskActivity.kt           # Kiosk mode + multi-layer anti-escape
└── ui/
    ├── theme/Theme.kt             # Material3 theme (navy/indigo)
    └── screens/
        ├── SplashScreen.kt
        ├── LoginScreen.kt         # Login ID yayasan
        ├── DashboardScreen.kt     # Landing page + status sesi
        ├── KioskScreen.kt         # WebView + exit button + pull-to-refresh
        └── UnlockScreen.kt        # Dialog password
```

---

## Layer Anti-Escape (Kiosk Lock)

```
Layer 1: Lock Task Mode            (Android system level; penuh bila Device Owner)
Layer 2: excludeFromRecents        (tidak tampil di recent apps)
Layer 3: onPause → moveTaskToFront (gesture swipe-up → app paksa kembali)
Layer 4: onStop → re-launch        (failsafe)
Layer 5: onUserLeaveHint → refocus
Layer 6: onWindowFocusChanged → refocus
Layer 7: onKeyDown → blokir HOME/BACK/APP_SWITCH/MENU/ASSIST
Layer 8: Immersive sticky mode     (system bars tersembunyi)
```

> Tanpa **Device Owner**, beberapa layer bisa lolos pada ROM tertentu (MIUI/OneUI, dll).
> Dengan Device Owner (`adb shell dpm set-device-owner com.sekolah.kioskcbt/.security.KioskDeviceAdminReceiver`),
> semua layer aktif penuh dan perangkat benar-benar terkunci.

---

## API Contract

### Sesi ruang siswa

```http
GET https://cbt.smkdata.sch.id/api/sesi-ruangan/siswa/{idYayasan}
Accept: application/json
```

```json
{
  "success": true,
  "data": {
    "siswa": { "id": 1248, "idperson": "230186", "nama": "..." },
    "paket_ujian": { "id": 7, "nama": "ASAS Ganjil" },
    "waktu_server": "2026-12-17T12:24:02+07:00",
    "terkunci": false,
    "alasan": "tidak_ada_sesi_hari_ini",
    "sesi": []
  }
}
```

- `terkunci=true` → Start Ujian aktif / exit butuh password.
- `terkunci=false` → Start mati / exit tanpa password.
- HTTP 404 → ID yayasan tidak terdaftar.

### Password exit (saat sesi aktif)

```http
GET https://cbt.smkdata.sch.id/api/kiosk/settings
Accept: application/json
```

```json
{
  "success": true,
  "data": {
    "exit_password": "string",
    "password_expires_at": "2026-09-28T14:30",
    "is_expired": false
  }
}
```

- Format waktu: `yyyy-MM-dd'T'HH:mm` (timezone **Asia/Jakarta**).
- URL dapat diganti di `data/AppConfig.kt`.

---

## Build

Prasyarat: **JDK 17**, **Android SDK 34**.

```bash
# set path SDK
echo "sdk.dir=/path/to/Android/Sdk" > local.properties

# build debug
./gradlew :app:assembleDebug

# hasil APK
# app/build/outputs/apk/debug/app-debug.apk
```

Install ke device:

```bash
adb install app/build/outputs/apk/debug/app-debug.apk
```

---

## Catatan

- Ini adalah rekonstruksi ulang source Kotlin dari APK hasil decompile, dengan
  perbaikan keamanan (non-debuggable release, timeout API diperbaiki, device admin
  di-harden) dan UI landing page yang diperbarui.
- Kredensial: file `local.properties`, keystore (`*.jks`/`*.keystore`) **tidak**
  di-commit (lihat `.gitignore`).
