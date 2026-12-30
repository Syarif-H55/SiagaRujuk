# SiagaRujuk — konteks proyek untuk Claude Code

Aplikasi Android (Kotlin + Jetpack Compose) tugas besar PAB (Informatika UII), dipasangkan dengan prototype Figma untuk PAIM.
Konsep: **konsultasi gawat darurat antar-fasilitas, offline-first**. Petugas puskesmas mengirim data pasien gawat darurat ke dokter rujukan. Pengiriman lewat antrean lokal dan tetap jalan walau sinyal lemah.
Ada tiga peran: Petugas, Dokter, dan Admin. Pengguna masuk dengan **ID Pegawai + password** (akun lokal), dan admin mengelola pengguna, faskes, serta kasus.
Semua data adalah **simulasi**. Tidak ada backend nyata, tidak ada data pasien nyata, tidak ada NIK (pasien maupun pegawai). Ini prototipe edukatif dan bukan alat klinis.

Dokumen acuan (baca sesuai tugas, jangan semuanya sekaligus):
- `app/src/docs/MILESTONES.md`: urutan kerja dan kriteria selesai. **Kerjakan satu milestone per sesi.**
- `app/src/docs/TRIAGE_SPEC.md`: aturan triase per kategori, sumber, dan kasus uji.
- `app/src/docs/UI_AND_SEED.md`: teks layar, warna triase, data seed.
- Lembar kerja lengkap: `app/src/docs/Draf Lembar Kerja Proyek Akhir PAB - SiagaRujuk.md` dan `.docx`. Isinya harus sama: ubah `.md` dulu, lalu samakan `.docx`.

## Aturan keras
1. **Nama class/file di bawah tidak boleh berubah**, karena sudah tertulis di lembar kerja (2.1, 7.6, 8.2).
2. Dilarang memakai `!!`. Gunakan `?.let`, `?:`, `requireNotNull`.
3. `_uiState` selalu `private MutableStateFlow`, diekspos sebagai `StateFlow`. Event lewat `onEvent(sealedEvent)`.
4. Composable tidak mengakses Room atau service langsung. Alur: UI → ViewModel → Domain → Data.
5. Tidak ada library jaringan nyata dan tidak ada panggilan internet. Pengiriman memakai `RemoteConsultationService` (Fake).
6. Tidak ada izin lokasi dan tidak ada izin storage. Lampiran disimpan di penyimpanan khusus aplikasi.
7. Jangan menambah fitur di luar `docs/`. Tanyakan dulu bila ragu.
8. Admin **tidak boleh** mengubah isi klinis, level triase, balasan dokter, atau aturan triase. Batasi di ViewModel/repository, bukan hanya dengan menyembunyikan tombol.
9. Password tidak pernah disimpan, dicatat di log, atau ditampilkan sebagai teks asli; simpan hash + salt (`PasswordHasher`). Pengecualian: password akun demo di layar masuk.
10. Pengguna dan faskes dinonaktifkan, bukan dihapus. Admin aktif terakhir tidak bisa dinonaktifkan atau diubah perannya.
11. Setiap milestone selesai ⇒ `./gradlew test` hijau dan aplikasi bisa dibuka.

## Nama yang wajib dipakai
- Package: `com.kukakang.siagarujuk`.
- Interface: `CommunicationChannel` → `VideoCallChannel` (simulasi), `VideoClipChannel`, `VoiceNoteChannel`, `TextNoteChannel`.
- Interface: `ConsultationRepository` → `RoomConsultationRepository` (`internal`), `InMemoryConsultationRepository`.
- Interface: `AccountRepository` (pengguna, faskes, log) → `RoomAccountRepository` (`internal`), `InMemoryAccountRepository`.
- Interface: `RemoteConsultationService` → `FakeRemoteConsultationService`, `OfflineRemoteConsultationService`, `ModeAwareRemoteConsultationService`.
- Abstract `EmergencyAssessment` (`category`, `requiredFields()`, `calculateTriage(): TriageLevel`, `protected validateVitals()`) → `StrokeAssessment`, `ChestPainAssessment`, `TraumaAssessment`, `MaternalNeonatalAssessment`.
- Enum `TriageLevel` (MERAH, KUNING, HIJAU), `EmergencyCategory` (STROKE, NYERI_DADA, TRAUMA, IBU_BAYI), `UserRole` (PETUGAS, DOKTER, ADMIN), `FaskesType` (PUSKESMAS, RUMAH_SAKIT).
- Data class `ConsultationCase` (`attachmentPath: String?` dsb.), `Attachment`, `DoctorReply`, `ContactAttempt`, `UserAccount`, `Faskes`, `ActivityLog`.
- Use case `ContactChainUseCase` (menjalankan daftar `CommunicationChannel` berurutan) dan `LoginUseCase` (memakai `PasswordHasher`).
- ViewModel: `CaseFormViewModel`, `CaseListViewModel`, `DoctorInboxViewModel`, `LoginViewModel`, `AdminDashboardViewModel`, `UserManagementViewModel`, `UserFormViewModel`, `FaskesManagementViewModel`, `AdminCaseViewModel`, `ActivityLogViewModel`. Event: `CaseFormEvent` (sealed interface).
- Room: `ConsultationEntity`, `ConsultationDao`, `AppDatabase` (+ tabel `assessment_field`, `attachment`, `doctor_reply`, `contact_attempt`), serta `AccountDao` (tabel `user_account`, `faskes`, `activity_log`). Bagian lain: `UserPrefsDataStore`, `SyncWorker`, `NotificationHelper`, `PermissionHandler`.
- Extension: `ConsultationCase.toSummaryText()` di `util/CaseExt.kt`.
- Route (`Routes.kt`): `login` (start), `home`, `new/category`, `new/form/{category}`, `case/{caseId}/contact`, `capture/{caseId}/{type}`, `case/{caseId}`, `doctor/inbox`, `doctor/case/{caseId}`, `settings`, `admin/dashboard`, `admin/users`, `admin/users/form?userId={userId}`, `admin/faskes`, `admin/cases`, `admin/logs`.
- `RoleSelectScreen` dan route `role` diganti `LoginScreen` dan `login` di M8 (disetujui 30 Des 2026).

## Struktur paket
```
ui/ (screens, components, theme, navigation: AppNavHost.kt, Routes.kt)
viewmodel/
domain/ (model, assessment, channel, repository (interface), usecase)
data/ (repository, local = Room, remote = Fake services, prefs)
worker/ (SyncWorker, DoctorReplyWorker)
notification/ (NotificationHelper)
util/
```

## Perintah
- Build: `./gradlew assembleDebug`
- Unit test: `./gradlew test`
- UI test (perlu emulator): `./gradlew connectedAndroidTest`

## Cara bekerja
- Sebelum mengubah banyak file: tulis rencana singkat, lalu tunggu persetujuan.
- Tulis test bersamaan dengan logika domain (triase dan rantai fallback) memakai kasus uji di `TRIAGE_SPEC.md`.
- Setelah milestone selesai, centang ☑ di tabel 2.2 lembar kerja untuk topik yang benar-benar sudah ada, dan laporkan apa yang belum.
- Bila spesifikasi bertabrakan dengan kode, tanyakan dan jangan menebak. Keputusan klinis harus ditandai `// SIMULASI`.
