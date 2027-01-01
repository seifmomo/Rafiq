# Google Play Data safety form — answer mapping

Answer these in Play Console → App content → Data safety based on the current
app code and backend schema (`backend/db/migrations/001_initial.sql`,
`002_marketplace.sql`).

## Data collection and security
- **Does your app collect or share any of the required user data types?** Yes.
- **Is all of the user data collected by your app encrypted in transit?** Yes
  (release builds point at an HTTPS API; AI, map, and Overpass calls use HTTPS).
- **Do you provide a way for users to request that their data is deleted?** Yes.
  In-app: Settings → Delete Account. Backend `DELETE /api/auth/account` removes
  the user and cascades bookings, ratings, score events, chats, and assistant
  profile. Also offer a contact route in the privacy policy for requests.

## Data types

| Data type | Collected | Shared | Optional | Purposes |
|---|---|---|---|---|
| Name | Yes | No | No | Account management |
| Email address | Yes | No | No | Account management, authentication |
| User IDs | Yes | No | No | Account management |
| Passwords | Yes | No | No | Authentication (stored hashed with bcrypt) |
| Phone number (emergency contact) | No (stored on device only) | No | Yes | SOS SMS sent from device |
| Location — approximate | Yes | Yes (Overpass API query for nearby hospitals; map tile IP) | Yes | App functionality |
| Location — precise | No (live tracking is local-only, not uploaded) | No | — | — |
| User content — other (chat messages, booking details, ratings, assistant profile) | Yes (chat messages stored on backend to sync history) | Yes (AI provider for chat prompts) | Yes | App functionality |
| App activity — other (companion score events) | Yes | No | No | App functionality |
| Health info (medications, disability category) | Medications stored on device only; disability category on profile | No | Yes | App functionality |
| Contacts | No | No | — | — |
| Financial info | No (no payments in app) | No | — | — |
| Photos/videos | No (camera frames processed on device for sign language; not stored/uploaded) | No | — | — |

## Notes for each shared category
- **Chat messages / user content → AI provider:** the prompt and recent history
  are processed to generate a reply. Messages are stored on the RAFIQ backend
  for history sync and removed when the user clears history or deletes the
  account. Disclose as "Collected" (backend) and "Shared" with the AI provider,
  purpose "App functionality".
- **Approximate location → OpenStreetMap Overpass / CARTO:** disclosed as shared
  for "App functionality". The app requests `ACCESS_COARSE_LOCATION` and
  `ACCESS_FINE_LOCATION` only while the app is in use for maps, nearby hospitals,
  and SOS location links.
- **SMS:** The app sends an SMS through the device's telephony stack to the
  user's saved emergency contact. Google's data safety definitions exclude
  on-device SMS sent at the user's request; the phone number stays on the device.

## Security practices
- Data encrypted in transit: Yes.
- Data deletion mechanism: Yes (in-app account deletion; local data cleared by
  clearing app storage or uninstalling).
- Independent security review: No (not required).

## Ads / analytics
- Contains ads: No.
- Uses analytics SDKs: No.
- Uses advertising ID: No.

## Families policy
Not directed to children; complete the target audience as 13+ (or 18+) as
appropriate for a marketplace with human bookings.

## Account deletion URL (if asked)
Play Console may request a web URL for account deletion. Either provide an
instructions page (send a message via https://github.com/seifmomo/Rafiq/issues
with your account email) or host a simple page; the in-app path is
Settings → Delete Account.
