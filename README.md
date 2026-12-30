# SiagaRujuk

Aplikasi Android (Kotlin + Jetpack Compose) untuk konsultasi gawat darurat antar-fasilitas: petugas puskesmas mengirim data pasien ke dokter rujukan, dan antrean tetap jalan walau sinyal lemah. Tugas besar PAB, Informatika UII, kelompok kukakang.

> **Semua data adalah simulasi.** Tidak ada pasien nyata, tidak ada NIK, dan tidak ada server. Pengiriman, video call, dan balasan dokter otomatis hanya ditiru di dalam aplikasi, yang bahkan tidak meminta izin internet. Aturan triase disederhanakan untuk tugas. Ini prototipe edukatif, **bukan alat klinis**, dan bukan pengganti SPGDT/119.

## Fitur

- Login dengan ID Pegawai dan password untuk tiga peran: petugas, dokter, dan admin.
- Admin: dasbor, kelola pengguna dan faskes, arsip kasus, dan log aktivitas. Admin tidak bisa mengubah isi klinis.
- Formulir per kategori (stroke, nyeri dada, trauma, ibu & bayi) dengan triase MERAH/KUNING/HIJAU yang dihitung langsung.
- Antrean kirim offline-first: data kasus dikirim dulu, lampiran menyusul, yang gagal diulang otomatis.
- Rantai kontak: video call (simulasi) → klip video → voice note → catatan teks.
- Kotak masuk dokter terurut prioritas, balasan dengan keputusan rujuk, dan notifikasi.

## Build dan jalankan

Kebutuhan: Android Studio yang mendukung AGP 9.4, Android SDK 37, dan perangkat atau emulator Android 8.0 (API 26) ke atas. Build pertama memerlukan internet untuk mengunduh dependensi.

Cara termudah: buka folder ini di Android Studio, tunggu Gradle sync, lalu tekan **Run**. Dari terminal (di Windows PowerShell pakai `.\gradlew`):

```bash
./gradlew installDebug           # build dan pasang ke perangkat yang tersambung
./gradlew test                   # unit test
./gradlew connectedAndroidTest   # test di emulator
```

Sebelum `connectedAndroidTest`, pastikan layar emulator menyala dan tidak terkunci. Perintah ini dapat menghapus aplikasi beserta datanya dari emulator.

## Cara demo

Akun demo tertera di layar masuk; ketuk untuk mengisi otomatis: `PTG-001` / `petugas123`, `DOK-001` / `dokter123`, `ADM-001` / `admin123`.

**Alur dokter.** Urutannya penting: balasan otomatis hanya berjalan saat petugas sedang masuk, jadi muat data contoh dari akun admin lalu langsung masuk sebagai dokter agar kasusnya tidak keburu terjawab.

1. Masuk sebagai **admin**, lalu tekan **Muat data contoh** di bagian bawah dasbor untuk memuat 10 kasus fiktif.
2. **Pengaturan (ikon roda gigi) → Keluar**, lalu masuk sebagai **dokter**.
3. Buka kasus teratas, isi saran dan keputusan, lalu kirim balasan.
4. **Pengaturan → Keluar**, masuk sebagai **petugas**, lalu buka kasus yang sama untuk melihat balasannya (gulir bila perlu). Kasus yang belum dijawab akan dibalas otomatis setelah sekitar 10–30 detik.

**Alur petugas dengan sinyal buruk.**

1. Sebagai petugas, pilih **Pengaturan → Simulasi jaringan → Lemah** atau **Offline**.
2. Buat kasus lewat **Kasus Baru → Simpan & Kirim**, lalu tekan **Mulai video call**. Panggilan gagal dan rantai berpindah ke klip video, voice note, lalu catatan teks.
3. Kembalikan ke **Normal**. Antrean yang tertahan langsung dicoba lagi.

**Alur admin.**

1. Masuk sebagai admin, buka **Pengguna → Tambah pengguna**, lalu coba masuk dengan akun baru itu.
2. Nonaktifkan akun tersebut dan coba masuk lagi: login ditolak.
3. Buka **Kasus** untuk mengarsipkan kasus yang sudah dibalas, lalu lihat semuanya tercatat di **Log aktivitas**.

Untuk mengulang demo, pakai **Hapus semua data uji** di dasbor admin. Akun, faskes, dan log tetap tersimpan.

Bila balasan otomatis tidak kunjung datang setelah demo berulang, kuota kerja latar Android mungkin habis:

```bash
adb shell cmd jobscheduler reset-execution-quota -u 0 com.kukakang.siagarujuk
```

## Dokumentasi

- [Aturan dan struktur proyek](app/src/docs/CLAUDE.md)
- [Milestone dan catatan keputusan](app/src/docs/MILESTONES.md)
- [Aturan triase dan sumbernya](app/src/docs/TRIAGE_SPEC.md)
- [Teks layar dan data contoh](app/src/docs/UI_AND_SEED.md)
- [Bahan prototype Figma](app/src/docs/FIGMA.md)
