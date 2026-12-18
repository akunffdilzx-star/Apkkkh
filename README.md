# Flux Party — Multi-Game Android Party App (Liquid Glass Edition)

Aplikasi party game Android **Flux Party** (`com.fluxparty.multigame`) dengan tema visual **Liquid Glass**, enam permainan lengkap yang dapat dimainkan secara **Lokal (Pass & Play)**, **Lawan Bot**, maupun **Mabar Online Lintas Jaringan (Firebase Firestore + Google Sign-In)**, dukungan **Multi-Profil Pemain**, **Ikon Kustom Per Game**, **Tombol Mikrofon On/Off di Semua Game**, dan sistem audio sintetis orisinal.

> **Catatan Platform & Kejujuran Implementasi:**
> Proyek dibangun menggunakan **Kotlin + Jetpack Compose + Gradle** agar dapat langsung dikompilasi dan dijalankan di lingkungan Android APK.
> - **Mabar Online Lintas Jaringan** menggunakan **Firebase Authentication (Google Sign-In via Credential Manager)** dan **Cloud Firestore** dengan kode ruang 6 huruf/angka sehingga pemain di jaringan internet berbeda dapat bergabung ke ruang yang sama secara real-time.
> - **Mikrofon On/Off (`RECORD_AUDIO`)** mendeteksi level mikrofon lokal secara nyata melalui Android `AudioRecord` dan menyinkronkan status indikator Mic On/Off peserta di ruang online. Streaming suara real-time antar jaringan memerlukan relay WebRTC/TURN terpisah yang belum disertakan.

## Daftar 6 Permainan

1. **Catur**
   - Papan 8×8 dengan bidak vektor kustom berkualitas tinggi dan label koordinat luar papan (`a–h`, `1–8`).
   - Mendukung semua aturan standar: langkah legal, skak, skakmat, pat, promosi pion (Menteri/Benteng/Gajah/Kuda), rokade, en passant, riwayat langkah, dan undo (mode lokal).
   - Mendukung 2 pemain lokal, vs Bot taktis, dan Mabar Online lintas jaringan.

2. **Tebak Kata (Sambung Huruf)**
   - Sistem memberikan huruf awal acak (misalnya `D`). Pemain 1 menjawab kata berawalan `D` (misalnya `DOMBA`), lalu Pemain 2 wajib menjawab dengan huruf terakhir kata sebelumnya (`A`), dan seterusnya.
   - Validasi huruf awal otomatis, pencegahan kata duplikat, batas waktu per giliran, dan skor berbasis kecepatan + panjang kata.

3. **UNO**
   - Tampilan kartu bergaya UNO autentik (bingkai putih, oval miring, 4 kuadran Wild, garis bawah angka 6/9, simbol klasik).
   - Interaksi dua langkah saat giliran: ketuk kartu pilihan → tekan **Mainkan Kartu**, atau tekan **Ambil Kartu**.
   - Aturan penuh Skip, Reverse, +2, Wild, Wild +4, teriak **UNO!**, penalti lupa UNO, dan opsional stacking +2/+4.

4. **UNO Flip**
   - Kartu dua sisi (Sisi Terang & Sisi Gelap) dengan efek flip animatif, Draw One (+1), Draw Five (+5), Skip Everyone, Wild +2, dan Wild Draw Color.

5. **UNO No Mercy**
   - Aturan penumpukan penalti ekstrem (+2, +4, +6, +10), Mercy Rule eliminasi otomatis pada ≥25 kartu, Discard All, Skip Everyone, 0 Oper Tangan, 7 Tukar Tangan, dan Color Roulette.

6. **Tebak Gambar**
   - **Semua pemain memilih kata rahasia** masing-masing di awal ronde.
   - **Fase Menggambar (50 detik/pemain)**: Palet 12 warna, 4 ukuran pen, **Hapus** (penghapus), **Undo**, **Hapus Semua**, dan **Selesai Gambar**. Jika pemain selesai lebih awal, permainan menunggu semua pemain selesai menggambar atau waktu habis sebelum masuk fase tebak.
   - **Fase Menebak (40 detik/gambar)**: Menampilkan **Gambar + Nama Pembuat Gambar**. Pembuat gambar tidak boleh menebak gambar miliknya sendiri (dan dalam mode 2 Tim, hanya tim lawan yang menebak).

## Fitur Pendukung

- **Multi-Profil Pemain**: Tambah, pilih, ubah, dan hapus beberapa profil pemain dengan nama & avatar kustom.
- **Ikon Kustom Per Game**: Setiap kartu game menampilkan ilustrasi ikon khusus sesuai jenis permainannya.
- **Kontrol Mikrofon On/Off**: Tersedia di bilah atas pada semua layar permainan.
- **Tema Liquid Glass + Mode Kaca Ringan**: Panel kaca transparan dengan aksen biru, ungu, cyan, dan pink serta opsi nonaktifkan blur untuk performa lebih ringan.

## Build & Uji

```bash
./gradlew assembleDebug
./gradlew :app:testDebugUnitTest
```
