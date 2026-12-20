-- ============================================================================
-- vit-dating — Triggers & Atomic Server-Authoritative RPCs
-- Strictly enforces @vit.edu (VIT Pune), daily swipe quotas, and match logic.
-- ============================================================================

-- ----------------------------------------------------------------------------
-- 1. VIT Pune (@vit.edu) email domain enforcement on auth.users
-- ----------------------------------------------------------------------------
create or replace function public.enforce_vit_pune_email()
returns trigger
language plpgsql
security definer
set search_path = public
as $$
declare
  v_email text := lower(trim(coalesce(new.email, '')));
begin
  if v_email = '' or v_email !~ '^[a-z0-9](?:[a-z0-9._+-]{0,62}[a-z0-9])?@vit\.edu$' then
    raise exception 'Only Vishwakarma Institute of Technology, Pune (@vit.edu) emails are allowed.'
      using errcode = '22023';
  end if;
  if position('..' in v_email) > 0 then
    raise exception 'Invalid @vit.edu email address.'
      using errcode = '22023';
  end if;
  new.email := v_email;
  return new;
end;
$$;

drop trigger if exists trg_enforce_vit_pune_email on auth.users;
create trigger trg_enforce_vit_pune_email
  before insert or update of email on auth.users
  for each row
  execute function public.enforce_vit_pune_email();

-- ----------------------------------------------------------------------------
-- 2. updated_at triggers
-- ----------------------------------------------------------------------------
create or replace function public.set_updated_at()
returns trigger
language plpgsql
as $$
begin
  new.updated_at := now();
  return new;
end;
$$;

drop trigger if exists trg_profiles_updated_at on public.profiles;
create trigger trg_profiles_updated_at
  before update on public.profiles
  for each row execute function public.set_updated_at();

drop trigger if exists trg_entitlements_updated_at on public.entitlements;
create trigger trg_entitlements_updated_at
  before update on public.entitlements
  for each row execute function public.set_updated_at();

drop trigger if exists trg_device_tokens_updated_at on public.device_tokens;
create trigger trg_device_tokens_updated_at
  before update on public.device_tokens
  for each row execute function public.set_updated_at();

-- ----------------------------------------------------------------------------
-- 3. Update match inbox preview on new message
-- ----------------------------------------------------------------------------
create or replace function public.handle_new_message()
returns trigger
language plpgsql
security definer
set search_path = public
as $$
begin
  new.body := trim(new.body);
  if char_length(new.body) < 1 then
    raise exception 'Message cannot be empty.' using errcode = '22023';
  end if;
  update public.matches
    set last_message_at = new.created_at,
        last_message_preview = left(new.body, 120)
  where id = new.match_id;
  return new;
end;
$$;

drop trigger if exists trg_messages_after_insert on public.messages;
create trigger trg_messages_after_insert
  before insert on public.messages
  for each row execute function public.handle_new_message();

-- ----------------------------------------------------------------------------
-- 4. Entitlement helper (single source of truth)
-- ----------------------------------------------------------------------------
create or replace function public.has_active_vit_plus(p_user_id uuid)
returns boolean
language sql
stable
security definer
set search_path = public
as $$
  select exists (
    select 1
    from public.entitlements e
    where e.user_id = p_user_id
      and e.tier = 'vit_plus'
      and e.status in ('active', 'grace_period')
      and (e.expires_at is null or e.expires_at > now())
  );
$$;

revoke all on function public.has_active_vit_plus(uuid) from public;
grant execute on function public.has_active_vit_plus(uuid) to authenticated;

-- ----------------------------------------------------------------------------
-- 5. Discovery candidates RPC (sanitized public projection; hides private cols)
-- ----------------------------------------------------------------------------
create or replace function public.get_discovery_candidates(p_limit int default 20)
returns table (
  id uuid,
  display_name text,
  age int,
  gender public.gender_type,
  campus public.vit_campus,
  branch text,
  graduation_year int,
  residence_type text,
  bio text,
  intent public.dating_intent,
  prompts jsonb,
  interests text[],
  photo_paths text[],
  last_active_at timestamptz
)
language plpgsql
stable
security definer
set search_path = public
as $$
declare
  v_me uuid := auth.uid();
  v_profile public.profiles%rowtype;
  v_safe_limit int := greatest(1, least(coalesce(p_limit, 20), 50));
