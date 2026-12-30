# Spesifikasi UI dan Data Seed — SiagaRujuk

## Prinsip desain
- Petugas sedang sibuk dan panik: **satu tindakan utama per layar**, tombol besar (min. 56dp tinggi), teks isian min. 16sp.
- Triase tidak boleh hanya mengandalkan warna: selalu **warna + ikon + teks** (MERAH "SEGERA", KUNING "CEPAT", HIJAU "STABIL").
- Material 3, mode terang sebagai default, kontras minimal AA.
- Semua teks UI **Bahasa Indonesia**. Banner tetap di beranda: "Prototipe simulasi — data bukan pasien nyata".
- Selalu tampilkan status jaringan (ikon + teks: "Online", "Sinyal lemah", "Offline") dan status kirim tiap kasus.

## Arah tampilan (M9–M10)
Modern, tetapi tetap tenang dan cepat dibaca oleh tenaga medis.
- **Warna:** palet teal utuh (primer, sekunder, permukaan). Warna ungu/merah muda bawaan template dibuang. Merah, kuning, dan hijau hanya untuk triase dan pesan kesalahan.
- **Tipografi:** judul tebal, isi min. 16sp, keterangan min. 14sp.
- **Ikon:** ikon vektor untuk kembali, pengaturan, kategori, jaringan, dan menu admin, selalu dengan teks atau `contentDescription`.
- **Kartu kasus:** garis warna triase di tepi kiri + chip triase. MERAH paling menonjol.
- **Formulir:** bagian Pasien, Tanda vital, dan Gejala; kartu triase tidak ikut tergulir.
- **Detail kasus:** linimasa Antre → Terkirim → Dibaca → Dibalas.
- **Hindari:** animasi dekoratif, menu tersembunyi, dan lebih dari satu tombol utama per layar.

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
| `LoginScreen` | Masuk | Isian "ID Pegawai" dan "Password" (tombol lihat/sembunyikan), tombol "Masuk", daftar "Akun demo" yang mengisi otomatis saat diketuk, catatan "Data simulasi". Gagal: "ID Pegawai atau password salah"; nonaktif: "Akun dinonaktifkan. Hubungi admin." |
| `HomeScreen` | Kasus | Ringkasan jumlah (Menunggu, Dibalas), saringan, tombol besar "Kasus Baru"; daftar kasus (garis dan chip triase, kategori, alias, status kirim); empty state "Belum ada kasus" |
| `CategorySelectScreen` | Pilih kategori | 4 kartu: Stroke, Nyeri Dada, Trauma, Ibu & Bayi |
| `CaseFormScreen` | Kasus {kategori} | Alias pasien, keluhan, isian kategori (lihat TRIAGE_SPEC), kartu triase di atas, tombol "Simpan & Kirim", peringatan bila isian wajib kosong |
| `ContactChainScreen` | Hubungi dokter | Daftar tahap: Data terkirim, Video call (simulasi), Klip video, Voice note, Catatan teks; tombol "Lewati tahap ini" |
| `CaptureScreen` | Foto/Klip/Voice note | Pratinjau kamera, hitung mundur 02:00 saat merekam, "Ulangi", "Pakai" |
| `CaseDetailScreen` | Detail kasus | Ringkasan, linimasa status, lampiran (bisa dilipat dengan animasi), balasan dokter, "Salin ringkasan" |
| `DoctorInboxScreen` | Kotak masuk | Daftar terurut MERAH → KUNING → HIJAU lalu waktu tunggu; saringan triase; badge "baru"; nama faskes asal |
| `DoctorCaseScreen` | Kasus masuk | Ringkasan, lampiran, kolom "Saran", pilihan "Rujuk / Observasi di puskesmas / Perlu data tambahan", "Kirim balasan" |
| `SettingsScreen` | Pengaturan | Profil (nama, ID, peran, faskes), mode hemat data, batas klip (1–3 menit, default 2), simulasi jaringan (Normal/Lemah/Offline) untuk demo, "Keluar" dengan konfirmasi |
| `AdminDashboardScreen` | Dasbor admin | Jumlah kasus per triase, kategori, dan status; menu "Pengguna", "Faskes", "Kasus", "Log aktivitas"; "Muat data contoh", "Hapus semua data uji" |
| `UserManagementScreen` | Pengguna | Cari nama/ID, saringan peran, daftar akun dengan tanda "Nonaktif", "Tambah pengguna" |
| `UserFormScreen` | Tambah/Ubah pengguna | ID Pegawai (tidak bisa diubah setelah dibuat), nama, peran, faskes, password (min. 6 karakter; saat mengubah, kosong berarti tetap), sakelar "Akun aktif", "Simpan" |
| `FaskesManagementScreen` | Faskes | Daftar dengan jumlah akun, "Tambah faskes", ubah nama/jenis/alamat, sakelar "Aktif" |
| `AdminCaseScreen` | Kelola kasus | Cari alias, saringan triase dan status, tab "Aktif/Arsip", "Arsipkan"/"Pulihkan"; isi klinis hanya bisa dibaca |
| `ActivityLogScreen` | Log aktivitas | Daftar terbaru dulu: waktu, pelaku, tindakan, keterangan; empty state "Belum ada aktivitas" |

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
Seed dimuat sekali lewat tombol "Muat data contoh" di dasbor admin dan juga dipakai `InMemoryConsultationRepository` untuk Compose Preview dan test.

## Akun dan faskes demo (semua fiktif)
Dibuat otomatis bila tabel akun masih kosong. ID Pegawai adalah kode internal, **bukan NIK**.

| ID Pegawai | Nama | Peran | Faskes | Password |
| --- | --- | --- | --- | --- |
| `ADM-001` | Admin Demo | ADMIN | - | `admin123` |
| `PTG-001` | Petugas Demo | PETUGAS | Puskesmas Contoh Satu | `petugas123` |
| `DOK-001` | Dokter Demo | DOKTER | RS Rujukan Contoh | `dokter123` |

Faskes demo: Puskesmas Contoh Satu, Puskesmas Contoh Dua, RS Rujukan Contoh.
Petugas wajib terhubung ke puskesmas dan dokter ke rumah sakit; admin tidak terhubung ke faskes.
ID Pegawai: huruf besar, angka, dan tanda hubung, 3–20 karakter, dan harus unik.

## Balasan dokter simulasi
`FakeRemoteConsultationService` membalas setelah 10–30 detik (dapat diatur), hanya saat petugas sedang masuk, dengan templat per level, misalnya MERAH: "Segera rujuk, siapkan transport, pertahankan jalan napas. (Simulasi)". Ada satu balasan "Perlu data tambahan" untuk menguji alur minta ulang.

## Aksesibilitas minimum
`contentDescription` pada ikon triase, urutan fokus logis di formulir, ukuran sentuh ≥ 48dp, dan tidak ada informasi yang hanya diberikan lewat warna.
