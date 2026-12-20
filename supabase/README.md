# vit-dating — Supabase Backend Blueprint

Local-only backend blueprint for **vit-dating** (Vishwakarma Institute of Technology, Pune — `@vit.edu` only).
**Nothing in this folder has been deployed externally.**

## Structure

- `config.toml` — Local Supabase CLI configuration (`vitdating://auth-callback`, 6-digit email OTP, 5 MiB photo limit).
- `migrations/0001_schema.sql` — Tables, enums, constraints, indexes, curated VIT Pune interests catalog, and Realtime publication.
- `migrations/0002_rls_and_storage.sql` — Row Level Security on every table + private `profile-photos` bucket policies.
- `migrations/0003_functions_triggers.sql` — `@vit.edu` auth trigger, `get_discovery_candidates`, atomic `record_swipe` with server-enforced quotas, `rewind_last_swipe` (`VIT+`), `mark_messages_read`, `unmatch_user`, and `get_incoming_likes_count`.
- `functions/`
  - `_shared/googleAuth.ts` — Web Crypto RS256 OAuth2 signer, SHA-256 helper, constant-time compare.
  - `verify-play-purchase/` — Verifies Google Play subscriptions server-side and updates `entitlements`.
  - `send-push-notification/` — Sends privacy-safe FCM HTTP v1 notifications via Database Webhook.
  - `delete-account/` — Removes user storage objects and cascades `auth.users` deletion.

## Security Model

1. **VIT Pune Only:** Enforced client-side (`VitEmailValidator`) and server-side (`trg_enforce_vit_pune_email` on `auth.users`). Only exact `@vit.edu` emails are accepted.
2. **No Directory Scraping:** Direct `SELECT` on `profiles` is limited to self and active non-blocked matches; discovery uses `get_discovery_candidates()` which omits private preferences and `is_incognito`. Email is never duplicated in `public.profiles`.
3. **Server-Authoritative Premium:** `entitlements` has `SELECT` only for the owning user. Writes occur strictly inside `verify-play-purchase` using `SUPABASE_SERVICE_ROLE_KEY`. Quotas are enforced atomically in `record_swipe()`.
4. **Private Photos:** `profile-photos` bucket is private (`public = false`) with 5 MiB max and JPEG/PNG/WebP allowlist. Folder prefix must match `auth.uid()`.

## Required Edge Function Secrets (Set in Supabase Dashboard / CLI — Never Commit)

| Secret | Used By |
|---|---|
| `PLAY_PACKAGE_NAME` | `verify-play-purchase` (e.g., `com.example.vit_dating`) |
| `GOOGLE_PLAY_SERVICE_ACCOUNT_JSON` | `verify-play-purchase` (Play Developer API service account JSON) |
| `PLAY_ALLOWED_PRODUCT_IDS` | `verify-play-purchase` (comma-separated Play subscription IDs) |
| `WEBHOOK_SECRET` | `send-push-notification` (matches `x-webhook-secret` DB webhook header) |
| `FCM_SERVICE_ACCOUNT_JSON` | `send-push-notification` (Firebase service account JSON with `project_id`) |

(`SUPABASE_URL`, `SUPABASE_ANON_KEY`, and `SUPABASE_SERVICE_ROLE_KEY` are injected automatically by Supabase Edge Runtime.)

## Setup Steps (Run Manually When Ready)

1. Link your Supabase project:
   ```bash
   supabase login
   supabase link --project-ref <your-project-ref>
   ```
2. Push database migrations:
   ```bash
   supabase db push
   ```
3. Set secrets and deploy Edge Functions:
   ```bash
   supabase secrets set PLAY_PACKAGE_NAME=com.example.vit_dating ...
   supabase functions deploy verify-play-purchase
   supabase functions deploy send-push-notification --no-verify-jwt
   supabase functions deploy delete-account
   ```
4. Create two Database Webhooks in Supabase Dashboard targeting `send-push-notification` (with header `x-webhook-secret: <WEBHOOK_SECRET>`):
   - `public.matches` → `INSERT`
   - `public.messages` → `INSERT`
5. Add **only** your public keys to gitignored `local.properties`:
   ```properties
   SUPABASE_URL=https://<your-project-ref>.supabase.co
   SUPABASE_PUBLISHABLE_KEY=<your-publishable-or-anon-key>
   ```
   Never place `service_role` keys or Google service account JSON inside the Android app.
