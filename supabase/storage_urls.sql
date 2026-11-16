-- =====================================================================
-- YUMI - Phase 1: isi image_url setelah gambar diupload ke Storage
--
-- LANGKAH:
-- 1. Dashboard -> Storage -> New bucket -> nama "restaurants",
--    centang "Public bucket".
-- 2. Upload 7 file ini dari app/src/main/res/drawable/:
--      kopi_kenangan_food.jpg, kwetiau_aho.png, mekdi.png,
--      podjok_nusantara.png, warton.png, five_monkeys.png, bu_yudhi.png
-- 3. Ganti :BASE di bawah dengan URL bucket kamu. Bentuknya:
--      https://<PROJECT_REF>.supabase.co/storage/v1/object/public/restaurants/
--    PROJECT_REF project lu: iqahnddcwgivhwvmrxvv
--    :BASE di bawah SUDAH diisi dengan URL bucket project itu.
-- 4. Run.
-- =====================================================================

update public.restaurants
set image_url = case id
    when 1 then 'https://iqahnddcwgivhwvmrxvv.supabase.co/storage/v1/object/public/restaurants/' || 'kopi_kenangan_food.jpg'
    when 2 then 'https://iqahnddcwgivhwvmrxvv.supabase.co/storage/v1/object/public/restaurants/' || 'kwetiau_aho.png'
    when 3 then 'https://iqahnddcwgivhwvmrxvv.supabase.co/storage/v1/object/public/restaurants/' || 'mekdi.png'
    when 4 then 'https://iqahnddcwgivhwvmrxvv.supabase.co/storage/v1/object/public/restaurants/' || 'podjok_nusantara.png'
    when 5 then 'https://iqahnddcwgivhwvmrxvv.supabase.co/storage/v1/object/public/restaurants/' || 'warton.png'
    when 6 then 'https://iqahnddcwgivhwvmrxvv.supabase.co/storage/v1/object/public/restaurants/' || 'five_monkeys.png'
    when 7 then 'https://iqahnddcwgivhwvmrxvv.supabase.co/storage/v1/object/public/restaurants/' || 'bu_yudhi.png'
    end
where id between 1 and 7;

select id, name, image_url from public.restaurants order by id;
