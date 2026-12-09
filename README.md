# GoPay Soundbox Listener

Aplikasi Soundbox / Speaker Notifikasi Android native (Kotlin + Jetpack Compose) untuk membacakan transaksi pembayaran masuk dari **GoPay Merchant** (`com.gojek.gopaymerchant`) secara *real-time* menggunakan suara Bahasa Indonesia (*Text-to-Speech*).

Dirancang khusus agar stabil berjalan terus-menerus di **Android 13+ / MIUI 14** tanpa berhenti diam-diam setelah idle lama.

## Fitur Utama

### 1. Keandalan Anti-Mati 4 Lapis & Anti-Terlewat
- **Persistent Foreground Service (`START_STICKY`)**: Menjaga proses tetap hidup dengan notifikasi berprioritas rendah dan *heartbeat* tiap 60 detik untuk memicu `requestRebind()` jika `NotificationListenerService` terputus.
- **Catch-Up Otomatis Saat Reconnect**: Ketika listener tersambung kembali setelah jeda pemutusan singkat, `CatchUpPolicy` memindai notifikasi aktif GoPay Merchant yang masuk selama jeda tersebut (maksimal 15 menit terakhir sejak *heartbeat* terakhir) dan langsung membacakannya tanpa mengulang transaksi lama.
- **Auto-Restart `onTaskRemoved()`**: Jika aplikasi terhapus dari *Recent Apps*, service menjadwalkan `AlarmManager` 1,5 detik untuk menghidupkan ulang layanan secara otomatis.
- **WorkManager Watchdog (15 Menit) & BootReceiver**: Lapisan cadangan untuk menghidupkan ulang service setelah HP restart, update aplikasi, atau pembatasan latar belakang sistem.

### 2. Self-Healing Audio & TTS Engine
- **Antrean Suara Sekuensial (`Channel.UNLIMITED`)**: Transaksi yang masuk bersamaan dibacakan berurutan tanpa saling memotong.
- **Auto-Recovery TTS**: Dilengkapi *mutex* inisialisasi, `PARTIAL_WAKE_LOCK` saat layar mati, `AudioFocus`, serta *watchdog* 15 detik yang otomatis me-reset dan menginisialisasi ulang `TextToSpeech` jika engine mengalami error atau *hang*.
- **Nada Pembuka Sintetis (`AudioTrack`)**: Pilihan *Efek Koin Emas (Gopay Chime)*, *Nada Bell Ringkas*, atau *Tanpa Nada*.
- **Kontrol Audio Lengkap**: Pilihan karakter suara (Wanita/Pria), slider volume minimal (*auto-boost* saat mode senyap), kecepatan bicara, nada (*pitch*), dan opsi ulangi 2x saat sekitar bising.

### 3. Parser Akurat & Anti *False Positive*
- Memvalidasi isi `title` & `text`/`BigTextStyle` (tidak mengandalkan `channelId` semata, karena GoPay Merchant memakai `promotional_notifications` untuk pembayaran maupun pencairan dana).
- Mengabaikan otomatis notifikasi *group summary* (`FLAG_GROUP_SUMMARY`), pencairan dana (*"Pencairan dana berhasil"*), refund, transaksi gagal, maupun promo.
- Deduplikasi persisten (`DeduplicationStore`) berbasis `notificationKey + whenTime` dan jendela pembaruan cepat 3 detik.

### 4. Antarmuka 3 Tab
- **Beranda**: Status izin & koneksi speaker, tombol *Tes Suara Sekarang*, *Simulasi Masuk*, *Rekoneksi*, ringkasan pemasukan harian, dan riwayat transaksi dari SQLite dengan tombol putar ulang.
- **Kustomisasi**: Editor format kalimat TTS dengan variabel dinamis (`{nominal}`, `{pengirim}`, `{waktu}`, `{aplikasi}`, `{pesan}`), pratinjau langsung, dan filter kata kunci.
- **Pengaturan**: Konfigurasi karakter suara, *chime*, volume/kecepatan/pitch, kontrol tambahan, serta *Checklist Anti-Mati MIUI 14* dan *Log Diagnostik*.

## Cara Build

### Prasyarat
- JDK 17
- Android SDK (API 35)
- `local.properties` berisi `sdk.dir=<path-ke-Android-Sdk>`

### Build Debug & Unit Test
```bash
./gradlew testDebugUnitTest assembleDebug
```

### Build Signed Release APK
1. Salin `keystore.properties.example` menjadi `keystore.properties` (atau gunakan keystore Anda sendiri) dan isi kredensialnya.
2. Jalankan:
```bash
./gradlew assembleRelease
```
Output APK berada di `app/build/outputs/apk/release/app-release.apk`.

## Panduan Pengaturan di HP Xiaomi / MIUI 14
Agar aplikasi tidak pernah dimatikan oleh sistem:
1. Aktifkan **Akses Notifikasi** untuk *GoPay Soundbox Reader*.
2. Aktifkan **Izin Notifikasi** (Android 13+).
3. Atur baterai ke **Tidak ada pembatasan (*No restrictions*)**.
4. Aktifkan **Mulai Otomatis (*Autostart*)** di pengaturan MIUI dan **kunci (gembok)** aplikasi di *Recent Apps*.
5. Di pengaturan notifikasi aplikasi **GoPay Merchant**, biarkan *Tampilkan notifikasi* tetap **Aktif** (Anda boleh menonaktifkan suara/getarnya agar tidak bentrok dengan suara Soundbox).

## Lisensi

Proyek ini dilisensikan di bawah [MIT License](LICENSE).
