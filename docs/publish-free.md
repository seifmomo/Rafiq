# Publish RAFIQ for free (anyone can download it)

This guide gets RAFIQ working for the public at **$0**: free backend hosting
(Render + Neon) and free APK distribution (GitHub Releases). No Play Store fee
is required for this route.

> Google Play itself is **not free**: Play Console costs **$25 one-time** (users
> still download the app for free). Apple's App Store costs **$99/year** and
> needs a Mac + an iOS app (RAFIQ is Android-only). See the end of this guide
> for the Play Store steps if you choose to pay later.

---

## Step 1 — Free PostgreSQL database (Neon)

1. Go to <https://neon.com> (or <https://neon.tech>) and sign up with GitHub/Google.
2. Click **New Project** → name it `rafiq` → create it.
3. Open **Connection Details** / **Connect** and copy the **connection string**
   (it looks like `postgresql://user:password@ep-xxxx.region.aws.neon.tech/neondb?sslmode=require`).
4. Save it — this is your `DATABASE_URL`. Neon's free tier is enough to start.

## Step 2 — Free backend hosting (Render)

1. Go to <https://render.com> and sign up with GitHub.
2. Dashboard → **New +** → **Web Service**.
3. Connect the repository `seifmomo/Rafiq`.
4. Fill in:
   - **Name:** `rafiq-api`
   - **Region:** closest to your users (e.g. Frankfurt)
   - **Branch:** `master`
   - **Root Directory:** `backend`
   - **Runtime:** Docker
   - **Instance Type:** Free
   - **Health Check Path:** `/api/health`
5. Add these **Environment Variables** (Advanced → Add Environment Variable):

   | Key | Value |
   |---|---|
   | `NODE_ENV` | `production` |
   | `DATABASE_URL` | your Neon connection string from Step 1 |
   | `DATABASE_SSL` | `true` |
   | `JWT_SECRET` | run `node -e "console.log(require('crypto').randomBytes(48).toString('hex'))"` and paste the result |
   | `JWT_EXPIRES_IN` | `30d` |
   | `CORS_ORIGIN` | `*` |
   | `RATE_LIMIT_WINDOW_MS` | `900000` |
   | `RATE_LIMIT_MAX` | `100` |
   | `WRITE_RATE_LIMIT_WINDOW_MS` | `60000` |
   | `WRITE_RATE_LIMIT_MAX` | `60` |
   | `AI_RATE_LIMIT_WINDOW_MS` | `900000` |
   | `AI_RATE_LIMIT_MAX` | `30` |
   | `OPENAI_API_KEY` | *optional* — your new OpenAI key (or use `GEMINI_API_KEY` instead) |
   | `OPENAI_BASE_URL` | `https://api.openai.com/v1/chat/completions` |
   | `OPENAI_MODEL` | `gpt-4o-mini` |
   | `GEMINI_BASE_URL` | `https://generativelanguage.googleapis.com/v1beta/openai/chat/completions` |
   | `GEMINI_MODEL` | `gemini-2.5-flash` |

   Without an AI key the app still works: AI chat uses the built-in on-device
   accessibility replies when the server returns 503.
6. Click **Create Web Service**. The container runs `node db/migrate.js` and
   starts the API automatically. Wait for `Your service is live`.
7. Copy your service URL, e.g. `https://rafiq-api-xxxx.onrender.com`, and open
   `https://rafiq-api-xxxx.onrender.com/api/health` in a browser. You should
   see `{"status":"ok","version":"1.2.0"}`.
   - Free Render services sleep after ~15 minutes of inactivity; the first
     request afterwards can take 30–60 seconds (the Android client waits up to 60s).
   - The app database starts empty. Optionally, for testing only, you can load
     demo assistants/demo user once from your PC:
     ```powershell
     cd backend
     $env:DATABASE_URL="<your Neon connection string>"
     $env:DATABASE_SSL="true"
     npm run seed
     ```
     Do not run this for a real public launch (it creates demo accounts with
     known passwords). Demo login: `demo@rafiq.app` / `demo1234`.

## Step 3 — Build the release APK pointed at your backend

1. Add this line to `gradle-secrets.properties` (repo root, git-ignored):
   ```
   RAFIQ_RELEASE_API_BASE_URL=https://rafiq-api-xxxx.onrender.com/api/
   ```
   Keep the trailing `/api/`.
