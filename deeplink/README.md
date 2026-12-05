# Membuat tautan share benar-benar membuka aplikasi YUMI

Saat ini teks share berisi dua tautan:

```
https://yumi.app/resto/46      <- bisa diklik di WhatsApp/chat
yumi://resto/46                <- langsung membuka aplikasi
```

Agar tautan **https** ikut membuka aplikasi, dibutuhkan dua hal di domain
yang benar-benar milikmu:

1. `/.well-known/assetlinks.json`  -> Android App Links (verifikasi domain)
2. Halaman `/resto/<id>`           -> pengalih ke `yumi://resto/<id>`

## Cara termudah: Firebase Hosting (gratis, sudah ada project Firebase-nya)

1. Ganti `yumi.app` di `Bagikan.kt` dengan domain Firebase Hosting kamu,
   misalnya `yumi-app.web.app`.
2. Ambil SHA-256 sertifikat signing:

   ```bash
   keytool -list -v -keystore "%USERPROFILE%\.android\debug.keystore" ^
           -alias androiddebugkey -storepass android -keypass android
   ```

   Salin baris **SHA256:** ke `assetlinks.json`.
3. Susun folder:
   ```
   hosting/
     .well-known/assetlinks.json
     resto/index.html
     index.html
   ```
4. Deploy:
   ```bash
   firebase init hosting
   firebase deploy --only hosting
   ```

Setelah itu, siapa pun yang menekan tautan share akan:
- langsung masuk ke YUMI (App Links terverifikasi), atau
- lewat halaman pengalih kalau App Links belum terverifikasi.

Untuk demo sekarang tanpa domain, tautan `yumi://resto/<id>` sudah berfungsi
dan bisa diuji dengan:

```bash
adb shell am start -a android.intent.action.VIEW -d "yumi://resto/46"
```
