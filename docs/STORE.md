# Cyber Heist — Store Submission Runbook

Everything code-side that must be true before upload is in the repo.
This document records the steps only the account holder can perform
(accounts, signing keys, console submissions) in order, with the
exact answers to give the store questionnaires.

## 0. Current state (verified 2026-12-14)

- Web app (React + Vite) and Spring Boot backend build and pass their
  full suites; Android project compiles to an installable APK.
- A **temporary** public backend runs from the developer PC via a
  Cloudflare quick tunnel against a disposable database. It proves
  the mobile flow end-to-end over public HTTPS but is **not** the
  store backend: the URL changes on tunnel restart and data resets
  when the database is recreated. Do not submit store builds pointed
  at a tunnel URL.
- The permanent path is the Render Blueprint in `render.yaml`
  (Docker web service + free PostgreSQL), which deploys **GitHub
  `main`**. The long feature stack must be pushed and merged there
  first (locally it lives on `feature/*` branches; push requires a
  healthy GitHub credential on the dev machine).

## 1. Permanent backend (Render)

1. Push the stack and merge to `main` (or point the blueprint at the
   tip branch — Blueprint deploys the branch you select).
2. Render Dashboard → New → Blueprint → select this repo. Render
   reads `render.yaml`: creates `cyber-heist-db` (PostgreSQL) and
   `cyber-heist-backend` (Docker, health check `/actuator/health`),
   generates `JWT_SECRET`, sets `COOKIE_SECURE=true`,
   `COOKIE_SAME_SITE=None`, memory rate-limit store, and
   `CORS_ALLOWED_ORIGINS` with the Vercel origin plus the Capacitor
   origins (`https://localhost`, `capacitor://localhost`).
3. Note the assigned URL, e.g. `https://cyber-heist-backend.onrender.com`.
4. On Vercel (frontend project), set `VITE_API_BASE_URL` to that URL
   and redeploy the web app. Free-plan services sleep when idle —
   the first request after idle is slow; that is expected.
5. Free PostgreSQL expires 30 days after creation — upgrade the plan
   before real users depend on it.

## 2. Android release build (Play Store)

Prerequisites: JDK 21 on the build machine (Capacitor's Gradle
toolchains require it; the backend itself builds on JDK 25 — use
separate `JAVA_HOME` values per build, do not commit either).

```powershell
# 2.1 One-time upload keystore (KEEP IT SAFE - losing it means you can
# never update the listing again; back it up offline)
keytool -genkeypair -v -keystore cyber-heist-upload.jks -alias cyberheist `
  -keyalg RSA -keysize 2048 -validity 10000

# 2.2 Web build pointed at the PRODUCTION https backend
$env:VITE_API_BASE_URL = 'https://cyber-heist-backend.onrender.com'
npm run build            # in frontend/
npx cap sync android

