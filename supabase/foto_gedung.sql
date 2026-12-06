-- =====================================================================
-- YUMI: "Foto Gedung" + "Foto Menu Populer"
--
-- STATUS SEKARANG (sudah dijalankan, bukan rencana):
--   * bucket Storage `restaurants` ada dan PUBLIK
--   * 356 foto terupload: 60 foto gedung + 296 foto menu, total ~51 MB
--   * 60 dari 64 resto sudah punya foto_gedung + menu_foto
--   * 4 resto belum ada fotonya (daftarnya di bagian bawah)
--
-- Path di Storage:
--   gedung/<Nama Resto>/<nama file asli>.jpg
--   menu/<Nama Resto>/<nama file asli>.jpg
--
-- Nama file SENGAJA dipertahankan apa adanya (tidak di-slug), karena aplikasi
-- mengambil NAMA MENU dari nama file itu. Contoh:
--   menu/Angke/Babi%20Hong.jpg  ->  "Babi Hong"
-- Lihat data/model/FotoResto.kt (fungsi itemMenu / rapikanNamaMenu).
--
-- ---------------------------------------------------------------------
-- ARTI KOLOM
-- ---------------------------------------------------------------------
-- foto_gedung  text     Satu foto bangunan/tempat resto. Foto yang SAMA
--                       dipakai di lima tempat:
--                         1. kartu For You
--                         2. kartu Nearby
--                         3. header (foto besar) Detail Resto
--                         4. tile besar di bento foto halaman Peta
--                         5. kartu "Tempat Tersimpan" di Profil
--
-- menu_foto    text[]   Maksimal 5 URL foto menu. URUTAN PENTING: elemen
--                       ke-1 (index 0) dan ke-2 (index 1) juga tampil
--                       sebagai dua tile kecil di halaman Peta.
--
-- Selama kedua kolom NULL, aplikasi memakai drawable lokal di APK
-- (lihat data/model/FotoResto.kt) — jadi layar tidak pernah kosong.
-- =====================================================================

alter table public.restaurants add column if not exists foto_gedung text;
alter table public.restaurants add column if not exists menu_foto text[];

comment on column public.restaurants.foto_gedung is
    'Foto Gedung: satu foto bangunan/tempat resto. Sumber tunggal untuk kartu For You, Nearby, header Detail, bento Peta, dan Tempat Tersimpan di Profil. Null = pakai drawable lokal.';
comment on column public.restaurants.menu_foto is
    'Foto Menu Populer: array URL, urutan penting. Elemen [1] dan [2] juga dipakai sebagai 2 tile kecil di halaman Peta. Null = pakai drawable lokal.';

-- ---------------------------------------------------------------------
-- CARA MENGGANTI FOTO (tanpa menyentuh kode)
-- ---------------------------------------------------------------------
-- 1. Dashboard -> Storage -> bucket `restaurants` -> folder gedung/<Nama Resto>
--    Upload foto baru, hapus yang lama.
-- 2. Kalau NAMA FILE berubah, perbarui URL-nya:
--      update public.restaurants
--         set foto_gedung = 'https://iqahnddcwgivhwvmrxvv.supabase.co/storage/v1/object/public/restaurants/gedung/Angke/Gedung%20Angke.jpg'
--       where id = 1;
--
-- Untuk foto menu, ganti elemen array-nya (urutan = urutan tampil di app):
--      update public.restaurants
--         set menu_foto = array[
--           'https://iqahnddcwgivhwvmrxvv.supabase.co/storage/v1/object/public/restaurants/menu/Angke/Ayam%20Kuluyuk.jpg',
--           'https://iqahnddcwgivhwvmrxvv.supabase.co/storage/v1/object/public/restaurants/menu/Angke/Babi%20Hong.jpg'
--         ]
--       where id = 1;
-- ---------------------------------------------------------------------

-- ---------------------------------------------------------------------
-- CEK DATA
-- ---------------------------------------------------------------------
-- select id, name, foto_gedung, coalesce(array_length(menu_foto,1),0) as jml_menu
--   from public.restaurants order by id;

-- 4 resto yang belum punya foto sama sekali:
--   43 Padang Merdeka | 51 Ri Kitchen - Cluster Bohemia
--   59 Sushi Mentai   | 64 Warung Senja
select id, name from public.restaurants where foto_gedung is null order by id;

-- 3 resto yang foto menunya kurang dari 5:
--   44 Pangsit Mie Palu (3) | 57 Solaria SDC (4) | 62 Waroeng SS (4)
select id, name, array_length(menu_foto, 1) as jml_menu
  from public.restaurants
 where coalesce(array_length(menu_foto, 1), 0) < 5
 order by id;
