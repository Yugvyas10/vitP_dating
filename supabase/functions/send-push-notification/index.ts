// Sends privacy-safe FCM HTTP v1 push notifications for new matches and messages.
// Triggered by Supabase Database Webhook with header `x-webhook-secret`.
// Required secrets: SUPABASE_URL, SUPABASE_SERVICE_ROLE_KEY, WEBHOOK_SECRET, FCM_SERVICE_ACCOUNT_JSON

import { createClient } from "jsr:@supabase/supabase-js@2";
import { getGoogleAccessToken, ServiceAccountJson, timingSafeEqual } from "../_shared/googleAuth.ts";

interface WebhookPayload {
  type?: "INSERT";
  table?: "matches" | "messages";
  record?: Record<string, unknown>;
}

function json(status: number, body: Record<string, unknown>): Response {
  return new Response(JSON.stringify(body), {
    status,
    headers: { "Content-Type": "application/json" },
  });
}

Deno.serve(async (req) => {
  if (req.method !== "POST") return json(405, { error: "Method not allowed" });

  const expectedSecret = Deno.env.get("WEBHOOK_SECRET");
  const providedSecret = req.headers.get("x-webhook-secret") ?? "";
  if (!expectedSecret || !timingSafeEqual(providedSecret, expectedSecret)) {
    return json(401, { error: "Unauthorized webhook caller." });
  }

  const supabaseUrl = Deno.env.get("SUPABASE_URL");
  const serviceRoleKey = Deno.env.get("SUPABASE_SERVICE_ROLE_KEY");
  const fcmSaRaw = Deno.env.get("FCM_SERVICE_ACCOUNT_JSON");
  if (!supabaseUrl || !serviceRoleKey || !fcmSaRaw) {
    return json(503, { error: "Push notification service is not configured." });
  }

  let payload: WebhookPayload;
  try {
    payload = await req.json();
  } catch {
    return json(400, { error: "Invalid JSON payload." });
  }

  if (payload.type !== "INSERT" || !payload.record || !payload.table) {
    return json(200, { skipped: true });
  }

  const admin = createClient(supabaseUrl, serviceRoleKey);
  const recipients: string[] = [];
  let title = "vit-dating";
  let body = "You have a new update.";
  let channelId = "vit_dating_general";
  let routeType = "matches";
  let matchId = "";

  if (payload.table === "matches") {
    const userA = String(payload.record.user_a_id ?? "");
    const userB = String(payload.record.user_b_id ?? "");
    matchId = String(payload.record.id ?? "");
    if (userA) recipients.push(userA);
    if (userB) recipients.push(userB);
    title = "It's a match";
    body = "Someone from VIT Pune liked you back.";
    channelId = "vit_dating_matches";
    routeType = "matches";
  } else if (payload.table === "messages") {
    matchId = String(payload.record.match_id ?? "");
    const senderId = String(payload.record.sender_id ?? "");
    const { data: match } = await admin
      .from("matches")
      .select("user_a_id, user_b_id, unmatched_at")
      .eq("id", matchId)
      .maybeSingle();

    if (!match || match.unmatched_at) {
      return json(200, { skipped: true });
    }
    const targetUserId = match.user_a_id === senderId ? match.user_b_id : match.user_a_id;
    if (targetUserId) recipients.push(targetUserId);

    // Privacy-safe copy avoids leaking message text on lock screens.
    title = "New message";
    body = "Open vit-dating to read your message.";
    channelId = "vit_dating_messages";
    routeType = "chat";
  }

  if (recipients.length === 0) return json(200, { sent: 0 });

  const { data: tokens } = await admin
    .from("device_tokens")
    .select("fcm_token")
    .in("user_id", recipients);

  if (!tokens || tokens.length === 0) return json(200, { sent: 0 });

  const sa = JSON.parse(fcmSaRaw) as ServiceAccountJson;
  if (!sa.project_id) return json(500, { error: "FCM project_id missing." });

  const accessToken = await getGoogleAccessToken(
    sa,
    "https://www.googleapis.com/auth/firebase.messaging",
  );
  const fcmUrl = `https://fcm.googleapis.com/v1/projects/${sa.project_id}/messages:send`;

  let sent = 0;
  for (const row of tokens) {
    const resp = await fetch(fcmUrl, {
      method: "POST",
      headers: {
        Authorization: `Bearer ${accessToken}`,
        "Content-Type": "application/json",
      },
      body: JSON.stringify({
        message: {
          token: row.fcm_token,
          notification: { title, body },
          data: { route: routeType, matchId },
          android: {
            priority: "high",
            notification: { channel_id: channelId },
          },
        },
      }),
    });

    if (resp.ok) {
      sent++;
    } else if (resp.status === 404 || resp.status === 400) {
      // Remove stale/unregistered tokens cleanly.
      await admin.from("device_tokens").delete().eq("fcm_token", row.fcm_token);
    }
  }

  return json(200, { sent });
});
