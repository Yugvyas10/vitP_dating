-- ============================================================================
-- vit-dating — Row Level Security (RLS) & Private Storage Bucket Policies
-- Zero client mutations allowed on entitlements, daily_usage, swipes, matches.
-- ============================================================================

-- ----------------------------------------------------------------------------
-- Helper predicates (SECURITY DEFINER + locked search_path)
-- ----------------------------------------------------------------------------
create or replace function public.is_blocked(p_a uuid, p_b uuid)
returns boolean
language sql
stable
security definer
set search_path = public
as $$
  select exists (
    select 1
    from public.blocks b
    where (b.blocker_id = p_a and b.blocked_id = p_b)
       or (b.blocker_id = p_b and b.blocked_id = p_a)
  );
$$;

create or replace function public.are_active_matches(p_a uuid, p_b uuid)
returns boolean
language sql
stable
security definer
set search_path = public
as $$
  select exists (
    select 1
    from public.matches m
    where m.unmatched_at is null
      and m.user_a_id = least(p_a, p_b)
      and m.user_b_id = greatest(p_a, p_b)
  );
$$;

create or replace function public.is_active_match_participant(p_match_id uuid, p_user_id uuid)
returns boolean
language sql
stable
security definer
set search_path = public
as $$
  select exists (
    select 1
    from public.matches m
    where m.id = p_match_id
      and m.unmatched_at is null
      and (m.user_a_id = p_user_id or m.user_b_id = p_user_id)
      and not public.is_blocked(m.user_a_id, m.user_b_id)
  );
$$;

revoke all on function public.is_blocked(uuid, uuid) from public;
revoke all on function public.are_active_matches(uuid, uuid) from public;
revoke all on function public.is_active_match_participant(uuid, uuid) from public;
grant execute on function public.is_blocked(uuid, uuid) to authenticated;
grant execute on function public.are_active_matches(uuid, uuid) to authenticated;
grant execute on function public.is_active_match_participant(uuid, uuid) to authenticated;

-- ----------------------------------------------------------------------------
-- Enable RLS on every table
-- ----------------------------------------------------------------------------
alter table public.interests enable row level security;
alter table public.profiles enable row level security;
alter table public.profile_photos enable row level security;
alter table public.swipes enable row level security;
alter table public.matches enable row level security;
alter table public.messages enable row level security;
alter table public.blocks enable row level security;
alter table public.reports enable row level security;
alter table public.entitlements enable row level security;
alter table public.daily_usage enable row level security;
alter table public.device_tokens enable row level security;

-- ----------------------------------------------------------------------------
-- interests (read-only catalog)
-- ----------------------------------------------------------------------------
drop policy if exists "interests_select_authenticated" on public.interests;
create policy "interests_select_authenticated"
  on public.interests for select
  to authenticated
  using (true);

-- ----------------------------------------------------------------------------
-- profiles
-- Direct reads restricted to self + active non-blocked matches.
-- Discovery candidates are served strictly through get_discovery_candidates().
-- ----------------------------------------------------------------------------
drop policy if exists "profiles_select_self_or_match" on public.profiles;
create policy "profiles_select_self_or_match"
  on public.profiles for select
  to authenticated
  using (
    id = auth.uid()
    or (
      public.are_active_matches(auth.uid(), id)
      and not public.is_blocked(auth.uid(), id)
    )
  );

drop policy if exists "profiles_insert_own" on public.profiles;
create policy "profiles_insert_own"
  on public.profiles for insert
  to authenticated
  with check (id = auth.uid());

drop policy if exists "profiles_update_own" on public.profiles;
create policy "profiles_update_own"
  on public.profiles for update
  to authenticated
  using (id = auth.uid())
  with check (id = auth.uid());

-- ----------------------------------------------------------------------------
-- profile_photos
-- ----------------------------------------------------------------------------
drop policy if exists "profile_photos_select_self_or_match" on public.profile_photos;
create policy "profile_photos_select_self_or_match"
  on public.profile_photos for select
  to authenticated
  using (
    user_id = auth.uid()
    or (
      public.are_active_matches(auth.uid(), user_id)
      and not public.is_blocked(auth.uid(), user_id)
    )
  );

