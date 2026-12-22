-- VIBRA ADMIN ACCESS MIGRATION
-- Run once in Supabase Dashboard > SQL Editor.
-- Admin UID configured for this VIBRA project.

create table if not exists public.app_admins (
  user_id uuid primary key references auth.users(id) on delete cascade,
  created_at timestamptz not null default now()
);

alter table public.app_admins enable row level security;

-- A signed-in user can only verify their own admin membership.
drop policy if exists "Admins can read own admin record" on public.app_admins;
create policy "Admins can read own admin record"
on public.app_admins for select
to authenticated
using (user_id = (select auth.uid()));

-- Admins can review all video rows, including unpublished rows.
drop policy if exists "Admins can read all videos" on public.videos;
create policy "Admins can read all videos"
on public.videos for select
to authenticated
using (
  exists (
    select 1 from public.app_admins a
    where a.user_id = (select auth.uid())
  )
);

-- Admins can remove any video row. Storage object deletion is separately authorized below.
drop policy if exists "Admins can delete any video row" on public.videos;
create policy "Admins can delete any video row"
on public.videos for delete
to authenticated
using (
  exists (
    select 1 from public.app_admins a
    where a.user_id = (select auth.uid())
  )
);

-- Admins can delete video objects from the videos bucket.
drop policy if exists "Admins can delete any video object" on storage.objects;
create policy "Admins can delete any video object"
on storage.objects for delete
to authenticated
using (
  bucket_id = 'videos'
  and exists (
    select 1 from public.app_admins a
    where a.user_id = (select auth.uid())
  )
);

-- The account must already exist in Supabase Authentication > Users.
-- This UUID is the admin user's auth.users.id.
insert into public.app_admins (user_id)
select id from auth.users
where id = '163e0ea7-6518-48f1-907f-04ed76a6051e'::uuid
on conflict (user_id) do nothing;

-- Verify the admin was added. This should return one row for the configured UID.
select u.email, a.user_id, a.created_at
from public.app_admins a
join auth.users u on u.id = a.user_id;
