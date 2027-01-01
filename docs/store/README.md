# Google Play submission pack

Everything needed to submit RAFIQ to Google Play Console.

## Contents
- `graphics/play-icon-512.png` — 512×512 store icon.
- `graphics/feature-graphic-1024x500.png` — 1024×500 feature graphic.
- `listing.md` — app name, descriptions, category, content rating, ads answers.
- `data-safety.md` — Data safety form answer mapping.
- `permission-justifications.md` — permission and foreground-service declarations.
- `privacy-policy.md` / `../privacy-policy.html` — privacy policy source and hosted page.

Launcher icons in `app/src/main/res/` are generated from `docs/rafiq-logo.jpeg` by
`scripts/generate_brand_assets.py` (re-run after changing the logo).

## Before you submit — checklist
1. **Rotate leaked keys.** Old Google Maps, Gemini, and OpenAI keys exist in git history.
   Revoke them in the provider consoles and create new keys. Store only the new AI keys
   in the backend environment variables (`OPENAI_API_KEY` / `GEMINI_API_KEY`) — never in
   Gradle or the repo.
2. **Deploy the backend.** Use the Render Blueprint (`render.yaml` at the repo root):
   Render Dashboard → **New +** → **Blueprint** → pick `seifmomo/Rafiq`, fill the
   `sync: false` secrets (`ADMIN_PASSWORD`, AI key), deploy. Then set
   `RAFIQ_RELEASE_API_BASE_URL=https://<service-host>/api/` in `gradle-secrets.properties`
   (git-ignored). For production, use a paid Render Postgres (free expires after 30 days)
   or any managed Postgres (`DATABASE_URL` + `DATABASE_SSL=true`), and set
   `CORS_ORIGIN` to your real origins instead of `*`.
3. **Sign the release bundle.** `scripts/create-upload-keystore.ps1` has already created
   `keystore/rafiq-upload.jks` + `keystore.properties` (both git-ignored) and a backup in
   `Documents\RAFIQ-upload-key-backup`. Build with
   `./gradlew :app:bundleRelease` and upload `app/build/outputs/bundle/release/app-release.aab`.
   Enroll in Play App Signing on first upload.
4. **Host the privacy policy.** Enable GitHub Pages on the `master` branch `/docs` folder
   (Settings → Pages) or upload `privacy-policy.html` to any HTTPS host. The expected URL
   is `https://seifmomo.github.io/Rafiq/privacy-policy.html`. Replace the GitHub Issues
   contact with a real support email if you have one.
5. **Capture screenshots** on a device or emulator (minimum 2, recommended 6):
   Home, AI Chat, Book an Assistant, Map & Places, SOS, Companion Score. Upload them to
   the store listing (phone screenshots, 16:9 or 9:16, min 320 px).
6. **Play Console setup.**
   - Create the app (`com.rafiq.app`), enable Play App Signing.
   - Upload the AAB to **Internal testing** first, install via the test link on a phone,
     and complete the real-device QA list in the root `README.md`.
   - Complete **App content**: privacy policy URL, Data safety (`data-safety.md`),
     permission declarations (`permission-justifications.md`), content rating
     questionnaire, ads = No, target audience 13+ (or 18+), government/financial/health
     declarations as applicable (health: no; medical disclaimer is in the listing).
   - Store listing: copy from `listing.md`, graphics from `graphics/`.
   - Move to Closed/Open testing, then Production when ready.
7. **Real-device QA** (no emulator was available in the build environment):
   - Register/login, guest mode, logout, delete account, password change.
   - AI chat text + voice, offline fallback reply.
   - Marketplace: browse assistants, run the matching flow, book, cancel, rate, invoice.
   - Map tiles, saved places, nearby hospitals (Overpass), call button.
   - SOS countdown, cancel, SMS to saved contact, missing-contact error.
   - Fall detection service notification + cancel action.
   - Live tracking start/stop, notification, local-only marker.
   - Sign language camera (MediaPipe model), medication reminder alarm.
   - Settings: text size, theme, haptics, backup/restore, language.
8. **Post-launch**: keep `backend` migrations applied on deploy, monitor logs, rotate
   `JWT_SECRET` only with a forced re-login plan, and back up the upload key.