drop policy if exists "profile_photos_insert_own" on public.profile_photos;
create policy "profile_photos_insert_own"
  on public.profile_photos for insert
  to authenticated
  with check (
    user_id = auth.uid()
    and split_part(storage_path, '/', 1) = auth.uid()::text
  );

drop policy if exists "profile_photos_update_own" on public.profile_photos;
create policy "profile_photos_update_own"
  on public.profile_photos for update
  to authenticated
  using (user_id = auth.uid())
  with check (
    user_id = auth.uid()
    and split_part(storage_path, '/', 1) = auth.uid()::text
  );

drop policy if exists "profile_photos_delete_own" on public.profile_photos;
create policy "profile_photos_delete_own"
  on public.profile_photos for delete
  to authenticated
  using (user_id = auth.uid());

-- ----------------------------------------------------------------------------
-- swipes (SELECT own outgoing only; INSERT/DELETE strictly via RPC)
-- ----------------------------------------------------------------------------
drop policy if exists "swipes_select_own_outgoing" on public.swipes;
create policy "swipes_select_own_outgoing"
  on public.swipes for select
  to authenticated
  using (swiper_id = auth.uid());

-- ----------------------------------------------------------------------------
-- matches (SELECT active matches for participants; mutations strictly via RPC)
-- ----------------------------------------------------------------------------
drop policy if exists "matches_select_participant" on public.matches;
create policy "matches_select_participant"
  on public.matches for select
  to authenticated
  using (
    unmatched_at is null
    and (user_a_id = auth.uid() or user_b_id = auth.uid())
    and not public.is_blocked(user_a_id, user_b_id)
  );

-- ----------------------------------------------------------------------------
-- messages (participants of active, unblocked match only)
-- ----------------------------------------------------------------------------
drop policy if exists "messages_select_participant" on public.messages;
create policy "messages_select_participant"
  on public.messages for select
  to authenticated
  using (public.is_active_match_participant(match_id, auth.uid()));

drop policy if exists "messages_insert_sender" on public.messages;
create policy "messages_insert_sender"
  on public.messages for insert
  to authenticated
  with check (
    sender_id = auth.uid()
    and public.is_active_match_participant(match_id, auth.uid())
  );

-- ----------------------------------------------------------------------------
-- blocks (owner CRUD)
-- ----------------------------------------------------------------------------
drop policy if exists "blocks_select_own" on public.blocks;
create policy "blocks_select_own"
  on public.blocks for select
  to authenticated
  using (blocker_id = auth.uid());

drop policy if exists "blocks_insert_own" on public.blocks;
create policy "blocks_insert_own"
  on public.blocks for insert
  to authenticated
  with check (blocker_id = auth.uid() and blocked_id <> auth.uid());

drop policy if exists "blocks_delete_own" on public.blocks;
create policy "blocks_delete_own"
  on public.blocks for delete
  to authenticated
  using (blocker_id = auth.uid());

-- ----------------------------------------------------------------------------
-- reports (insert own only; triage restricted to service_role)
-- ----------------------------------------------------------------------------
drop policy if exists "reports_insert_own" on public.reports;
create policy "reports_insert_own"
  on public.reports for insert
  to authenticated
  with check (reporter_id = auth.uid() and reported_id <> auth.uid());

-- ----------------------------------------------------------------------------
-- entitlements (SELECT own ONLY — NO client write policies!)
-- Written strictly by verify-play-purchase Edge Function via service_role.
-- ----------------------------------------------------------------------------
drop policy if exists "entitlements_select_own" on public.entitlements;
create policy "entitlements_select_own"
  on public.entitlements for select
  to authenticated
  using (user_id = auth.uid());