begin
  if v_me is null then
    raise exception 'Authentication required.' using errcode = '42501';
  end if;

  select * into v_profile from public.profiles where profiles.id = v_me;
  if not found or not v_profile.is_onboarding_complete then
    return;
  end if;

  return query
  select
    p.id,
    p.display_name,
    extract(year from age(current_date, p.birth_date))::int as age,
    p.gender,
    p.campus,
    p.branch,
    p.graduation_year,
    p.residence_type,
    p.bio,
    p.intent,
    p.prompts,
    p.interests,
    coalesce(
      (
        select array_agg(ph.storage_path order by ph.sort_order asc)
        from public.profile_photos ph
        where ph.user_id = p.id
      ),
      '{}'::text[]
    ) as photo_paths,
    p.last_active_at
  from public.profiles p
  where p.id <> v_me
    and p.is_onboarding_complete = true
    and p.is_discoverable = true
    and p.is_incognito = false
    and p.campus = any(v_profile.preferred_campuses)
    and p.gender = any(v_profile.preferred_genders)
    and extract(year from age(current_date, p.birth_date))::int
        between v_profile.preferred_min_age and v_profile.preferred_max_age
    and p.graduation_year between v_profile.preferred_min_year and v_profile.preferred_max_year
    and not public.is_blocked(v_me, p.id)
    and not exists (
      select 1 from public.swipes s
      where s.swiper_id = v_me and s.target_id = p.id
    )
    and not public.are_active_matches(v_me, p.id)
  order by p.last_active_at desc
  limit v_safe_limit;
end;
$$;

revoke all on function public.get_discovery_candidates(int) from public;
grant execute on function public.get_discovery_candidates(int) to authenticated;

-- ----------------------------------------------------------------------------
-- 6. Atomic swipe + daily quota enforcement + mutual match creation
-- Free: 25 likes/day, 1 super_like/day. VIT+: unlimited likes, 5 super_likes/day.
-- ----------------------------------------------------------------------------
create or replace function public.record_swipe(
  p_target_id uuid,
  p_direction public.swipe_direction
)
returns table (
  is_match boolean,
  match_id uuid,
  likes_remaining int,
  super_likes_remaining int,
  is_unlimited boolean
)
language plpgsql
security definer
set search_path = public
as $$
declare
  v_me uuid := auth.uid();
  v_today date := (timezone('utc', now()))::date;
  v_is_plus boolean;
  v_like_limit int := 25;
  v_super_like_limit int;
  v_usage public.daily_usage%rowtype;
  v_mutual boolean := false;
  v_match_id uuid := null;
  v_rows_inserted int := 0;
begin
  if v_me is null then
    raise exception 'Authentication required.' using errcode = '42501';
  end if;
  if p_target_id is null or p_target_id = v_me then
    raise exception 'Invalid swipe target.' using errcode = '22023';
  end if;
  if public.is_blocked(v_me, p_target_id) then
    raise exception 'Cannot interact with this user.' using errcode = '42501';
  end if;
  if not exists (
    select 1 from public.profiles
    where id = p_target_id and is_onboarding_complete = true and is_discoverable = true
  ) then
    raise exception 'Profile is unavailable.' using errcode = 'P0002';
  end if;

  v_is_plus := public.has_active_vit_plus(v_me);
  v_super_like_limit := case when v_is_plus then 5 else 1 end;

  insert into public.daily_usage (user_id, usage_date)
  values (v_me, v_today)
  on conflict (user_id, usage_date) do nothing;

  select * into v_usage
  from public.daily_usage
  where user_id = v_me and usage_date = v_today
  for update;

  -- Ignore duplicate swipes idempotently without double-charging quota
  if exists (
    select 1 from public.swipes where swiper_id = v_me and target_id = p_target_id
  ) then
    return query select
      public.are_active_matches(v_me, p_target_id),
      (select m.id from public.matches m
        where m.user_a_id = least(v_me, p_target_id)
          and m.user_b_id = greatest(v_me, p_target_id)
          and m.unmatched_at is null
        limit 1),
      case when v_is_plus then -1 else greatest(0, v_like_limit - v_usage.likes_used) end,
      greatest(0, v_super_like_limit - v_usage.super_likes_used),
      v_is_plus;
    return;
  end if;

  if p_direction = 'like' and not v_is_plus and v_usage.likes_used >= v_like_limit then
    raise exception 'DAILY_LIKE_LIMIT_REACHED' using errcode = 'P0001';
  end if;

  if p_direction = 'super_like' and v_usage.super_likes_used >= v_super_like_limit then
    raise exception 'DAILY_SUPER_LIKE_LIMIT_REACHED' using errcode = 'P0001';
  end if;

  insert into public.swipes (swiper_id, target_id, direction)
  values (v_me, p_target_id, p_direction)
  on conflict do nothing;
  get diagnostics v_rows_inserted = row_count;

  if v_rows_inserted > 0 then
    if p_direction = 'like' then
      update public.daily_usage
        set likes_used = likes_used + 1
      where user_id = v_me and usage_date = v_today
      returning * into v_usage;
    elsif p_direction = 'super_like' then
      update public.daily_usage
        set super_likes_used = super_likes_used + 1
      where user_id = v_me and usage_date = v_today
      returning * into v_usage;
    end if;
  end if;

  if p_direction in ('like', 'super_like') then
    select exists (
      select 1 from public.swipes
      where swiper_id = p_target_id
        and target_id = v_me
        and direction in ('like', 'super_like')
    ) into v_mutual;

    if v_mutual then
      insert into public.matches (user_a_id, user_b_id)
      values (least(v_me, p_target_id), greatest(v_me, p_target_id))
      on conflict (user_a_id, user_b_id) do update
        set unmatched_at = null,
            unmatched_by = null,
            matched_at = now()
      where matches.unmatched_at is not null
      returning id into v_match_id;

      if v_match_id is null then
        select m.id into v_match_id
        from public.matches m
        where m.user_a_id = least(v_me, p_target_id)
          and m.user_b_id = greatest(v_me, p_target_id);
      end if;
    end if;
  end if;

  return query select
    v_mutual,
    v_match_id,
    case when v_is_plus then -1 else greatest(0, v_like_limit - v_usage.likes_used) end,
    greatest(0, v_super_like_limit - v_usage.super_likes_used),
    v_is_plus;
