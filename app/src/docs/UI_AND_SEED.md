# Spesifikasi UI dan Data Seed — SiagaRujuk

## Prinsip desain
- Petugas sedang sibuk dan panik: **satu tindakan utama per layar**, tombol besar (min. 56dp tinggi), teks isian min. 16sp.
- Triase tidak boleh hanya mengandalkan warna: selalu **warna + ikon + teks** (MERAH "SEGERA", KUNING "CEPAT", HIJAU "STABIL").
- Material 3, mode terang sebagai default, kontras minimal AA.
- Semua teks UI **Bahasa Indonesia**. Banner tetap di beranda: "Prototipe simulasi — data bukan pasien nyata".
- Selalu tampilkan status jaringan (ikon + teks: "Online", "Sinyal lemah", "Offline") dan status kirim tiap kasus.

## Warna triase (`ui/theme`)
| Level | Latar | Teks/ikon | Label |
| --- | --- | --- | --- |
| MERAH | `#FFDAD6` | `#93000A` | SEGERA |
| KUNING | `#FFE08B` | `#5C4300` | CEPAT |
| HIJAU | `#BFEFC5` | `#00522A` | STABIL |
Sisanya mengikuti skema Material 3 (primer biru kehijauan netral, `#00696B`).

## Status kasus dan status kirim
- `status`: DRAFT → ANTRE → TERKIRIM → DIBACA → DIBALAS.
- `sync_state`/`upload_state`: MENUNGGU, MENGIRIM, BERHASIL, GAGAL (tampilkan "akan dicoba lagi").

## Teks per layar
| Layar | Judul | Elemen dan teks utama |
| --- | --- | --- |
| `RoleSelectScreen` | Pilih peran | Kartu "Petugas Puskesmas" dan "Dokter Rujukan"; catatan "Data simulasi" |
| `HomeScreen` | Kasus | Tombol besar "Kasus Baru"; daftar kasus (chip triase, kategori, alias, status kirim); empty state "Belum ada kasus" |
| `CategorySelectScreen` | Pilih kategori | 4 kartu: Stroke, Nyeri Dada, Trauma, Ibu & Bayi |
| `CaseFormScreen` | Kasus {kategori} | Alias pasien, keluhan, isian kategori (lihat TRIAGE_SPEC), kartu triase di atas, tombol "Simpan & Kirim", peringatan bila isian wajib kosong |
| `ContactChainScreen` | Hubungi dokter | Daftar tahap: Data terkirim, Video call (simulasi), Klip video, Voice note; tombol "Lewati tahap ini" |
| `CaptureScreen` | Foto/Klip/Voice note | Pratinjau kamera, hitung mundur 02:00 saat merekam, "Ulangi", "Pakai" |
| `CaseDetailScreen` | Detail kasus | Ringkasan, lampiran (bisa dilipat dengan animasi), status, balasan dokter, "Salin ringkasan" |
| `DoctorInboxScreen` | Kotak masuk | Daftar terurut MERAH → KUNING → HIJAU lalu waktu tunggu; badge "baru" |
| `DoctorCaseScreen` | Kasus masuk | Ringkasan, lampiran, kolom "Saran", pilihan "Rujuk / Observasi di puskesmas / Perlu data tambahan", "Kirim balasan" |
| `SettingsScreen` | Pengaturan | Mode hemat data, batas klip (1–3 menit, default 2), simulasi jaringan (Normal/Lemah/Offline) untuk demo, "Ganti peran" |

## Kondisi jaringan simulasi (untuk demo)
`FakeRemoteConsultationService` mengikuti pilihan di pengaturan: **Normal** (jeda 0,5–1 dtk), **Lemah** (jeda 3–6 dtk, 40% gagal, lampiran besar sering gagal), **Offline** (selalu gagal, memakai perilaku `OfflineRemoteConsultationService`). `VideoCallChannel` gagal bila mode ≠ Normal.

## Data seed (10 kasus, semua fiktif)
Alias pasien memakai inisial dan nomor, bukan nama sebenarnya.
| # | Alias | Kategori | Ringkasan | Level yang diharapkan |
| --- | --- | --- | --- | --- |
| 1 | Pasien A-01 | Stroke | Pria 62, wajah mencong, onset 90 menit lalu, TD 180/100, glukosa 140 | MERAH |
| 2 | Pasien A-02 | Stroke | Wanita 70, bicara pelo, terakhir normal kemarin pagi | KUNING |
| 3 | Pasien B-01 | Nyeri dada | Pria 55, nyeri menjalar ke lengan, berkeringat dingin, TD 100/60, EKG diduga ST elevasi | MERAH |
| 4 | Pasien B-02 | Nyeri dada | Wanita 48, nyeri tajam saat bernapas, vital normal | HIJAU |
| 5 | Pasien B-03 | Nyeri dada | Pria 66, diabetes, nyeri aktif, SpO2 92 | KUNING |
| 6 | Pasien C-01 | Trauma | KLL motor, GCS 12, TD 85/50, HR 125 | MERAH |
| 7 | Pasien C-02 | Trauma | Jatuh, dugaan fraktur lengan, vital normal | KUNING |
| 8 | Pasien C-03 | Trauma | Lecet ringan, vital normal | HIJAU |
| 9 | Pasien D-01 | Ibu-bayi | Hamil 36 minggu, TD 170/115, sakit kepala hebat | MERAH |
| 10 | Pasien D-02 | Ibu-bayi | Hamil 38 minggu, TD 152/92, HR 104, tanpa gejala lain | KUNING |
Seed dimuat sekali lewat tombol "Muat data contoh" di pengaturan dan juga dipakai `InMemoryConsultationRepository` untuk Compose Preview dan test.

## Balasan dokter simulasi
`FakeRemoteConsultationService` membalas setelah 10–30 detik (dapat diatur) dengan templat per level, misalnya MERAH: "Segera rujuk, siapkan transport, pertahankan jalan napas. (Simulasi)". Ada satu balasan "Perlu data tambahan" untuk menguji alur minta ulang.

## Aksesibilitas minimum
`contentDescription` pada ikon triase, urutan fokus logis di formulir, ukuran sentuh ≥ 48dp, dan tidak ada informasi yang hanya diberikan lewat warna.
