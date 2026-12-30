# Draf Lembar Kerja Proyek Akhir PAB: SiagaRujuk

Dec 11, 2026 · @Syarif

## 1. Identitas Tim

Lima anggota mengisi nama, NIM, dan satu peran utama; peran di bawah usulan pembagian sesuai contoh di lembar kerja.

**Nama kelompok:** kukakang

| No. | Nama lengkap | NIM | Peran |
| --- | --- | --- | --- |
| 1 | Syarif Hidayatullah | 24523166 | Penanggung jawab UI/Compose (layar petugas, dokter, dan admin) |
| 2 | Irham Malik Taufik | 24523030 | Penanggung jawab ViewModel/logika (form, triase, rantai komunikasi, login) |
| 3 | Hilman Al Dwinov | 24523216 | Penanggung jawab data (Room, Repository, layanan Fake, DataStore) |
| 4 | Nabil | 24523 \[lengkapi\] | Penanggung jawab testing dan WorkManager/notifikasi |
| 5 | \[isi\] | \[isi\] | Penanggung jawab dokumentasi dan prototype Figma (PAIM) |

## 2.1 Persyaratan OOP

Desain OOP berpusat pada tiga hal: saluran komunikasi yang bisa saling menggantikan (interface), aturan triase yang berbeda per kategori kasus (inheritance), dan sumber data yang bisa ditukar antara Room dan versi simulasi. Nama class di tabel ini harus sama persis dengan Class Diagram (7.6).

| Konsep OOP | Nama class / file | Alasan (satu kalimat) |
| --- | --- | --- |
| Interface | `CommunicationChannel` (`domain/channel/CommunicationChannel.kt`) | Satu kontrak untuk semua cara menghubungi dokter agar rantai fallback bisa mencoba saluran secara berurutan tanpa tahu jenisnya. |
| Implementasi konkret #1 | `VideoCallChannel` (`domain/channel/VideoCallChannel.kt`) | Mensimulasikan video call dan gagal bila syarat jaringan tidak terpenuhi, sehingga alur fallback bisa didemokan. |
| Implementasi konkret #2 | `VideoClipChannel` (`domain/channel/VideoClipChannel.kt`) | Mengirim klip video penjelasan (batas 1–3 menit, default 2) lewat antrean unggah saat video call tidak memungkinkan. |
| Implementasi konkret #3 | `VoiceNoteChannel` (`domain/channel/VoiceNoteChannel.kt`) | Saluran paling ringan yang masih bisa menyampaikan penjelasan lisan ketika video tidak bisa dikirim. |
| Implementasi konkret #4 | `TextNoteChannel` (`domain/channel/TextNoteChannel.kt`) | Saluran terakhir: catatan teks yang tetap masuk antrean saat video call, klip, dan voice note gagal. |
| Interface (sumber data) | `ConsultationRepository` (`domain/repository/ConsultationRepository.kt`) | Memisahkan ViewModel dari asal data supaya layar tidak berubah ketika sumber data diganti. |
| Implementasi konkret #1 | `RoomConsultationRepository` (`data/repository/RoomConsultationRepository.kt`) | Penyimpanan lokal offline-first yang menjadi sumber kebenaran aplikasi. |
| Implementasi konkret #2 | `InMemoryConsultationRepository` (`data/repository/InMemoryConsultationRepository.kt`) | Data simulasi untuk unit test dan Compose Preview tanpa database. |
| Interface (akun dan data induk) | `AccountRepository` (`domain/repository/AccountRepository.kt`) | Satu kontrak untuk pengguna, faskes, dan log aktivitas sehingga layar login dan admin tidak bergantung pada Room. |
| Implementasi konkret #1 | `RoomAccountRepository` (`data/repository/RoomAccountRepository.kt`) | Menyimpan akun, faskes, dan log di database lokal. |
| Implementasi konkret #2 | `InMemoryAccountRepository` (`data/repository/InMemoryAccountRepository.kt`) | Versi di memori untuk unit test login dan kelola data tanpa database. |
| Interface (layanan jarak jauh) | `RemoteConsultationService` (`data/remote/RemoteConsultationService.kt`) | Menjadi batas antara aplikasi dan "server" sehingga layanan Fake bisa diganti API asli kelak. |
| Implementasi konkret #1 | `FakeRemoteConsultationService` (`data/remote/FakeRemoteConsultationService.kt`) | Mensimulasikan penerimaan kasus dan balasan dokter karena tidak ada backend dan data pasien nyata tidak boleh dipakai. |
| Implementasi konkret #2 | `OfflineRemoteConsultationService` (`data/remote/OfflineRemoteConsultationService.kt`) | Selalu gagal agar perilaku antrean tanpa sinyal bisa diuji dan didemokan. |
| Implementasi konkret #3 | `ModeAwareRemoteConsultationService` (`data/remote/NetworkMode.kt`) | Membaca mode jaringan simulasi (Normal, Lemah, Offline) pada setiap pengiriman, sehingga perubahan di Pengaturan langsung berlaku. |
| Inheritance (base class → subclass) | `EmergencyAssessment` (abstract) → `StrokeAssessment`, `ChestPainAssessment`, `TraumaAssessment`, `MaternalNeonatalAssessment` (`domain/assessment/`) | Setiap kategori punya isian dan aturan triase sendiri, tetapi alur validasi tanda vital dan penyimpanannya sama, jadi diwariskan dari satu base class. |
| Overriding | `calculateTriage()` dan `requiredFields()` di tiap subclass `EmergencyAssessment` | Aturan skor dan daftar isian berbeda per kategori dan dipanggil polimorfik dari `CaseFormViewModel`. |

