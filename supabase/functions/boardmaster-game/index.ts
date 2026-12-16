import "jsr:@supabase/functions-js/edge-runtime.d.ts";
import { createClient } from "npm:@supabase/supabase-js@2.120.1";

const corsHeaders = {
  "Access-Control-Allow-Origin": "*",
  "Access-Control-Allow-Headers": "authorization, x-client-info, apikey, content-type",
  "Access-Control-Allow-Methods": "POST, OPTIONS",
  "Content-Type": "application/json",
};

const json = (status: number, body: Record<string, unknown>) =>
  new Response(JSON.stringify(body), { status, headers: corsHeaders });

const fail = (status: number, message: string) => json(status, { error: message });

Deno.serve(async (req: Request) => {
  if (req.method === "OPTIONS") return new Response("ok", { headers: corsHeaders });
  if (req.method !== "POST") return fail(405, "POST is required.");

  try {
    const url = Deno.env.get("SUPABASE_URL");
    const publishableKeys = Deno.env.get("SUPABASE_PUBLISHABLE_KEYS");
    const secretKeys = Deno.env.get("SUPABASE_SECRET_KEYS");
    const publicKey = Deno.env.get("SUPABASE_ANON_KEY")
      ?? Deno.env.get("SUPABASE_PUBLISHABLE_KEY")
      ?? (publishableKeys ? JSON.parse(publishableKeys).default : undefined);
    const serviceKey = Deno.env.get("SUPABASE_SERVICE_ROLE_KEY")
      ?? Deno.env.get("SUPABASE_SECRET_KEY")
      ?? (secretKeys ? JSON.parse(secretKeys).default : undefined);
    if (!url || !publicKey || !serviceKey) return fail(500, "The online game service is not configured.");

    const authorization = req.headers.get("Authorization") ?? "";
    const token = authorization.replace(/^Bearer\s+/i, "");
    if (!token || token === authorization) return fail(401, "Sign in to use online play.");

    const authClient = createClient(url, publicKey, {
      auth: { persistSession: false, autoRefreshToken: false },
      global: { headers: { Authorization: `Bearer ${token}` } },
    });
    const { data: userData, error: authError } = await authClient.auth.getUser(token);
    const user = userData.user;
    if (authError || !user || user.is_anonymous) return fail(401, "Online play requires a verified, non-guest account.");

    const admin = createClient(url, serviceKey, {
      auth: { persistSession: false, autoRefreshToken: false },
    });
    const body = await req.json();
    const action = String(body.action ?? "");

    if (action === "list") {
      const { data, error } = await admin.from("game_sessions")
        .select("id,game_type,variant,status,visibility,created_by,player_one_id,player_two_id,created_at,time_control")
        .eq("status", "waiting").eq("visibility", "public")
        .order("created_at", { ascending: false }).limit(30);
      if (error) return fail(400, "Could not load the online lobby.");
      return json(200, { sessions: data ?? [] });
    }

    if (action === "create") {
      const gameType = body.game_type === "chess" ? "chess" : body.game_type === "draughts" ? "draughts" : null;
      if (!gameType) return fail(400, "Choose Chess or Checkers.");
      const allowedVariants = gameType === "chess" ? ["standard"] : ["english", "international", "russian"];
      const variant = String(body.variant ?? (gameType === "chess" ? "standard" : "english"));
      if (!allowedVariants.includes(variant)) return fail(400, "That game variant is not supported.");
      const visibility = body.visibility === "private" ? "private" : "public";
      const { data, error } = await admin.from("game_sessions").insert({
        game_type: gameType,
        variant,
        status: "waiting",
        visibility,
        created_by: user.id,
        player_one_id: user.id,
        player_two_id: null,
        rated: false,
        time_control: {},
        game_state: { ply: 0, next_player_id: user.id },
      }).select("id,game_type,variant,status,visibility,created_by,player_one_id,player_two_id,created_at,game_state").single();
      if (error || !data) return fail(400, "Could not create the match.");
      return json(200, { session: data });
    }

    if (action === "join") {
      const sessionId = String(body.session_id ?? "");
      if (!sessionId) return fail(400, "A match ID is required.");
      const { data: current, error: readError } = await admin.from("game_sessions")
        .select("*").eq("id", sessionId).maybeSingle();
      if (readError || !current) return fail(404, "That match no longer exists.");
      if (current.status !== "waiting" || current.player_two_id) return fail(409, "That match is no longer available.");
      if (current.player_one_id === user.id) return fail(400, "You cannot join your own match.");
      const nextState = { ...(current.game_state ?? {}), ply: 0, next_player_id: current.player_one_id };
      const { data, error } = await admin.from("game_sessions").update({
        player_two_id: user.id,
        status: "active",
        started_at: new Date().toISOString(),
        updated_at: new Date().toISOString(),
        game_state: nextState,
      }).eq("id", sessionId).eq("status", "waiting").is("player_two_id", null)
        .select("id,game_type,variant,status,visibility,created_by,player_one_id,player_two_id,created_at,game_state").maybeSingle();
      if (error || !data) return fail(409, "Another player joined this match first.");
      return json(200, { session: data });
    }

    if (action === "get") {
      const sessionId = String(body.session_id ?? "");
      const { data: session, error: sessionError } = await admin.from("game_sessions")
        .select("*").eq("id", sessionId).maybeSingle();
      if (sessionError || !session) return fail(404, "Match not found.");
      if (![session.player_one_id, session.player_two_id].includes(user.id)) return fail(403, "You are not a player in this match.");
      const { data: moves, error: movesError } = await admin.from("game_moves")
        .select("ply,actor_id,move_data,resulting_state,created_at")
        .eq("session_id", sessionId).order("ply", { ascending: true });
      if (movesError) return fail(400, "Could not load the match moves.");
      return json(200, { session, moves: moves ?? [] });
    }

    if (action === "move") {
      const sessionId = String(body.session_id ?? "");
      const ply = Number(body.ply);
      const moveData = body.move_data;
      const nextState = body.resulting_state;
      const { data: session, error: readError } = await admin.from("game_sessions")
        .select("*").eq("id", sessionId).maybeSingle();
      if (readError || !session) return fail(404, "Match not found.");
      if (session.status !== "active") return fail(409, "This match is not active.");
      const players = [session.player_one_id, session.player_two_id];
      if (!players.includes(user.id)) return fail(403, "You are not a player in this match.");
      const currentState = session.game_state ?? {};
      const expectedPly = Number(currentState.ply ?? 0) + 1;
      if (currentState.next_player_id !== user.id) return fail(403, "It is not your turn.");
      if (!Number.isInteger(ply) || ply !== expectedPly) return fail(409, "The move number is out of date.");
      if (!moveData || typeof moveData !== "object" || !nextState || typeof nextState !== "object") return fail(400, "Move data is incomplete.");
      if (JSON.stringify(moveData).length > 1000 || JSON.stringify(nextState).length > 1200) return fail(400, "Move data is too large.");
      const otherPlayer = user.id === session.player_one_id ? session.player_two_id : session.player_one_id;
      if (Number(nextState.ply) !== ply || nextState.next_player_id !== otherPlayer) return fail(400, "The resulting position is invalid.");
      const positionField = session.game_type === "chess" ? "fen" : "token";
      if (typeof nextState[positionField] !== "string" || nextState[positionField].length > 1000) return fail(400, "The resulting position is invalid.");
      const { error: insertError } = await admin.from("game_moves").insert({
        session_id: sessionId, ply, actor_id: user.id, move_data: moveData, resulting_state: nextState,
      });
      if (insertError) return fail(409, "That move was already submitted or could not be saved.");
      const { data: updated, error: updateError } = await admin.from("game_sessions")
        .update({ game_state: nextState, updated_at: new Date().toISOString() })
        .eq("id", sessionId).eq("updated_at", session.updated_at)
        .select("id,status,game_state,player_one_id,player_two_id").maybeSingle();
      if (updateError || !updated) {
        await admin.from("game_moves").delete().eq("session_id", sessionId).eq("ply", ply);
        return fail(409, "The match changed before this move arrived. Refresh the board.");
      }
      return json(200, { session: updated });
    }

    if (action === "finish") {
      const sessionId = String(body.session_id ?? "");
      const result = ["player_one_win", "player_two_win", "draw", "abandoned"].includes(body.result) ? body.result : null;
      if (!result) return fail(400, "A valid match result is required.");
      const { data: session, error: readError } = await admin.from("game_sessions")
        .select("id,status,player_one_id,player_two_id,game_state").eq("id", sessionId).maybeSingle();
      if (readError || !session) return fail(404, "Match not found.");
      if (![session.player_one_id, session.player_two_id].includes(user.id)) return fail(403, "You are not a player in this match.");
      if (session.status !== "active") return fail(409, "This match is not active.");
      if ((session.game_state ?? {}).next_player_id === user.id) return fail(403, "Only the player who made the final move can submit its result.");
      const { data, error } = await admin.from("game_sessions").update({
        status: "completed", result, finished_at: new Date().toISOString(), updated_at: new Date().toISOString(),
      }).eq("id", sessionId).eq("status", "active").select("id,status,result,finished_at").maybeSingle();
      if (error || !data) return fail(409, "The match has already finished.");
      return json(200, { session: data });
    }

    if (action === "cancel") {
      const sessionId = String(body.session_id ?? "");
      const { data, error } = await admin.from("game_sessions").update({
        status: "cancelled", updated_at: new Date().toISOString(),
      }).eq("id", sessionId).eq("created_by", user.id).eq("status", "waiting")
        .select("id,status").maybeSingle();
      if (error || !data) return fail(409, "Only the match creator can cancel a waiting match.");
      return json(200, { session: data });
    }

    if (action === "resign") {
      const sessionId = String(body.session_id ?? "");
      const { data: session, error: readError } = await admin.from("game_sessions")
        .select("id,status,player_one_id,player_two_id").eq("id", sessionId).maybeSingle();
      if (readError || !session) return fail(404, "Match not found.");
      if (![session.player_one_id, session.player_two_id].includes(user.id)) return fail(403, "You are not a player in this match.");
      if (session.status !== "active") return fail(409, "This match is not active.");
      const result = user.id === session.player_one_id ? "player_two_win" : "player_one_win";
      const { data, error } = await admin.from("game_sessions").update({
        status: "completed", result, finished_at: new Date().toISOString(), updated_at: new Date().toISOString(),
      }).eq("id", sessionId).eq("status", "active").select("id,status,result,finished_at").maybeSingle();
      if (error || !data) return fail(409, "The match has already finished.");
      return json(200, { session: data });
    }

    if (action === "profile_get") {
      const { data, error } = await admin.from("profiles").select("id,username,display_name,avatar_url,bio")
        .eq("id", user.id).maybeSingle();
      if (error) return fail(400, "Could not load your cloud profile.");
      return json(200, { profile: data });
    }

    if (action === "profile_save") {
      const displayName = String(body.display_name ?? "").trim().slice(0, 32);
      const { data, error } = await admin.from("profiles").upsert({
        id: user.id, display_name: displayName || null, updated_at: new Date().toISOString(),
      }).select("id,display_name").single();
      if (error || !data) return fail(400, "Could not save your cloud profile.");
      return json(200, { profile: data });
    }

    return fail(400, "Unknown online action.");
  } catch (_error) {
    return fail(500, "The online service encountered an unexpected error.");
  }
});
