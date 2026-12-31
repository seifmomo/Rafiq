# RAFIQ — Human Support Assistant Booking Platform for People with Disabilities

<p align="center">
  <img src="docs/rafiq-logo.jpeg" width="220" alt="RAFIQ logo">
</p>

**RAFIQ** ("Rafeeq" — Arabic for *companion / friend*) is an **AI-powered Accessibility Marketplace**: a two-sided platform that connects people with disabilities to trained support assistants, while wrapping the journey in AI — sign-language recognition, voice commands, accessible navigation, emergency SOS, and personalized assistance.

> 🏆 **Competition / demo material is in [`docs/COMPETITION_PITCH.md`](docs/COMPETITION_PITCH.md)** — presentation prompt, slide-by-slide script, demo checklist, and judge Q&A.

### 📦 Presentation & Pitch Files

| File | What it is |
|---|---|
| 🎬 [`docs/rafiq-demo-video.mp4`](docs/rafiq-demo-video.mp4) | **RAFIQ demo video** — walkthrough of the app in action |
| 📊 [`docs/RAFIQ_pitch_deck.pptx`](docs/RAFIQ_pitch_deck.pptx) | **16-slide pitch deck** (AI-powered Accessibility Marketplace) — ready to present/edit |
| 📋 [`docs/CLAUDE_IMPACTX_PROMPT.md`](docs/CLAUDE_IMPACTX_PROMPT.md) | **Claude/power-user prompt** — full Strategy Coach brief with project details pre-filled + all 7 tasks executed (validation, workload, 7:45 pitch timing, Q&A, 110-pt scorecard, timeline) |
| 📈 [`docs/MAX_SCORE_PLAN.md`](docs/MAX_SCORE_PLAN.md) | **73 → 110 action plan** — per-criterion checklist to close every gap incl. both +5 bonuses (Google Integration, Presentation Efficiency), with Google Gemini wiring done in code |
| 📚 [`docs/PROJECT_DETAILS.md`](docs/PROJECT_DETAILS.md) | **All project details & data** — problem, market, solution, business model (10 streams), unit economics, impact KPIs, SDGs, tech stack, roadmap |
| 🎬 [`docs/AI_VIDEO_PROMPT.md`](docs/AI_VIDEO_PROMPT.md) | **AI video generator prompt** — 3-min pitch video + 60-sec reel + voiceover script (HeyGen/Synthesia/Runway/D-ID ready) |

---

## Mission

> Empower people with disabilities through accessible technology, human assistance, AI-powered recommendations, and personalized support.

RAFIQ is designed to be a **scalable startup** — pilot in Egypt, expand to the Middle East, then global — not a university project.

---

## What Is RAFIQ?

- **Two-sided marketplace** — Users book trained, verified, rated support assistants (wheelchair, mobility, sign-language, vision, elderly & multiple assistance).
- **AI matching engine** — recommends the best assistant, route, estimated cost, travel time, and accessibility considerations from a few inputs.
- **AI accessibility suite** — sign-language recognition, voice assistant, accessible map, emergency SOS, medication, and an AI chat that works even offline.
- **One product, two audiences** — independence for users, income + skills platform for assistants.

---

## Features

