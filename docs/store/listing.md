# Google Play Store listing

Use these assets and copy in Google Play Console. Replace placeholders marked
`<...>` before publishing.

## App identity
- **App name:** RAFIQ — Accessibility Assistant
- **Package name:** `com.rafiq.app`
- **Default language:** English (United States)
- **Category:** Tools (or Accessibility)
- **Contact email:** `<your support email>`
- **Privacy policy URL:** `https://seifmomo.github.io/Rafiq/privacy-policy.html`
  (after enabling GitHub Pages on `docs/` — see `docs/store/README.md`)

## Graphics
- **App icon (512×512):** `docs/store/graphics/play-icon-512.png`
- **Feature graphic (1024×500):** `docs/store/graphics/feature-graphic-1024x500.png`
- **Phone screenshots (min 2, max 8):** capture on a device/emulator. Suggested
  set: Welcome/Home, AI Chat, Book an Assistant, Map & Places, SOS/Emergency,
  Companion Score. Minimum 320 px, recommended 1080×1920 or higher, 16:9 or 9:16.
  Use JPEG or 24-bit PNG without alpha.

## Short description (max 80 characters)
> AI assistant, human helpers, accessible maps and SOS in one app.

## Full description (max 4000 characters)
RAFIQ is an accessibility companion that helps you get things done, get around,
and get help when it matters.

**AI Assistant**
Chat by text or voice with a friendly assistant that explains everyday things
simply. Ask questions, get step-by-step guidance, or talk things through. Voice
commands and read-aloud replies are built in.

**Book Human Assistants**
Need a real person? Tell RAFIQ what you need, where you are going, when, and
your budget. RAFIQ finds matching assistants by language, skills, distance, and
price, and shows the estimated hours, platform fee, and payout up front. Track
your bookings, view invoices, and leave ratings after each visit.

**Accessible Map & Nearby Hospitals**
Browse an accessible map with high-contrast controls, save places you visit, and
find nearby hospitals using live OpenStreetMap data, including address, phone
number, and wheelchair-accessibility tags when available.

**Emergency & Safety**
- SOS with a 10-second cancel countdown sends an SMS with your location link to
  your saved emergency contact.
- Optional fall detection monitors the accelerometer on-device and starts the
  same SOS flow if a fall is detected, with a cancel window.
- Live tracking shows your position on the map while you share it; data stays on
  your device.

**Sign Language Learning**
Practise basic signs with your camera using on-device gesture recognition. No
camera images are uploaded.

**Companion Score & Everyday Tools**
Earn companion points for using the app, compare on the leaderboard, schedule
medication reminders, save emergency contacts, and adjust text size, theme,
haptics, and language.

**Accessible by design**
Screen-reader labels, large touch targets, high-contrast colours, haptic feedback,
voice input, and text-to-speech are built in.

RAFIQ is not a medical device and does not replace emergency services. Always
call your local emergency number in an emergency.

## Data safety form answers (summary)
See `docs/store/data-safety.md` for the full mapping. Key points:
- Collects: name, email, password (hashed), user content (chat prompts,
  bookings, ratings), app activity (score events), approximate location
  (optional, for map/hospital lookup).
- Encrypted in transit: yes (release builds use HTTPS).
- Users can delete account and data in-app: yes (Settings → Delete Account).
- Data not shared with third parties for advertising; shared with AI provider
  and hosting as a service provider.
- No ads, no analytics SDKs, no location sharing with other users (SMS is sent
  from the user's own phone).

## Content rating questionnaire
- Violence, sexual content, profanity, gambling, drugs, alcohol, tobacco: none.
- User-generated content: assistant profiles, reviews, and chat; not publicly
  displayed beyond the marketplace.
- Expected rating: Everyone / PEGI 3.

## Ads declaration
No ads.

## Sensitive permissions declaration
See `docs/store/permission-justifications.md`.
