# Personal Growth API Proxy

Keeps OpenAI and Edamam secrets off the Android APK.

## Run locally

```bash
cd proxy
npm install
set OPENAI_API_KEY=sk-...
set EDAMAM_APP_ID=...
set EDAMAM_APP_KEY=...
npm start
```

Proxy listens on `http://localhost:8787` by default.

## Point the Android app at it

In `local.properties`:

```properties
AI_PROXY_BASE_URL=http://10.0.2.2:8787
```

Use `10.0.2.2` for the Android emulator (maps to host localhost). On a physical device, use your machine’s LAN IP.

Leave `OPENAI_API_KEY` / Edamam keys blank in the app when using the proxy.

## Agent endpoints

| Method | Path | Purpose |
|--------|------|---------|
| `POST` | `/v1/agent/turn` | Multilingual agent turn with tool calling (tools run on device) |
| `POST` | `/v1/audio/transcriptions` | Optional Whisper STT |
| `POST` | `/v1/audio/speech` | Optional TTS audio |

Chat model defaults to `gpt-4o-mini` via `OPENAI_CHAT_MODEL`.

## Deploy

Any Node 18+ host works (Railway, Render, Fly.io, Cloud Run). Set the same env vars and put the public HTTPS URL in `AI_PROXY_BASE_URL`.

## Abuse controls (required before public deploy)

- Set `PROXY_AUTH_TOKEN` on the server and the same value as `AI_PROXY_TOKEN`
  in the app's `local.properties`. Requests without `X-App-Token` get 401.
  A token inside an app can be extracted, so treat this as friction only.
- `RATE_LIMIT_PER_MIN` (default 60/IP) caps quota burn.
- Chat/agent models are allowlisted (`ALLOWED_MODELS`, default
  `OPENAI_CHAT_MODEL`); arbitrary client-chosen models are ignored and
  `max_tokens` is capped at 1500.
- For real scale, put Play Integrity / per-user authentication in front.
