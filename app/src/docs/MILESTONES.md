# Rencana Milestone — SiagaRujuk

Kerjakan **satu milestone per sesi Claude Code** (kuota Pro terbatas). Di akhir tiap sesi: `./gradlew test` hijau, commit, dan perbarui centang 2.2 di lembar kerja.
Tips hemat kuota: mulai dengan plan mode, jangan membaca seluruh repo, sebutkan file target, dan tutup sesi bila konteks sudah panjang.

## M0 — Setup proyek
- Proyek Compose (Material 3), minSdk 26, targetSdk terbaru, Kotlin DSL + `libs.versions.toml`.
- Dependensi: Compose BOM, Navigation Compose, Lifecycle ViewModel Compose, Room (+KSP), DataStore, WorkManager, CameraX, Coroutines, JUnit, MockK atau fake manual, Compose UI test.
- Struktur paket sesuai `CLAUDE.md`, tema dengan warna triase.
- **Selesai bila:** aplikasi membuka layar kosong "SiagaRujuk", `./gradlew test` hijau.

## M1 — Domain dan test (tanpa UI)
- Model (`ConsultationCase`, `Attachment`, …), enum, `EmergencyAssessment` + 4 subclass, `TriageRules`, `validateVitals()`.
- `CommunicationChannel` + 3 implementasi simulasi dan `ContactChainUseCase`.
- Test: semua 18 kasus di `TRIAGE_SPEC.md`, `FallbackChainTest` (video gagal → klip → voice note → teks).
- **Selesai bila:** semua test domain hijau. Centang: Kotlin dasar, OOP, unit test.

## M2 — Data (Room, Repository, Fake service, DataStore)
- Entity/DAO/Database (5 tabel), `RoomConsultationRepository` (`internal`), `InMemoryConsultationRepository`.
- `RemoteConsultationService`, `FakeRemoteConsultationService` (jeda dan kegagalan acak yang bisa diatur), `OfflineRemoteConsultationService`.
- `UserPrefsDataStore` (peran, mode hemat data, batas klip).
- **Selesai bila:** test repository (in-memory dan Room instrumented ringan) hijau. Centang: Room, DataStore, Repository, Coroutines.

## M3 — Navigasi dan layar petugas inti
- `AppNavHost` + `Routes`, `RoleSelectScreen`, `HomeScreen`, `CategorySelectScreen`, `CaseFormScreen` + `CaseFormViewModel`.
- Kartu triase hidup di formulir, simpan ke Room dengan status antre.
- **Selesai bila:** bisa membuat kasus tiap kategori dan melihatnya di beranda. `CaseFormScreenTest` hijau. Centang: Compose, Navigation, MVVM, StateFlow.
- **Catatan keputusan M3:**
  - `CaseFormScreenTest` tetap di `androidTest` dan butuh emulator dengan layar menyala dan tidak terkunci (bila layar mati, semua test gagal dengan "No compose hierarchies found").
  - **Keterbatasan lencana "Data belum lengkap":** hanya mendeteksi isian wajib yang nilainya kosong (angka, jam, pilihan tanpa nilai awal). Checkbox yang tidak dicentang dan "Kesadaran" (nilai awal Sadar) dianggap sudah terisi, sehingga "belum dinilai" tidak bisa dibedakan dari "tidak ada".
  - Status jaringan di beranda (`UI_AND_SEED.md`) ditunda ke M4.

## M4 — Antrean kirim dan notifikasi
- `SyncWorker` (kirim data kecil dulu, lampiran menyusul), kebijakan ulang, status kasus.
- Status jaringan di beranda (ikon + teks: Online, Sinyal lemah, Offline), ditunda dari M3.
- `NotificationHelper`, izin `POST_NOTIFICATIONS`, `PermissionHandler`.
- **Selesai bila:** dengan `OfflineRemoteConsultationService` kasus tetap antre, dengan Fake tersinkron, notifikasi status kirim muncul. Centang: WorkManager, Notification.
- **Catatan keputusan M4:**
  - Notifikasi balasan dokter pindah ke M6 bersama balasan templated. Permission runtime dicentang di M5 setelah kamera dan mikrofon ada.
  - "Sinyal lemah" = tersambung tetapi belum tervalidasi, atau perkiraan unduh < 500 kbps (asumsi tim).
  - Indikator beranda membaca jaringan perangkat, sedangkan hasil kirim mengikuti `NetworkMode` simulasi (default Normal), sehingga keduanya bisa berbeda.