| | Feature | What it does |
|---|---|---|
| 🤝 | **Assistant Booking** | Multi-step booking flow: select needs (wheelchair, sign language, hearing, vision, elderly, multiple) → journey (from → to, date/time, hourly budget, **recurring toggle**) → AI-matched assistant list (with **"Why this assistant?" match reasons**) → review & confirm with estimated hours + cost |
| 📋 | **Booking History & Invoices** | Every confirmed booking is saved in Room — view history, per-booking **invoice** (reference, trip, cost breakdown, total), **rate your assistant 1–5 stars**, delete or rebook, live total-spent summary |
| 🧠 | **AI Matching System** | Scores assistants by skill match to your needs, rating, distance, and budget; relaxes the budget limit gracefully; estimates hours from distance (15 km/hr, min 1 hr); explains every recommendation |
| 📈 | **Fall Detection (real SOS)** | Foreground `FallSensorService` watches the accelerometer (impact spike + stillness classifier) — on a fall you get a 10-second **"It's OK — cancel SOS"** notification, then the same SMS + Firebase alert the SOS button sends |
| 📍 | **Live tracking (Google Maps)** | Real **Google Maps SDK** map that follows a live Firebase `locations/<user>/latest` ping every ~4s; foreground `LocationShareService` keeps sharing while backgrounded — guardian-ready |
| 💳 | **Google Pay (sandbox)** | Wired Google Wallet `PaymentsClient` in **TEST** environment with a full pay-flow screen + token result — real device only (no emulator support) |
| 🔔 | **Guardian push alerts** | `RafiqFirebaseMessagingService` plays a full-screen siren alert when a guardian push (FCM) with `emergency: "true"` arrives while **Guardian Mode** is on |
| 👤 | **Accessibility Profiles** | Disability type & needs drive recommendations; preferences are reflected across booking and AI chat |
| 🎙️ | **Voice Commands** | Speech-to-text with avatar; replies read aloud via TTS and saved to chat history |
| ✋ | **Sign Language** | CameraX + MediaPipe: **10 signs** (Fist, Hello, A, Yes, No, Peace, I Love You, OK, Rock, L) with live TTS, fully on-device |
| 🗺️ | **Navigation Assistance** | Real map (Carto Voyager basemap over OSM data) with wheelchair/sign/braille markers, auto-seeded demo places, and **Open in Google Maps** deep links |
| 🆘 | **Emergency Assistance** | 10s countdown → alert contact; always-available fallbacks: **Share SOS alert**, **Open location in Google Maps**, **Call emergency number** |
| 👨‍👩‍👧 | **Caregiver Communication** | Emergency contacts, guardian mode, live location sharing |
| 🤖 | **Personalized Accessibility Experience** | AI chat with memory, offline-aware fallback, AR/FR localization, dark mode, font scaling, TTS speed |
| 💊 | **Medication reminders** | Track and get reminded to take medication |
| 🏥 | **Hospital finder** | Find nearby accessible care |
| 🏆 | **Companion Score** | Gamified points, levels, leaderboard |
| ✅ | **Automated tests** | AI reply engine + gesture-classifier + booking-estimate unit tests |

### How to use (quick legend)

| Feature | Steps |
|---|---|
| 🤝 **Book an assistant** | Home → **Book a Human Assistant** (primary action) → pick needs + from/to + date/time + budget (+ **recurring**) → **Find Assistants** → Select (see *Why?* reasons) → **Confirm Booking** → rate 1–5 stars |
| 📋 **Booking history** | Home → **My Bookings** → tap **Invoice** on any booking, or rate/delete/rebook from the list |
| 🆘 SOS | **SOS** → **SIMULATE ACCIDENTAL FALL** → countdown → cancel, or get Share/Call/Map fallback buttons |
| 📈 Fall Detection | Home → **Fall Detection** → toggle **ON** (service starts) → drop the phone or shake hard → 10s "cancel SOS" notification → SOS text + Firebase alert |
| 📍 Live Tracking | Home → **Live Tracking** → **Start sharing my location** → the Google Maps marker follows your live position (keep screen open, then watch pings update every ~4s) |
| 🤖 Chat | **Chat** → type a message → AI replies (key configured) or the built-in accessibility fallback answers |
| 🗺️ Map | **Map & Places** → see demo markers → **Open in Google Maps** to navigate |
| ✋ Sign language | **Sign Language** → allow camera → show a sign (open palm = Hello) → TTS speaks it |
| 🎙️ Voice | **Voice Assistant** → talk → RAFIQ answers aloud |

---

## Business Model

### Revenue streams (10)

| # | Stream | How money flows |
|---|---|---|
| 1 | **Assistant Booking Commission** | 15–20% take rate per completed booking (price paid by user minus assistant payout) |
| 2 | **Premium User Subscription** | Unlimited bookings, priority matching, offline maps, advanced profiles (EGP 99/mo tiered) |
| 3 | **Premium Assistant Subscription** | Assistants pay a small monthly fee for more visibility, verified badge, scheduling tools |
| 4 | **NGO Partnerships** | Flat SaaS/white-label fee + per-booking discounts for partner organizations |
| 5 | **Hospital Partnerships** | B2B contract: discharge-to-home assistant bookings billed per covered patient |
| 6 | **Rehabilitation Center Partnerships** | Centers book recurring assistants through a dash-board; RAFIQ takes a platform fee |
| 7 | **Government Accessibility Programs** | Public-sector accessibility programs subsidize bookings (pilot-ready voucher model) |
| 8 | **Corporate Accessibility Services** | Accessibility audits + emergency assistance for corporate campuses (per-employee/year) |
| 9 | **AI Accessibility Services** | API/saas: route accessibility scores, sign-language SDK, AI accessibility reports |
| 10 | **Future Marketplace** | Equipment rental (wheelchairs, walkers, smart glasses) + assistive-device marketplace |

