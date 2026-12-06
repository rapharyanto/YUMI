-- =====================================================================
-- YUMI: isi image_url setelah gambar diupload ke Storage
--
-- LANGKAH:
-- 1. Dashboard -> Storage -> New bucket -> nama "restaurants", centang "Public bucket".
-- 2. Upload file yang dipakai (ambil dari app/src/main/res/drawable/):
--      kopi_kenangan_food.jpg  -> Kopi Kenangan Ruko Bolsena & Kopi Kenangan SDC
--      mekdi.png               -> McDonald's (Rotunda/Bolsena) dan McDonald's (SDC)
--      bu_yudhi.png            -> Kedai Sambal Cobek Bu Yudhi
--    File lain (kwetiau_aho, podjok_nusantara, warton, five_monkeys) belum punya
--    resto di database. Upload nanti kalau resto itu ditambahkan.
-- 3. Jalankan file ini. Match memakai NAMA, bukan id, karena id bisa berubah.
-- =====================================================================

update public.restaurants r
set image_url = v.url
from (values
    ('Kopi Kenangan Ruko Bolsena',    'https://iqahnddcwgivhwvmrxvv.supabase.co/storage/v1/object/public/restaurants/kopi_kenangan_food.jpg'),
    ('Kopi Kenangan SDC',             'https://iqahnddcwgivhwvmrxvv.supabase.co/storage/v1/object/public/restaurants/kopi_kenangan_food.jpg'),
    ('McDonald''s (Rotunda/Bolsena)', 'https://iqahnddcwgivhwvmrxvv.supabase.co/storage/v1/object/public/restaurants/mekdi.png'),
    ('McDonald''s (SDC)',             'https://iqahnddcwgivhwvmrxvv.supabase.co/storage/v1/object/public/restaurants/mekdi.png'),
    ('Kedai Sambal Cobek Bu Yudhi',   'https://iqahnddcwgivhwvmrxvv.supabase.co/storage/v1/object/public/restaurants/bu_yudhi.png')
) as v(name, url)
where r.name = v.name;

select id, name, image_url from public.restaurants where image_url is not null order by id;
