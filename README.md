# Cyber Heist

**Cyber Heist** is a free, cyberpunk-themed puzzle RPG for web and mobile. Solve server-generated puzzles, complete missions, defeat bosses, unlock skills and gear, race friends in live rooms, duel rivals, climb tournaments, and build an unstoppable daily streak.

> **Completely free to play.** There are no payments, microtransactions, or ads. Every reward is earned by playing.

Every answer is judged by the server. The correct answer is never stored in the database and never sent to the browser, so scores, XP, coins, and race results cannot be cheated by editing the client.

---

## Table of contents

- [Features](#features)
- [How to play](#how-to-play)
- [Play / download options](#play--download-options)
- [Run it locally](#run-it-locally)
  - [Easiest: full stack with Docker](#easiest-full-stack-with-docker)
  - [Developer mode: backend + frontend separately](#developer-mode-backend--frontend-separately)
- [Mobile apps](#mobile-apps)
- [Commands](#commands)
- [Project structure](#project-structure)
- [How it works](#how-it-works)
- [Deployment](#deployment)
- [Privacy and account deletion](#privacy-and-account-deletion)
- [Troubleshooting](#troubleshooting)
- [Contributing](#contributing)

---

## Features

- **51 puzzle families** — sequences, ciphers, patterns, logic, timed recall, anagrams, arithmetic, memory, binary, coordinates, grids, Roman numerals, clocks, equations, fractions, primes, percentages, GCD/LCM, temperature, length, weight, powers, speed, combinatorics, area, volume, duration, rounding, roots, logarithms, statistics, factorials, angles, A1Z26, time zones, functions, distance, probability, Vieta, hex, Fibonacci, slope, matrices, complex numbers, vectors, sets, work rates, ratios, interest, graphs, and inequalities.
- **85 missions** across Recon, Exploit, Cryptography, Network, and Intelligence categories, with XP, coin, and energy costs.
- **69 bosses** — three-phase boss fights with level gates, integrity bars, prestige tiers, titles, and rewards.
- **Adaptive Mastery** — the dashboard estimates your strength in every puzzle family, shows your weakest areas first, and recommends what to practice next.
- **Progression RPG systems** — cumulative XP, levels, coins, energy, skill points, 12 unlockable skills, shop items, equipment, inventory, consumables, item sets, and loadouts.
- **Live Rooms** — create a room, share its six-character code, and race up to 50 players through the same questions. Correct answers earn 100 points plus a speed bonus of up to 50. The host starts and finishes the room.
- **Duels and matchmaking** — challenge friends asynchronously, play realtime duels over WebSocket, find random opponents, rematch rivals, and track head-to-head records.
- **Weekly tournaments and leaderboards** — seasonal competition with settled prizes and season history.
- **Friends and activity** — friend requests, profiles, presence, and activity feeds.
- **Daily challenges and streaks** — fresh objectives, streak milestones, and prestige daily sweeps.
- **Achievements and identity** — 91 achievements, earned titles, profile flair, and avatar choices.
- **Prestige ladders** — replay completed missions, bosses, and dailies at tiers 1–3 for greater difficulty and rewards.
- **Mobile-ready** — the same web app runs in Capacitor Android/iOS shells with haptics, share sheet, status-bar theming, local streak reminders, push-token registration, and a handled Android back button.
- **Store compliance built in** — privacy policy page, public account-deletion instructions, in-app password-confirmed account deletion, iOS privacy manifest, and a full submission runbook in [`docs/STORE.md`](docs/STORE.md).

---

## How to play

### Core loop

```text
Missions → start a mission → receive a server-generated puzzle → solve it
→ submit your answer → server judges it → earn XP and coins
→ level up → gain a skill point → unlock skills → earn stronger rewards
```

Energy is spent when you start missions and boss fights. It regenerates over time, so take breaks between runs or spend coins wisely in the shop.

### Boss fights

```text
Pass the boss's level gate → pay energy once → solve three puzzle phases
→ damage the boss's integrity bar → win rewards or lose and cool down
```

### Live Rooms

1. Create a room and choose a puzzle family, difficulty, and question count.
2. Share the six-character code with friends.
3. Join with that code from the **Live Rooms** page.
4. The host starts the race.
5. Everyone answers the same question; the room advances when all racers have answered.
6. Finish the room to award XP and coins by placement.

### Other modes

- **Duels:** challenge a friend, accept incoming challenges, or search for a random opponent.
- **Tournaments:** join the current weekly season and climb the leaderboard.
- **Daily:** complete today's objectives and protect your streak.
- **Mastery:** check the dashboard for your weakest puzzle families and recommended practice.

---

## Play / download options

### Web

Run the local web app (see below) and open it in your browser. The backend API defaults to `http://localhost:8080` for local development.

### Android APK (sideload)

A locally built debug APK may exist at the repository root:

```text
cyber-heist.apk
```

Copy it to an Android phone and tap it to install. Android may ask you to allow installation from that source.

> **Important:** a sideload APK is baked with one backend URL at build time. Demo builds pointed at a temporary tunnel only work while that PC/tunnel stays online. For public or store releases, rebuild with your permanent HTTPS backend URL. See [Mobile apps](#mobile-apps) and [`docs/STORE.md`](docs/STORE.md).

### iOS

The iOS project is included under `frontend/ios`, but compiling and signing it requires macOS with Xcode. The web app works on mobile browsers in the meantime.

---

## Run it locally

### Prerequisites

- **Docker** (easiest full-stack run), **or**
- **Java 25** for the backend and **Node.js 20+** for the frontend
- **PostgreSQL 18** when running the backend outside Docker (Docker Compose provides it)

### Easiest: full stack with Docker

From the repository root:

```powershell
Copy-Item .env.example .env
```

Edit `.env` and set strong values for at least:

```dotenv
POSTGRES_PASSWORD=<a-long-random-password>
JWT_SECRET=<at-least-32-random-bytes>
```

Then start everything:

```powershell
docker compose up --build
```

Open the game at:

```text
http://localhost:8081
```

The frontend container proxies `/api/` requests to the backend, so the browser uses one origin. Backend health is available at `http://localhost:8080/actuator/health`.

To stop everything:

```powershell
docker compose down
```

> **Warning:** `docker compose down -v` deletes the local database volume. Only use it when you intend to reset all local game data.

On macOS/Linux, copy the env file with:

```bash
cp .env.example .env
```

### Developer mode: backend + frontend separately

Use this when you want hot-reload frontend development or to debug the API.

#### 1. Start PostgreSQL (and optionally Redis)

```powershell
docker compose up -d postgres redis
```

#### 2. Start the backend

Backend requires Java 25 and a JWT secret. Example for PowerShell:

```powershell
$env:JAVA_HOME="C:\Path\To\jdk-25"
$env:DB_URL="jdbc:postgresql://localhost:5432/cyberheist"
$env:DB_USERNAME="cyberheist"
$env:DB_PASSWORD="<your-postgres-password>"
$env:JWT_SECRET="<at-least-32-random-bytes>"
$env:MANAGEMENT_HEALTH_REDIS_ENABLED="false"
mvn -f backend/pom.xml spring-boot:run
```

On macOS/Linux, set the same variables with `export ...` instead.

The API listens on `http://localhost:8080` by default. Flyway will create/migrate the schema automatically on first boot.

#### 3. Start the frontend

In another terminal:

```powershell
cd frontend
npm install
npm run dev
```

Open:

```text
http://localhost:5173
```

By default the frontend calls `http://localhost:8080`. To point it somewhere else, create `frontend/.env` (or set the variable in your shell) before starting Vite:

```dotenv
VITE_API_BASE_URL=http://localhost:8080
```

---

## Mobile apps

Cyber Heist uses **Capacitor** to wrap the same React web app in native Android and iOS shells (`com.cyberheist.app`). There is no separate mobile codebase to maintain.

### Android

Prerequisites:

- JDK 21 for Gradle/Capacitor builds (the backend itself uses JDK 25; use a separate `JAVA_HOME` for mobile builds)
- Android SDK

From `frontend/`:

```powershell
$env:VITE_API_BASE_URL="https://your-production-backend.example.com"
npm run build
npx cap sync android
cd android
.\gradlew assembleDebug
```

The debug APK is created at:

```text
frontend/android/app/build/outputs/apk/debug/app-debug.apk
```

For a Play Store bundle, configure release signing with environment variables only — never commit keystores or passwords:

```powershell
$env:ANDROID_KEYSTORE_PATH="C:\secure\cyber-heist-upload.jks"
$env:ANDROID_KEYSTORE_PASSWORD="<keystore-password>"
$env:ANDROID_KEY_ALIAS="cyberheist"
$env:ANDROID_KEY_PASSWORD="<key-password>"
.\gradlew bundleRelease
```

### iOS

Requires macOS with Xcode:

```bash
cd frontend
VITE_API_BASE_URL=https://your-production-backend.example.com npm run build
npx cap sync ios
open ios/App/App.xcodeproj
```

In Xcode, set your Apple Team under Signing & Capabilities, then archive and upload. See [`docs/STORE.md`](docs/STORE.md) for push-notification, privacy-label, and review notes.

---

## Commands

Run these from the repository root unless noted otherwise.

| Task | Command |
| --- | --- |
| Start full stack (Docker) | `docker compose up --build` |
| Backend tests | `mvn -f backend/pom.xml test` |
| Backend compile/package | `mvn -f backend/pom.xml -DskipTests package` |
| Frontend install | `npm --prefix frontend install` |
| Frontend dev server | `npm --prefix frontend run dev` |
| Frontend typecheck | `npm --prefix frontend run typecheck` |
| Frontend lint | `npm --prefix frontend run lint` |
| Frontend unit tests | `npm --prefix frontend test` |
| Frontend production build | `npm --prefix frontend run build` |
| Browser e2e tests | `npm --prefix frontend run test:e2e` |
| Sync mobile shells | `npm --prefix frontend run mobile:sync` |

Before submitting changes, a good verification pass is:

```powershell
mvn -f backend/pom.xml test
npm --prefix frontend run typecheck
npm --prefix frontend run lint
npm --prefix frontend test
npm --prefix frontend run build
```

---

## Project structure

```text
Heist/
├── backend/                 # Spring Boot API (Java 25)
│   ├── src/main/java/com/cyberheist/
│   │   ├── auth/            # registration, login, JWT, refresh cookies
│   │   ├── player/          # profile, mastery, devices, account deletion
│   │   ├── mission/         # missions and mission lifecycle
│   │   ├── puzzle/          # 51 deterministic puzzle providers
│   │   ├── boss/            # boss catalogue and encounters
│   │   ├── duel/            # async + realtime duels and matchmaking
│   │   ├── liveroom/        # code-joined live race rooms
│   │   ├── tournament/      # weekly seasons and prizes
│   │   ├── friend/          # friends, feed, presence
│   │   ├── achievement/     # achievements and titles
│   │   ├── daily/           # daily challenges and streaks
│   │   ├── shop/ inventory/ skills/   # economy and progression
│   │   └── security/ common/         # JWT filters, errors, shared code
│   └── src/main/resources/db/migration/   # Flyway SQL migrations/seeds
├── frontend/                # React + TypeScript web/mobile app
│   ├── src/
│   │   ├── pages/           # one screen per route
│   │   ├── components/      # shared UI and puzzle renderers
│   │   ├── services/        # API client, sockets, native bridge
│   │   ├── context/         # auth/session state
│   │   ├── routes/          # React Router table and guards
│   │   ├── layouts/         # dashboard shell and navigation
│   │   └── test/            # Vitest unit/component tests
│   ├── e2e/                 # Playwright browser journeys
│   ├── android/             # Capacitor Android project
│   └── ios/                 # Capacitor iOS project
├── docs/STORE.md            # deployment + app-store submission runbook
├── docker-compose.yml       # PostgreSQL + Redis + backend + frontend
├── render.yaml              # Render Blueprint for the permanent backend
└── promo-video/             # optional local promo-video pipeline/output
```

---

## How it works

### Architecture

```text
React 19 + Vite SPA ──HTTPS/JSON──▶ Spring Boot REST API ──JDBC──▶ PostgreSQL
        (web / Capacitor)                    │
                                             └── Redis (optional, rate limits)
```

- **Frontend:** React, TypeScript, Vite, Tailwind CSS, React Router, Capacitor.
- **Backend:** Java 25, Spring Boot 4, Spring Security/JWT, Spring Data JPA, Flyway, PostgreSQL, optional Redis, WebSockets for realtime duels.
- **Layering:** controllers handle HTTP only; services own business rules and transactions; repositories use parameterized queries; DTOs are the only shapes that cross the API boundary.

### Fair play by design

- A puzzle is a deterministic function of `(puzzle type, difficulty, seed)`.
- Only the 64-bit seed is stored. Providers regenerate the challenge on the server to judge answers.
- Responses contain the question and options, never the answer.
- Submission requests contain only a puzzle ID and an answer — no client-supplied score, XP, coins, damage, or success flag.
- Mission, boss, duel, tournament, and live-room rewards are calculated and granted exactly once by the server.

### Authentication

- Register creates the user, player profile, and starter equipment in one transaction.
- Login returns a short-lived JWT access token in the response body.
- The refresh token is an opaque value stored only as a hash server-side and sent to the browser as an **HttpOnly cookie**. It rotates on every refresh and is revoked on logout.
- Passwords are hashed with BCrypt and are never returned by the API.

### Energy

Energy regenerates passively on the server (default: +1 every 5 minutes up to 100). Regeneration is calculated lazily when state is read or changed, inside the same locked transaction, so fractions are never lost and concurrent spends cannot double-spend energy.

---

## Deployment

[`docs/STORE.md`](docs/STORE.md) is the complete deployment and store-submission runbook. The short version:

1. Push the code to GitHub `main`.
2. Deploy the backend with the Render Blueprint in [`render.yaml`](render.yaml) (Docker service + PostgreSQL).
3. Deploy the frontend (for example on Vercel) and set `VITE_API_BASE_URL` to the permanent backend HTTPS URL.
4. Confirm `COOKIE_SECURE=true` and `COOKIE_SAME_SITE=None` for split-domain production auth (already set in the blueprint).
5. Upgrade the free Render PostgreSQL plan before real users depend on it — free databases expire after 30 days.
6. Build store apps with the production URL, sign them, and submit through Play Console / App Store Connect.

For local Docker, [`docker-compose.yml`](docker-compose.yml) runs PostgreSQL, Redis, the backend, and the frontend (nginx proxy) together.

---

## Privacy and account deletion

Cyber Heist collects only the data needed to run accounts and gameplay: username, email, hashed password, game progress, and — on mobile, if you allow notifications — a device push token.

- Privacy Policy (in-app route): `/privacy`
- Delete-account instructions: `/delete-account`
- Fastest deletion path: sign in → **Profile → Delete account** → confirm with your password. Deletion is immediate. 
- A real `.env` file must never be committed (it is ignored by Git). Use [`.env.example`](.env.example) as the template.

---

## Troubleshooting

### Backend refuses to start / JWT error

`JWT_SECRET` has no default on purpose. Set it to at least 32 random bytes before starting the backend (see [Developer mode](#developer-mode-backend--frontend-separately)).

### Database connection failed

Check that PostgreSQL is running and that `DB_URL`, `DB_USERNAME`, and `DB_PASSWORD` match your `.env`. With Docker Compose, confirm `POSTGRES_PASSWORD` is set and the `postgres` service is healthy:

```powershell
docker compose ps
docker compose logs postgres
```

### Health endpoint says DOWN locally because of Redis

Local development uses the in-memory rate-limit store by default. If you run the backend outside Docker without Redis, set:

```powershell
$env:MANAGEMENT_HEALTH_REDIS_ENABLED="false"
```

### Port already in use

Change the published ports in `.env`:

```dotenv
BACKEND_PORT=18080
FRONTEND_PORT=18081
POSTGRES_PORT=5433
```

For Vite dev, a busy `5173` will make Vite choose another port and print it in the terminal.

### Frontend loads but API calls fail

- Confirm the backend is running and healthy.
- Confirm `VITE_API_BASE_URL` points at the backend the browser/phone can reach. Rebuild/restart Vite after changing it — Vite reads env vars at startup.
- For split-domain production, ensure CORS includes the frontend origin and cookies use `COOKIE_SECURE=true` with `COOKIE_SAME_SITE=None`.

### Android build uses the wrong Java

The backend needs **JDK 25**; Capacitor/Gradle needs **JDK 21**. Switch `JAVA_HOME` between backend and mobile builds, and remove any stray `JAVA_TOOL_OPTIONS` if Gradle behaves oddly.

### Phone app loads but cannot reach the API

Mobile builds embed the API URL at build time. A `localhost` backend URL only works through an emulator/ADB tunnel; a physical phone needs a reachable HTTPS backend URL (LAN IP for local testing, or your permanent production URL). Never rely on mixed-content exceptions for production.

---

## Contributing

1. Fork/clone the repository and create a feature branch.
2. Run the app locally (Docker is the quickest path).
3. Make your change, keeping backend rules in services and HTTP shapes in DTOs.
4. Add or update tests for behavior changes.
5. Run the verification commands in [Commands](#commands).
6. Open a pull request describing what changed and how you tested it.

No license file is included yet; treat the code as source-available for viewing/learning unless the project owner states otherwise.

---

## Promo video

An optional local promo pipeline lives in `promo-video/` (MoviePy + Pillow + edge-tts). When generated, the final vertical video is:

```text
promo-video/final_promo.mp4
```

It is a marketing artifact, not required to run the game.

---

**Ready to play?** Start the full stack with Docker, open `http://localhost:8081`, create your runner, and start your first heist. 🏴‍☠️
