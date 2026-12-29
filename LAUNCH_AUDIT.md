# Personal Growth — Launch Audit (2026-12-15)

## Verdict
**Close, not submittable today.** Code/config are now launch-shaped on branch
`launch-ready`; remaining blockers are mostly Gul-only (privacy contact email +
hosted URL, deployed proxy or AI-off build, upload keystore, Play Console
declarations/assets, closed testing) plus build verification (see Build).

## Relationship to `personalgrowth_app`
Same app, same `applicationId com.ghm.personalgrowth`, same core code — this
repo (`personal-growth-app`, main @ 5f034b5) is the **newer, canonical**
codebase: onboarding, Plan/Wellness/Profile hubs, challenges (Room v9), AI
agent with voice + module access, Node proxy in `proxy/`, real unit tests,
backup-exclusion rules, unified DB with migrations 3→9. The sibling is an
older snapshot. Do not ship both; package name collides anyway.

## Already correct (verified)
- `applicationId`/`namespace com.ghm.personalgrowth`, versionCode 1, versionName 1.0.0
- minSdk 24, compileSdk/targetSdk 36 (meets Play API-level requirement)
- Release minify + shrinkResources on; signing via gitignored
  `keystore.properties` (example committed, no keystore/password in repo)
- Adaptive icon + round + monochrome; legacy mipmaps present
- No hardcoded API keys found (grep for key patterns; only a test dummy).
  OpenAI/Edamam keys come from gitignored `local.properties` into BuildConfig,
  features disable gracefully when absent, release HTTP logging is NONE
- Health/AI disclaimer string; privacy screen (JS off) with bundled fallback
- Core flows implemented, no TODO/FIXME stubs found: tasks/timetable/reminders,
  habits/streaks, sleep, workouts, water, nutrition log + search, BMI,
  step counter, challenges, AI coach/agent, food photo, onboarding
- 11 unit-test files (agent risk/access, API routing, challenges, task rules…)
  + template instrumented test

## Fixes made on `launch-ready`
1. **Retired AI models**: `gpt-4-vision-preview` (dead — food scan always
   failed) and `gpt-3.5-turbo` → `gpt-4o-mini` everywhere (vision-capable).
2. **Proxy abuse controls** (`proxy/server.js`): optional `PROXY_AUTH_TOKEN`
   (app sends `X-App-Token` from `AI_PROXY_TOKEN`), per-IP rate limit
   (60/min default), model allowlist (client-chosen models ignored),
   `max_tokens` capped at 1500, chat message-count validation, TTS model
   forced server-side. Before this, anyone finding the proxy URL could burn
   the owner's OpenAI quota with arbitrary models. Note: a token inside an
   app is extractable — friction only; Play Integrity/per-user auth is the
   real fix at scale. **Never ship a build with personal OpenAI/Edamam keys
   in BuildConfig** — deploy the proxy, set `AI_PROXY_BASE_URL` (+ token),
   leave client keys blank; or ship AI/food-search disabled.
3. **Fake AI stats removed**: AI coach sent all-zero progress; now computes
   real streak/habit/step/workout/sleep/weight values from Room, and the
   prompt omits unknown values instead of inventing them.
4. **Step counter**: fixed load-vs-sensor race (buffered pre-load steps),
   date-rollover reset, throttled DB saves (was every sensor event).
   Still foreground-only counting — listing must not claim all-day tracking;
   calories/distance are fixed-factor estimates.
5. **Privacy policy rewritten** (all 3 copies identical): removed false
   Pexels/ZenQuotes claims (not in code), added microphone/speech, AI agent
   data flows, food photos, proxy forwarding, backup exclusion, no-ads/
   no-analytics, deletion path. Onboarding/agent copy no longer claims
   "data stays on your device" unconditionally; agent welcome discloses
   AI-provider sharing. Community copy is honest: local circles only, no
   shared feed/members yet (Firebase not implemented — do not market it).
6. Dropped legacy `WRITE_EXTERNAL_STORAGE`; ProGuard keeps for agent/
   challenges DTOs (Gson/R8); removed 68 MB unused Vosk model + stale
   `build_log.txt` locally (see Push limitation — deletions/binary assets
   cannot go through the snapshot connector, so they still exist on GitHub
   until deleted via a direct git push).

## UI/UX polish pass
Before: solid token-based design system (`pg_*` colors, type scale, spacing,
radius, 48dp touch token) and polished onboarding/home, **but** dark mode was
broken (empty night theme, light surfaces), launcher icon was the default
Android robot on green grid, muted text failed contrast, home agent chips
were 34dp touch targets, bottom nav was hardcoded white.
After:
- **Dark mode**: full `values-night` palette for the same tokens + night
  theme (status/nav bars); white card drawables tokenized to `pg_surface`
  so cards adapt. Splash stays a dark marketing surface in both modes.