## M5 — Lampiran dan rantai komunikasi
- `CaptureScreen` (CameraX foto, rekam klip dengan batas ~2 menit dan hitung mundur, voice note).
- `ContactChainScreen` menampilkan tahap, status, tombol Lewati. Kompres lampiran bila mode hemat data aktif.
- **Selesai bila:** rantai berjalan end-to-end dengan kegagalan simulasi. Centang: CameraX, permission, interface.
- **Catatan keputusan M5:**
  - Tahap dijalankan satu per satu lewat `ContactChainUseCase.runStage()`, karena klip dan voice note menunggu petugas merekam.
  - Video call gagal bila `NetworkMode` ≠ Normal **atau** jaringan perangkat bukan Online, sehingga fallback bisa didemokan dengan mode pesawat sebelum `SettingsScreen` ada.
  - Rekaman yang gagal terkirim tetap di antrean `SyncWorker`; rantai lanjut ke tahap yang lebih ringan.
  - Catatan teks = ringkasan otomatis dari data kasus, tanpa kolom ketik. Samakan dengan `toSummaryText()` di M6.
  - Mode hemat data: foto maks. 1280 px (JPEG 70), klip direkam dengan kualitas SD. Voice note memakai batas durasi klip.
  - Belum bisa sampai M6: mengubah hemat data/batas klip dari aplikasi, dan membuka lagi rantai kontak dari beranda.

## M6 — Sisi dokter dan polesan
- Balasan dokter templated 10–30 detik dan notifikasi balasan (dipindah dari M4), pilihan `NetworkMode` di `SettingsScreen`.
- `DoctorInboxScreen` (terurut triase lalu waktu tunggu, lambda/HOF di `DoctorInboxViewModel`), `DoctorCaseScreen` (saran + keputusan rujuk), `CaseDetailScreen` dengan `AnimatedVisibility`, `toSummaryText()` + tombol salin, `SettingsScreen`.
- **Selesai bila:** alur petugas → dokter → notifikasi balasan jalan. Centang: LazyColumn, MVVM (`DoctorInboxViewModel`), animasi, extension.

- **Dibagi dua, keduanya selesai.** M6a: `SettingsScreen`, `NetworkMode`, balasan simulasi + notifikasi, data contoh, `CaseDetailScreen` versi dasar. M6b: `DoctorInboxScreen`, `DoctorCaseScreen`, panel lampiran beranimasi, `toSummaryText()` + salin, notifikasi "Kasus baru masuk".
- **Catatan keputusan M6a:**
  - "Perlu data tambahan" dibalas bila isian wajib kosong dan triase bukan MERAH; MERAH selalu "segera rujuk". Di data contoh hanya B-03.
  - Status jaringan di layar = yang terburuk antara perangkat dan mode simulasi, dengan tanda "(simulasi)" bila berasal dari mode.
  - Mode Lemah: lampiran > 2 MB gagal 80% (asumsi tim).
  - Notifikasi data contoh digabung menjadi satu ringkasan yang diperbarui di tempat.
  - Jeda balasan 10–30 detik memakai jadwal WorkManager. Saat aplikasi tertutup, Android bisa menundanya bila kuota kerja latar habis; untuk demo berulang: `adb shell cmd jobscheduler reset-execution-quota -u 0 com.kukakang.siagarujuk`.
- **Catatan keputusan M6b:**
  - Balasan simulasi dijeda selama peran aktif Dokter dan dijadwalkan lagi saat kembali ke Petugas. Untuk demo: pindah ke Dokter dulu, baru "Muat data contoh".
  - Maksimal satu balasan per kasus: balasan manual membatalkan balasan simulasi, dan database menolak balasan kedua.
  - Peran mengikuti notifikasi yang diketuk. Kasus yang sudah menunggu saat pindah ke Dokter diringkas dalam satu notifikasi.
  - `toSummaryText()` hanya memuat alias, kategori, triase, dan isian klinis.
  - Tabel 2.2: rantai lambda ada di `DoctorInboxViewModel`; `CaseListScreen` diganti `HomeScreen` karena tidak pernah ada.

## M7 — Pengujian akhir dan dokumentasi
- Jalankan semua test, uji tanpa jaringan, uji tiap izin ditolak, periksa daftar 2.2, kumpulkan tangkapan layar untuk expo.
- Perbarui lembar kerja (link repo, centang akhir) dan samakan prototype Figma PAIM.
- **Selesai bila:** semua kotak 2.2 ☑ atau diberi alasan tertulis.

## Pengembangan lanjutan (disepakati 30 Des 2026, tenggat 2 Jan 2027)
Tujuannya melengkapi fitur (login, kelola data oleh admin, log aktivitas) dan memperbarui tampilan. Semua cakupan di bawah dikerjakan tanpa dipangkas. Keputusan M7 "kode final, tanpa fitur baru" tidak berlaku lagi.

| Milestone | Target |
| --- | --- |
| M8 | 30 Des |
| M9 | 31 Des |
| M10 | 31 Des – 1 Jan |
| M11 | 1 Jan, pengumpulan 2 Jan |

