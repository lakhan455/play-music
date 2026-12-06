-- Run once in this project's Supabase SQL Editor. No service-role key belongs in the APK.
begin;
create table if not exists public.music_collections (
 user_id uuid primary key references auth.users(id) on delete cascade,
 revision bigint not null default 1 check (revision > 0),
 payload jsonb not null check (jsonb_typeof(payload) = 'object' and octet_length(payload::text) <= 2097152),
 updated_at timestamptz not null default now()
);
alter table public.music_collections enable row level security;
revoke all on public.music_collections from anon, authenticated;
grant select on public.music_collections to authenticated;
drop policy if exists "Read own music collection" on public.music_collections;
create policy "Read own music collection" on public.music_collections for select to authenticated using ((select auth.uid()) = user_id);
-- CAS prevents a stale device from overwriting a newer revision. Writes only through this RPC.
create or replace function public.save_music_collection(expected_revision bigint, new_payload jsonb)
returns setof public.music_collections language plpgsql security definer set search_path = '' as $$
declare uid uuid := auth.uid();
begin
 if uid is null then raise exception 'Sign in required' using errcode='42501'; end if;
 if expected_revision < 0 or jsonb_typeof(new_payload) <> 'object' or octet_length(new_payload::text) > 2097152 then raise exception 'Invalid collection'; end if;
 if expected_revision = 0 then
  return query insert into public.music_collections(user_id,payload) values(uid,new_payload) on conflict do nothing returning *;
 else
  return query update public.music_collections set payload=new_payload,revision=revision+1,updated_at=now() where user_id=uid and revision=expected_revision returning *;
 end if;
end $$;
revoke all on function public.save_music_collection(bigint,jsonb) from public, anon;
grant execute on function public.save_music_collection(bigint,jsonb) to authenticated;
commit;
