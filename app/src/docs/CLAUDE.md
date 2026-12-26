# SiagaRujuk — konteks proyek untuk Claude Code

Aplikasi Android (Kotlin + Jetpack Compose) tugas besar PAB (Informatika UII), dipasangkan dengan prototype Figma untuk PAIM.
Konsep: **konsultasi gawat darurat antar-fasilitas, offline-first**. Petugas puskesmas mengirim data pasien gawat darurat ke dokter rujukan. Pengiriman lewat antrean lokal dan tetap jalan walau sinyal lemah.
Semua data adalah **simulasi**. Tidak ada backend nyata, tidak ada data pasien nyata, tidak ada NIK. Ini prototipe edukatif dan bukan alat klinis.

Dokumen acuan (baca sesuai tugas, jangan semuanya sekaligus):
- `app/src/docs/MILESTONES.md`: urutan kerja dan kriteria selesai. **Kerjakan satu milestone per sesi.**
- `app/src/docs/TRIAGE_SPEC.md`: aturan triase per kategori, sumber, dan kasus uji.
- `app/src/docs/UI_AND_SEED.md`: teks layar, warna triase, data seed.
- Lembar kerja lengkap (Doc): 'app/src/docs/Draf Lembar Kerja Proyek Akhir PAB - SiagaRujuk.docx'

## Aturan keras
1. **Nama class/file di bawah tidak boleh berubah**, karena sudah tertulis di lembar kerja (2.1, 7.6, 8.2).
2. Dilarang memakai `!!`. Gunakan `?.let`, `?:`, `requireNotNull`.
3. `_uiState` selalu `private MutableStateFlow`, diekspos sebagai `StateFlow`. Event lewat `onEvent(sealedEvent)`.
4. Composable tidak mengakses Room atau service langsung. Alur: UI → ViewModel → Domain → Data.
5. Tidak ada library jaringan nyata dan tidak ada panggilan internet. Pengiriman memakai `RemoteConsultationService` (Fake).
6. Tidak ada izin lokasi dan tidak ada izin storage. Lampiran disimpan di penyimpanan khusus aplikasi.
7. Jangan menambah fitur di luar `docs/`. Tanyakan dulu bila ragu.
8. Setiap milestone selesai ⇒ `./gradlew test` hijau dan aplikasi bisa dibuka.

## Nama yang wajib dipakai
- Package: `com.kukakang.siagarujuk`.
- Interface: `CommunicationChannel` → `VideoCallChannel` (simulasi), `VideoClipChannel`, `VoiceNoteChannel`.
- Interface: `ConsultationRepository` → `RoomConsultationRepository` (`internal`), `InMemoryConsultationRepository`.
- Interface: `RemoteConsultationService` → `FakeRemoteConsultationService`, `OfflineRemoteConsultationService`.
- Abstract `EmergencyAssessment` (`category`, `requiredFields()`, `calculateTriage(): TriageLevel`, `protected validateVitals()`) → `StrokeAssessment`, `ChestPainAssessment`, `TraumaAssessment`, `MaternalNeonatalAssessment`.
- Enum `TriageLevel` (MERAH, KUNING, HIJAU), `EmergencyCategory` (STROKE, NYERI_DADA, TRAUMA, IBU_BAYI).
- Data class `ConsultationCase` (`attachmentPath: String?` dsb.), `Attachment`, `DoctorReply`, `ContactAttempt`.
- Use case `ContactChainUseCase` (menjalankan daftar `CommunicationChannel` berurutan).
- ViewModel: `CaseFormViewModel`, `CaseListViewModel`, `DoctorInboxViewModel`. Event: `CaseFormEvent` (sealed interface).
- Room: `ConsultationEntity`, `ConsultationDao`, `AppDatabase` (+ tabel `assessment_field`, `attachment`, `doctor_reply`, `contact_attempt`). Bagian lain: `UserPrefsDataStore`, `SyncWorker`, `NotificationHelper`, `PermissionHandler`.
- Extension: `ConsultationCase.toSummaryText()` di `util/CaseExt.kt`.
- Route (`Routes.kt`): `role` (start), `home`, `new/category`, `new/form/{category}`, `case/{caseId}/contact`, `capture/{caseId}/{type}`, `case/{caseId}`, `doctor/inbox`, `doctor/case/{caseId}`, `settings`.

## Struktur paket
```
ui/ (screens, components, theme, navigation: AppNavHost.kt, Routes.kt)
viewmodel/
domain/ (model, assessment, channel, repository (interface), usecase)
data/ (repository, local = Room, remote = Fake services, prefs)
worker/ (SyncWorker)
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
