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

## Deploy

Any Node 18+ host works (Railway, Render, Fly.io, Cloud Run). Set the same env vars and put the public HTTPS URL in `AI_PROXY_BASE_URL`.
