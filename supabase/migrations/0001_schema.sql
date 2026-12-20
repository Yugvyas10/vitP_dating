-- ============================================================================
-- vit-dating (Vishwakarma Institute of Technology, Pune) — Core Schema
-- Only @vit.edu students are permitted (enforced in 0003_functions_triggers.sql).
-- ============================================================================

create extension if not exists pgcrypto;

-- ----------------------------------------------------------------------------
-- Enums
-- ----------------------------------------------------------------------------
do $$ begin
  create type public.vit_campus as enum ('bibwewadi', 'kondhwa');
exception when duplicate_object then null; end $$;

do $$ begin
  create type public.gender_type as enum ('woman', 'man', 'non_binary');
exception when duplicate_object then null; end $$;

do $$ begin
  create type public.dating_intent as enum (
    'long_term',
    'open_to_serious',
    'casual',
    'new_friends',
    'figuring_out'
  );
exception when duplicate_object then null; end $$;

do $$ begin
  create type public.swipe_direction as enum ('pass', 'like', 'super_like');
exception when duplicate_object then null; end $$;

do $$ begin
  create type public.subscription_tier as enum ('free', 'vit_plus');
exception when duplicate_object then null; end $$;

do $$ begin
  create type public.entitlement_status as enum ('active', 'grace_period', 'expired', 'revoked');
exception when duplicate_object then null; end $$;

do $$ begin
  create type public.report_reason as enum (
    'harassment',
    'spam_or_scam',
    'impersonation',
    'inappropriate_content',
    'underage',
    'other'
  );
exception when duplicate_object then null; end $$;

do $$ begin
  create type public.report_status as enum ('open', 'reviewing', 'resolved', 'dismissed');
exception when duplicate_object then null; end $$;

-- ----------------------------------------------------------------------------
-- Interests catalog
-- ----------------------------------------------------------------------------
create table if not exists public.interests (
  slug text primary key check (slug ~ '^[a-z0-9_]{2,32}$'),
  label text not null check (char_length(label) between 2 and 32),
  category text not null check (char_length(category) between 2 and 32),
  sort_order int not null default 0
);

insert into public.interests (slug, label, category, sort_order) values
  ('fc_road_cafes', 'FC Road Cafes', 'Campus', 1),
  ('sinhagad_treks', 'Sinhagad Treks', 'Outdoors', 2),
  ('hackathons', 'Hackathons', 'Tech', 3),
  ('badminton', 'Badminton', 'Sports', 4),
  ('football', 'Football', 'Sports', 5),
  ('photography', 'Photography', 'Creative', 6),
  ('indie_music', 'Indie Music', 'Culture', 7),
  ('cinema', 'Cinema', 'Culture', 8),
  ('f1', 'Formula 1', 'Sports', 9),
  ('coffee', 'Specialty Coffee', 'Food', 10),
  ('gym', 'Gym & Lifting', 'Wellness', 11),
  ('running', 'Morning Runs', 'Wellness', 12),
  ('books', 'Reading', 'Culture', 13),
  ('gaming', 'Gaming', 'Tech', 14),
  ('dance', 'Dance', 'Creative', 15),
  ('street_food', 'Pune Street Food', 'Food', 16),
  ('design', 'UI & Design', 'Creative', 17),
  ('travel', 'Weekend Trips', 'Outdoors', 18)
on conflict (slug) do nothing;