### Visibility modifier

- `private val _uiState = MutableStateFlow(...)` diekspos sebagai `val uiState: StateFlow<...>` read-only di `CaseFormViewModel`, `CaseListViewModel`, `DoctorInboxViewModel`, `LoginViewModel`, dan ViewModel admin.
- `protected abstract fun validateVitals()` di `EmergencyAssessment`, hanya bisa diimplementasikan subclass dan dipanggil lewat `validate()` yang public.
- `internal` pada `RoomConsultationRepository` dan `RoomAccountRepository` agar detail penyimpanan tidak bocor ke lapisan UI. `AppDatabase` dan `ConsultationDao` bersifat public.

### Null-safety

- Lampiran opsional: `ConsultationCase.attachmentPath: String?` (diturunkan dari lampiran utama) dan `durationMs` dibaca dengan `?.let { ... }` di `AttachmentPanel.kt`.
- Argumen route dibaca dengan `getString(...).orEmpty()` di `AppNavHost`; `requireNotNull` dipakai di `ContactChainUseCase`.
- Nilai tanda vital yang belum diisi bertipe nullable (mis. `Double?` pada `StrokeAssessment`) dan ditangani dengan `?:`. Kode aplikasi tidak memakai `!!`.
- `ConsultationCase.createdBy: String?` dan `DoctorReply.doctorId: String?` bernilai `null` untuk data contoh dan balasan simulasi, lalu ditampilkan dengan teks pengganti lewat `?:`.

## 2.2 Checklist Cakupan Materi

Kotak ☐ diganti ☑ setelah fiturnya benar-benar selesai diimplementasikan. Kolom lokasi menunjuk class atau file tempat topik dipakai.

| Topik | Status | Lokasi (class / file / fungsi) |
| --- | --- | --- |
| Kotlin dasar, null-safety, data class | ☑ | `ConsultationCase`, `Attachment` (`domain/model/`) |
| OOP: interface, abstract class, inheritance | ☑ | `CommunicationChannel`, `EmergencyAssessment` (lihat 2.1) |
| Lambda dan higher-order function | ☑ | `DoctorInboxViewModel.prioritize()` (rantai `filter`, `sortedWith`, `map` untuk kotak masuk dokter) |
| Extension function | ☑ | `ConsultationCase.toSummaryText()` (`util/CaseExt.kt`) |
| Jetpack Compose dasar dan state | ☑ | `CaseFormScreen`, `HomeScreen` (`ui/screens/`) |
| Material 3 dan tema | ☑ | `ui/theme/Theme.kt` (warna triase merah/kuning/hijau) |
| LazyColumn dan key | ☑ | `HomeScreen`, `DoctorInboxScreen` (`key = { it.id }`), `UserManagementScreen`, `ActivityLogScreen` |
| Animasi | ☑ | `AnimatedVisibility` pada `AttachmentPanel` (dipakai `CaseDetailScreen` dan `DoctorCaseScreen`) |
| MVVM dan UI State | ☑ | `CaseFormViewModel`, `CaseListViewModel`, `DoctorInboxViewModel` |
| StateFlow dan unidirectional data flow | ☑ | `_uiState` privat + `uiState` publik, event lewat `onEvent(CaseFormEvent)` |
| Navigation Compose | ☑ | `AppNavHost.kt`, `Routes.kt` |
| Coroutines | ☑ | `viewModelScope.launch` di ViewModel; `suspend` di `ConsultationRepository` |
| Room | ☑ | `ConsultationEntity`, `ConsultationDao`, `AppDatabase`; akun, faskes, dan log lewat `AccountDao` |
| DataStore | ☑ | `UserPrefsDataStore` (sesi login, mode hemat data, batas klip) |
| WorkManager | ☑ | `SyncWorker` (kirim antrean), `DoctorReplyWorker` (balasan simulasi) |
| Notification | ☑ | `NotificationHelper` (status kirim, balasan dokter, kasus baru masuk) |
| Permission runtime | ☑ | `PermissionHandler` untuk notifikasi, kamera, mikrofon |
| CameraX | ☑ | `CaptureScreen` (foto, rekam klip) |
| Repository pattern | ☑ | `ConsultationRepository` dan `AccountRepository`, masing-masing dua implementasi |
| Unit test | ☑ | `StrokeAssessmentTest`, `TriageRulesTest`, `FallbackChainTest`, dan lainnya |
| Compose UI test | ☑ | `CaseFormScreenTest`, uji `DoctorInboxScreen`, `DoctorCaseScreen`, dan `SettingsScreen` |

