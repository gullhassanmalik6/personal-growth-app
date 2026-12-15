/**
 * Personal Growth API proxy
 *
 * Holds OpenAI / Edamam secrets on the server. The Android app should set:
 *   AI_PROXY_BASE_URL=https://your-host.example
 *
 * Endpoints:
 *   GET  /health
 *   POST /v1/chat/completions          -> OpenAI (same path as OpenAI SDK)
 *   POST /v1/agent/turn                -> Agent chat + tool calling
 *   POST /v1/audio/transcriptions      -> Whisper STT (optional)
 *   POST /v1/audio/speech              -> TTS (optional)
 *   GET  /api/food-database/v2/parser  -> Edamam food search (keys injected)
 *   GET  /api/food?ingr=apple          -> convenience alias
 *
 * Env:
 *   OPENAI_API_KEY
 *   OPENAI_CHAT_MODEL (default gpt-4o-mini)
 *   OPENAI_TRANSCRIBE_MODEL (default whisper-1)
 *   OPENAI_TTS_MODEL (default gpt-4o-mini-tts)
 *   OPENAI_TTS_VOICE (default coral)
 *   EDAMAM_APP_ID
 *   EDAMAM_APP_KEY
 *   PORT (default 8787)
 *   ALLOWED_ORIGIN (optional CORS origin)
 */

const express = require("express");
const cors = require("cors");
const helmet = require("helmet");
const { toolsForModules, buildSystemPrompt } = require("./agentTools");

const PORT = Number(process.env.PORT || 8787);
const OPENAI_API_KEY = process.env.OPENAI_API_KEY || "";
const EDAMAM_APP_ID = process.env.EDAMAM_APP_ID || "";
const EDAMAM_APP_KEY = process.env.EDAMAM_APP_KEY || "";
const ALLOWED_ORIGIN = process.env.ALLOWED_ORIGIN || "*";
const CHAT_MODEL = process.env.OPENAI_CHAT_MODEL || "gpt-4o-mini";
const TRANSCRIBE_MODEL = process.env.OPENAI_TRANSCRIBE_MODEL || "whisper-1";
const TTS_MODEL = process.env.OPENAI_TTS_MODEL || "gpt-4o-mini-tts";
const TTS_VOICE = process.env.OPENAI_TTS_VOICE || "coral";

const PROXY_AUTH_TOKEN = process.env.PROXY_AUTH_TOKEN || "";
const RATE_LIMIT_PER_MIN = Number(process.env.RATE_LIMIT_PER_MIN || 60);
const ALLOWED_MODELS = new Set(
  (process.env.ALLOWED_MODELS || CHAT_MODEL).split(",").map((s) => s.trim()).filter(Boolean)
);

const app = express();
app.use(helmet());
app.use(
  cors({
    origin: ALLOWED_ORIGIN === "*" ? true : ALLOWED_ORIGIN
  })
);
app.use(express.json({ limit: "4mb" }));

// Abuse controls: this proxy spends the owner's OpenAI/Edamam quota, so it
// must never be an open relay. Optional shared token (set PROXY_AUTH_TOKEN
// here and AI_PROXY_TOKEN in the app build) + per-IP rate limit. A token
// shipped in an app is extractable — it is friction, not authentication;
// for scale, add Play Integrity / per-user auth in front of this service.
const rateBuckets = new Map();
app.use((req, res, next) => {
  if (req.path === "/health") return next();
  if (PROXY_AUTH_TOKEN && req.get("x-app-token") !== PROXY_AUTH_TOKEN) {
    return res.status(401).json({ error: "Unauthorized" });
  }
  const now = Date.now();
  const key = req.ip || "unknown";
  const bucket = (rateBuckets.get(key) || []).filter((ts) => now - ts < 60_000);
  if (bucket.length >= RATE_LIMIT_PER_MIN) {
    return res.status(429).json({ error: "Too many requests" });
  }
  bucket.push(now);
  rateBuckets.set(key, bucket);
  return next();
});

