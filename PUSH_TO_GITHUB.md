# Push BeAst to GitHub — exact steps

Repo already created by the user: **bakenekowild-oss/beAst_Psy**
(github.com/bakenekowild-oss/beAst_Psy — Public, empty, no README/license.)

Run these in Termux, one command at a time, in this order.
The zip for this project is `beast-app-v1.2.zip` (v1.2: safe-area fix, native voice, free AI backend) — download it to the phone
first (Downloads folder), then unzip it in Termux.

## 1. Unzip the project

⚠️ The phone already has a `~/beast-app` folder from v1.1 (with a git repo inside). Do NOT unzip v1.2 over it — use a fresh folder:

cd ~

unzip ~/storage/downloads/beast-app-v1.2.zip -d beast-app-v12

cd ~/beast-app-v12

## 2. Make it a git repo and push

git init

git branch -M main

git remote add origin https://github.com/bakenekowild-oss/beAst_Psy.git

git add .

git commit -m "BeAst v1.2 - safe-area fix, native voice, free AI backend"

git push -u origin main

When git asks for a username and password, use your GitHub username and your
classic personal access token (PAT) as the password — the same PAT used for
hey-gobi-app.

## 3. Build the APK on GitHub Actions (free)

1. Open github.com/bakenekowild-oss/beAst_Psy on the phone.
2. Tap **Actions** → **Build APK** → **Run workflow** → **Run workflow**.
3. Wait for the run to finish (a few minutes). If it fails, open the failed
   run and read the red step — send a screenshot of that step.
4. When it is green, tap the run → **Artifacts** → **beast-app-debug-apk** →
   download the zip, unzip it, and you get `app-debug.apk`.

## 4. Install on the phone

1. This v1.2 has the **same package** (`com.njkworkz.beast`) as v1.1, so it
   **upgrades over v1.1 — no uninstall needed**. (Only uninstall the very old
   "Psychology Assistant" v1.0, package `com.njkworkz.psychassistant`, if it
   is still on the phone.)
2. Tap the downloaded `app-debug.apk` → allow install from the browser if
   asked → **Install**.
3. Open **BeAst** from the app drawer.
4. Home → **Cloud Muse AI** panel → **Check Internet**, then follow the steps
   there to open the full Cloud Muse AI in the Muse web app (same account).

## 5. Check it works

- Home shows **BeAst** (Be + st gold, A steel) and the short hero line.
- The top header (BeAst logo + EN button) sits **below** the status bar, not under it.
- **Talk Live** — tap it, **type** in the box, tap “Beast, answer”, the reply is **spoken aloud** (native Android voice). Tap **Listen** and speak — allow Microphone when asked. If the backend is not deployed yet, the Free AI card says so and the offline Beast engine answers.
- **Free AI** — the card shows the backend status. Until the backend is deployed (see `backend/DEPLOY.md` in the repo), it reads "backend not set up yet" — that is expected, not an error.
- Courses shows 18 subjects / 73 topics. Library shows the 17 free PDFs.
- Control tab has Problem Solving, Crime Solving, Anxiety + ADHD calm tools.
- Support shows Tele MANAS 14416 first.