## 3. Identitas Proyek

| Item | Isian |
| --- | --- |
| Nama aplikasi | SiagaRujuk |
| Tagline | Konsultasi gawat darurat puskesmas ke dokter rujukan, tetap jalan walau sinyal lemah |
| Package name | `com.kukakang.siagarujuk` |
| Link repository | https://github.com/Syarif-H55/SiagaRujuk |
| Mata kuliah terkait | PAB (aplikasi Android) dan PAIM (prototype Figma dari ide yang sama) |
| Status data | Seluruh data pasien adalah data simulasi, tidak ada data pasien nyata |

## 4. Masalah dan Kebutuhan Pengguna

### Masalah

Di banyak puskesmas, pasien gawat darurat datang ketika tidak ada dokter yang cukup berpengalaman untuk menanganinya, sementara dokter spesialis ada di rumah sakit kota. Koordinasi sering lewat telepon atau pesan singkat yang tidak terstruktur, dan bergantung pada sinyal yang tidak stabil.

### Data pendukung

- Sekitar 4,6% puskesmas tidak memiliki dokter, dan 38,8% belum lengkap tenaga medisnya (Wakil Menteri Kesehatan, Oktober 2025). Rasio dokter umum sekitar 1,1 per 1000 penduduk di kota dan 0,27 di perdesaan.
- Jaringan 4G menjangkau sekitar 98,96% penduduk, tetapi hanya sekitar 54% luas wilayah (awal 2026). Sekitar 21% puskesmas (2.180 dari 10.382) masih memiliki akses internet terbatas menurut studi yang terbit pada 2025.
- Kasus gawat darurat yang menonjol: stroke dan penyakit jantung iskemik termasuk penyebab kematian terbesar; kecelakaan lalu lintas dan kegawatan ibu-bayi juga sering ditangani di fasilitas primer.
- Puskesmas dibebani banyak aplikasi pelaporan (sekitar 70 aplikasi menurut pejabat Kemenkes), sehingga aplikasi baru harus ringan dan sederhana.

Angka di atas diperiksa ulang pada 30 Desember 2026 terhadap artikel dan studi yang tercantum di bagian Sumber.

### Pengguna sasaran

| Pengguna | Kebutuhan | Kendala |
| --- | --- | --- |
| Petugas puskesmas (perawat, bidan, dokter umum) | Mengirim data pasien gawat darurat secara terstruktur dan cepat, lalu mendapat arahan | Sinyal lemah, waktu sangat terbatas, ponsel kelas menengah ke bawah |
| Dokter rujukan di rumah sakit | Menerima kasus berurutan menurut prioritas dan membalas dengan saran serta keputusan rujuk | Banyak kasus masuk bersamaan, perlu ringkasan yang cepat dibaca |
| Admin aplikasi | Mengelola akun petugas dan dokter, data faskes, serta memantau kasus dan aktivitas | Harus bisa bekerja tanpa mengubah isi klinis milik petugas atau dokter |

### Posisi aplikasi