function cappedModel(requested) {
  return ALLOWED_MODELS.has(requested) ? requested : CHAT_MODEL;
}
function cappedMaxTokens(value, fallback = 900) {
  const n = typeof value === "number" ? value : fallback;
  return Math.min(Math.max(n, 1), 1500);
}

app.get("/health", (_req, res) => {
  res.json({
    ok: true,
    openai: Boolean(OPENAI_API_KEY),
    edamam: Boolean(EDAMAM_APP_ID && EDAMAM_APP_KEY),
    chatModel: CHAT_MODEL,
    agent: true
  });
});

app.post("/v1/chat/completions", async (req, res) => {
  if (!OPENAI_API_KEY) {
    return res.status(503).json({ error: "OPENAI_API_KEY is not configured on the proxy" });
  }
  const body = req.body || {};
  if (!Array.isArray(body.messages) || body.messages.length === 0 || body.messages.length > 40) {
    return res.status(400).json({ error: "messages array (1-40) is required" });
  }
  try {
    const upstream = await fetch("https://api.openai.com/v1/chat/completions", {
      method: "POST",
      headers: {
        Authorization: `Bearer ${OPENAI_API_KEY}`,
        "Content-Type": "application/json"
      },
      body: JSON.stringify({
        model: cappedModel(body.model),
        messages: body.messages,
        temperature: typeof body.temperature === "number" ? body.temperature : 0.7,
        max_tokens: cappedMaxTokens(body.max_tokens, 700)
      })
    });
    const text = await upstream.text();
    res
      .status(upstream.status)
      .type(upstream.headers.get("content-type") || "application/json")
      .send(text);
  } catch (error) {
    console.error("OpenAI proxy error", error && error.message ? error.message : "failed");
    res.status(502).json({ error: "Upstream OpenAI request failed" });
  }
});

/**
 * One agent turn. The Android client executes tools locally and may call again
 * with tool role messages until the model returns a final text reply.
 */
app.post("/v1/agent/turn", async (req, res) => {
  if (!OPENAI_API_KEY) {
    return res.status(503).json({ error: "OPENAI_API_KEY is not configured on the proxy" });
  }
  const body = req.body || {};
  const messages = Array.isArray(body.messages) ? body.messages : [];
  if (messages.length === 0) {
    return res.status(400).json({ error: "messages array is required" });
  }
  if (messages.length > 40) {
    return res.status(400).json({ error: "Too many messages in session" });
  }

  const enabledModules = Array.isArray(body.enabled_modules) ? body.enabled_modules : [];
  const tools = toolsForModules(enabledModules);
  const system = buildSystemPrompt({
    locale: body.locale,
    appContext: body.app_context,
    enabledModules
  });

  const payload = {
    model: cappedModel(body.model),
    temperature: typeof body.temperature === "number" ? body.temperature : 0.4,
    max_tokens: cappedMaxTokens(body.max_tokens),
    messages: [{ role: "system", content: system }, ...sanitizeMessages(messages)]
  };
  if (tools.length > 0) {
    payload.tools = tools;
    payload.tool_choice = "auto";
  }

  try {
    const upstream = await fetch("https://api.openai.com/v1/chat/completions", {
      method: "POST",
      headers: {
        Authorization: `Bearer ${OPENAI_API_KEY}`,
        "Content-Type": "application/json"
      },
      body: JSON.stringify(payload)
    });
    const data = await upstream.json().catch(() => ({}));
    if (!upstream.ok) {
      return res.status(upstream.status).json({
        error: (data && data.error && data.error.message) || "Agent turn failed"
      });
    }
    const choice = data.choices && data.choices[0];
    const message = (choice && choice.message) || { role: "assistant", content: "" };
    res.json({
      message: {
        role: message.role || "assistant",
        content: message.content || "",
        tool_calls: message.tool_calls || []
      },
      finish_reason: (choice && choice.finish_reason) || "stop",
      model: data.model || payload.model
    });
  } catch (error) {
    console.error("Agent turn error", error && error.message ? error.message : "failed");
    res.status(502).json({ error: "Upstream agent request failed" });
  }
});

