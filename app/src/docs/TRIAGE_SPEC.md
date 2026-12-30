# Spesifikasi Triase — SiagaRujuk (SIMULASI EDUKATIF)

> **Bukan alat klinis.** Aturan ini disederhanakan dari pedoman publik untuk keperluan tugas kuliah dan **wajib divalidasi tenaga medis** sebelum dipakai di luar simulasi. Setiap ambang di kode diberi komentar `// SIMULASI` dan sumbernya.

## Prinsip umum
- `calculateTriage()` mengembalikan `TriageLevel`: **MERAH** = segera/konsultasi sekarang, **KUNING** = perlu cepat, **HIJAU** = stabil.
- Aturan: *any red criterion ⇒ MERAH*. Bila tidak, *any yellow criterion ⇒ KUNING*. Bila tidak, HIJAU.
- Nilai yang kosong (`null`) **tidak** memicu kriteria dan ditampilkan sebagai "belum diisi". Jika `requiredFields()` belum lengkap, UI memberi peringatan, tetapi tetap boleh dikirim (keadaan darurat tidak boleh terblokir).
- Kategori yang dipilih menentukan *base class* yang dipakai. Semua kategori berbagi `validateVitals()` (rentang masuk akal: SBP 40–300, HR 20–250, RR 4–60, SpO2 50–100, suhu 30–43, GCS 3–15). Nilai di luar rentang ditolak dengan pesan kesalahan di formulir.
- Peringatan wajib di UI: "Prototipe simulasi, bukan pengganti penilaian klinis dan SPGDT/119".

- Aturan dan level triase tidak bisa diubah dari aplikasi oleh peran mana pun, termasuk admin.

## 1. Stroke (`StrokeAssessment`)
Sumber: Cincinnati Prehospital Stroke Scale (CPSS; wajah, lengan, bicara; satu temuan abnormal ≈ 72% probabilitas stroke); protokol AHA/Red Cross untuk waktu onset dan glukosa.

Isian: `lastKnownWell` (jam, wajib), `facialDroop`, `armDrift`, `speechAbnormal` (boolean), `gcs`, `sbp`, `dbp`, `glucoseMgDl`.

| Level | Kriteria |
| --- | --- |
| MERAH | ≥1 tanda CPSS positif **dan** onset ≤ 24 jam sejak *last known well*; atau GCS ≤ 8 |
| KUNING | ≥1 tanda CPSS positif **dan** onset > 24 jam atau tidak diketahui; atau GCS 9–13 tanpa tanda CPSS |
| HIJAU | tidak ada tanda CPSS dan GCS ≥ 14 |

Catatan klinis yang ditampilkan ke dokter (bukan memengaruhi level):
- Glukosa < 60 mg/dL ⇒ banner "hipoglikemia, tiru stroke, koreksi dulu". Glukosa > 400 ⇒ banner "perhatian".
- Onset ≤ 4,5 jam ⇒ label "dalam jendela trombolisis (verifikasi dokter)"; ≤ 24 jam ⇒ "kandidat alarm stroke".
- Waktu onset dihitung dari *last known well* (bila bangun dengan gejala, pakai waktu terakhir tidur).

## 2. Nyeri dada / SKA (`ChestPainAssessment`)
Sumber: pedoman SKA prehospital (Red Cross ALS, Queensland Ambulance, NSW ECAT, ESC ACVC): EKG 12 sadapan ≤ 10 menit, tanda bahaya, dan oksigen bila SpO2 turun.

Isian: `onsetMinutes`, `ongoingPain`, `radiation` (rahang/lengan/punggung), `dyspnea`, `diaphoresis`, `syncope`, `sbp`, `hr`, `spo2`, `knownCardiacHistory`, `ecgPhoto` (opsional), `ecgStElevationSuspected` (checkbox diisi petugas).

| Level | Kriteria |
| --- | --- |
| MERAH | `ecgStElevationSuspected`; atau SBP < 90; atau SpO2 < 90; atau `syncope`; atau (`ongoingPain` dan nyeri ≥ 20 menit dan (`diaphoresis` atau `dyspnea`)); atau HR < 40 atau > 130 |
| KUNING | nyeri dada khas (menjalar, `diaphoresis`, `dyspnea`) tanpa kriteria merah; atau riwayat jantung/diabetes/hipertensi dengan nyeri aktif; atau SpO2 90–93 |
| HIJAU | nyeri dada tidak khas, tanda vital normal, tanpa riwayat risiko |

Catatan: aplikasi **tidak membaca EKG**. Foto EKG hanya dikirim, dan checkbox ST-elevasi diisi manusia.

## 3. Trauma / kecelakaan lalu lintas / cedera kepala (`TraumaAssessment`)
Sumber: kriteria fisiologis National Trauma Triage Protocol (GCS ≤ 13, hipotensi, laju napas) dan syok indeks; ATLS (ABCDE). *Angka SBP/RR dan syok indeks di bawah berasal dari pengetahuan umum NTTP/ATLS dan perlu diverifikasi ulang ke sumber aslinya.*

Isian: `mechanism` (enum: KLL motor, KLL mobil, jatuh, lain), `gcs`, `sbp`, `hr`, `rr`, `spo2`, `activeBleeding`, `suspectedHeadInjury`, `suspectedNeckSpine`, `suspectedFracture`, `lossOfConsciousness`.

Syok indeks = `hr / sbp` (hanya bila keduanya ada).

