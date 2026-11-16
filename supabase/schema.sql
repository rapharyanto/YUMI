-- =====================================================================
-- YUMI - Phase 1: katalog resto (READ)
-- Jalankan di Supabase Dashboard -> SQL Editor -> New query -> Run
-- Project: yumi (ref iqahnddcwgivhwvmrxvv) -- sudah dijalankan 2026-11-16.
-- =====================================================================

create table if not exists public.restaurants (
    id             integer generated always as identity primary key,
    name           text             not null,
    category       text             not null,
    image_url      text,
    price_range    text             not null,
    opening_hours  text             not null,
    location       text             not null,
    rating         numeric(2,1)     not null default 0
                       constraint restaurants_rating_range check (rating >= 0 and rating <= 5),
    viewers        integer          not null default 0
                       constraint restaurants_viewers_positive check (viewers >= 0),
    tags           text[]           not null default '{}',
    lat            double precision,
    lng            double precision,
    created_at     timestamptz      not null default now()
);

comment on column public.restaurants.lat is 'Latitude. Dipakai Haversine di sisi klien (data/model/Geo.kt) sampai izin lokasi diimplementasikan.';
comment on column public.restaurants.lng is 'Longitude. Lihat lat.';
comment on column public.restaurants.image_url is 'URL publik Supabase Storage bucket "restaurants". Null = pakai drawable lokal.';

-- Index buat query utama: order by rating desc
create index if not exists restaurants_rating_idx on public.restaurants (rating desc);
create index if not exists restaurants_name_idx   on public.restaurants (name);

-- ---------------------------------------------------------------------
-- Row Level Security
--
-- READ publik: siapa pun yang memegang publishable key boleh membaca katalog.
-- Policy ini HANYA for select, jadi tidak ada INSERT/UPDATE/DELETE dari
-- klien -- data katalog cuma bisa diubah dari dashboard / service role.
-- ---------------------------------------------------------------------
alter table public.restaurants enable row level security;

drop policy if exists "restaurants: public read" on public.restaurants;
create policy "restaurants: public read"
    on public.restaurants
    for select
    using (true);
