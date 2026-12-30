# Bahan Prototype Figma — SiagaRujuk

Panduan memindahkan tampilan aplikasi ke Figma (sekaligus prototype PAIM). Teks tiap layar ada di `UI_AND_SEED.md`; bila berbeda, yang benar adalah aplikasinya.

## Persiapan
- Frame: **412 × 915** (Android). Jarak tepi 16, jarak antar kartu 12, isi kartu 16.
- Font: **Roboto**.
- Buat *color styles* dan *text styles* dari tabel di bawah sebelum menggambar layar.

## Warna (mode terang)
| Nama | Hex | Dipakai untuk |
| --- | --- | --- |
| Primer | `#00696B` | Tombol utama, ikon, linimasa |
| Di atas primer | `#FFFFFF` | Teks tombol utama |
| Wadah primer | `#C2EFEF` | Kartu balasan dokter, tahap kontak yang aktif |
| Wadah sekunder | `#CCE8E7` | Banner simulasi, saringan terpilih, lingkaran ikon |
| Latar | `#F3F8F8` | Latar layar |
| Kartu | `#FFFFFF` | Kartu |
| Bilah bawah | `#E9F0F0` | Area tombol di bawah layar |
| Teks utama | `#161D1D` | Judul dan isi |
| Teks redup | `#3F4948` | Keterangan |
| Garis kartu | `#BEC9C8` | Tepi kartu 1 px |

Warna triase (selalu bersama ikon dan teks):
| Level | Latar | Teks, ikon, garis kiri | Label | Simbol |
| --- | --- | --- | --- | --- |
| MERAH | `#FFDAD6` | `#93000A` | SEGERA | !! |
| KUNING | `#FFE08B` | `#5C4300` | CEPAT | ! |
| HIJAU | `#BFEFC5` | `#00522A` | STABIL | ✓ |

## Teks
| Nama | Ukuran / tinggi baris | Tebal |
| --- | --- | --- |
| Judul besar | 24 / 32 | Bold |
| Judul layar, alias pasien | 20 / 28 | Bold |
| Judul bagian, tombol | 16 / 24 | SemiBold |
| Isi | 16 / 24 | Regular |
| Keterangan | 14 / 20 | Regular |

## Komponen yang dibuat lebih dulu
1. **Tombol utama:** tinggi 56, sudut penuh. **Tombol kedua:** sama, bergaris tepi.
2. **Kartu:** sudut 16, garis tepi 1. **Kartu kasus:** ditambah garis kiri 6 berwarna triase; MERAH yang belum dibalas bergaris tepi 2.
3. **Chip triase** (3 varian) dan **chip saringan** (terpilih/tidak), tinggi 48.
4. **Kartu triase formulir** (3 varian, dengan atau tanpa lencana "Data belum lengkap").
5. **Linimasa status** (4 langkah) dan **kartu tahap kontak**.
6. **App bar**, **banner simulasi**, dan **isian teks**.

## Sambungan prototype
| Dari | Ketuk | Ke |
| --- | --- | --- |
| Masuk | Masuk sebagai petugas / dokter / admin | Beranda / Kotak masuk / Dasbor admin |
| Beranda | Kasus Baru | Pilih kategori |
| Beranda | Kartu kasus | Detail kasus |
| Pilih kategori | Salah satu kategori | Formulir kasus |
| Formulir kasus | Simpan & Kirim | Hubungi dokter |
| Hubungi dokter | Rekam klip video / voice note, Tambah foto | Ambil lampiran |
| Hubungi dokter | Selesai | Beranda |
| Detail kasus | Lanjutkan hubungi dokter | Hubungi dokter |
| Kotak masuk | Kartu kasus | Detail kasus dokter |
| Detail kasus dokter | Kirim balasan | Detail kasus dokter (sudah dibalas) |
| Dasbor admin | Pengguna / Faskes / Kasus / Log aktivitas | Layar terkait |
| Pengguna | Tambah pengguna atau kartu akun | Formulir pengguna |
| Beranda, Kotak masuk, Dasbor admin | Ikon roda gigi | Pengaturan |
| Pengaturan | Keluar → Ya, keluar | Masuk |

Alur yang didemokan: Masuk (petugas) → Beranda → Pilih kategori → Formulir → Hubungi dokter → Beranda → Pengaturan → Masuk (dokter) → Kotak masuk → Detail kasus dokter → Kirim balasan.