Aplikasi ini pelengkap, bukan pengganti SPGDT/119 maupun sistem rujukan resmi. Ia membantu menyiapkan dan mengirim informasi lebih awal supaya keputusan rujukan lebih cepat. Telekonsultasi antar fasilitas diatur dalam Permenkes 20/2019; versi tugas ini adalah prototipe edukatif dengan data simulasi.

## 5. Fitur Inti

| No. | Fitur | Penjelasan | Materi yang dipakai |
| --- | --- | --- | --- |
| 1 | Formulir kegawatan per kategori dengan triase otomatis | Petugas memilih stroke, nyeri dada, trauma, atau kegawatan ibu-bayi; isian menyesuaikan kategori dan aplikasi menghitung level triase (merah/kuning/hijau). | Compose, ViewModel, StateFlow, OOP (`EmergencyAssessment`) |
| 2 | Antrean kirim offline-first | Kasus disimpan lokal lebih dulu; data kecil (tanda vital, keluhan) dikirim dulu, lampiran besar menyusul saat sinyal ada. | Room, WorkManager, Coroutines, Repository |
| 3 | Rantai komunikasi bertingkat | Data terkirim → coba video call (simulasi) → jika gagal lewati ke klip video → jika gagal kirim voice note, lalu catatan teks. | Interface `CommunicationChannel`, CameraX, permission |
| 4 | Kotak masuk dokter dengan prioritas | Dokter melihat kasus terurut menurut triase, membaca ringkasan, lalu mengirim saran dan keputusan rujuk. | LazyColumn, lambda/HOF, Navigation |
| 5 | Notifikasi, status, dan riwayat | Status kasus (antre, terkirim, dibaca, dibalas) dan notifikasi balasan dokter, plus riwayat kasus. | Notification, DataStore, Room |
| 6 | Login dan peran pengguna | Pengguna masuk dengan ID Pegawai dan password, lalu diarahkan ke halaman sesuai perannya. Sesi tersimpan sampai pengguna menekan Keluar atau akunnya dinonaktifkan. | DataStore, Room, Navigation, ViewModel |
| 7 | Kelola data oleh admin | Admin menambah, mengubah, mencari, dan menonaktifkan pengguna dan faskes; mencari, menyaring, dan mengarsipkan kasus; serta melihat dasbor jumlah kasus. | Room, Repository, LazyColumn, lambda/HOF |

## 6. Fitur Tambahan

| No. | Fitur | Penjelasan |
| --- | --- | --- |
| 1 | Mode hemat data | Saat aktif, foto dikecilkan (sisi maksimum 1280 px, JPEG 70) dan klip direkam dalam kualitas SD. Diatur di Pengaturan dan disimpan di DataStore. Semua lampiran, dengan atau tanpa mode ini, menunggu jaringan tersambung sebelum dikirim. |
| 2 | Ekspor ringkasan kasus | Ringkasan kasus dijadikan teks siap salin (`toSummaryText()`) untuk ditempel ke pesan atau surat rujukan. |
| 3 | Log aktivitas | Mencatat siapa melakukan apa dan kapan: masuk, keluar, perubahan akun dan faskes, pembuatan kasus, balasan dokter, dan pengarsipan. Hanya bisa dibaca oleh admin. |

## 7. Desain Sistem

### 7.1 Use Case

| Aktor | Use case |
| --- | --- |
| Petugas Puskesmas | Masuk dan keluar; membuat kasus baru per kategori; mengisi tanda vital dan keluhan; melihat triase otomatis; mengambil foto, klip video, atau voice note; mengirim kasus; melihat status dan riwayat; menyalin ringkasan kasus; mengatur mode hemat data |
| Dokter Rujukan | Masuk dan keluar; melihat kotak masuk terurut prioritas; membuka detail kasus dan lampiran; mengirim saran dan keputusan rujuk; menerima notifikasi kasus baru |
| Admin | Masuk dan keluar; melihat dasbor; mengelola pengguna, termasuk mengatur ulang password; mengelola faskes; mencari, menyaring, dan mengarsipkan kasus; memuat atau menghapus data uji; melihat log aktivitas |
| Sistem (WorkManager) | Mengirim antrean saat jaringan tersedia; mengulang pengiriman yang gagal; memicu notifikasi |

### 7.2 Wireframe (spesifikasi per layar)

Wireframe digambar di Figma (sekaligus menjadi prototype PAIM). Isi tiap layar:

