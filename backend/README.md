# RAFIQ Backend

REST API for the RAFIQ accessibility app: accounts, assistant marketplace, bookings, chat history,
scoreboard, and the AI assistant proxy.

## Tech stack

- **Runtime:** Node.js 18+ (Docker image uses Node 22)
- **Framework:** Express
- **Database:** PostgreSQL 14+
- **Auth:** JWT (`bcryptjs` + `jsonwebtoken`), roles `user`, `assistant`, `admin`
- **Security:** Helmet, CORS, rate limiting (stricter on auth, AI, and write endpoints)

## Quick start

```bash
cd backend
npm install
cp .env.example .env          # edit DATABASE_URL / JWT_SECRET / PORT / CORS_ORIGIN
npm run migrate               # applies pending db/migrations/*.sql (tracked in schema_migrations)
npm run seed                  # optional local starter data
npm run dev                   # or: npm start
npm test                      # unit tests (node --test, no database required)
```

### Environment variables

See [`.env.example`](.env.example) for the full list: server port, database URL, JWT settings,
CORS origin, rate limits, admin seed credentials, and optional AI provider keys
(`OPENAI_*`, `GEMINI_*`). If no AI key is set, `/api/ai/chat` returns `503` and the Android app
falls back to on-device replies.

### Demo accounts (created by `npm run seed`)

| Role | Email | Password |
|---|---|---|
| Customer | `demo@rafiq.app` | `demo1234` |
| Assistant | `assistant1@rafiq.app` … `assistant8@rafiq.app` | `rafiq1234` |
| Admin | `admin@rafiq.app` | `admin1234` — set `ADMIN_EMAIL` / `ADMIN_PASSWORD` before seeding anything real |

## Deploying

The `Dockerfile` runs migrations and starts the server:

```bash
docker build -t rafiq-backend .
docker run -p 3000:3000 -e DATABASE_URL=postgresql://... -e JWT_SECRET=... rafiq-backend
```

Works on any container host (Render, Railway, Fly.io, a VPS). Put it behind HTTPS — the Android
release build only talks HTTPS — and set `CORS_ORIGIN` to your real origin in production.

## Marketplace flow

1. A user applies to become an assistant: `POST /api/assistants/apply` → profile starts `pending`.
2. An admin reviews: `GET /api/admin/assistants?status=pending`, then `POST /api/admin/assistants/:id/verify`
   (`approved`, `verified = true`) or `/reject`.
3. Customers search: `POST /api/assistants/match` with needs, budget, and optional coordinates →
   ranked matches with distance and estimated hours.
4. Customer books: `POST /api/bookings` → the server prices it (hours = distance / 15 km, minimum
   1 hour, rounded to 0.5 hour; 15% platform fee; assistant payout) with status `requested`.
5. The assigned assistant accepts, starts, and completes: `accept` → `start` → `complete`.
   Declines and cancellations are only allowed before `in_progress`.
6. The customer rates a completed booking: `POST /api/bookings/:id/rate` → updates the assistant's
   rating average and count.

Status machine: `requested → accepted → in_progress → completed`, plus
`requested → declined | cancelled` and `accepted → cancelled`.

## API endpoints

### Health
- `GET /api/health`

### Authentication
- `POST /api/auth/register`, `POST /api/auth/login`, `POST /api/auth/guest`
- `GET /api/auth/me`, `PUT /api/auth/password`, `DELETE /api/auth/account`

### Users (auth)
- `GET /api/users/profile`, `PUT /api/users/profile`

### AI assistant
- `POST /api/ai/chat` (auth) — `{ prompt, history?: [{ role, content }] }` → `{ reply }`.
  Rate-limited; OpenAI is used when configured, otherwise Gemini; `503` when neither is configured.

### Assistants (marketplace)
- `GET /api/assistants` — approved, available assistants
- `POST /api/assistants/match` — `{ needs: ["WHEELCHAIR"], budgetPerHour, latitude?, longitude? }`
- `POST /api/assistants/apply` (auth) — create or update your assistant profile (`pending` review)
- `GET /api/assistants/me` (auth) — your assistant profile
- `PUT /api/assistants/me` (auth) — update profile fields
- `PUT /api/assistants/me/availability` (auth) — `{ available: boolean }`
- `GET /api/assistants/me/bookings` (auth) — bookings assigned to you
- `GET /api/assistants/:id` — public profile (approved only)
- `GET /api/assistants/:id/reviews` — public reviews

### Bookings (auth)
- `POST /api/bookings` — `{ assistantId, needs, fromLocation, toLocation, preferredDate, preferredTime, isRecurring, distanceKm, notes? }`
- `GET /api/bookings` — your bookings as a customer
- `GET /api/bookings/:id` — customer or assigned assistant only
- `POST /api/bookings/:id/accept` | `decline` | `start` | `complete` — assigned assistant only
- `POST /api/bookings/:id/cancel` — customer or assistant before the service starts; `{ reason? }`
- `POST /api/bookings/:id/rate` — customer, completed bookings, once; `{ rating: 1-5, comment? }`

### Admin (role `admin`)
- `GET /api/admin/assistants?status=pending|approved|rejected|suspended|all`
- `POST /api/admin/assistants/:id/verify` | `reject` | `suspend`
- `GET /api/admin/bookings?status=...`
- `GET /api/admin/stats` — users, assistants/bookings by status, completed GMV, platform fees, payouts

### Scoreboard
- `GET /api/scoreboard?limit=&offset=` — public leaderboard (`id`, `display_name`, `total_points`)
- `GET /api/scoreboard/my-rank` (auth) — rank, total points, nearby entries
- `POST /api/scoreboard/points` (auth) — `{ action }` where action is one of `chat_message` (+10),
  `voice_command` (+15), `add_place` (+50). Clients report the action; the server decides the points
  and records a `score_events` row in the same transaction.

### Chat history (auth)
- `GET /api/chat/messages`
- `POST /api/chat/messages`
- `DELETE /api/chat/messages/:id`

## Database schema

Migrations live in `db/migrations/` and apply in filename order:

- `001_initial.sql` — `users`, `chat_messages`, `score_events` and indexes
- `002_marketplace.sql` — `users.role`, `assistant_profiles`, `bookings`, `booking_events`, `reviews`
- `003_cleanup.sql` — drops legacy tables/columns (`places`, `contacts`, `medications`,
  `sos_alerts`, `activity_log`, `users.fcm_token`, `users.guardian_mode`) from older databases

## Tests

`npm test` runs `node --test` over `test/` with pure-logic coverage for matching, pricing and
commission, hour estimates, haversine distance, the booking state machine, UUID validation, AI
proxy config/parsing, and scoreboard action pricing.