### Pricing / How money flows

- Users pay per booking or via subscription; assistants set per-hour rates within platform bands.
- Clear price transparency upfront: **estimated hours + estimated total before confirming** (currently estimated from distance; later from live traffic + route accessibility).
- Commission is collected at booking settlement; refunds/cancellations policy builds trust.

### Scalability

- Asset-light (no vehicles, no owned assets) — supply comes from trained assistants onboarded via verified profiles.
- Data flywheel: more bookings → better matching → better user outcomes → more users & assistants.
- Geographic expansion is config-driven: Cairo demo data generalizes to any city via repository + matching rules.

### Risks

- **Supply quality & trust** → verification, ratings, background checks, insurance partnerships.
- **Two-sided chicken-and-egg** → seed supply in one city (new Cairo) + direct NGO/hospital referrals for demand.
- **Regulatory** (Egypt disability law, labor classification of assistants) → engage MoSS / disability councils early.
- **Fraud / no-shows** → prepayment hold with auto-release after service completion.

### Advantages

- Purpose-built for PWD (not a repurposed ride-hailing/caregiving app).
- Offline-first reliability (SOS, sign language, AI replies, maps work with zero signal).
- AI matching reduces search cost vs. generic marketplaces.

---

## AI Matching System

```
Inputs
  Disability type  →  Severity  →  Location  →  Destination  →  Budget  →  Required skills
                        │
                        ▼
Matching Engine
  skill match to needs  +  distance/ETA  +  availability  +  rating  +  budget fit
                        │
                        ▼
Outputs
  Best assistant(s)      (sorted by match score, rating, distance)
  Best route / travel time
  Estimated cost         (hourly rate × estimated hours)
  Accessibility considerations (wheelchair ramps, sign availability, etc.)
```

In the app today: users pick needs, journey, date/time and budget → the backend matching engine (`POST /api/assistants/match`, `backend/src/services/marketplace.js`) scores and sorts approved, available assistants by matched needs → rating → real distance, relaxes the budget filter if needed, and the server computes hours + total when the booking is created (`POST /api/bookings`). The app maps the results in `AssistantRepositoryImpl` / `AssistantBookingViewModel` and falls back to the bundled demo pool when offline. Route/travel-time inputs are the next evolution step (see Roadmap).

---

## Competitive Advantage

**RAFIQ is an "AI-powered Accessibility Marketplace" — not just a booking app.**

| vs. | What they do | RAFIQ edge |
|---|---|---|
| **Uber** | Moves people, no assistive care | Trained assistive skills, needs-matched assistants, accessibility considerations |
| **Care.com / caregiving** | Elderly care listing board | Purpose-built for PWD journeys; AI matching; on-demand; offline-first |
| **Traditional caregiving** | Private, informal, unvetted | Verified profiles, ratings, transparent pricing, digital booking |
| **Accessibility NGOs** | Advocacy & education | Commercial marketplace that delivers trained human help on demand |

---

## Investor Pitch Summary

- **Problem:** 1 in 6 people worldwide live with a disability; getting around needs specially trained human help, yet access to it is fragmented, informal, and expensive.
- **Market:** ~1.3B people with disabilities globally; Egypt alone has an estimated 20M+; aging populations and accessibility mandates grow the market yearly.
- **Solution:** An AI-powered accessibility marketplace — book trained assistants on demand with AI matching, wrapped in an offline-first accessibility suite.
- **Business model:** 10 revenue streams led by booking commission + premium subscriptions + B2B partnerships.
- **Advantage:** Purpose-built, trust-first, offline-first, AI-matched — vs Uber, Care.com, caregiving services, and NGOs.
- **Future growth:** Cairo pilot → MENA → global; assistant supply, marketplace, AI services.
- **Impact:** Independence, safety, and jobs for thousands of assistants.
- **Revenue:** Commission + subscriptions (users & assistants) + NGO/Hospital/Government/Corporate contracts + AI services.

---

## Future Roadmap (ranked)

