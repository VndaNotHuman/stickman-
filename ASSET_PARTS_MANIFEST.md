# DAFTAR LENGKAP ASET MODEL 2D PISAH BAGIAN — STICKMAN ROH: BERLUTUT!

Semua file gambar PNG harus berlatar **transparan (RGBA)** dan disimpan di folder `app/src/main/res/drawable/`.
Selama file PNG asli belum dimasukkan, game **tetap berjalan penuh tanpa error** memakai renderer 2D bersegmen (`SegmentedRigRenderer.kt`) dengan titik putar (pivot) yang persis sama.

Format titik putar (pivot): `(x, y)` dalam skala `0.0 – 1.0` relatif dari pojok kiri-atas gambar bagian tersebut:
- `(0.5, 0.0)` = tengah atas (misal bahu / pinggul / pangkal kaki)
- `(0.5, 1.0)` = tengah bawah (misal leher pada kepala)
- `(0.0, 0.5)` = kiri tengah (misal pangkal sayap kanan / pangkal ekor menghadap kanan)

---

## 1. Karakter Utama (5 Karakter)

### Eza (Kurus Tinggi • Rambut Jabrik • Syal Panjang)
| Nama File | Ukuran (px) | Titik Putar (pivot x, y) | Keterangan |
| :--- | :---: | :---: | :--- |
| `eza_kepala.png` | 128 x 128 | (0.50, 0.90) | Leher di bawah |
| `eza_rambut.png` | 160 x 140 | (0.50, 0.78) | Jabrik ke atas |
| `eza_badan.png` | 112 x 160 | (0.50, 0.85) | Kurus tinggi, pinggang |
| `eza_syal.png` | 200 x 96 | (0.12, 0.35) | Pangkal di leher belakang |
| `eza_lengan_atas.png` | 64 x 112 | (0.50, 0.15) | Putar dari bahu |
| `eza_lengan_bawah.png` | 56 x 104 | (0.50, 0.12) | Putar dari siku |
| `eza_tangan.png` | 56 x 56 | (0.50, 0.25) | Kepalan tangan |
| `eza_paha.png` | 68 x 128 | (0.50, 0.12) | Putar dari pinggul |
| `eza_betis.png` | 60 x 128 | (0.50, 0.10) | Putar dari lutut |
| `eza_kaki.png` | 88 x 52 | (0.28, 0.25) | Pergelangan kaki |

### Raka (Kekar Lebar • Rambut Mohawk • Rompi Terbuka)
| Nama File | Ukuran (px) | Titik Putar (pivot x, y) | Keterangan |
| :--- | :---: | :---: | :--- |
| `raka_kepala.png` | 132 x 132 | (0.50, 0.90) | Leher |
| `raka_rambut.png` | 140 x 130 | (0.45, 0.88) | Mohawk merah |
| `raka_badan.png` | 152 x 160 | (0.50, 0.85) | Dada lebar kekar |
| `raka_rompi.png` | 164 x 156 | (0.50, 0.20) | Rompi terbuka di bahu |
| `raka_lengan_atas.png` | 80 x 116 | (0.50, 0.15) | Bahu kekar |
| `raka_lengan_bawah.png` | 72 x 108 | (0.50, 0.12) | Siku |
| `raka_tangan.png` | 64 x 64 | (0.50, 0.25) | Tinju besar |
| `raka_paha.png` | 80 x 120 | (0.50, 0.12) | Pinggul |
| `raka_betis.png` | 70 x 120 | (0.50, 0.10) | Lutut |
| `raka_kaki.png` | 96 x 56 | (0.28, 0.25) | Sepatu |

### Sinta (Ramping • Rambut Panjang • Rok Sekolah)
| Nama File | Ukuran (px) | Titik Putar (pivot x, y) | Keterangan |
| :--- | :---: | :---: | :--- |
| `sinta_kepala.png` | 124 x 124 | (0.50, 0.90) | Leher |
| `sinta_rambut.png` | 160 x 260 | (0.50, 0.18) | Panjang sampai pinggang |
| `sinta_badan.png` | 104 x 148 | (0.50, 0.85) | Ramping |
| `sinta_rok.png` | 148 x 112 | (0.50, 0.10) | Rok sekolah berayun |
| `sinta_lengan_atas.png` | 56 x 108 | (0.50, 0.15) | Bahu |
| `sinta_lengan_bawah.png` | 48 x 100 | (0.50, 0.12) | Siku |
| `sinta_tangan.png` | 52 x 52 | (0.50, 0.25) | Tangan |
| `sinta_paha.png` | 60 x 120 | (0.50, 0.12) | Pinggul |
| `sinta_betis.png` | 52 x 120 | (0.50, 0.10) | Lutut |
| `sinta_kaki.png` | 84 x 48 | (0.28, 0.25) | Sepatu |