-- ----------------------------------------------------------------------------
-- Profiles (email intentionally NOT stored here to avoid student directory leaks)
-- ----------------------------------------------------------------------------
create table if not exists public.profiles (
  id uuid primary key references auth.users (id) on delete cascade,
  display_name text not null check (char_length(trim(display_name)) between 2 and 40),
  birth_date date not null check (birth_date <= (current_date - interval '18 years')::date),
  gender public.gender_type not null,
  campus public.vit_campus not null,
  branch text not null check (char_length(trim(branch)) between 2 and 60),
  graduation_year int not null check (graduation_year between 2025 and 2034),
  residence_type text check (residence_type in ('hostel', 'pg', 'day_scholar')),
  bio text not null default '' check (char_length(bio) <= 500),
  intent public.dating_intent not null default 'figuring_out',
  prompts jsonb not null default '[]'::jsonb
    check (jsonb_typeof(prompts) = 'array' and jsonb_array_length(prompts) <= 3),
  interests text[] not null default '{}'::text[]
    check (coalesce(array_length(interests, 1), 0) <= 10),
  is_onboarding_complete boolean not null default false,
  is_discoverable boolean not null default true,
  is_incognito boolean not null default false,

  -- Discovery preferences (private to owner; never returned by candidate RPC)
  preferred_campuses public.vit_campus[] not null default array['bibwewadi', 'kondhwa']::public.vit_campus[],
  preferred_genders public.gender_type[] not null default array['woman', 'man', 'non_binary']::public.gender_type[],
  preferred_min_age int not null default 18 check (preferred_min_age between 18 and 30),
  preferred_max_age int not null default 25 check (preferred_max_age between 18 and 35),
  preferred_min_year int not null default 2025 check (preferred_min_year between 2025 and 2034),
  preferred_max_year int not null default 2032 check (preferred_max_year between 2025 and 2034),

  last_active_at timestamptz not null default now(),
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now(),

  constraint profiles_age_pref_order check (preferred_min_age <= preferred_max_age),
  constraint profiles_year_pref_order check (preferred_min_year <= preferred_max_year)
);

create index if not exists idx_profiles_discovery
  on public.profiles (campus, gender, graduation_year, is_discoverable, is_onboarding_complete)
  where is_discoverable = true and is_onboarding_complete = true and is_incognito = false;

create index if not exists idx_profiles_last_active
  on public.profiles (last_active_at desc);

-- ----------------------------------------------------------------------------
-- Profile Photos (paths inside private Storage bucket `profile-photos`)
-- ----------------------------------------------------------------------------
create table if not exists public.profile_photos (
  id uuid primary key default gen_random_uuid(),
  user_id uuid not null references public.profiles (id) on delete cascade,
  storage_path text not null unique check (char_length(storage_path) between 5 and 300),
  sort_order int not null check (sort_order between 0 and 5),
  created_at timestamptz not null default now(),
  unique (user_id, sort_order)
);

create index if not exists idx_profile_photos_user
  on public.profile_photos (user_id, sort_order);

-- ----------------------------------------------------------------------------
-- Swipes
-- ----------------------------------------------------------------------------
create table if not exists public.swipes (
  swiper_id uuid not null references public.profiles (id) on delete cascade,
  target_id uuid not null references public.profiles (id) on delete cascade,
  direction public.swipe_direction not null,
  created_at timestamptz not null default now(),
  primary key (swiper_id, target_id),
  constraint swipes_no_self check (swiper_id <> target_id)
);

create index if not exists idx_swipes_target_likes
  on public.swipes (target_id, created_at desc)
  where direction in ('like', 'super_like');

create index if not exists idx_swipes_swiper_recent
  on public.swipes (swiper_id, created_at desc);

-- ----------------------------------------------------------------------------
-- Matches (canonical ordering user_a_id < user_b_id prevents duplicate rows)
-- ----------------------------------------------------------------------------
create table if not exists public.matches (
  id uuid primary key default gen_random_uuid(),
  user_a_id uuid not null references public.profiles (id) on delete cascade,
  user_b_id uuid not null references public.profiles (id) on delete cascade,
  matched_at timestamptz not null default now(),
  last_message_at timestamptz,
  last_message_preview text check (last_message_preview is null or char_length(last_message_preview) <= 120),
  unmatched_at timestamptz,
  unmatched_by uuid references public.profiles (id) on delete set null,
  constraint matches_canonical_order check (user_a_id < user_b_id),
  unique (user_a_id, user_b_id)
);