- **Masuk:** isian ID Pegawai dan password, tombol Masuk, daftar akun demo, dan catatan "data simulasi".
- **Beranda petugas:** ringkasan jumlah kasus, saringan status, daftar kasus dengan garis warna dan chip triase, indikator jaringan, dan tombol besar "Kasus Baru".
- **Pilih kategori:** empat kartu (Stroke, Nyeri Dada, Trauma, Ibu-Bayi).
- **Formulir kasus:** isian dikelompokkan per bagian (Pasien, Tanda vital, Gejala), kartu triase yang selalu terlihat di atas, tombol Kirim.
- **Hubungi dokter:** tahap rantai komunikasi (data, video call, klip, voice note, catatan teks) dengan status tiap tahap dan tombol Lewati.
- **Ambil lampiran:** pratinjau CameraX, penghitung durasi klip, tombol rekam/foto.
- **Detail kasus:** ringkasan, linimasa status (Antre, Terkirim, Dibaca, Dibalas), lampiran, balasan dokter, tombol salin ringkasan.
- **Kotak masuk dokter:** ringkasan jumlah, saringan triase, dan daftar kasus terurut prioritas dengan waktu tunggu serta asal faskes.
- **Detail kasus dokter:** ringkasan, lampiran, kolom saran, pilihan keputusan rujuk.
- **Pengaturan:** profil pengguna, mode hemat data, batas durasi klip, simulasi jaringan, tombol Keluar.
- **Dasbor admin:** jumlah kasus per triase, kategori, dan status; menu kelola; muat atau hapus data uji.
- **Kelola pengguna:** pencarian, saringan peran, daftar akun, tombol tambah.
- **Formulir pengguna:** ID Pegawai, nama, peran, faskes, password, status aktif.
- **Kelola faskes:** daftar puskesmas dan rumah sakit, tambah, ubah, nonaktifkan.
- **Kelola kasus:** pencarian, saringan triase dan status, arsipkan atau pulihkan; isi klinis hanya bisa dibaca.
- **Log aktivitas:** daftar kejadian terbaru dengan waktu, pelaku, dan tindakan.

### 7.3 Flowchart alur utama

1. Mulai → sesi masih ada? Bila tidak, masuk dengan ID Pegawai dan password. Petugas lanjut ke langkah 2, dokter ke langkah 8, admin ke dasbor.
2. Petugas memilih kategori → mengisi formulir → triase dihitung.
3. Kasus disimpan ke Room (status: antre) dan data kecil dimasukkan ke antrean kirim.
4. Coba video call. Berhasil → selesai konsultasi langsung. Gagal atau tidak tersedia → lewati.
5. Kirim klip video (batas 1–3 menit, default 2). Gagal → lanjut ke langkah 6.
6. Kirim voice note. Gagal → lanjut ke langkah 7.
7. Tinggalkan catatan teks. Bila gagal, data tetap tersimpan dan diulang oleh `SyncWorker`.
8. Dokter menerima kasus di kotak masuk, membalas dengan saran dan keputusan rujuk.
9. Petugas menerima notifikasi balasan → selesai.

(Gambar flowchart dapat dibuat dari langkah di atas.)

### 7.4 Daftar Layar

| No. | Layar | Composable | Peran |
| --- | --- | --- | --- |
| 1 | Masuk | `LoginScreen` | Semua |
| 2 | Beranda | `HomeScreen` | Petugas |
| 3 | Pilih kategori | `CategorySelectScreen` | Petugas |
| 4 | Formulir kasus | `CaseFormScreen` | Petugas |
| 5 | Hubungi dokter | `ContactChainScreen` | Petugas |
| 6 | Ambil lampiran | `CaptureScreen` | Petugas |
| 7 | Detail kasus | `CaseDetailScreen` | Petugas |
| 8 | Kotak masuk dokter | `DoctorInboxScreen` | Dokter |
| 9 | Detail kasus dokter | `DoctorCaseScreen` | Dokter |
| 10 | Pengaturan | `SettingsScreen` | Semua |
| 11 | Dasbor admin | `AdminDashboardScreen` | Admin |
| 12 | Kelola pengguna | `UserManagementScreen` | Admin |
| 13 | Formulir pengguna | `UserFormScreen` | Admin |
| 14 | Kelola faskes | `FaskesManagementScreen` | Admin |
| 15 | Kelola kasus | `AdminCaseScreen` | Admin |
| 16 | Log aktivitas | `ActivityLogScreen` | Admin |

### 7.5 Route Navigasi