### Bimo (Pendek Gemuk • Topi Kebalik)
| Nama File | Ukuran (px) | Titik Putar (pivot x, y) | Keterangan |
| :--- | :---: | :---: | :--- |
| `bimo_kepala.png` | 136 x 136 | (0.50, 0.90) | Bulat |
| `bimo_topi.png` | 168 x 96 | (0.55, 0.82) | Topi kebalik |
| `bimo_badan.png` | 168 x 144 | (0.50, 0.82) | Lebar gemuk pendek |
| `bimo_lengan_atas.png` | 76 x 96 | (0.50, 0.18) | Bahu |
| `bimo_lengan_bawah.png` | 68 x 90 | (0.50, 0.14) | Siku |
| `bimo_tangan.png` | 64 x 64 | (0.50, 0.25) | Tangan |
| `bimo_paha.png` | 80 x 96 | (0.50, 0.15) | Pinggul |
| `bimo_betis.png` | 72 x 92 | (0.50, 0.12) | Lutut |
| `bimo_kaki.png` | 92 x 52 | (0.28, 0.25) | Kaki |

### Dewi (Kecil Lincah • Kuncir Dua • Headphone)
| Nama File | Ukuran (px) | Titik Putar (pivot x, y) | Keterangan |
| :--- | :---: | :---: | :--- |
| `dewi_kepala.png` | 124 x 124 | (0.50, 0.90) | Leher |
| `dewi_rambut_kuncir_kiri.png` | 96 x 160 | (0.78, 0.18) | Pangkal ikat rambut kiri |
| `dewi_rambut_kuncir_kanan.png` | 96 x 160 | (0.22, 0.18) | Pangkal ikat rambut kanan |
| `dewi_headphone.png` | 152 x 124 | (0.50, 0.52) | Menempel di kepala |
| `dewi_badan.png` | 98 x 128 | (0.50, 0.85) | Kecil lincah |
| `dewi_lengan_atas.png` | 52 x 96 | (0.50, 0.15) | Bahu |
| `dewi_lengan_bawah.png` | 48 x 90 | (0.50, 0.12) | Siku |
| `dewi_tangan.png` | 48 x 48 | (0.50, 0.25) | Tangan |
| `dewi_paha.png` | 56 x 104 | (0.50, 0.12) | Pinggul |
| `dewi_betis.png` | 48 x 104 | (0.50, 0.10) | Lutut |
| `dewi_kaki.png` | 80 x 44 | (0.28, 0.25) | Kaki |

---

## 2. Roh Pelindung (5 Roh)

