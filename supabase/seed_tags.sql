-- =====================================================================
-- YUMI — isi kolom `tags` untuk SELURUH katalog resto
-- Jalankan di Supabase Dashboard -> SQL Editor -> New query -> Run
--
-- Kenapa perlu: banyak baris `restaurants` punya `tags` = {} (kosong),
-- sehingga chip di kartu For You / Nearby tidak menampilkan apa pun.
-- Isian di bawah diturunkan dari data yang MEMANG ada di baris itu:
--
--   1. Status halal   -> kolom `is_halal`        -> "Halal" / "Non-Halal"
--   2. Jam buka-tutup -> kolom `opening_hours`   -> "24 Jam" / "Buka Pagi" /
--                                                  "Buka Siang" / "Tutup Larut" /
--                                                  "Buka Malam"
--   3. Tipe tempat    -> kolom `category`        -> "Kafe" / "Cepat Saji" / "Restoran"
--   4. Jenis kuliner  -> tag OSM lama + nama resto -> "Bakmi", "Sushi", "Kopi", ...
--
-- Urutan tag sengaja tetap: halal dulu, lalu jam, lalu tipe, lalu kuliner.
-- Kartu hanya menampilkan 5 chip pertama, jadi urutan ini yang menentukan
-- informasi mana yang terlihat duluan.
--
-- Aturan turunan jam buka (prioritas atas ke bawah):
--   "24 Jam"      -> opening_hours mengandung 24/7
--   "Buka Malam"  -> jam buka paling awal >= 17.00 (tempat yang memang malam)
--   "Tutup Larut" -> ada jam tutup >= 23.00 (termasuk lewat tengah malam)
--   "Buka Pagi"   -> jam buka paling awal <= 08.30
--   "Buka Siang"  -> sisanya
--
-- Skrip ini idempoten: aman dijalankan berulang kali.
-- =====================================================================

update public.restaurants as r
set tags = v.tags,
    updated_at = now()
