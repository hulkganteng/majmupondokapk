# Majmu Pondok — PRD Android

## Ringkasan produk

Majmu Pondok adalah aplikasi Android native untuk santri, alumni, dan jamaah yang ingin menemukan dan membaca doa, wirid, maulid, serta bacaan pondok tanpa internet. MVP mengutamakan teks Arab yang nyaman dibaca, pencarian judul, favorit, dan lanjut baca.

- **Platform:** Kotlin, Jetpack Compose, Material 3.
- **Sumber runtime:** `majmu.json` v1.0.0. Dataset internal berisi 27 bacaan, 11 kategori, 1295 segmen, dan 35 rujukan.
- **Referensi editorial dan QA:** `Majmu_Ratib_Maulid_rapi.docx`.
- **Di luar MVP:** audio, pengingat, akun, sinkronisasi cloud, pencarian isi teks Arab, dan penghitung tasbih interaktif.

## Fitur dan kriteria penerimaan

| Fitur | Kriteria penerimaan |
|---|---|
| Katalog dan pencarian | Bacaan dikelompokkan menurut kategori. Pencarian judul tidak peka kapital dan mendukung alias terkurasi, seperti Duha/Dhuha. Jika kosong, tampilkan pesan yang jelas. |
| Layar baca | Pertahankan urutan segmen. Teks Arab RTL, judul dan petunjuk Indonesia LTR. Harakat dan tanda ayat tidak terpotong pada layar kecil atau saat ukuran teks diperbesar. |
| Ukuran teks | Pengguna bisa mengubah ukuran teks Arab dari layar baca. Pilihan bertahan setelah aplikasi ditutup. |
| Pengulangan | Bedakan pengulangan segmen dan rangkaian. Pada Amaliyah Pondok, rangkaian ayat Laqad dan Al-An'am ditandai 7 dan 3 kali sebagai satu kelompok, bukan per ayat. |
| Varian | Gunakan teks Arab segmen sebagai bacaan bawaan. Pilihan alternatif hanya mengganti segmen terkait. Uji khusus Salat Jenazah dan Doa untuk Mayit. |
| Favorit dan lanjut baca | Favorit tersimpan per bacaan. Satu tombol Lanjut baca membuka kembali segmen terakhir, termasuk setelah aplikasi ditutup. |
| Sumber dan tashih | Tampilkan rujukan dan catatan penyunting yang tersedia. Versi internal menandai entri dan segmen berstatus `review`. Versi publik hanya memuat bacaan yang disetujui. |
| Offline dan aksesibilitas | Katalog, pencarian, layar baca, dan pengaturan berfungsi dalam mode pesawat sejak aplikasi pertama dibuka. Tombol memiliki label yang jelas untuk TalkBack. |

**Alur utama:** Beranda → pilih kategori atau cari judul → buka bacaan → atur ukuran teks atau pilih varian bila tersedia → baca. Saat kembali, pilih **Lanjut baca**.

## Aturan konten dan rilis

- Pertahankan string Arab apa adanya: jangan normalisasi, koreksi otomatis, atau hapus harakat. Gunakan `text_id` sebagai petunjuk atau terjemahan sesuai konteks. `original_documents` hanya untuk audit.
- Verifikasi Yasin: 83 ayat berurutan, ditambah basmalah sebagai segmen terpisah yang tidak dihitung sebagai ayat.
- Dari 27 bacaan, 10 berstatus `review`. Pada build internal, beri label **Perlu Tashih**. Status `edited` atau `matched` bukan persetujuan publikasi.
- Build publik hanya mengemas bacaan yang disetujui pengampu untuk versi dataset tersebut. Periksa hak distribusi dan pertahankan atribusi, tautan, serta pemberitahuan hak cipta Tanzil sesuai ketentuan sumber.

**Urutan pengerjaan:** model dan validasi data → katalog dan layar baca → favorit, pengaturan, dan lanjut baca → QA internal → tashih → persiapan rilis publik.

---

## Lampiran — Prompt implementasi Android

Salin prompt ini ke coding agent dengan kedua file sumber tersedia di workspace.