| Priority | Feature | Impact | Difficulty | Revenue potential |
|---|---|---|---|---|
| 1 | **Real-time assistant tracking (live map)** | High | Medium | High (premium tier) |
| 2 | **Accessibility Score for locations** | High | Medium | High (AI services + B2B audits) |
| 3 | **Live traffic-aware ETA & cost** | High | Low–Med | Medium (booking conversion) |
| 4 | **AI Accessibility Assistant (advanced)** | High | Medium | Medium (subscription) |
| 5 | **Accessibility community** | Medium | Medium | Low (retention) |
| 6 | **Accessibility Marketplace (rentals/devices)** | Medium | High | High (marketplace fees) |
| 7 | **Smart accessibility recommendations** | Medium | Medium | Medium (personalization) |
| 8 | **Emergency support in-app (guardian dashboard)** | High | Medium | Medium (B2B) |

### Where these appear in the product

- **Home Screen:** Assistant Booking is the primary hero action; quick actions + AI assistant + tools below the hero in a compact, professional layout.
- **Assistant Booking:** Registration, needs selection, journey, budget, matched results, confirm (built).
- **Profile (future):** Accessibility profile, subscription tier, booking history.
- **Settings (future):** Premium user plan, language, notifications, payment methods.
- **Admin Dashboard (API done, UI future):** admin endpoints now cover assistant onboarding/verification/suspension, bookings listing and platform stats (`/api/admin/*`); a web dashboard UI, commission ledger payouts, location accessibility audits and partner contracts come later.

---

## Repo Layout

```
rafiq/
├── app/          Android app (Kotlin, Jetpack Compose, Hilt, Room)
│   ├── src/main/java/com/rafiq/app/
│   │   ├── domain/model/            domain models (Assistant, DisabilityNeed, BookingRequest, Booking, BookingRecord, MatchExplanation)
│   │   ├── domain/repository/       repository interfaces (AssistantRepository, BookingRepository, PlaceRepository)
│   │   ├── data/remote/             Retrofit APIs + DTOs (auth, users, chat, scoreboard, marketplace: matching + bookings)
│   │   ├── data/repository/         implementations; calls the backend marketplace API, falls back to the offline demo pool
│   │   ├── data/local/              Room: entities + DAOs (contacts, medications, places, chat, booking records)
│   │   └── data/hardware/           TTS, UserLocationProvider (last-known location for real distances)
│       ├── presentation/assistant/  AssistantBookingViewModel + AssistantBookingScreen (form → results → confirm → rate)
│       ├── presentation/bookinghistory/  Booking history + invoice screens with ratings
│       ├── presentation/home/       Home screen with compact hero + primary booking action
│       ├── presentation/signlanguage/  CameraX 🔗 MediaPipe gestures + landmark classifier (OK/Rock/L)
│       ├── util/                    pure-Kotlin classifiers for fall detection, etc.
│       └── ui/components/           reusable packaging (BookingComponents, RafiqComponents)
├── backend/      REST + WebSocket API (Express, PostgreSQL, JWT), marketplace routes, tests, Dockerfile
├── scripts/      release helper scripts (upload keystore generator)
├── .github/      CI workflow (backend tests + Android unit tests / debug build)
└── gradle/       Gradle wrapper config
```

---

## Prerequisites

- **Android:** Android Studio (or JDK 17+), Android SDK 36
- **Backend:** Node.js 18+, PostgreSQL 14+

## Backend Setup

```bash
cd backend
npm install

# Create the database (adjust for your Postgres install)
createdb rafiq_db
psql -c "CREATE USER rafiq_user WITH PASSWORD 'rafiq_password';"
psql -c "GRANT ALL PRIVILEGES ON DATABASE rafiq_db TO rafiq_user;"

# Configure environment
cp .env.example .env    # edit DATABASE_URL / JWT_SECRET / PORT

# Migrate + seed demo data
npm run migrate
npm run seed

# Start the server (default: http://localhost:3000)
npm run dev
```

The backend runs the REST API on `/api` and a WebSocket server on `/ws`. See `backend/README.md` for the full endpoint list.

## Android App Setup

1. Open the project root in Android Studio.
2. Create `local.properties` with `sdk.dir` if needed.
3. **Backend URL (per build type, set in `gradle-secrets.properties`, never committed):**
   - Debug builds default to `http://10.0.2.2:3000/api/` (Android emulator → host machine). On a physical phone, add `RAFIQ_DEBUG_API_BASE_URL=http://<your-computer-lan-ip>:3000/api/` to `gradle-secrets.properties`.
   - Release builds default to `https://api.rafiq.app/api/` — override with `RAFIQ_RELEASE_API_BASE_URL=https://your-domain/api/` before shipping. **Cleartext HTTP is only allowed in debug builds** (`app/src/debug/AndroidManifest.xml`); release builds are HTTPS-only.
   - Values are exposed as `BuildConfig.API_BASE_URL` / `BuildConfig.WS_URL` (see `ApiConstants.kt`).