| Route | Layar | Argumen |
| --- | --- | --- |
| `login` (start) | `LoginScreen` | - |
| `home` | `HomeScreen` | - |
| `new/category` | `CategorySelectScreen` | - |
| `new/form/{category}` | `CaseFormScreen` | `category` (String) |
| `case/{caseId}/contact` | `ContactChainScreen` | `caseId` (String, UUID) |
| `capture/{caseId}/{type}` | `CaptureScreen` | `caseId`, `type` (FOTO/KLIP/VOICE\_NOTE) |
| `case/{caseId}` | `CaseDetailScreen` | `caseId` |
| `doctor/inbox` | `DoctorInboxScreen` | - |
| `doctor/case/{caseId}` | `DoctorCaseScreen` | `caseId` |
| `settings` | `SettingsScreen` | - |
| `admin/dashboard` | `AdminDashboardScreen` | - |
| `admin/users` | `UserManagementScreen` | - |
| `admin/users/form?userId={userId}` | `UserFormScreen` | `userId` (String, opsional; kosong berarti akun baru) |
| `admin/faskes` | `FaskesManagementScreen` | - |
| `admin/cases` | `AdminCaseScreen` | - |
| `admin/logs` | `ActivityLogScreen` | - |

### 7.6 Class Diagram

- `CommunicationChannel` ◁ `VideoCallChannel`, `VideoClipChannel`, `VoiceNoteChannel`, `TextNoteChannel`
- `ConsultationRepository` ◁ `RoomConsultationRepository`, `InMemoryConsultationRepository`
- `AccountRepository` ◁ `RoomAccountRepository`, `InMemoryAccountRepository`
- `RemoteConsultationService` ◁ `FakeRemoteConsultationService`, `OfflineRemoteConsultationService`, `ModeAwareRemoteConsultationService`
- `EmergencyAssessment` (abstract: `category`, `requiredFields()`, `calculateTriage()`, `validateVitals()` protected abstract, `validate()` public) ◁ `StrokeAssessment`, `ChestPainAssessment`, `TraumaAssessment`, `MaternalNeonatalAssessment`
- `CaseFormViewModel` → `ConsultationRepository`, `EmergencyAssessment`
- `ContactChainUseCase` → daftar `CommunicationChannel`
- `LoginUseCase` → `AccountRepository`, `PasswordHasher`
- `LoginViewModel` → `LoginUseCase`; `UserManagementViewModel`, `UserFormViewModel`, `FaskesManagementViewModel`, `ActivityLogViewModel` → `AccountRepository`; `AdminDashboardViewModel` → `ConsultationRepository`; `AdminCaseViewModel` → `ConsultationRepository`, `AccountRepository`
- `UserAccount` → `Faskes` lewat `faskesId`; `ActivityLog` → `UserAccount` lewat `actorId`
- `ConsultationCase`, `Attachment`, `DoctorReply`, `ContactAttempt` dihubungkan lewat `caseId` di database, bukan sebagai properti di dalam class
- Enum `TriageLevel` (MERAH, KUNING, HIJAU), `EmergencyCategory`, `UserRole` (PETUGAS, DOKTER, ADMIN), dan `FaskesType` (PUSKESMAS, RUMAH\_SAKIT)

### 7.7 ERD

| Tabel | Kolom utama | Relasi |
| --- | --- | --- |
| `consultation` | id (PK), alias, category, complaint, triageLevel, status, syncState, createdAtEpochMs, createdBy (nullable), faskesId (nullable), archived | N:1 ke user\_account dan faskes; induk tabel kasus lainnya |
| `assessment_field` | rowId (PK), caseId (FK), key, value (tanda vital dan isian kategori disimpan di sini) | N:1 ke consultation |
| `attachment` | id (PK), caseId (FK), type (FOTO/KLIP/VOICE\_NOTE), path, createdAtEpochMs, durationMs, uploadState | N:1 ke consultation |
| `doctor_reply` | id (PK), caseId (FK), decision, advice, createdAtEpochMs, doctorId (nullable) | N:1 ke consultation dan user\_account |
| `contact_attempt` | rowId (PK), caseId (FK), channel, status (BERHASIL/GAGAL/DILEWATI), startedAtEpochMs, reason | N:1 ke consultation |
| `faskes` | id (PK), name, type (PUSKESMAS/RUMAH\_SAKIT), address, active | induk |
| `user_account` | id (PK, ID Pegawai), name, role, faskesId (FK, nullable), passwordHash, passwordSalt, active, createdAtEpochMs | N:1 ke faskes |
| `activity_log` | rowId (PK), atEpochMs, actorId, action, detail | N:1 ke user\_account |