2. Build from the repo root (PowerShell):
   ```powershell
   $env:JAVA_HOME = "C:\Program Files\Android\Android Studio1\jbr"   # or your JDK 17+ folder
   .\gradlew.bat :app:assembleRelease
   ```
   Output: `app\build\outputs\apk\release\app-release.apk` (signed with your
   upload key from `keystore.properties`).
3. Copy it somewhere and rename it to `RAFIQ-1.0.0.apk` for sharing.

## Step 4 — Publish the APK for free (GitHub Releases)

Anyone with an Android phone can download and install it for free.

1. Open <https://github.com/seifmomo/Rafiq/releases/new> (or Releases → **Draft a new release**).
2. **Choose a tag:** type `v1.0.0` → **Create new tag**.
3. **Release title:** `RAFIQ 1.0.0`.
4. Scroll down below the description box to the dashed area that says
   **"Attach binaries by dropping them here or selecting them."**
   Click the words **"selecting them"** (or drag the file into that box).
   Choose `app\build\outputs\apk\release\app-release.apk` — rename a copy to
   `RAFIQ-1.0.0.apk` first so the download has a clean name.
   This file only exists after running `.gradlew.bat :app:assembleRelease` in Step 3;
   `app-release.aab` is for the Play Store and cannot be installed directly.
5. Click **Publish release**.
6. Share this link: <https://github.com/seifmomo/Rafiq/releases/latest>

Alternative: create the release from a terminal in the repo root (no clicking):
```powershell
Copy-Item "app\build\outputs\apk\release\app-release.apk" "RAFIQ-1.0.0.apk"
gh release create v1.0.0 "RAFIQ-1.0.0.apk" --title "RAFIQ 1.0.0" --notes "Free Android release of RAFIQ."
```

On the phone: open the link in Chrome → tap `RAFIQ-1.0.0.apk` → **Download** →
**Open** → allow **Install unknown apps** for Chrome → **Install**.

Future versions: bump `versionCode` and `versionName` in
`app/build.gradle.kts`, rebuild, create a new release (e.g. `v1.0.1`).

> Alternative free stores (optional): Amazon Appstore, Samsung Galaxy Store,
> Huawei AppGallery, and Aptoide all have free developer accounts. They review
> your APK/AAB the same way and users download for free.

---

## If you want it on Google Play (users still download free)

Google Play Console requires a **$25 one-time fee** (no monthly fee). New
personal developer accounts must also run a closed test with **12 testers for
14 continuous days** before production access. Steps:

1. Sign up at <https://play.google.com/console> and pay the $25 fee; verify your identity.
2. Create app: name `RAFIQ — Accessibility Assistant`, package `com.rafiq.app`, default language English, **Free** app.
3. Upload `app/build/outputs/bundle/release/app-release.aab` to **Internal testing** first.
   Rebuild the AAB after setting `RAFIQ_RELEASE_API_BASE_URL`:
   `.\gradlew.bat :app:bundleRelease`.
4. Fill **App content** using the files in `docs/store/`:
   - Privacy policy: `https://seifmomo.github.io/Rafiq/privacy-policy.html`
   - Data safety: `docs/store/data-safety.md`
   - Permission justifications: `docs/store/permission-justifications.md`
   - Content rating, ads = No, target audience 13+.
5. Store listing copy and graphics are in `docs/store/listing.md` and
   `docs/store/graphics/`. Add real phone screenshots captured from your device.
6. Run the closed test (12 testers, 14 days), then apply for production and roll out.

## Apple App Store (iPhone)

Not free: **$99/year** Apple Developer Program, requires a Mac + Xcode, and
RAFIQ has no iOS app yet.

---

## Quick answer

| Store | Cost to publish | Users download | Notes |
|---|---|---|---|
| GitHub Releases (direct APK) | **$0** | Free | Works today, no review |
| Amazon / Samsung / Huawei / Aptoide | **$0** | Free | Separate reviews/accounts |
| Google Play | **$25 one-time** | Free | 12 testers / 14 days for new personal accounts |
| Apple App Store | **$99/year** | Free | Needs Mac + iOS app (not built) |