4. **AI keys (optional but recommended):** create a local `gradle-secrets.properties` at the repo root with an **OpenAI-compatible** key for real AI replies:
   - `OPENAI_API_KEY=sk-or-...` (OpenRouter) or `sk-...` (OpenAI / other providers).
   - **Google Gemini:** set `GEMINI_API_KEY=AIza...` (Gemini keys start with `AIza`). When present, RAFIQ uses Google's Gemini endpoint (`GEMINI_BASE_URL`, default `https://generativelanguage.googleapis.com/v1beta/openai/chat/completions`) with model `GEMINI_MODEL` (default `gemini-2.5-flash`) — path to the +5 Google Integration bonus. Gemini keys work without any OpenAI key.
   - `OPENAI_BASE_URL=https://openrouter.ai/api/v1/chat/completions` (defaults to OpenAI); point this at any OpenAI-compatible provider (OpenRouter, Groq, Azure, local server, etc.).
   - `OPENAI_MODEL=liquid/lfm-2.5-2.6b:free` (default `gpt-3.5-turbo`).
   This file is git-ignored; without a valid key the app uses the intelligent built-in accessibility fallback. API timeouts are short (8s) so chat stays responsive even when the demo backend isn't running.
5. Build & run: `./gradlew :app:assembleDebug` or press **Run** in Android Studio. **Reinstall the app** to pick up the latest map/tile changes.

### Demo Accounts (after `npm run migrate && npm run seed`)

| Role | Email | Password |
|---|---|---|
| Customer | `demo@rafiq.app` | `demo1234` |
| Assistant (×8, approved) | `assistant1@rafiq.app` … `assistant8@rafiq.app` | `rafiq1234` |
| Admin | `admin@rafiq.app` | `admin1234` (override with `ADMIN_EMAIL` / `ADMIN_PASSWORD` before seeding) |

The Android app signs in with the customer account; assistant and admin accounts are used against the API (see `backend/README.md`).

## Release Build & Play Store Prep

The project is now release-configured:

- **Application ID:** `com.rafiq.app` (was `com.example.rafiq`, which Google Play rejects). Change it now if you own a domain — it is permanent after the first upload.
- **SDK levels:** `compileSdk` / `targetSdk` 36, `minSdk` 24.
- **Signing:** `app/build.gradle.kts` reads `keystore.properties` (git-ignored) when present and signs the release build with it. Generate the upload key once:

  ```powershell
  powershell -ExecutionPolicy Bypass -File scripts/create-upload-keystore.ps1
  ```

  Back up the generated keystore **and** `keystore.properties` — they are not in git and are required to update the app.
- **Release build:** `./gradlew :app:bundleRelease` → `app/build/outputs/bundle/release/app-release.aab` (R8 minify + resource shrinking enabled, rules in `app/proguard-rules.pro`). Without `keystore.properties` the bundle is produced unsigned.
- **Secrets:** there is **no hard-coded API key fallback** any more. Set `MAPS_API_KEY`, `GEMINI_API_KEY`, etc. in `gradle-secrets.properties`; anything compiled into the APK can be extracted, so restrict the Maps key to your package name + signing SHA-1 in Google Cloud Console, and plan to proxy AI calls through the backend before launch.

> ⚠️ **Key rotation:** an earlier commit pushed a fallback Google Maps key in `app/build.gradle.kts`. Treat that key as compromised — delete/rotate it in Google Cloud Console and restrict the replacement. The AI keys (Gemini/OpenAI) are compiled into the APK as `BuildConfig` fields, so treat them as extractable: use restricted/throwaway keys for now and move AI calls behind the backend before launch.

### Store launch checklist (Google Play first, App Store later)

**Already done in this repo:** non-example application ID (`com.rafiq.app`), targetSdk 36, release signing hook, R8 minify + resource shrinking + ProGuard rules, HTTPS-only release networking, env-based API URLs, no hard-coded secrets, backend marketplace lifecycle + admin review + pricing, Dockerfile, CI.

**Still required before you can publish:**