create index if not exists idx_matches_user_a
  on public.matches (user_a_id, coalesce(last_message_at, matched_at) desc)
  where unmatched_at is null;

create index if not exists idx_matches_user_b
  on public.matches (user_b_id, coalesce(last_message_at, matched_at) desc)
  where unmatched_at is null;

-- ----------------------------------------------------------------------------
-- Messages (Realtime enabled)
-- ----------------------------------------------------------------------------
create table if not exists public.messages (
  id uuid primary key default gen_random_uuid(),
  match_id uuid not null references public.matches (id) on delete cascade,
  sender_id uuid not null references public.profiles (id) on delete cascade,
  body text not null check (char_length(trim(body)) between 1 and 2000),
  created_at timestamptz not null default now(),
  read_at timestamptz
);

create index if not exists idx_messages_match_created
  on public.messages (match_id, created_at desc);

create index if not exists idx_messages_unread
  on public.messages (match_id, sender_id)
  where read_at is null;

-- ----------------------------------------------------------------------------
-- Safety: Blocks & Reports
-- ----------------------------------------------------------------------------
create table if not exists public.blocks (
  blocker_id uuid not null references public.profiles (id) on delete cascade,
  blocked_id uuid not null references public.profiles (id) on delete cascade,
  created_at timestamptz not null default now(),
  primary key (blocker_id, blocked_id),
  constraint blocks_no_self check (blocker_id <> blocked_id)
);

create index if not exists idx_blocks_blocked on public.blocks (blocked_id);

create table if not exists public.reports (
  id uuid primary key default gen_random_uuid(),
  reporter_id uuid not null references public.profiles (id) on delete cascade,
  reported_id uuid not null references public.profiles (id) on delete cascade,
  match_id uuid references public.matches (id) on delete set null,
  reason public.report_reason not null,
  details text not null default '' check (char_length(details) <= 1000),
  status public.report_status not null default 'open',
  created_at timestamptz not null default now(),
  constraint reports_no_self check (reporter_id <> reported_id)
);

create index if not exists idx_reports_status on public.reports (status, created_at desc);

-- ----------------------------------------------------------------------------
-- Server-Authoritative Entitlements & Daily Quotas
-- Clients can SELECT their own row ONLY; mutations strictly service_role / RPC.
-- ----------------------------------------------------------------------------
create table if not exists public.entitlements (
  user_id uuid primary key references auth.users (id) on delete cascade,
  tier public.subscription_tier not null default 'free',
  status public.entitlement_status not null default 'expired',
  product_id text,
  purchase_token_hash text unique,
  source text not null default 'google_play' check (source = 'google_play'),
  expires_at timestamptz,
  verified_at timestamptz,
  updated_at timestamptz not null default now()
);

create table if not exists public.daily_usage (
  user_id uuid not null references auth.users (id) on delete cascade,
  usage_date date not null default (timezone('utc', now()))::date,
  likes_used int not null default 0 check (likes_used >= 0),
  super_likes_used int not null default 0 check (super_likes_used >= 0),
  rewinds_used int not null default 0 check (rewinds_used >= 0),
  primary key (user_id, usage_date)
);

-- ----------------------------------------------------------------------------
-- Push Notification Device Tokens (FCM)
-- ----------------------------------------------------------------------------
create table if not exists public.device_tokens (
  id uuid primary key default gen_random_uuid(),
  user_id uuid not null references auth.users (id) on delete cascade,
  fcm_token text not null unique check (char_length(fcm_token) between 20 and 512),
  platform text not null default 'android' check (platform = 'android'),
  updated_at timestamptz not null default now()
);

create index if not exists idx_device_tokens_user on public.device_tokens (user_id);

-- ----------------------------------------------------------------------------
-- Realtime publication (chat messages & match list updates)
-- ----------------------------------------------------------------------------
do $$ begin
  alter publication supabase_realtime add table public.messages;
exception when duplicate_object then null; end $$;

do $$ begin
  alter publication supabase_realtime add table public.matches;
exception when duplicate_object then null; end $$;