end;
$$;

revoke all on function public.record_swipe(uuid, public.swipe_direction) from public;
grant execute on function public.record_swipe(uuid, public.swipe_direction) to authenticated;

-- ----------------------------------------------------------------------------
-- 7. Rewind last swipe (VIT+ only)
-- ----------------------------------------------------------------------------
create or replace function public.rewind_last_swipe()
returns uuid
language plpgsql
security definer
set search_path = public
as $$
declare
  v_me uuid := auth.uid();
  v_target uuid;
begin
  if v_me is null then
    raise exception 'Authentication required.' using errcode = '42501';
  end if;
  if not public.has_active_vit_plus(v_me) then
    raise exception 'VIT_PLUS_REQUIRED' using errcode = '42501';
  end if;

  select s.target_id into v_target
  from public.swipes s
  where s.swiper_id = v_me
    and s.created_at > now() - interval '24 hours'
    and not public.are_active_matches(v_me, s.target_id)
  order by s.created_at desc
  limit 1;

  if v_target is null then
    return null;
  end if;

  delete from public.swipes where swiper_id = v_me and target_id = v_target;

  insert into public.daily_usage (user_id, usage_date, rewinds_used)
  values (v_me, (timezone('utc', now()))::date, 1)
  on conflict (user_id, usage_date) do update
    set rewinds_used = daily_usage.rewinds_used + 1;

  return v_target;
end;
$$;

revoke all on function public.rewind_last_swipe() from public;
grant execute on function public.rewind_last_swipe() to authenticated;

-- ----------------------------------------------------------------------------
-- 8. Mark messages read & Unmatch RPCs
-- ----------------------------------------------------------------------------
create or replace function public.mark_messages_read(p_match_id uuid)
returns int
language plpgsql
security definer
set search_path = public
as $$
declare
  v_me uuid := auth.uid();
  v_count int;
begin
  if v_me is null or not public.is_active_match_participant(p_match_id, v_me) then
    raise exception 'Not authorized for this conversation.' using errcode = '42501';
  end if;

  update public.messages
    set read_at = now()
  where match_id = p_match_id
    and sender_id <> v_me
    and read_at is null;
  get diagnostics v_count = row_count;
  return v_count;
end;
$$;

create or replace function public.unmatch_user(p_match_id uuid)
returns void
language plpgsql
security definer
set search_path = public
as $$
declare
  v_me uuid := auth.uid();
begin
  if v_me is null or not public.is_active_match_participant(p_match_id, v_me) then
    raise exception 'Not authorized for this match.' using errcode = '42501';
  end if;

  update public.matches
    set unmatched_at = now(),
        unmatched_by = v_me
  where id = p_match_id;
end;
$$;

revoke all on function public.mark_messages_read(uuid) from public;
revoke all on function public.unmatch_user(uuid) from public;
grant execute on function public.mark_messages_read(uuid) to authenticated;
grant execute on function public.unmatch_user(uuid) to authenticated;

-- ----------------------------------------------------------------------------
-- 9. Incoming likes summary (count for all; profiles only for VIT+)
-- ----------------------------------------------------------------------------
create or replace function public.get_incoming_likes_count()
returns int
language sql
stable
security definer
set search_path = public
as $$
  select count(*)::int
  from public.swipes s
  where s.target_id = auth.uid()
    and s.direction in ('like', 'super_like')
    and not public.is_blocked(auth.uid(), s.swiper_id)
    and not exists (
      select 1 from public.swipes mine
      where mine.swiper_id = auth.uid() and mine.target_id = s.swiper_id
    );
$$;

revoke all on function public.get_incoming_likes_count() from public;
grant execute on function public.get_incoming_likes_count() to authenticated;
