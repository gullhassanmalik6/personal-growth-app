# Personal Growth – Privacy Policy (GitHub Pages)

## Publish in 5 minutes

1. Create a **public** GitHub repo named e.g. `personalgrowth-privacy`
2. Upload only the files in this folder (`index.html`)
3. Repo → **Settings → Pages → Source: Deploy from a branch → main / root**
4. After a minute, your URL will be like:
   `https://YOUR_GITHUB_USERNAME.github.io/personalgrowth-privacy/`
5. Put that URL in:
   - Play Console → App content → Privacy policy
   - `PersonalGrowth/local.properties` as `PRIVACY_POLICY_URL=...`

## Or with GitHub CLI (from this folder)

```bash
gh repo create personalgrowth-privacy --public --source=. --remote=origin --push
```

Then enable Pages in the repo Settings as above.

## Before go-live

Replace `REPLACE_WITH_YOUR_EMAIL@example.com` in `index.html` with your real support email.
