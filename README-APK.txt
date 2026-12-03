APLIKASI KASIR ANDROID (APK) - SIAP DIBUILD DI GITHUB
=====================================================
Proyek Android ini memakai identitas, ikon, dan tema navy-biru yang sama
dengan versi iOS (PosMe), dan terhubung langsung ke server kasir Anda.

Keunggulan:
- Tampilan layar penuh tanpa bilah alamat browser.
- Mendukung tombol Cetak Nota (Android Print / RawBT / printer thermal 80mm).
- Mendukung tombol Bagikan Nota langsung ke WhatsApp.
- Mendukung Import Backup & tarik layar untuk menyegarkan (pull-to-refresh).
- Otomatis ikut memakai update terbaru di folder public (termasuk fitur DP
  dan ukuran struk 80mm) tanpa perlu build ulang APK.
- Tekan tombol Kembali (Back) di layar utama untuk keluar atau mengganti
  alamat server kapan saja.

CARA BUILD APK GRATIS LEWAT GITHUB (TANPA ANDROID STUDIO)
1. Buat repositori baru di GitHub, misalnya "PosMe-Android" (Public/Private).
2. Ekstrak ZIP ini, lalu unggah SEMUA isi folder KasirAndroid ke repositori
   (termasuk folder .github, app, build.gradle.kts, settings.gradle.kts,
   gradle.properties).
   - Tips: Jika mengunggah lewat web GitHub dan folder .github tidak ikut,
     klik Add file > Create new file, ketik nama:
     .github/workflows/build-apk.yml
     lalu tempel isi file build-apk.yml dari ZIP ini.
3. Buka tab "Actions" di GitHub, pilih workflow "Build APK", lalu klik
   "Run workflow" (atau tunggu otomatis jalan setelah push).
4. Tunggu sekitar 2-4 menit sampai status berubah hijau.
5. Klik run yang hijau > gulir ke bagian "Artifacts" > unduh "Kasir-APK".
6. Ekstrak ZIP artifact tersebut -> Anda akan mendapat file "Kasir-Android.apk".
7. Kirim "Kasir-Android.apk" ke HP Android lalu pasang (aktifkan izin
   "Instal aplikasi dari sumber tidak dikenal" jika diminta).

PEMAKAIAN PERTAMA DI HP ANDROID
- Saat pertama dibuka, masukkan alamat server kasir Anda
  (contoh: https://neo.tail5bf676.ts.net atau http://100.x.x.x:3000),
  lalu ketuk "Simpan & Buka".