1. **Host the backend** (Render/Railway/Fly.io/VPS + managed Postgres) behind HTTPS, e.g. `https://api.yourdomain.com`. Set `DATABASE_URL`, a strong `JWT_SECRET`, `CORS_ORIGIN`, and `ADMIN_EMAIL`/`ADMIN_PASSWORD`; the Docker image runs migrations on boot. Point `RAFIQ_RELEASE_API_BASE_URL` at it.
2. **Rotate keys** (Maps, Gemini, OpenAI — see warning above) and restrict the Maps key by package name + release signing SHA-1.
3. **Create the upload keystore** with `scripts/create-upload-keystore.ps1`, back it up, then build `./gradlew :app:bundleRelease`.
4. **Google Play Console ($25 one-time):** create the app, enroll in Play App Signing, upload the AAB to Internal testing first. Complete **App content**: privacy policy URL, Data safety form (location, contacts/SMS for SOS, account data), content rating, target audience, and **account deletion** (in-app or web URL — required once accounts exist). New personal developer accounts must run a **closed test with 12 testers for 14 days** before production. Store listing needs a 512×512 icon, 1024×500 feature graphic and phone screenshots (current repo only ships `mipmap-mdpi` icons — export proper assets in `mipmap-*` densities).
5. **Sensitive permissions to declare in Play Console:** the manifest requests `SEND_SMS`, `CALL_PHONE`, `ACCESS_FINE_LOCATION`, `USE_EXACT_ALARM`, `USE_FULL_SCREEN_INTENT`, `FOREGROUND_SERVICE_SPECIAL_USE` and `FOREGROUND_SERVICE_LOCATION` (SOS text/call, medication reminders, fall detection, live location sharing). Play requires justification/declarations for these; verify every runtime permission request has a clear in-app rationale and a graceful denial path before submitting.
6. **Privacy & safety for a disability app:** collect explicit consent for location and SMS/call permissions, explain SOS/fall detection is best-effort and not a medical or emergency service, and have the privacy policy + terms of service reviewed for Egypt/EU data rules if you launch there.
7. **Before real money moves:** replace Google Pay TEST with a live gateway (Paymob/Stripe) on the backend, add refund/cancellation policy, and add rate limiting/auth hardening review.
8. **Firebase (optional for launch):** add `app/google-services.json` for FCM guardian alerts and live tracking (package `com.rafiq.app`).
9. **iOS:** there is no iOS codebase yet. The backend API is already platform-agnostic; building for the App Store means a separate Swift/SwiftUI (or Kotlin Multiplatform/Flutter) client, Apple Developer Program ($99/yr), TestFlight, privacy nutrition labels, and App Review — plan it as its own project after the Android launch.

## Screens & Scripts

| Command | Purpose |
|---|---|
| `npm run dev` | Start backend (nodemon) |
| `npm start` | Start backend (production) |
| `npm run migrate` | Apply all pending DB migrations (tracked in `schema_migrations`) |
| `npm run seed` | Insert demo customer, admin, 8 assistants + sample data |
| `npm test` | Backend unit tests (`node --test`) |
| `./gradlew :app:assembleDebug` | Build debug APK |
| `./gradlew :app:bundleRelease` | Build release AAB (signed when `keystore.properties` exists) |
| `./gradlew :app:testDebugUnitTest` | Run unit tests |
| `./gradlew :app:connectedDebugAndroidTest` | Run instrumentation tests (device required) |

**Pitch / video generation:** the `.pptx` in `docs/` was generated with `python-pptx` from the same build script used for the original deck; the `docs/AI_VIDEO_PROMPT.md` prompt produces the pitch video from the deck content.

## UI Design Language

- **Color palette:** Deep Navy (`#0B1626` background), Vivid Blue (`#0155F3`), Cyan (`#03DCE1`), Teal accents — aligned with the RAFIQ logo
- **Design language:** Clean, modern, accessibility-first — inspired by Samsung Health and ChatGPT
- **Typography:** Dynamic font scaling (small/normal/large/xlarge) with multiple font families
- **Dark mode:** Deep navy backgrounds with Cyan/Teal accents

## Tech Stack

