# Smart Medicine Box

Aplikasi Android pemantau kepatuhan minum obat hipertensi untuk lansia dan keluarga yang terhubung dengan kotak obat pintar berbasis ESP32 dan Firebase Realtime Database.

## Fitur Utama

- **Ramah Lansia**: Teks isi minimal 18sp, judul 28–30sp, tombol utama minimal 60dp, kontras tinggi (>= 7:1), setiap ikon memiliki label teks, dan status selalu disertai ikon serta teks.
- **Autentikasi Kustom (PBKDF2)**: Daftar dan masuk menggunakan email dan password yang di-hash dengan PBKDF2WithHmacSHA256 dan salt acak (tanpa Firebase Auth), serta penghubungan Device ID kotak obat (`BOX001`).
- **Beranda**: Menampilkan obat berikutnya berdasarkan jadwal aktif terdekat, ringkasan kepatuhan hari ini, dan tombol notifikasi.
- **Daftar Obat (6 Sekat)**: Pemantauan real-time 6 sekat berwarna (1: Amlodipine/Merah, 2: Captopril/Biru, 3: Lisinopril/Kuning, 4: Valsartan/Ungu, 5: Bisoprolol/Hijau, 6: Hydrochlorothiazide/Oranye).
- **Detail & Edit Obat**: Mengubah nama obat, dosis, waktu minum (pemilih waktu besar +24 jam), stok, dan status alarm pengingat suara.
- **Riwayat Obat & Foto Bukti**: Menampilkan riwayat pengambilan obat (`taken`/`missed`) secara real-time, mendekode foto bukti Base64 JPEG dari ESP32-CAM, dan memperbesar foto saat diketuk.
- **Notifikasi Lokal & Foreground Service**: Listener latar belakang pada `history` dan jadwal obat dengan channel notifikasi khusus (`POST_NOTIFICATIONS` Android 13+).
- **Mode Data Contoh**: Ketuk judul **Profil** sebanyak 5 kali untuk mengisi 6 data obat dan 5 data riwayat contoh ke Firebase.
- **Penanganan Offline**: Menampilkan banner "Tidak ada internet" tanpa crash saat koneksi terputus.

## Struktur Firebase Realtime Database

```json
{
  "users": {
    "email_dengan_koma": {
      "name": "Budi Santoso",
      "email": "budi.santoso@email.com",
      "passwordHash": "<PBKDF2-Base64>",
      "salt": "<Salt-Base64>",
      "deviceId": "BOX001"
    }
  },
  "boxes": {
    "BOX001": {
      "meds": {
        "slot1": {
          "name": "Amlodipine",
          "type": "Obat Hipertensi",
          "dosage": "1 kali sehari",
          "time": "07:00",
          "stock": 10,
          "alarm": true,
          "slot": 1
        }
      },
      "history": {
        "-PushId": {
          "medName": "Amlodipine",
          "slot": 1,
          "status": "taken",
          "timestamp": 1733100000000,
          "photo": "<Base64 JPEG>"
        }
      },
      "status": {
        "online": true,
        "lastSeen": 1733100000000
      }
    }
  }
}
```

## Cara Menjalankan

1. Clone repositori ini:
   ```bash
   git clone https://github.com/NagataRafi/Smart-Medicine-Box.git
   ```
2. **Catatan Penting (`google-services.json`)**: File `app/google-services.json` tidak disertakan di repositori demi keamanan. Anda harus membuat proyek Firebase Anda sendiri, mengaktifkan **Firebase Realtime Database**, mendaftarkan package `com.nagata.smartmedicinebox`, lalu mengunduh `google-services.json` dan menaruhnya di folder `app/`.
3. Buka proyek di Android Studio (Min SDK 29, Kotlin DSL).
4. Lakukan Gradle Sync dan jalankan aplikasi pada perangkat atau emulator Android.