Identitas pasien hanya berupa alias. Aplikasi tidak menyimpan NIK pasien maupun pegawai; ID Pegawai adalah kode internal buatan (misalnya `PTG-001`). Password disimpan sebagai hash dengan salt, bukan teks asli. Akun dan faskes dinonaktifkan, bukan dihapus, supaya riwayat kasus tetap utuh.

### 7.8 Sequence (opsional)

Petugas → `CaseFormViewModel`: kirim kasus. ViewModel → `ConsultationRepository`: simpan (status antre). ViewModel → `SyncWorker`: jadwalkan. `SyncWorker` → `RemoteConsultationService`: kirim data kecil, lalu lampiran. Layanan → `SyncWorker`: hasil. `SyncWorker` → repository: perbarui sync\_state. `NotificationHelper` → Petugas: balasan dokter.

## 8. Data dan Arsitektur

### 8.1 Layanan data (tanpa API nyata)

Proyek ini tidak memakai backend sungguhan. Alasannya: tidak ada backend resmi yang bisa dipakai, data pasien nyata tidak boleh dipakai di tugas, dan fokus penilaian adalah arsitektur offline-first. Sebagai gantinya dipakai `FakeRemoteConsultationService` dengan metode berikut:

| Metode | Fungsi |
| --- | --- |
| `sendCase(case, fields)` | Mengirim data kecil kasus; mensimulasikan jeda dan kegagalan sesuai mode jaringan |
| `uploadAttachment(attachment)` | Mengunggah lampiran; bisa gagal untuk menguji antrean |
| `requestReply(case, fields)` | Meminta balasan dokter simulasi, dengan jeda dari `replyDelayMs()` |
| `sendReply(caseId, reply)` | Menyimpan saran dan keputusan rujuk dokter |
| `ConsultationRepository` (kotak masuk dokter) | Dokter membaca kasus dari repository lokal yang sama, bukan dari layanan jarak jauh |

### 8.2 Arsitektur berlapis

| Lapisan | Isi | Tanggung jawab |
| --- | --- | --- |
| UI (Compose) | Screen dan komponen di `ui/` | Menampilkan state dan meneruskan event |
| ViewModel | `CaseFormViewModel`, `CaseListViewModel`, `DoctorInboxViewModel`, `LoginViewModel`, ViewModel admin | Menyimpan UI state (StateFlow) dan logika layar |
| Domain | `EmergencyAssessment` dan turunannya, `CommunicationChannel`, `ContactChainUseCase`, `LoginUseCase`, model | Aturan triase, rantai fallback, dan pemeriksaan login |
| Data | `ConsultationRepository` dan `AccountRepository` + Room, `RemoteConsultationService`, `UserPrefsDataStore` | Sumber data lokal dan layanan simulasi |
| Latar belakang | `SyncWorker`, `DoctorReplyWorker`, `NotificationHelper` | Pengiriman antrean dan notifikasi |

Arah dependensi: UI → ViewModel → Domain → Data. UI tidak mengakses Room atau layanan langsung.

## 9. Permission

| Permission | Alasan | Cara meminta |
| --- | --- | --- |
| `CAMERA` | Foto kondisi pasien, foto EKG, dan rekam klip video | Runtime, saat membuka `CaptureScreen` |
| `RECORD_AUDIO` | Rekam klip video bersuara dan voice note | Runtime, saat layar klip atau voice note dibuka |
| `POST_NOTIFICATIONS` (Android 13+) | Memberi tahu balasan dokter dan status kirim | Runtime, saat pertama masuk beranda petugas |
| `ACCESS_NETWORK_STATE` | Mengetahui ada tidaknya jaringan untuk `SyncWorker` | Normal, tanpa dialog |

Lampiran disimpan di penyimpanan khusus aplikasi sehingga tidak perlu izin penyimpanan. Aplikasi tidak meminta lokasi. Izin INTERNET tidak dipakai karena tidak ada panggilan jaringan nyata; hanya ACCESS\_NETWORK\_STATE untuk membaca status koneksi.

## 10. Catatan Asumsi dan Keputusan

