# RAFIQ Privacy Policy

**Last updated: January 1, 2027**

RAFIQ ("we", "our", "the app") is an accessibility assistant and human-support
marketplace for Android, published by the RAFIQ developer. This policy explains
what data the app handles, why, and the choices you have.

## Data we collect

### Account data
When you create an account we collect your **name**, **email address**, and a
hashed version of your **password**. Passwords are hashed with bcrypt on the
server and are never stored in plain text. You may optionally add a disability
category to your profile to personalise replies; it is visible only to you.

### Content you create
- **Chat messages** you send to the RAFIQ AI assistant, and the replies, are
  stored on our backend so your conversation history stays in sync. To generate
  a reply, your prompt and a short recent conversation history are sent to a
  third-party AI provider (OpenAI or Google Gemini). You can clear your history
  in the app, which deletes the stored messages, and deleting your account
  removes all of them.
- **Bookings** you make with a human assistant (your stated needs, pickup and
  destination, date/time, budget, and booking status/history) are stored on our
  backend so you and the assistant can manage the booking.
- **Assistant profiles** (bio, languages, specialties, hourly rate, city) are
  stored if you register as an assistant.
- **Ratings and reviews** you submit for a completed booking are stored with the
  booking.
- **Companion score** activity (which in-app actions earned points and when) is
  stored on our backend to calculate your score and the leaderboard.

### Safety and emergency data
- **Emergency contact name and phone number** and your **medical/medication
  details** are stored only on your device. When you trigger an SOS or the fall
  detector fires, RAFIQ sends an **SMS from your phone** to your saved emergency
  contact(s) using your mobile carrier. The message contains your name and, if
  location permission is granted, a Google Maps link with your last known
  location. We do not receive a copy of this SMS.
- **Fall detection** runs entirely on your device using the accelerometer. No
  sensor data is uploaded.
- **Live location sharing** is local to your device: the app shows your position
  to you while sharing is active. It does not upload your location to our servers.

### Location
- **Map and nearby hospitals:** when you open the map, the app downloads map
  tiles from CARTO/OpenStreetMap using your IP address. When you search for
  nearby hospitals, your approximate coordinates are sent to the public
  OpenStreetMap Overpass API to find nearby facilities. Neither request includes
  your account identity.
- **Places you save** (name, address, coordinates, notes) are stored on your
  device and, if you choose, used to compute distances.

### Device data
We do not collect advertising identifiers, contacts, call logs, installed-app
lists, or precise background location. The app does not contain advertising or
third-party analytics SDKs.

## How we use data
- To provide and secure your account and sign you in.
- To generate AI assistant replies, manage bookings, ratings, and the companion
  score.
- To send emergency SMS messages that you initiate.
- To operate, troubleshoot, and prevent abuse of the service (rate limiting,
  authentication, server logs that may include IP addresses and request times).

We do **not** sell your personal data and do **not** use it for advertising.

## Sharing with third parties
- **AI provider** (OpenAI or Google Gemini): receives your chat prompt and a
  short recent conversation history to generate a reply, on our behalf.
- **Hosting and database providers**: store account, booking, and score data on
  our behalf.
- **CARTO / OpenStreetMap / Overpass**: receive map/place requests as described
  above.
- **Your mobile carrier**: delivers SOS SMS messages.
- **Legal reasons**: we may disclose data if required by law or to protect the
  safety and rights of users.

## Data retention and deletion
Account, booking, rating, and score data are kept while your account is active.
You can delete your account inside the app (**Settings → Delete Account**),
which permanently removes your account, bookings, ratings, and score data from
our servers. Data stored only on your device (saved places, medications,
emergency contacts, preferences, chat history) is removed when you clear the
app's storage or uninstall the app.

## Security
Passwords are hashed, API traffic uses HTTPS in release builds, and access
tokens are stored in private app storage. No method of transmission or storage
is completely secure, so we cannot guarantee absolute security.

## Children
RAFIQ is not directed to children under 13. We do not knowingly collect data
from children.

## Medical and emergency disclaimer
RAFIQ provides accessibility assistance and is **not** a medical device or a
replacement for emergency services. Fall detection and SOS alerts depend on
device sensors, permissions, battery, and mobile coverage and may fail. Always
call your local emergency number in an emergency.

## Changes
We may update this policy. We will update the "Last updated" date above and,
for material changes, notify you in the app.

## Contact
Questions about this policy or your data: open an issue at
https://github.com/seifmomo/Rafiq/issues or contact the developer through the
Google Play listing.