# 2.3 Signed release bundle (APK or AAB)
$env:JAVA_HOME = '<JDK 21 path>'
$env:ANDROID_KEYSTORE_PATH = '<abs path>\cyber-heist-upload.jks'
$env:ANDROID_KEYSTORE_PASSWORD = '<from 2.1>'
$env:ANDROID_KEY_ALIAS = 'cyberheist'
$env:ANDROID_KEY_PASSWORD = '<from 2.1>'
.\gradlew.bat bundleRelease   # in frontend/android/
# -> app/build/outputs/bundle/release/app-release.aab
```

`app/build.gradle` reads the keystore location from those env vars;
without them release builds stay unsigned by design. Secrets live
only in the build environment (or CI secret store), never in git.

Versioning: bump `versionCode` (+1 every upload) and `versionName`
(semver) in `frontend/android/app/build.gradle` per release.

## 3. iOS build (App Store)

Requires macOS with Xcode (or a macOS CI runner). This Windows dev
machine can scaffold and asset-check the project but cannot compile
it; `cap sync ios` must be re-run on the Mac so SPM symlinks resolve.

1. Open `frontend/ios/App/App.xcodeproj`; set the Team under Signing
   & Capabilities for the App target (bundle id `com.cyberheist.app`
   — it is immutable once an App Store record exists).
2. Push Notifications capability: enable it, upload an APNs Auth Key
   (.p8) in App Store Connect → Users and Integrations → Keys, and
   give the backend a sender for it before advertising push features.
   Local notifications (streak reminders) work without APNs.
3. Build the web app with the production `VITE_API_BASE_URL`, run
   `npx cap sync ios`, Archive, and upload via Xcode Organizer.
4. Bump `CURRENT_PROJECT_VERSION` (build) and `MARKETING_VERSION`
   in Xcode per upload. `PrivacyInfo.xcprivacy` is already wired
   into the target (UserDefaults required-reason CA92.1; collected
   types match the web Privacy Policy).

## 4. Play Console submission

1. Create app: name **Cyber Heist**, default language English,
   app/game. Package name is fixed at creation: `com.cyberheist.app`.
2. Upload the `.aab` from §2.
3. Store listing:
   - Short description (≤80 chars): “Solve puzzles, beat bosses, race rivals — a free cyber-heist RPG.”
   - Full description + screenshots (phone: capture the installed
     app at 1080×2400 — login, dashboard/mastery, a GRID board, a
     boss fight, live room) + feature graphic 1024×500.
4. Privacy policy URL: `https://<vercel-domain>/privacy`.
   Account deletion URL: `https://<vercel-domain>/delete-account`.
5. Data safety section — answer exactly:
   - Data collected: email address, user name, user IDs, gameplay
     content (scores/progress), device IDs (push token).
   - All linked to the account; **not** shared with third parties;
     no advertising ID; no tracking.
   - Encrypted in transit: **yes** (HTTPS). Users can request
     deletion: **yes** (in-app path + URL above).
6. App content questionnaire:
   - Ads: none. In-app purchases: none (everything is free; no
     digital goods are sold anywhere in the app).
   - Content rating: no violence, no sexual content, no gambling
     for real money (tournaments award virtual currency only),
     no user chat. User-generated content is limited to display
     names/titles.
   - Target audience: 13+ (not directed at children; avoids the
     Families policy track).
7. Reviewer notes: registration is self-serve (create any test
   account in-app); account deletion lives at Profile → Delete
   account and must be able to complete deletion to pass review.

## 5. App Store Connect submission

1. Create the app record with bundle id `com.cyberheist.app`.
2. Privacy nutrition labels: mirror `PrivacyInfo.xcprivacy`
   (Email, Name, User ID, Gameplay Content, Device ID; linked to
   identity; app-functionality purpose only; no tracking).
3. Age rating: 12+ is the honest band (mild simulated hacking
   theme, no objectionable content, no real-money gambling).
4. Review notes: no in-app purchases exist to restore (state this
   explicitly); provide a self-register path (no demo credentials
   are hard-coded — reviewers can register in-app in seconds);
   account deletion at Profile → Delete account.
5. Support URL: the vercel `/privacy` page (or `/delete-account`).

## 6. Store-build checklist (every release)

- [ ] Backend deployed first; note its URL.
- [ ] `VITE_API_BASE_URL` set to that HTTPS URL for the web build.
- [ ] `npm run build` + `npx cap sync` (+ `cap sync ios` on the Mac).
- [ ] Version bumped (Android `versionCode`; iOS build number).
- [ ] Signed artifact built; installed-smoke-tested on a device or
      emulator with the **production** URL baked in.
- [ ] Privacy/delete-account URLs live on the production domain.

## Known limitations to revisit before marketing either app

- Push delivery needs an APNs key (iOS) and FCM credentials
  (Android `google-services.json` is absent; push registration
  degrades gracefully without it, remote push will not arrive).
- The demo tunnel backend (§0) must never be a store build target.
- Free Render PostgreSQL expires after 30 days; upgrade or migrate
  before real users accumulate.
