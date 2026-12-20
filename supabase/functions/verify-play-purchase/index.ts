// Verifies a Google Play subscription purchase token server-side and updates `entitlements`.
// Required Supabase Edge Function secrets:
//   SUPABASE_URL, SUPABASE_ANON_KEY, SUPABASE_SERVICE_ROLE_KEY,
//   PLAY_PACKAGE_NAME, GOOGLE_PLAY_SERVICE_ACCOUNT_JSON, PLAY_ALLOWED_PRODUCT_IDS (comma-separated)

import { createClient } from "jsr:@supabase/supabase-js@2";
import { getGoogleAccessToken, ServiceAccountJson, sha256Hex } from "../_shared/googleAuth.ts";

interface VerifyRequest {
  productId?: string;
  purchaseToken?: string;
}

function json(status: number, body: Record<string, unknown>): Response {
  return new Response(JSON.stringify(body), {
    status,
    headers: { "Content-Type": "application/json" },
  });
}

Deno.serve(async (req) => {
  if (req.method !== "POST") {
    return json(405, { error: "Method not allowed" });
  }

  const supabaseUrl = Deno.env.get("SUPABASE_URL");
  const supabaseAnonKey = Deno.env.get("SUPABASE_ANON_KEY");
  const serviceRoleKey = Deno.env.get("SUPABASE_SERVICE_ROLE_KEY");
  const packageName = Deno.env.get("PLAY_PACKAGE_NAME") ?? "com.example.vit_dating";
  const saRaw = Deno.env.get("GOOGLE_PLAY_SERVICE_ACCOUNT_JSON");
  const allowedProducts = (Deno.env.get("PLAY_ALLOWED_PRODUCT_IDS") ?? "")
    .split(",")
    .map((s) => s.trim())
    .filter(Boolean);

  if (!supabaseUrl || !supabaseAnonKey || !serviceRoleKey || !saRaw) {
    return json(503, { error: "Server billing verification is not configured." });
  }

  const authHeader = req.headers.get("Authorization");
  if (!authHeader?.startsWith("Bearer ")) {
    return json(401, { error: "Missing authorization header." });
  }

  const userClient = createClient(supabaseUrl, supabaseAnonKey, {
    global: { headers: { Authorization: authHeader } },
  });
  const { data: userData, error: authError } = await userClient.auth.getUser();
  if (authError || !userData.user) {
    return json(401, { error: "Invalid or expired session." });
  }

  let body: VerifyRequest;
  try {
    body = await req.json();
  } catch {
    return json(400, { error: "Invalid JSON payload." });
  }

  const productId = body.productId?.trim() ?? "";
  const purchaseToken = body.purchaseToken?.trim() ?? "";
  if (!productId || !purchaseToken || purchaseToken.length < 16) {
    return json(400, { error: "Missing productId or purchaseToken." });
  }
  if (allowedProducts.length > 0 && !allowedProducts.includes(productId)) {
    return json(400, { error: "Unknown subscription product ID." });
  }

  try {
    const sa = JSON.parse(saRaw) as ServiceAccountJson;
    const accessToken = await getGoogleAccessToken(
      sa,
      "https://www.googleapis.com/auth/androidpublisher",
    );

    const apiUrl =
      `https://androidpublisher.googleapis.com/androidpublisher/v3/applications/${encodeURIComponent(packageName)}` +
      `/purchases/subscriptionsv2/tokens/${encodeURIComponent(purchaseToken)}`;

    const playResp = await fetch(apiUrl, {
      headers: { Authorization: `Bearer ${accessToken}` },
    });

    if (!playResp.ok) {
      return json(402, { error: "Purchase could not be verified with Google Play." });
    }

    const playSub = await playResp.json();
    const state: string = playSub.subscriptionState ?? "";
    const lineItem = Array.isArray(playSub.lineItems) ? playSub.lineItems[0] : undefined;
    const verifiedProductId: string = lineItem?.productId ?? "";
    const expiresAt: string | null = lineItem?.expiryTime ?? null;

    if (verifiedProductId && verifiedProductId !== productId) {
      return json(400, { error: "Product mismatch." });
    }

    let status: "active" | "grace_period" | "expired" | "revoked" = "expired";
    let tier: "free" | "vit_plus" = "free";
    if (state === "SUBSCRIPTION_STATE_ACTIVE") {
      status = "active";
      tier = "vit_plus";
    } else if (state === "SUBSCRIPTION_STATE_IN_GRACE_PERIOD") {
      status = "grace_period";
      tier = "vit_plus";
    } else if (state === "SUBSCRIPTION_STATE_REVOKED") {
      status = "revoked";
      tier = "free";
    }

    const tokenHash = await sha256Hex(purchaseToken);
    const adminClient = createClient(supabaseUrl, serviceRoleKey);

    // Reject token reuse by a different account.
    const { data: existingTokenOwner } = await adminClient
      .from("entitlements")
      .select("user_id")
      .eq("purchase_token_hash", tokenHash)
      .maybeSingle();

    if (existingTokenOwner && existingTokenOwner.user_id !== userData.user.id) {
      return json(409, { error: "This subscription is already linked to another account." });
    }

    const { error: upsertError } = await adminClient
      .from("entitlements")
      .upsert(
        {
          user_id: userData.user.id,
          tier,
          status,
          product_id: verifiedProductId || productId,
          purchase_token_hash: tokenHash,
          source: "google_play",
          expires_at: expiresAt,
          verified_at: new Date().toISOString(),
        },
        { onConflict: "user_id" },
      );

    if (upsertError) {
      return json(500, { error: "Failed to persist verified entitlement." });
    }

    return json(200, {
      tier,
      status,
      expiresAt,
      shouldAcknowledge: tier === "vit_plus",
    });
  } catch {
    return json(500, { error: "Purchase verification error." });
  }
});