- **Nama aplikasi** SiagaRujuk.
- **Rantai fallback** ditafsirkan: kirim data → coba video call (hanya simulasi) → klip video → voice note → teks. Mohon dikonfirmasi.
- **Batas klip** sekitar 2 menit dan bisa diatur; belum final.
- **Aturan triase** disederhanakan untuk tugas dan perlu divalidasi tenaga medis sebelum dipakai nyata. Isian klinis per kategori bersifat umum.
- **Data simulasi** saja; tidak ada data pasien nyata, tidak menyimpan NIK.
- **Angka masalah** berasal dari pernyataan pejabat, berita, dan studi, sehingga tahun dan cara hitungnya bisa berbeda antar sumber. Tidak ditemukan daftar nasional kasus IGD tersering, sehingga empat kategori dipilih dari peringkat penyebab kematian dan kegawatan umum.
- **Regulasi:** Permenkes 20/2019 mengatur telemedicine antar fasilitas. Menurut Pasal 12, aplikasinya disediakan oleh Kementerian Kesehatan, dan aplikasi yang dikembangkan mandiri harus teregistrasi di sana. Prototipe ini belum teregistrasi, sehingga tidak boleh dipakai untuk layanan nyata.
- **Belum diisi:** nama lengkap dan NIM Nabil, serta anggota ke-5 beserta NIM.
- **Lencana “Data belum lengkap”** hanya menangkap isian angka atau pilihan yang kosong. Isian centang (misalnya tanda CPSS) tidak membedakan “belum dinilai” dari “tidak ada”.
- **Indikator jaringan** di beranda menampilkan yang terburuk antara jaringan perangkat dan mode simulasi, dengan tanda “(simulasi)”.
- **“Perlu data tambahan”**: petugas baru bisa menambah foto atau rekaman; mengubah isian setelah balasan belum tersedia.
- **Saluran keempat** `TextNoteChannel` (catatan teks) ditambahkan sebagai tahap terakhir rantai fallback.
- **Asumsi simulasi:** batas 500 kbps untuk “Sinyal lemah” dan 80% kegagalan lampiran di atas 2 MB pada mode Lemah.
- **Demo:** masuk sebagai admin untuk memuat data contoh, lalu keluar dan masuk sebagai dokter; balasan otomatis hanya berjalan saat petugas sedang masuk; biarkan aplikasi terbuka karena Android dapat menunda kerja latar belakang.
- **Belum diuji** di perangkat fisik atau versi Android lain (semua uji di emulator API 37), pada penolakan permanen izin mikrofon dan notifikasi, pemutaran ulang rekaman 2 menit, dan build release.
- **Mode hemat data** hanya mengecilkan foto dan merekam klip kualitas SD; tidak ada penundaan pengiriman khusus. Efeknya baru diverifikasi dari kode, belum diuji langsung.
- **Login simulasi:** akun diperiksa di database lokal, tanpa server. Akun dibuat oleh admin; tidak ada pendaftaran mandiri. Akun demo sengaja ditampilkan di layar masuk untuk penguji, jadi ini bukan sistem keamanan produksi.
- **Batas admin:** admin hanya mengelola data di perangkat yang sama. Admin tidak bisa mengubah isi klinis, level triase, balasan dokter, atau aturan triase. Admin aktif terakhir tidak bisa dinonaktifkan.
- **Status pengerjaan (30 Des 2026):** semua fitur di dokumen ini sudah diimplementasikan (M1–M10). Yang tersisa adalah uji akhir, tangkapan layar, dan prototype Figma (M11).

### Sumber

- Kemenkes: halaman pemerataan dokter dan sistem 119 (NCC-PCC-PSC)
- detikHealth, 13 Oktober 2025: “Wamenkes Ungkap 4,6 Persen Puskesmas di RI Tak Punya Dokter”
- detikINET, 2026: “Menkomdigi Ungkap Peta Internet RI: 4G Capai 98,96%”
- Permenkes 20/2019 tentang telemedicine antar fasilitas (Berita Negara 2019 Nomor 890)
- Kemenkes: halaman rekam medis elektronik (Permenkes 24/2022)
- JMIR Medical Informatics 2025, e65940 (PMC12435787): akses internet dan digitalisasi puskesmas
- unair.ac.id: “Ketimpangan dan Kekurangan Tenaga Kesehatan di Indonesia” (rasio dokter umum)
- Antaranews: statistik stroke; Bisnis: Telkomsat AI Telehealth Gateway
- Hukumonline: telemedicine; Kepmenkes 650/2017