```text
Anda adalah Android engineer senior. Implementasikan MVP Majmu Pondok, aplikasi Android native untuk membaca doa, wirid, maulid, dan bacaan pondok secara offline. Buat proyek baru bila belum ada. Jika sudah ada, ikuti konvensinya dan jangan timpa perubahan yang tidak terkait.

INPUT
- majmu.json adalah sumber runtime. Baca skema file asli sebelum membuat model. Jika file tidak ada, laporkan bahwa file diperlukan; jangan membuat dataset pengganti atau mengarang teks Arab.
- Majmu_Ratib_Maulid_rapi.docx hanya untuk pemeriksaan editorial dan QA. Jangan menjadikannya sumber runtime atau mencampur lafaz dari kedua file.

STACK
- Kotlin, Jetpack Compose, Material 3, Navigation Compose, ViewModel, StateFlow, Coroutines, kotlinx.serialization, dan Preferences DataStore.
- Gunakan UI → ViewModel → Repository → JSON asset dan DataStore. Tidak perlu backend, akun, Room, atau izin INTERNET untuk MVP.
- UI berbahasa Indonesia. Parse aset di luar main thread dan jangan membaca ulang setiap pindah layar. Sediakan indikator pemuatan dan pesan kesalahan bila aset gagal dibaca.

DATA DAN RENDERING
1. Verifikasi skema v1.0.0, 27 entries, 1295 segments, dan 35 sources. Modelkan entries, segments, sources, repeat_groups, dan variants sesuai file asli. Tangani field opsional. Jangan gunakan original_documents sebagai teks yang ditampilkan.
2. Pertahankan urutan entries dan segments. Tangani seluruh kind pada data, termasuk heading, instruction, name, dan ayah. Render arabic dan name_ar RTL bila tersedia; render judul dan text_id LTR. Jangan mengubah string Arab. Jika menambahkan font, periksa izin bundling dan uji agar harakat serta tanda ayat tidak terpotong.
3. repeat berlaku pada segmen tunggal. repeat_group merujuk ke repeat_groups dalam entri. Tampilkan penanda di awal rangkaian; jangan gandakan segmen atau terapkan pengulangan ke tiap ayat dalam grup.
4. Pada segmen dengan default_variant, gunakan arabic di level segmen sebagai bacaan bawaan. ID bawaan tidak harus ditemukan di array variants. Tampilkan pilihan yang benar-benar tersedia dengan label Indonesia; gunakan teks Arab alternatif apa adanya.
5. Hubungkan source_ids dari entri dan segmen ke sources. Tampilkan sumber dan catatan yang tersedia. Pertahankan atribusi, tautan, dan copyright_notice Tanzil tanpa penulisan ulang. Tautan boleh dibuka di browser; membaca tetap offline.

LAYAR DAN PENYIMPANAN
- Beranda: kategori, pencarian judul tanpa peka kapital, akses favorit, dan satu kartu Lanjut baca bila ada posisi tersimpan. Alias pencarian dikelola terpisah dan tidak mengubah judul asli.
- Layar baca: LazyColumn dengan key segmentId, pengaturan ukuran teks Arab, tombol favorit, info sumber, penanda pengulangan, dan pemilih varian. Beri label aksesibilitas pada tombol.
- Simpan ID favorit, ukuran teks, serta posisi terakhir sebagai entryId dan segmentId di DataStore. Jika segmen hilang, buka dari awal apabila entri masih tersedia. Jika entri tidak boleh tampil, jangan buka.

BUILD DAN TASHIH
- Build internal mengemas aset asli dan membuka semua entri. Labeli entri dan segmen berstatus review sebagai Perlu Tashih. Blok struktural tanpa status bukan kesalahan dan bukan tanda persetujuan.
- Build publik menggunakan daftar persetujuan pengampu berdasarkan versi dataset dan ID entri. Daftar kosong secara default. Jangan menyamakan edited atau matched dengan persetujuan. Batasi semua jalur akses, termasuk pencarian, favorit, lanjut baca, dan akses langsung.
- Jangan sekadar menyembunyikan data di UI. APK publik hanya boleh mengemas turunan dataset yang berisi entri disetujui dan sumber relevan beserta atribusinya, tanpa original_documents atau aset internal. Pertahankan teks Arab identik dengan sumber, perbarui ringkasan turunan, dan uji isi APK. Blokir pembuatan artefak rilis publik bila belum ada daftar persetujuan sah.

TES DAN HASIL KERJA
- Buat tes parsing aset, keunikan ID, referensi sumber dan grup, repeat positif, varian, pencarian, dan filter persetujuan.
- Uji regresi dengan data nyata: Yasin memiliki 83 ayat dan satu basmalah terpisah; rangkaian Al-Ikhlas Ratib al-Haddad ditandai 3 kali sebagai grup; Salat Jenazah dan Doa untuk Mayit dapat berganti varian.
- Uji pada emulator/perangkat bila tersedia: pembukaan pertama dalam mode pesawat, favorit dan lanjut baca setelah aplikasi ditutup, RTL pada layar kecil serta ukuran teks besar, dan TalkBack.
- Jalankan build dan tes yang tersedia. Di README, jelaskan cara menjalankan build internal, memperbarui dataset, mencatat persetujuan, memeriksa APK publik, dan menjalankan tes. Laporkan file yang diubah, hasil build dan tes yang benar-benar dijalankan, serta verifikasi manual yang tersisa.
```