| Level | Kriteria |
| --- | --- |
| MERAH | GCS ≤ 13; atau SBP < 90; atau RR < 10 atau > 29; atau SpO2 < 90; atau syok indeks ≥ 1,0; atau perdarahan aktif tidak terkontrol |
| KUNING | `suspectedHeadInjury` atau `lossOfConsciousness` dengan GCS 14–15; atau dugaan fraktur / cedera leher-tulang belakang; atau mekanisme berenergi tinggi (KLL kecepatan tinggi, jatuh tinggi) dengan tanda vital normal; atau syok indeks 0,7–0,99 |
| HIJAU | cedera ringan, GCS 15, tanda vital normal |

## 4. Kegawatan ibu-bayi (`MaternalNeonatalAssessment`)
Sumber: Modified Early Obstetric Warning System (MEOWS) dan Maternal Early Warning Criteria (SBP/DBP/RR/SpO2/HR); hipertensi berat ≥ 160/110.
Bagian bayi baru lahir **tidak dirujuk ke pedoman yang sudah diriset** dan merupakan penyederhanaan tim (lihat Catatan).

Isian ibu: `gestationalAgeWeeks`, `sbp`, `dbp`, `hr`, `rr`, `spo2`, `tempC`, `vaginalBleeding` (enum: TIDAK, SEDIKIT, BANYAK), `seizure`, `severeHeadache`, `visualDisturbance`, `laborSigns`, `consciousness` (enum: SADAR, SUARA, NYERI, TIDAK_RESPON).
Isian bayi (opsional, bila sudah lahir): `babyBreathing`, `babyCrying`.

| Level | Kriteria |
| --- | --- |
| MERAH (MEOWS merah) | RR < 10 atau > 30; SpO2 < 95; suhu < 35 atau > 38; SBP < 90 atau > 160; DBP > 100; HR < 40 atau > 120; kesadaran hanya respons nyeri atau tidak respons. **Tambahan tim:** `seizure`; perdarahan BANYAK; bayi tidak bernapas/menangis |
| KUNING (≥ 2 kriteria kuning, atau tanda preeklamsia) | RR 21–30; suhu 35–36; SBP 90–100 atau 150–160; DBP 90–100; HR 40–50 atau 100–120; kesadaran hanya respons suara. **Tambahan tim:** `severeHeadache` atau `visualDisturbance` dengan SBP ≥ 140 atau DBP ≥ 90; perdarahan SEDIKIT disertai tanda vital abnormal |
| HIJAU | tidak ada kriteria di atas |

Aturan penggabungan MEOWS: **1 kriteria merah ⇒ MERAH; 2 kriteria kuning ⇒ KUNING** (satu kriteria kuning saja ⇒ HIJAU, kecuali tambahan tim).

## Kasus uji wajib (`TriageRulesTest` dan tes per kategori)
| # | Kategori | Masukan ringkas | Hasil |
| --- | --- | --- | --- |
| 1 | Stroke | wajah turun, onset 2 jam, GCS 15 | MERAH |
| 2 | Stroke | tanda CPSS positif, onset 30 jam | KUNING |
| 3 | Stroke | tanpa tanda CPSS, GCS 15 | HIJAU |
| 4 | Stroke | GCS 7 | MERAH |
| 5 | Nyeri dada | SBP 85 | MERAH |
| 6 | Nyeri dada | ST-elevasi dicentang | MERAH |
| 7 | Nyeri dada | nyeri 10 menit, tanpa tanda lain, vital normal, tanpa riwayat | HIJAU |
| 8 | Nyeri dada | SpO2 92, nyeri aktif, diabetes | KUNING |
| 9 | Trauma | GCS 12 | MERAH |
| 10 | Trauma | HR 120, SBP 100 (syok indeks 1,2) | MERAH |
| 11 | Trauma | dugaan fraktur, vital normal, GCS 15 | KUNING |
| 12 | Trauma | lecet ringan, vital normal | HIJAU |
| 13 | Ibu-bayi | SBP 165 | MERAH |
| 14 | Ibu-bayi | kejang | MERAH |
| 15 | Ibu-bayi | SBP 155 dan HR 105 (dua kuning) | KUNING |
| 16 | Ibu-bayi | SBP 155 saja | HIJAU |
| 17 | Semua | nilai kosong (`null`) | tidak crash, level dari isian yang ada |
| 18 | Semua | nilai di luar rentang `validateVitals()` | ditolak dengan pesan |

## Daftar sumber
- Cincinnati Prehospital Stroke Scale dan alur alarm stroke: panduan AHA/ASA (Nebraska stroke toolkit), Red Cross ALS Adult Acute Stroke, protokol Academy of Medicine of Cincinnati.
- Kriteria trombolisis ≤ 4,5 jam dan glukosa 60–400: dokumen kriteria IV trombolitik (ND HHS) dan LAPSS (NINDS).
- SKA/nyeri dada: Red Cross ALS Adult ACS; Queensland Ambulance Service CPG; NSW ACI ECAT; ESC ACVC toolkit; Heart Foundation Australia.
- MEOWS/Maternal Early Warning Criteria: tabel PMC8328243 (Clin Chest Med 2021); MEWS Scotland; CRICO Harvard.
- Trauma: National Trauma Triage Protocol (GCS ≤ 13) dan makalah AHRQ tentang prediktor fisiologis cedera berat.

## Catatan batasan
- Sumber di atas berasal dari fasilitas luar negeri. Ambang untuk puskesmas Indonesia dapat berbeda dan perlu mengikuti pedoman Kemenkes/PERKI/PERDOSSI/POGI setempat.
- Bagian neonatal dan tambahan tim (kejang, perdarahan banyak, sakit kepala) bukan hasil dari satu pedoman tertentu.
- Mintalah satu tenaga medis (dosen PAIM) meninjau tabel ini sebelum demo.
