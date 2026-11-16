-- =====================================================================
-- YUMI - Phase 1: seed 7 resto
-- Sumber: data yang sebelumnya hardcoded di NearbyTab.kt (nearbyList +
-- nearbyDetailsList). Koordinat dihitung supaya jarak Haversine dari
-- UMN (-6.2562, 106.6186) sama dengan angka jarak di UI lama.
--
-- image_url diisi NULL dulu. Setelah gambar diupload ke bucket Storage
-- "restaurants", jalankan supabase/storage_urls.sql.
--
-- Aman dijalankan berulang: truncate dulu.
-- =====================================================================

truncate table public.restaurants restart identity;

insert into public.restaurants
    (name, category, image_url, price_range, opening_hours, location,
     rating, viewers, tags, lat, lng)
values
    ('Kopi Kenangan', 'Kedai Kopi, Roti & Minuman', NULL, 'Rp15.000 - Rp45.000 per orang', 'Buka 08.00 - 22.00', 'Ruko Bolsena, Kabupaten Tangerang', 4.8, 15400, ARRAY['Halal', 'Kopi', 'Roti', 'Enak', 'Nongkrong']::text[], -6.24221, 106.632674),
    ('Kwetiau 28 AHo', 'Restoran China', NULL, 'Rp50.000 - Rp75.000 per orang', 'Buka 09.00 - 23.00', 'Summarecon Digital Center, Kabupaten Tangerang', 4.5, 1200, ARRAY['Halal', 'Kwetiau Sapi', 'Nasi Goreng', 'Enak', 'Garansi']::text[], -6.255731, 106.621273),
    ('McDonald''s', 'Restoran Cepat Saji', NULL, 'Rp30.000 - Rp75.000 per orang', 'Buka 24 Jam', 'Summarecon Digital Center, Kabupaten Tangerang', 4.7, 17000, ARRAY['Halal', 'Ayam Spicy', 'Es Krim', 'Burger', 'Wi-Fi']::text[], -6.256435, 106.621304),
    ('Podjok Selera Nusantara', 'Restoran Indonesia', NULL, 'Rp25.000 - Rp50.000 per orang', 'Buka 10.00 - 22.00', '8N & 8M, Jl. Quantum Raya, Kabupaten Tangerang', 3.3, 1300, ARRAY['Halal', 'Rumahan', 'Dekat Kampus', 'Murah Meriah']::text[], -6.2574, 106.615284),
    ('Warton Gading Serpong', 'Warung Tegal', NULL, 'Rp25.000 - Rp50.000 per orang', 'Buka 09.00 - 17.00', 'Ruko Newton Barat, Kabupaten Tangerang', 3.5, 2400, ARRAY['Halal', 'Prasmanan', 'Porsi Mantap', 'Murah Meriah']::text[], -6.254177, 106.615074),
    ('Five Monkeys Burger', 'Restoran Hamburger', NULL, 'Rp75.000 - Rp100.000 per orang', 'Buka 10.00 - 21.00', 'Bez Walk South Wing, Kabupaten Tangerang', 4.2, 5600, ARRAY['Halal', 'Burger', 'Daging Juicy', 'Aesthetic']::text[], -6.261312, 106.622915),
    ('Kedai Sambal Cobek Bu Yudhi', 'Ayam & Bebek, Aneka Sambal', NULL, 'Rp20.000 - Rp50.000 per orang', 'Buka 10.00 - 19.30', 'Medang, Pagedangan, Kabupaten Tangerang', 4.0, 10200, ARRAY['Halal', 'Pedas', 'Ayam Penyet', 'Murah', 'Ramai']::text[], -6.262559, 106.610976);

select id, name, rating, viewers, array_length(tags, 1) as n_tags, lat, lng
from public.restaurants
order by rating desc;
