# BeAst AI backend — deploy steps (Cloudflare Workers, free tier)

The APK calls this worker. The worker holds the free Gemini API key
server-side (Cloudflare secret). The APK never sees the key, and the user
never enters a key — they just install the APK and the AI works.

## What is needed (once, by whoever deploys — the user does NOT do this in the app)

1. **A free Google Gemini API key** — https://aistudio.google.com/app/apikey
   - Sign in with any Google account → "Create API key" → copy it.
   - Free tier, no card. (This key is NEVER put in the APK or the repo.)
2. **A free Cloudflare account** — https://dash.cloudflare.com/sign-up
3. **Deploy the worker** (from this folder, on any computer with Node):
   ```
   npm install -g wrangler
   wrangler login
   wrangler secret put GEMINI_API_KEY
   ```
   (paste the Gemini key when asked — it is stored as a Cloudflare secret)
   ```
   wrangler deploy
   ```
   Wrangler prints a URL like `https://beast-ai-backend.<name>.workers.dev`.
4. **Point the APK at it** — edit `backend-config.json` in the
   `bakenekowild-oss/beAst_Psy` repo:
   ```json
   {"backendUrl": "https://beast-ai-backend.<name>.workers.dev"}
   ```
   Commit + push. The installed APK fetches this file on start (cached on
   the phone), so no APK reinstall is needed after the backend goes live.
   Then run the GitHub Actions "Build APK" workflow once more so future
   installs ship with the URL baked in.

## Cost

- Cloudflare Workers free tier: 100,000 requests/day — far above this app.
- Gemini `gemini-2.0-flash` free tier: free, rate-limited per minute — the
  worker caps each user at 30 requests/hour and each answer at 1200 tokens.

## If the backend is not deployed yet

The APK works fully offline with the built-in Beast engine (library,
analyser, lessons, Control plans, Talk with native voice). The home
"Free AI" card shows "Backend not set up yet" and the reason — nothing
breaks, nothing silently fails.

## Files

- `worker.js` — the whole backend (no dependencies).
- `wrangler.toml` — worker name + compat date.
- `../backend-config.json` — the URL the APK reads (empty = not deployed).