## M8 — Akun, login, dan data induk
- Model `UserAccount`, `Faskes`, `ActivityLog`; `UserRole.ADMIN`; tabel `user_account`, `faskes`, `activity_log` (database v3).
- `AccountRepository` + dua implementasi, `PasswordHasher` (hash + salt), `LoginUseCase`.
- `LoginScreen` menggantikan `RoleSelectScreen`. Sesi tersimpan di DataStore, tombol "Keluar" di Pengaturan.
- Kasus mencatat `createdBy` dan `faskesId`; balasan mencatat `doctorId`.
- Akun dan faskes demo dibuat otomatis saat database masih kosong. Log mencatat masuk, keluar, kasus dibuat, dan balasan dokter.
- **Selesai bila:** ketiga peran bisa masuk, sesi bertahan setelah aplikasi ditutup, akun nonaktif ditolak, dan test login, hash, serta repository hijau.
- **Status: selesai 30 Des 2026** (140 unit test dan 31 test emulator hijau).
- **Keputusan M8:**
  - Skema berubah dengan migrasi destruktif: data uji lama di emulator terhapus.
  - Balasan simulasi hanya berjalan saat petugas sedang masuk. Dengan begitu, data contoh yang dimuat admin tidak terjawab sebelum dokter sempat masuk.
  - Notifikasi hanya membuka kasus bila perannya sama dengan pengguna yang masuk. Peran tidak lagi berganti otomatis saat notifikasi diketuk.
  - Pesan gagal masuk tidak menyebut bagian mana yang salah: "ID Pegawai atau password salah".

## M9 — Admin
- Dasar tema baru (warna, tipografi, ikon, komponen bersama) dibuat lebih dulu, supaya layar admin tidak dikerjakan dua kali.
- `AdminDashboardScreen`, `UserManagementScreen`, `UserFormScreen`, `FaskesManagementScreen`, `AdminCaseScreen`, `ActivityLogScreen`.
- "Muat data contoh" dan "Hapus semua data uji" pindah dari Pengaturan ke dasbor admin. Hapus data uji tidak menghapus akun, faskes, dan log.
- Kasus yang diarsipkan hilang dari beranda dan kotak masuk, tetapi bisa dipulihkan. Hanya kasus DIBALAS yang bisa diarsipkan.
- **Selesai bila:** semua alur kelola data jalan, admin aktif terakhir terlindungi, tiap perubahan tercatat di log, dan test ViewModel admin hijau.
- **Status: selesai 30 Des 2026** (149 unit test dan 32 test emulator hijau, alur admin dicoba di emulator).
- **Keputusan M9:**
  - Jenis faskes tidak bisa diubah selama masih dipakai akun, karena petugas harus di puskesmas dan dokter di rumah sakit.
  - Faskes nonaktif tidak bisa dipilih untuk akun baru; akun lama yang terhubung tetap bisa masuk.
  - Tiap peran hanya bisa membuka layarnya sendiri (`isAllowed()` di `AppNavHost.kt`).
  - Hitungan dasbor hanya untuk kasus aktif; arsip ditampilkan terpisah.

## M10 — Pembaruan tampilan petugas dan dokter
- Terapkan tema baru ke semua layar, termasuk kamera dan rantai kontak (lihat `UI_AND_SEED.md`).
- Beranda dan kotak masuk: ringkasan jumlah, saringan, garis warna triase. Formulir: bagian terpisah dan kartu triase tetap di atas. Detail kasus: linimasa status.
- **Selesai bila:** semua layar memakai komponen yang sama, UI test hijau, dan terbaca pada ukuran huruf besar.
- **Status: selesai 30 Des 2026** (153 unit test dan 34 test emulator hijau; dicoba pada huruf 1,5× dan mode gelap).
- **Keputusan M10:**
  - Kartu triase di formulir dibuat ringkas karena selalu terlihat; daftar "Belum diisi" ikut tergulir di bawahnya.
  - Balasan dokter tampil di atas linimasa status, karena itu yang paling ditunggu petugas.
  - Garis tepi tebal hanya untuk kasus MERAH yang belum dibalas.
  - Nama pada kasus dan balasan diambil dari `Directory`; balasan tanpa `doctorId` ditulis "Balasan simulasi".

## M11 — Uji akhir dan pengumpulan
- Semua test, uji manual ketiga peran, uji tanpa jaringan, uji izin ditolak.
- Perbarui README, hapus catatan "belum diimplementasikan" di lembar kerja, samakan `.docx`, ambil tangkapan layar, buat prototype Figma, isi link repo dan identitas tim.
- **Selesai bila:** dokumen sama dengan kode dan semua bahan pengumpulan lengkap.

## Hal yang dibuat terakhir (jangan sebelum M6)
Ekspor ringkasan lanjutan, animasi tambahan, dan ikon/branding.