| Roh | Nama File | Ukuran (px) | Titik Putar (pivot x, y) |
| :--- | :--- | :---: | :---: |
| **Serigala (Eza)** | `roh_serigala_kepala.png` | 180 x 140 | (0.22, 0.65) |
| | `roh_serigala_badan.png` | 220 x 160 | (0.50, 0.50) |
| | `roh_serigala_ekor.png` | 180 x 110 | (0.85, 0.72) |
| | `roh_serigala_cakar.png` | 110 x 90 | (0.25, 0.25) |
| **Naga Api (Raka)** | `roh_naga_kepala.png` | 190 x 160 | (0.20, 0.65) |
| | `roh_naga_badan.png` | 230 x 160 | (0.50, 0.50) |
| | `roh_naga_sayap_kiri.png` | 220 x 180 | (0.88, 0.78) |
| | `roh_naga_sayap_kanan.png` | 220 x 180 | (0.12, 0.78) |
| | `roh_naga_ekor.png` | 200 x 100 | (0.88, 0.55) |
| | `roh_naga_cakar.png` | 110 x 96 | (0.30, 0.20) |
| **Phoenix Air (Sinta)** | `roh_phoenix_kepala.png` | 150 x 140 | (0.35, 0.78) |
| | `roh_phoenix_badan.png` | 160 x 190 | (0.50, 0.50) |
| | `roh_phoenix_sayap_kiri.png` | 260 x 190 | (0.92, 0.70) |
| | `roh_phoenix_sayap_kanan.png` | 260 x 190 | (0.08, 0.70) |
| | `roh_phoenix_ekor.png` | 220 x 120 | (0.50, 0.12) |
| **Rusa Hijau (Bimo)** | `roh_rusa_kepala.png` | 180 x 190 | (0.30, 0.80) |
| | `roh_rusa_badan.png` | 210 x 150 | (0.50, 0.50) |
| | `roh_rusa_ekor.png` | 100 x 80 | (0.85, 0.50) |
| | `roh_rusa_kaki.png` | 72 x 120 | (0.50, 0.10) |
| **Elang Petir (Dewi)** | `roh_elang_kepala.png` | 160 x 130 | (0.28, 0.68) |
| | `roh_elang_badan.png` | 180 x 160 | (0.50, 0.50) |
| | `roh_elang_sayap_kiri.png` | 260 x 170 | (0.92, 0.68) |
| | `roh_elang_sayap_kanan.png` | 260 x 170 | (0.08, 0.68) |
| | `roh_elang_ekor.png` | 150 x 100 | (0.50, 0.12) |
| | `roh_elang_cakar.png` | 96 x 96 | (0.50, 0.15) |

---

## 3. Monster & Boss Mode Cerita (6 Musuh)

| Musuh | Nama File | Ukuran (px) | Titik Putar (pivot x, y) |
| :--- | :--- | :---: | :---: |
| **Kecoa Raksasa** | `kecoa_badan.png` | 200 x 120 | (0.50, 0.55) |
| | `kecoa_sayap_kiri.png` | 170 x 96 | (0.15, 0.55) |
| | `kecoa_sayap_kanan.png` | 170 x 96 | (0.15, 0.55) |
| | `kecoa_antena.png` | 110 x 80 | (0.10, 0.80) |
| | `kecoa_kaki.png` | 64 x 96 | (0.50, 0.12) |
| **Tikus Got** | `tikus_kepala.png` | 150 x 110 | (0.22, 0.55) |
| | `tikus_badan.png` | 200 x 130 | (0.50, 0.55) |
| | `tikus_ekor.png` | 200 x 90 | (0.92, 0.62) |
| | `tikus_cakar.png` | 72 x 72 | (0.30, 0.25) |
| **Golem Batu** | `golem_kepala.png` | 140 x 120 | (0.50, 0.88) |
| | `golem_badan.png` | 260 x 220 | (0.50, 0.80) |
| | `golem_tangan_kiri.png` | 150 x 210 | (0.50, 0.18) |
| | `golem_tangan_kanan.png` | 150 x 210 | (0.50, 0.18) |
| | `golem_kaki.png` | 110 x 140 | (0.50, 0.12) |
| **Kuntilanak Sekolah** | `kuntilanak_kepala.png` | 132 x 132 | (0.50, 0.85) |
| | `kuntilanak_rambut.png` | 170 x 260 | (0.50, 0.12) |
| | `kuntilanak_gaun.png` | 210 x 290 | (0.50, 0.10) |
| | `kuntilanak_tangan.png` | 96 x 128 | (0.50, 0.14) |
| **Pocong Kantin** | `pocong_badan.png` | 156 x 310 | (0.50, 0.96) |
| | `pocong_ikatan_atas.png` | 96 x 90 | (0.50, 0.90) |
| **BOSS: Kepala Sekolah Iblis** | `kepsek_kepala.png` | 170 x 170 | (0.50, 0.88) |
| | `kepsek_tanduk.png` | 190 x 120 | (0.50, 0.90) |
| | `kepsek_jubah.png` | 260 x 220 | (0.18, 0.12) |
| | `kepsek_badan.png` | 210 x 270 | (0.50, 0.85) |
| | `kepsek_lengan_atas.png` | 92 x 140 | (0.50, 0.16) |
| | `kepsek_lengan_bawah.png` | 88 x 136 | (0.50, 0.14) |
| | `kepsek_tangan_api.png` | 120 x 120 | (0.30, 0.30) |
