# RAFIQ Backend

REST API + WebSocket server for the RAFIQ accessibility marketplace.

## Tech Stack

- **Runtime:** Node.js 18+ (Docker image uses Node 22)
- **Framework:** Express.js
- **Database:** PostgreSQL 14+
- **Auth:** JWT (bcryptjs + jsonwebtoken) — roles: `user`, `assistant`, `admin`
- **Realtime:** WebSocket (ws)
- **Security:** Helmet, CORS, rate limiting (stricter on auth, separate write limiter on bookings/admin)

## Quick Start

```bash
cd backend
npm install
cp .env.example .env          # edit DATABASE_URL / JWT_SECRET / PORT
npm run migrate               # applies every pending db/migrations/*.sql (tracked in schema_migrations)
npm run seed                  # demo customer + admin + 8 approved Cairo assistants
npm run dev                   # or: npm start
npm test                      # unit tests (node --test, no database required)
```

### Demo accounts (created by `npm run seed`)

| Role | Email | Password |
|---|---|---|
| Customer | `demo@rafiq.app` | `demo1234` |
| Assistant | `assistant1@rafiq.app` … `assistant8@rafiq.app` | `rafiq1234` |
| Admin | `admin@rafiq.app` | `admin1234` — set `ADMIN_EMAIL` / `ADMIN_PASSWORD` before seeding anywhere real |

### Deploying

`Dockerfile` runs migrations and starts the server:

```bash
docker build -t rafiq-backend .
docker run -p 3000:3000 -e DATABASE_URL=postgresql://... -e JWT_SECRET=... rafiq-backend
```

Works on any container host (Render, Railway, Fly.io, a VPS). Put it behind HTTPS (the Android release build only talks HTTPS) and set `CORS_ORIGIN` to your dashboard origin instead of `*` in production.

## Marketplace flow

1. A user applies to become an assistant: `POST /api/assistants/apply` → profile starts as `pending`.
2. An admin reviews it: `GET /api/admin/assistants?status=pending`, then `POST /api/admin/assistants/:id/verify` (→ `approved`, `verified=true`) or `/reject`.
3. Customers search: `POST /api/assistants/match` (needs + budget + optional lat/lng) → ranked, explained matches with distance + estimated hours.
4. Customer books: `POST /api/bookings` → server prices it (hours = distance/15 km, min 1 h, rounded to 0.5 h; 15% platform fee; assistant payout) → status `requested`.
5. Assistant accepts/starts/completes from their account: `accept` → `start` → `complete`. Declines and cancellations are only allowed before `in_progress`.
6. Customer rates the completed booking: `POST /api/bookings/:id/rate` → updates the assistant's `ratingAvg` / `ratingCount`.

Status machine: `requested → accepted → in_progress → completed`, with `requested → declined | cancelled` and `accepted → cancelled`.

## API Endpoints

### Health
- `GET /api/health`

### Authentication
- `POST /api/auth/register`, `POST /api/auth/login`, `POST /api/auth/guest`
- `GET /api/auth/me`, `PUT /api/auth/password`, `DELETE /api/auth/account`

### Users
- `GET /api/users/profile`, `PUT /api/users/profile`
- `PUT /api/users/disability-type`, `PUT /api/users/fcm-token`, `PUT /api/users/guardian-mode`

### Assistants (marketplace)
- `GET /api/assistants` — approved, available assistants
- `POST /api/assistants/match` — matching engine: `{ needs: ["WHEELCHAIR"], budgetPerHour, latitude?, longitude? }`
- `POST /api/assistants/apply` — become an assistant (auth; creates/updates your profile, `pending` review)
- `GET /api/assistants/me` — your assistant profile (auth)
- `PUT /api/assistants/me` — update profile fields (auth)
- `PUT /api/assistants/me/availability` — `{ available: boolean }` pause/resume requests (auth)
- `GET /api/assistants/me/bookings` — bookings assigned to you as an assistant (auth)
- `GET /api/assistants/:id` — public profile (approved only)
- `GET /api/assistants/:id/reviews` — public reviews

### Bookings (auth)
- `POST /api/bookings` — `{ assistantId, needs, fromLocation, toLocation, preferredDate, preferredTime, isRecurring, distanceKm, notes? }`
- `GET /api/bookings` — your bookings as a customer
- `GET /api/bookings/:id` — customer or assigned assistant only
- `POST /api/bookings/:id/accept` · `decline` · `start` · `complete` — assigned assistant only
- `POST /api/bookings/:id/cancel` — customer or assistant, before the service starts; `{ reason? }`
- `POST /api/bookings/:id/rate` — customer, completed bookings, once; `{ rating: 1-5, comment? }`

### Admin (role `admin` required)
- `GET /api/admin/assistants?status=pending|approved|rejected|suspended|all`
- `POST /api/admin/assistants/:id/verify` · `reject` · `suspend`
- `GET /api/admin/bookings?status=...`
- `GET /api/admin/stats` — users, assistants/bookings by status, completed GMV / platform fees / payouts

### Existing features
- **Scoreboard:** `GET /api/scoreboard`, `/my-rank`, `/history`; `POST /api/scoreboard/add-points`
- **Places:** `GET|POST /api/places`, `PUT|DELETE /api/places/:id`
- **Contacts:** `GET|POST /api/contacts`, `PUT|DELETE /api/contacts/:id`
- **Medications:** `GET|POST /api/medications`, `PUT|DELETE /api/medications/:id`
- **Chat:** `GET|POST /api/chat/messages`, `POST /api/chat/sync`, `DELETE /api/chat/messages/:id`
- **SOS:** `POST /api/sos/alert`, `GET /api/sos/alerts`, `GET /api/sos/active`, `PUT /api/sos/alerts/:id/resolve`
- **Analytics:** `POST /api/analytics/event`, `GET /api/analytics/stats`

## WebSocket Events

Connect to `ws://localhost:3000/ws`

### Client -> Server
- `{ type: "auth", token: "jwt..." }`
- `{ type: "sos_alert", latitude, longitude, targetContact }` / `{ type: "sos_cancel" }`
- `{ type: "ping" }`

### Server -> Client
- `{ type: "connected" }`, `{ type: "auth_success", userId }`, `{ type: "sos_sent", alertId }`, `{ type: "sos_broadcast", ... }`, `{ type: "pong" }`

## Database Schema

Migrations live in `db/migrations/` and are applied in order by `npm run migrate`:

- `001_initial.sql` — users, places, contacts, medications, chat_messages, sos_alerts, score_events, activity_log
- `002_marketplace.sql` — users.role, assistant_profiles, bookings, booking_events, reviews

## Tests

`npm test` runs `node --test` over `test/` — pure-logic coverage for matching, pricing/commission, hour estimates, haversine distance, the booking state machine and UUID validation.