from (values
    (1, array['Non-Halal', 'Tutup Larut', 'Restoran', 'Kuliner Tionghoa']::text[])
    (2, array['Halal', 'Buka Pagi', 'Restoran', 'Ayam', 'Pedes']::text[])
    (3, array['Halal', 'Tutup Larut', 'Restoran', 'Kuliner Indonesia', 'Kuliner Tionghoa']::text[])
    (4, array['Non-Halal', 'Buka Pagi', 'Restoran', 'Bakmi']::text[])
    (5, array['Halal', 'Buka Pagi', 'Restoran', 'Bakmi']::text[])
    (6, array['Halal', 'Tutup Larut', 'Kafe', 'Kopi', 'Dessert']::text[])
    (7, array['Non-Halal', 'Buka Malam', 'Restoran', 'Kuliner Barat', 'Nongkrong']::text[])
    (8, array['Halal', 'Tutup Larut', 'Cepat Saji', 'Burger']::text[])
    (9, array['Halal', 'Tutup Larut', 'Kafe', 'Kopi', 'Dessert']::text[])
    (10, array['Halal', 'Buka Siang', 'Cepat Saji', 'Pizza']::text[])
    (11, array['Halal', 'Tutup Larut', 'Restoran', 'Kuliner Indonesia', 'Nongkrong']::text[])
    (12, array['Halal', 'Buka Pagi', 'Cepat Saji', 'Donat', 'Kopi']::text[])
    (13, array['Halal', 'Tutup Larut', 'Kafe', 'Kopi', 'Roti & Kue']::text[])
    (14, array['Halal', 'Tutup Larut', 'Restoran', 'Kuliner Indonesia']::text[])
    (15, array['Non-Halal', 'Tutup Larut', 'Restoran', 'Kuliner Jepang', 'Ramen']::text[])
    (16, array['Halal', 'Tutup Larut', 'Kafe', 'Karaoke', 'Nongkrong']::text[])
    (17, array['Halal', 'Tutup Larut', 'Restoran', 'Kuliner Barat', 'Nongkrong']::text[])
    (18, array['Halal', 'Tutup Larut', 'Cepat Saji', 'Kuliner Jepang']::text[])
    (19, array['Halal', 'Buka Siang', 'Restoran', 'Kuliner Tionghoa']::text[])
    (20, array['Halal', 'Tutup Larut', 'Restoran', 'Kuliner Jepang']::text[])
    (21, array['Halal', 'Buka Siang', 'Restoran', 'Kuliner Tionghoa']::text[])
    (22, array['Halal', 'Buka Siang', 'Restoran', 'Kuliner Internasional', 'Nongkrong']::text[])
    (23, array['Halal', 'Tutup Larut', 'Restoran', 'Kuliner Indonesia', 'Ramah Kantong']::text[])
    (24, array['Halal', 'Tutup Larut', 'Restoran', 'Bakmi', 'Kuliner Tionghoa']::text[])
    (25, array['Halal', 'Tutup Larut', 'Restoran', 'Sushi', 'Kuliner Jepang']::text[])
    (26, array['Halal', 'Tutup Larut', 'Restoran', 'Kopi', 'Kuliner Indonesia']::text[])
    (27, array['Halal', 'Tutup Larut', 'Restoran', 'Kuliner Indonesia', 'Pedes']::text[])
    (28, array['Halal', 'Buka Pagi', 'Cepat Saji', 'Ayam']::text[])
    (29, array['Halal', 'Buka Siang', 'Restoran', 'Kuliner Indonesia', 'Ramah Kantong']::text[])
    (30, array['Halal', 'Tutup Larut', 'Kafe', 'Kopi', 'Ramah Kantong']::text[])
    (31, array['Halal', 'Tutup Larut', 'Kafe', 'Kopi', 'Ramah Kantong']::text[])
    (32, array['Halal', 'Buka Siang', 'Restoran', 'Kuliner Indonesia', 'Seafood']::text[])
    (33, array['Halal', 'Buka Siang', 'Restoran', 'Sushi', 'Vegetarian']::text[])
    (34, array['Halal', 'Tutup Larut', 'Restoran', 'Kuliner Indonesia', 'Nongkrong']::text[])
    (35, array['Halal', 'Tutup Larut', 'Restoran', 'Martabak']::text[])
    (36, array['Halal', 'Tutup Larut', 'Restoran', 'Martabak', 'Ramah Kantong']::text[])
    (37, array['Halal', '24 Jam', 'Cepat Saji', 'Burger']::text[])
    (38, array['Halal', '24 Jam', 'Cepat Saji', 'Burger']::text[])
    (39, array['Halal', 'Tutup Larut', 'Cepat Saji', 'Donat', 'Ramah Kantong']::text[])
    (40, array['Non-Halal', 'Tutup Larut', 'Restoran', 'Kuliner Tionghoa', 'Kuliner Indonesia']::text[])
    (41, array['Halal', 'Buka Pagi', 'Restoran', 'Seafood', 'Pedes']::text[])
    (42, array['Halal', 'Tutup Larut', 'Restoran', 'Kuliner Jepang']::text[])
    (43, array['Halal', 'Tutup Larut', 'Restoran', 'Kuliner Indonesia', 'Padang']::text[])
    (44, array['Non-Halal', 'Buka Pagi', 'Restoran', 'Bakmi', 'Kuliner Tionghoa']::text[])
    (45, array['Halal', 'Tutup Larut', 'Restoran', 'Kuliner Internasional']::text[])
    (46, array['Halal', 'Tutup Larut', 'Restoran', 'Kuliner Indonesia', 'Padang']::text[])
    (47, array['Halal', 'Buka Pagi', 'Kafe', 'Kopi', 'Sarapan']::text[])
    (48, array['Halal', 'Buka Siang', 'Restoran', 'Pizza']::text[])
    (49, array['Non-Halal', 'Tutup Larut', 'Restoran', 'Steak', 'Kuliner Barat']::text[])
    (50, array['Halal', '24 Jam', 'Restoran', 'Burger']::text[])
    (51, array['Halal', 'Tutup Larut', 'Restoran', 'Kuliner Indonesia', 'Ramah Kantong']::text[])
    (52, array['Halal', 'Buka Siang', 'Cepat Saji', 'Ayam', 'Pedes']::text[])
    (53, array['Halal', 'Buka Siang', 'Restoran', 'Ayam', 'Kuliner Indonesia']::text[])
    (54, array['Halal', 'Tutup Larut', 'Kafe', 'Roti & Kue', 'Kopi']::text[])
    (55, array['Halal', 'Tutup Larut', 'Restoran', 'Kuliner Indonesia', 'Nongkrong']::text[])
    (56, array['Non-Halal', 'Tutup Larut', 'Restoran', 'Sate']::text[])
    (57, array['Halal', 'Tutup Larut', 'Restoran', 'Kuliner Indonesia']::text[])
    (58, array['Halal', 'Buka Pagi', 'Kafe', 'Kopi']::text[])
    (59, array['Halal', 'Tutup Larut', 'Restoran', 'Sushi', 'Kuliner Jepang']::text[])
    (60, array['Halal', 'Tutup Larut', 'Cepat Saji', 'Kuliner Meksiko']::text[])
    (61, array['Halal', 'Tutup Larut', 'Restoran', 'Kuliner Indonesia', 'Nongkrong']::text[])
    (62, array['Halal', 'Tutup Larut', 'Restoran', 'Kuliner Indonesia', 'Pedes']::text[])
    (63, array['Halal', 'Tutup Larut', 'Restoran', 'Kuliner Indonesia', 'Pedes']::text[])
    (64, array['Halal', 'Buka Malam', 'Kafe', 'Kuliner Nusantara', 'Nongkrong']::text[])
) as v(id, tags)
where r.id = v.id;

-- Cek hasil: tidak boleh ada lagi tags kosong.
select count(*) filter (where tags = '{}') as masih_kosong,
       count(*)                                as total_resto,
       min(cardinality(tags))                  as tag_minimal,
       max(cardinality(tags))                  as tag_maksimal
from public.restaurants;