app.post("/v1/audio/transcriptions", express.raw({ type: "*/*", limit: "12mb" }), async (req, res) => {
  if (!OPENAI_API_KEY) {
    return res.status(503).json({ error: "OPENAI_API_KEY is not configured on the proxy" });
  }
  try {
    const form = new FormData();
    const blob = new Blob([req.body], { type: req.headers["content-type"] || "audio/m4a" });
    form.append("file", blob, "audio.m4a");
    form.append("model", TRANSCRIBE_MODEL);
    if (req.query.language) form.append("language", String(req.query.language));
    const upstream = await fetch("https://api.openai.com/v1/audio/transcriptions", {
      method: "POST",
      headers: { Authorization: `Bearer ${OPENAI_API_KEY}` },
      body: form
    });
    const text = await upstream.text();
    res
      .status(upstream.status)
      .type(upstream.headers.get("content-type") || "application/json")
      .send(text);
  } catch (error) {
    console.error("Transcription error", error && error.message ? error.message : "failed");
    res.status(502).json({ error: "Upstream transcription failed" });
  }
});

app.post("/v1/audio/speech", async (req, res) => {
  if (!OPENAI_API_KEY) {
    return res.status(503).json({ error: "OPENAI_API_KEY is not configured on the proxy" });
  }
  const input = req.body && req.body.input;
  if (!input || !String(input).trim()) {
    return res.status(400).json({ error: "input text is required" });
  }
  try {
    const upstream = await fetch("https://api.openai.com/v1/audio/speech", {
      method: "POST",
      headers: {
        Authorization: `Bearer ${OPENAI_API_KEY}`,
        "Content-Type": "application/json"
      },
      body: JSON.stringify({
        model: TTS_MODEL,
        voice: (req.body && req.body.voice) || TTS_VOICE,
        input: String(input).slice(0, 4000),
        response_format: "mp3"
      })
    });
    if (!upstream.ok) {
      const errText = await upstream.text();
      return res.status(upstream.status).type("application/json").send(errText);
    }
    const buf = Buffer.from(await upstream.arrayBuffer());
    res.status(200).type("audio/mpeg").send(buf);
  } catch (error) {
    console.error("TTS error", error && error.message ? error.message : "failed");
    res.status(502).json({ error: "Upstream speech failed" });
  }
});

async function proxyEdamam(ingr, res) {
  if (!EDAMAM_APP_ID || !EDAMAM_APP_KEY) {
    return res.status(503).json({ error: "Edamam keys are not configured on the proxy" });
  }
  if (!ingr || !String(ingr).trim()) {
    return res.status(400).json({ error: "Missing ingr query parameter" });
  }
  try {
    const url = new URL("https://api.edamam.com/api/food-database/v2/parser");
    url.searchParams.set("ingr", String(ingr).trim());
    url.searchParams.set("app_id", EDAMAM_APP_ID);
    url.searchParams.set("app_key", EDAMAM_APP_KEY);
    const upstream = await fetch(url);
    const text = await upstream.text();
    res
      .status(upstream.status)
      .type(upstream.headers.get("content-type") || "application/json")
      .send(text);
  } catch (error) {
    console.error("Edamam proxy error", error && error.message ? error.message : "failed");
    res.status(502).json({ error: "Upstream Edamam request failed" });
  }
}

app.get("/api/food-database/v2/parser", async (req, res) => {
  await proxyEdamam(req.query.ingr, res);
});

app.get("/api/food", async (req, res) => {
  await proxyEdamam(req.query.ingr, res);
});

function sanitizeMessages(messages) {
  return messages.slice(-36).map((msg) => {
    const role = String(msg.role || "user");
    const out = { role };
    if (msg.content != null) out.content = msg.content;
    if (Array.isArray(msg.tool_calls)) out.tool_calls = msg.tool_calls;
    if (msg.tool_call_id) out.tool_call_id = msg.tool_call_id;
    if (msg.name) out.name = msg.name;
    return out;
  });
}

app.listen(PORT, () => {
  console.log(`Personal Growth API proxy listening on :${PORT}`);
});