- **App:** Kotlin, Jetpack Compose (Material 3), Hilt, Room, Retrofit/OkHttp, DataStore, Firebase (Realtime DB + Messaging), Google Play Services Location + **Google Maps SDK** + **Google Pay Wallet**, **Google Gemini API** (default `gemini-2.5-flash`, OpenAI-compatible) or any OpenAI-compatible endpoint, **MediaPipe Tasks Vision**, CameraX, osmdroid (Carto Voyager tiles as offline fallback)
- **Backend:** Node.js, Express, PostgreSQL, JWT (bcryptjs + jsonwebtoken), ws, Helmet, CORS, rate limiting

> **Google Integration story (IMPACT X +5 bonus):** MediaPipe (on-device sign-language, already shipped), Gemini API (AI assistant replies), Firebase (messaging/analytics), and Google Maps deep links make Google the engine of the product — not a logo.

## Testing & Build Status

All checks pass on every build:

- ✅ **Unit tests** (`app/src/test`): **46/46 pass** — `AccessibilityFallbackReplyTest.kt` (10/10: SOS, hospitals, medications, sign language, vision, identity, greetings, unknown input) + `LandmarkGestureClassifierTest.kt` (8/8: OK/Rock/L hand-landmark classification) + `AssistantRepositoryImplTest.kt` (8/8: matching engine, hour estimates, match explanations, remote `/assistants/match` mapping, offline fallback to the demo pool) + `BookingRepositoryImplTest.kt` (5/5: server-priced booking creation, server error messages, network failure handling, offline demo assistant path, rating sync) + `BookingRecordMapperTest.kt` (4/4: booking-history persistence mapping, rating clamping) + `FallDetectionClassifierTest.kt` (11/11: impact/stagnation fall algorithm on the JVM).
- ✅ **Lint** (`:app:lintDebug`) — the camera permission is paired with a required-`false` `<uses-feature>` so the app installs & runs on devices without a camera.
- ✅ **Build** (`:app:assembleDebug`) — produces `app-debug.apk`.
- ✅ **Release build** (`:app:bundleRelease`) — R8 minify + resource shrinking + `proguard-rules.pro` produce `app-release.aab` (unsigned until you add `keystore.properties`).
- **Instrumented tests** (`app/src/androidTest`, device required) — `RafiqDatabaseDaoTest.kt` exercises Contact, Medication, Place, and ChatMessage Room DAOs against an in-memory database. Run with `./gradlew :app:connectedDebugAndroidTest`. On a Xiaomi/HyperOS device enable **Developer options → Install via USB**, otherwise installs are blocked with `INSTALL_FAILED_USER_RESTRICTED`.
- ✅ **Backend** — unit tests (`npm test`: 10/10 marketplace logic) pass; migrations (`001_initial`, `002_marketplace`) and seed apply cleanly to PostgreSQL; a live API smoke run against the seeded database passed 33 checks covering health, matching, booking pricing/commission, the full `requested → accepted → in_progress → completed` lifecycle, rating/reviews, assistant onboarding, admin approval/rejection, availability pausing, self-booking rejection, and admin stats.

> **Runtime note:** SOS, sign-language recognition, the accessible map, and the intelligent AI reply engine all work **offline / without Firebase**. If Firebase isn't configured with your own `google-services.json`, the app degrades gracefully — SMS + Share/Call + Google-Maps SOS fallbacks still fire and the UI never crashes. The map loads **Carto Voyager (OSM data)** tiles with a real identifying User-Agent instead of `tile.openstreetmap.org`, which 403s demos under its tile usage policy.

### Google-services (FCM / Firebase cloud) activation

FCM push + Firebase location sync are **wired but dormant** until you drop a Firebase config in:

1. Firebase console → add Android app (package `com.rafiq.app`) → download `google-services.json` into `app/`.
2. The **google-services Gradle plugin is applied automatically the moment `app/google-services.json` exists** (build stays green without it), so just rebuild — token registration, push-to-alert (Guardian Mode ON), and the live-tracking cloud path light up.
3. The **Google Maps key** is read from `gradle-secrets.properties` (`MAPS_API_KEY=AIza...`) and injected through the manifest placeholder `${MAPS_API_KEY}` — the Live Tracking screen renders Google Maps immediately. There is no hard-coded fallback; restrict the key to package `com.rafiq.app` + your signing certificate SHA-1 in Google Cloud Console.

> **Google Pay** runs in `ENVIRONMENT_TEST` sandbox — test it on a real Android phone with Play services (the sheet never opens on an emulator). Prepare a Stripe test merchant + publishable key and swap them into `PaymentViewModel.kt` to receive a real payment token.

## Assistant Booking — Implementation Notes