-- ----------------------------------------------------------------------------
-- daily_usage (SELECT own ONLY — mutated strictly by SECURITY DEFINER RPCs)
-- ----------------------------------------------------------------------------
drop policy if exists "daily_usage_select_own" on public.daily_usage;
create policy "daily_usage_select_own"
  on public.daily_usage for select
  to authenticated
  using (user_id = auth.uid());

-- ----------------------------------------------------------------------------
-- device_tokens (owner CRUD)
-- ----------------------------------------------------------------------------
drop policy if exists "device_tokens_select_own" on public.device_tokens;
create policy "device_tokens_select_own"
  on public.device_tokens for select
  to authenticated
  using (user_id = auth.uid());

drop policy if exists "device_tokens_insert_own" on public.device_tokens;
create policy "device_tokens_insert_own"
  on public.device_tokens for insert
  to authenticated
  with check (user_id = auth.uid());

drop policy if exists "device_tokens_update_own" on public.device_tokens;
create policy "device_tokens_update_own"
  on public.device_tokens for update
  to authenticated
  using (user_id = auth.uid())
  with check (user_id = auth.uid());

drop policy if exists "device_tokens_delete_own" on public.device_tokens;
create policy "device_tokens_delete_own"
  on public.device_tokens for delete
  to authenticated
  using (user_id = auth.uid());

-- ----------------------------------------------------------------------------
-- Private Storage Bucket: profile-photos (5 MiB max, JPEG/PNG/WebP only)
-- ----------------------------------------------------------------------------
insert into storage.buckets (id, name, public, file_size_limit, allowed_mime_types)
values (
  'profile-photos',
  'profile-photos',
  false,
  5242880,
  array['image/jpeg', 'image/png', 'image/webp']
)
on conflict (id) do update set
  public = excluded.public,
  file_size_limit = excluded.file_size_limit,
  allowed_mime_types = excluded.allowed_mime_types;

drop policy if exists "storage_photos_owner_insert" on storage.objects;
create policy "storage_photos_owner_insert"
  on storage.objects for insert
  to authenticated
  with check (
    bucket_id = 'profile-photos'
    and (storage.foldername(name))[1] = auth.uid()::text
  );

drop policy if exists "storage_photos_owner_update" on storage.objects;
create policy "storage_photos_owner_update"
  on storage.objects for update
  to authenticated
  using (
    bucket_id = 'profile-photos'
    and (storage.foldername(name))[1] = auth.uid()::text
  )
  with check (
    bucket_id = 'profile-photos'
    and (storage.foldername(name))[1] = auth.uid()::text
  );

drop policy if exists "storage_photos_owner_delete" on storage.objects;
create policy "storage_photos_owner_delete"
  on storage.objects for delete
  to authenticated
  using (
    bucket_id = 'profile-photos'
    and (storage.foldername(name))[1] = auth.uid()::text
  );

-- Helper for storage SELECT policy: runs as SECURITY DEFINER so it checks
-- discoverable profile visibility without being blocked by profiles_select_self_or_match RLS.
create or replace function public.can_view_profile_photo(p_owner_text text)
returns boolean
language sql
stable
security definer
set search_path = public
as $$
  select auth.uid() is not null
    and (
      p_owner_text = auth.uid()::text
      or exists (
        select 1
        from public.profiles p
        where p.id::text = p_owner_text
          and p.is_onboarding_complete = true
          and p.is_discoverable = true
          and p.is_incognito = false
          and not public.is_blocked(auth.uid(), p.id)
      )
    );
$$;

revoke all on function public.can_view_profile_photo(text) from public;
grant execute on function public.can_view_profile_photo(text) to authenticated;

drop policy if exists "storage_photos_select_owner_or_match" on storage.objects;
drop policy if exists "storage_photos_select_authorized" on storage.objects;
create policy "storage_photos_select_authorized"
  on storage.objects for select
  to authenticated
  using (
    bucket_id = 'profile-photos'
    and public.can_view_profile_photo((storage.foldername(name))[1])
  );
