/**
 * Personal Growth API proxy
 *
 * Holds OpenAI / Edamam secrets on the server. The Android app should set:
 *   AI_PROXY_BASE_URL=https://your-host.example
 *
 * Endpoints:
 *   GET  /health
 *   POST /v1/chat/completions          -> OpenAI (same path as OpenAI SDK)
 *   GET  /api/food-database/v2/parser  -> Edamam food search (keys injected)
 *   GET  /api/food?ingr=apple          -> convenience alias
 *
 * Env:
 *   OPENAI_API_KEY
 *   EDAMAM_APP_ID
 *   EDAMAM_APP_KEY
 *   PORT (default 8787)
 *   ALLOWED_ORIGIN (optional CORS origin)
 */

const express = require("express");
const cors = require("cors");
const helmet = require("helmet");

const PORT = Number(process.env.PORT || 8787);
const OPENAI_API_KEY = process.env.OPENAI_API_KEY || "";
const EDAMAM_APP_ID = process.env.EDAMAM_APP_ID || "";
const EDAMAM_APP_KEY = process.env.EDAMAM_APP_KEY || "";
const ALLOWED_ORIGIN = process.env.ALLOWED_ORIGIN || "*";

const app = express();
app.use(helmet());
app.use(
  cors({
    origin: ALLOWED_ORIGIN === "*" ? true : ALLOWED_ORIGIN,
  })
);
app.use(express.json({ limit: "4mb" }));

app.get("/health", (_req, res) => {
  res.json({
    ok: true,
    openai: Boolean(OPENAI_API_KEY),
    edamam: Boolean(EDAMAM_APP_ID && EDAMAM_APP_KEY),
  });
});

app.post("/v1/chat/completions", async (req, res) => {
  if (!OPENAI_API_KEY) {
    return res.status(503).json({ error: "OPENAI_API_KEY is not configured on the proxy" });
  }
  try {
    const upstream = await fetch("https://api.openai.com/v1/chat/completions", {
      method: "POST",
      headers: {
        Authorization: `Bearer ${OPENAI_API_KEY}`,
        "Content-Type": "application/json",
      },
      body: JSON.stringify(req.body || {}),
    });
    const text = await upstream.text();
    res.status(upstream.status).type(upstream.headers.get("content-type") || "application/json").send(text);
  } catch (error) {
    console.error("OpenAI proxy error", error);
    res.status(502).json({ error: "Upstream OpenAI request failed" });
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
    res.status(upstream.status).type(upstream.headers.get("content-type") || "application/json").send(text);
  } catch (error) {
    console.error("Edamam proxy error", error);
    res.status(502).json({ error: "Upstream Edamam request failed" });
  }
}

app.get("/api/food-database/v2/parser", async (req, res) => {
  await proxyEdamam(req.query.ingr, res);
});

app.get("/api/food", async (req, res) => {
  await proxyEdamam(req.query.ingr, res);
});

app.listen(PORT, () => {
  console.log(`Personal Growth API proxy listening on :${PORT}`);
});