- **Domain:** `DisabilityNeed` (6 needs), `Assistant`, `BookingRequest` (+ `isRecurring`), `Booking`, `BookingRecord`, `MatchExplanation` in `domain/model`.
- **Matching (server-side):** `POST /api/assistants/match` on the backend is the source of truth (`backend/src/services/marketplace.js`): scores approved+available assistants by matched needs → rating → distance, relaxes the budget filter gracefully, and computes real distances from the customer's coordinates. The app sends the last known location (if permitted) and maps the response in `AssistantRepositoryImpl`. If the server is unreachable, the bundled 8-assistant demo pool keeps the app usable offline.
- **Estimates (server-priced):** hours = distance/15 km (min 1), rounded to half-hours; cost = hours × hourly rate — computed by the server when the booking is created (`POST /api/bookings`), stored with commission (15%) and assistant payout, and shown before confirmation, on the confirmation screen, and on the invoice.
- **Booking lifecycle (server):** `requested → accepted → in_progress → completed` (or `declined` / `cancelled` before the service starts); reviews are accepted only on completed bookings and update the assistant's rating. Admin approval gates who can be booked. Assistants from the offline demo pool (non-UUID ids) are saved on-device only; real bookings are created on the server first and cached in Room.
- **History & ratings:** confirmed bookings persist via Room (`BookingRecordEntity` / `BookingRecordDao`, DB v3) in `booking_records`; `BookingHistoryScreen` lists them newest-first with live total spent, inline 1–5 star rating, delete, and a full invoice screen.
- **Fall detection:** `FallDetectionClassifier` (pure Kotlin) flags falls as impact spike ≥ 2.8 g followed by samples near 1 g. **Wired end-to-end** via `FallSensorService` (foreground, accelerometer, rolling window) → 10s cancel window notification → shared `SosAlertSender` (SMS + Firebase). Both the manual SOS button and the sensor use the same alert path.
- **Sample data:** the seed script creates 8 approved Cairo assistants with coordinates (wheelchair, sign-language, vision, elderly, hearing, all-round); real assistants onboard via `POST /api/assistants/apply` and are approved by an admin. See `backend/README.md` for the full marketplace API.

## Sign Language Recognition

On-device inference via **MediaPipe Gesture Recognizer** with **CameraX** for live camera processing.

### How It Works

1. CameraX captures frames from the front-facing camera
2. Frames are converted from YUV to Bitmap and passed to MediaPipe's Gesture Recognizer
3. MediaPipe detects hand landmarks and classifies the gesture
4. Recognized gestures are mapped to display labels (e.g., "Open_Palm" → "Hello")
5. The recognized text accumulates and is spoken aloud via TTS

### Supported Gestures (10 signs)

| Emoji | Gesture | Label | Description |
|-------|---------|-------|-------------|
| 🖐️ | Open_Palm | Hello | Open hand facing camera |
| ✊ | Closed_Fist | Fist | Closed fist |
| ☝️ | Pointing_Up | A | Index finger pointing up |
| 👍 | Thumb_Up | Yes | Thumbs up |
| 👎 | Thumb_Down | No | Thumbs down |
| ✌️ | Victory | Peace | Two fingers up (V sign) |
| 🤟 | ILoveYou | I Love You | Pinky + index + thumb extended |
| 👌 | *custom* | OK | Thumb + index pinched, other fingers up |
| 🤘 | *custom* | Rock | Index + pinky up (metal horns), others folded |
| 👆 | *custom* | L | Index + thumb extended (ASL L), others folded |

The 7 model gestures come from the bundled MediaPipe model. **OK, Rock and L** are recognized by a lightweight **hand-landmark classifier** (`LandmarkGestureClassifier.kt`, 21 MediaPipe landmarks, pure-Kotlin + unit-tested) that runs on every frame and takes priority over the frozen model categories.

### Model Details

- **Framework:** MediaPipe Tasks Vision (`com.google.mediapipe:tasks-vision:0.10.21`)
- **Model:** `gesture_recognizer.task` bundled in `app/src/main/assets/` (download from `https://storage.googleapis.com/mediapipe-models/gesture_recognizer/gesture_recognizer/float16/1/gesture_recognizer.task`).
- **Fallback:** If the model file is missing, the app shows camera preview with a warning banner instead of crashing
- **Inference mode:** Live stream (async, non-blocking) · **Max hands:** 1 · **Confidence threshold:** 0.7