- **Icon**: new adaptive icon — navy→blue gradient, ascending growth steps +
  amber sun, inside safe zone; matches splash. Play assets generated in
  `play-assets/` (512×512 icon, 1024×500 feature graphic "Personal Growth —
  Tasks • Habits • Fitness • Sleep / Small steps, every day."). Legacy
  pre-API-26 mipmaps are still the old robot (binary files can't snapshot-
  push; regenerate from `play-assets/play-icon-512.png` on direct push).
- **Contrast/a11y**: primary blue darkened (#2563EB, white text ≈5.2:1),
  muted text darkened (#64748B on white ≈4.8:1); home agent actions raised
  to 48–52dp with ripple foregrounds; 216 contentDescriptions already present.
- **Motion**: subtle 220ms fade+rise window transitions via theme.
- Empty/loading/error states already existed (`include_state_*`) — kept.
Screenshot-ready screens (capture on device, light + dark): Splash,
Onboarding goals/interests, Home (with a few tasks + water logged), Plan,
Fitness overview, Wellness (sleep/habits/challenges), AI Agent, Challenge
library/detail, Profile. Seed realistic data first; do not screenshot the
Community screen as if it were social.

## Permissions (final)
INTERNET, POST_NOTIFICATIONS, RECEIVE_BOOT_COMPLETED, CAMERA (optional
feature), RECORD_AUDIO, ACTIVITY_RECOGNITION, SCHEDULE_EXACT_ALARM,
FOREGROUND_SERVICE + FOREGROUND_SERVICE_SPECIAL_USE (subtype declared:
timed voice/notification reminders). No location/contacts. Play declarations
needed: FGS special-use, exact alarm (justify or move to inexact), health
apps declaration, microphone/camera purpose in Data safety.

## Build
Attempted with Temurin JDK 17 + Gradle 8.9 + Android platform 36 /
build-tools 35 installed under `~/workspace/android-sdk`. **Gradle cannot run
in this sandbox**: every invocation (even `gradle help`) fails with
"Could not receive a message from the daemon" - the client/daemon loopback
socket is intercepted/reset here (daemon starts and listens; client gets
garbage). A sibling app audit hit the identical wall. What was verified
instead: `aapt2 compile` over all `res/` passes (icon, night palette,
animations, layouts), all res XML well-formed, `node --check proxy/server.js`
passes, secret/TODO/model greps clean. **Still required on a normal machine /
Android Studio / CI before submission:**
`./gradlew :app:testDebugUnitTest :app:lintRelease :app:bundleRelease`
(AGP 8.7.1 + compileSdk 36 may warn and want an AGP bump - check first run).
Until that is green, "builds" is unproven.

## Play listing draft (no fake claims)
- Title (30): `Personal Growth: Habit Tracker`
- Short (≤80): `Track tasks, habits, workouts, water, sleep and nutrition in one place.`
- Category: Health & Fitness. Tags: habit tracker, to-do, workout log.
- Full description: Plan your day and build healthier routines in one app.
  • Tasks and weekly timetable with reminders (including optional spoken reminders)
  • Habit tracking with streaks, guided challenges with daily check-ins
  • Workout logging, step counting while the app is open (device sensor;
    calorie/distance figures are estimates), water intake with reminders
  • Sleep and mood logging, nutrition logging with macro totals and food search*
  • BMI calculator with history
  • Optional AI coach and AI agent* for general wellness suggestions — ask by
    text or voice, approve changes before they are applied, control which
    modules the agent may access
  Your data is stored on your device. *Online features (food search, AI)
  send only the data needed for that request to our service providers; see
  the privacy policy. General wellness information only — not medical advice,
  diagnosis or treatment. Estimates may be inaccurate.
  (Delete the * sentences if the shipped build has AI/food search disabled.)
- Content rating: Everyone expected (no ads/purchases/UGC sharing; general
  health info; AI chat — declare AI-generated content / user interaction
  honestly in the questionnaire).
- Data safety (AI/food-search enabled via proxy): Shared with third parties,
  optional, encrypted in transit, not for ads/tracking: Health & fitness
  (profile, weight, workouts, sleep, nutrition, steps), Photos (food photo
  only when user scans), Audio (voice input via device speech service),
  App activity / personal info in agent messages (tasks/schedule when the
  user asks the agent). Collected: none by developer servers beyond proxy
  forwarding (no storage). No account → no account-deletion form; local
  deletion via clear storage/uninstall. If shipped AI-off: "No data
  collected or shared."

## Only Gul can do
1. Real support/privacy email — replace `REPLACE_WITH_YOUR_EMAIL@example.com`
   in `docs/index.html`, `privacy-site/index.html`,
   `app/src/main/assets/privacy_policy.html` (not filled in for you: no
   designated public contact in repo). Host privacy page (GitHub Pages from
   `docs/`), put live HTTPS URL in Play Console + `PRIVACY_POLICY_URL`.
   Note `docs/README.md` points at the sibling repo's Pages URL — fix.
2. Deploy `proxy/` (HTTPS) with `OPENAI_API_KEY`, Edamam keys,
   `PROXY_AUTH_TOKEN`; build release with `AI_PROXY_BASE_URL` +
   `AI_PROXY_TOKEN` and blank client keys — or decide AI-off v1.
3. Create upload keystore, `keystore.properties`, Play App Signing; keep
   passwords offline, never commit.
4. Delete Vosk model + `build_log.txt` and refresh legacy mipmaps via direct
   git push (snapshot connector cannot delete/binary-push); upload
   `play-assets/` icon + feature graphic in Play Console, add screenshots.
5. Play Console: FGS/exact-alarm/health declarations, Data safety, content
   rating, target audience (13+; onboarding currently accepts age 10 —
   align), closed testing (12 testers/14 days if new personal account).
6. Decide Community: keep as local circles (current honest copy) or hide
   until a backend exists.
