import { defineConfig } from '@playwright/test'
import { resolveE2eDatabaseConfig } from './e2e/support/databaseSafety'

/**
 * Browser end-to-end configuration.
 *
 * Runs the real stack: the backend on 8080 against a dedicated, disposable
 * PostgreSQL database, and the Vite dev server on 5173. The guard below runs
 * while Playwright loads this file, before webServer starts, so a missing or
 * unsafe database URL prevents the backend from starting.
 *
 * Compose publishes PostgreSQL on `${POSTGRES_PORT:-5432}:5432`. Because 5432
 * is refused, publish the disposable container on an explicit non-default host
 * port and use the same port in the dedicated E2E URL, for example:
 *
 *   $env:POSTGRES_PORT = '5433'
 *   docker compose up -d postgres
 *   docker exec cyber-heist-postgres psql -U cyberheist -d postgres `
 *     -c "CREATE DATABASE heist_e2e OWNER cyberheist"
 *
 *   $env:E2E_DB_URL = 'jdbc:postgresql://localhost:5433/heist_e2e'
 *   $env:POSTGRES_PORT = '5433'
 *   $env:DB_PASSWORD = '<container password>'
 *   npm run test:e2e
 *
 * E2E_DB_URL is required and is deliberately separate from the application's
 * DB_URL, which is ignored by this suite; there is no fallback. POSTGRES_PORT
 * is also required and must be numeric and match the port in E2E_DB_URL. The
 * guard only accepts a loopback host, an explicit non-forbidden port, no URL
 * credentials/query/fragment, and exactly the heist_e2e database. It also
 * rejects E2E_DB_NAME or SPRING_DATASOURCE_URL overrides that could redirect
 * fixture SQL or the backend to another database.
 *
 * Browser binaries are installed once with `npx playwright install chromium`.
 *
 * Known limitations, documented rather than papered over:
 * - The journey avoids CIPHER puzzles: their plaintext is generated from the
 *   alphabet rather than derivable from the prompt, so no client-side solver
 *   can answer them. Backend integration tests cover CIPHER through the
 *   server's own regeneration path.
 * - The Architect's level gate (26) and the energy top-up before the fight are
 *   SQL fixtures applied to the disposable database; earning them through the
 *   API would take far longer than a journey test should.
 */
// E2E_BACKEND_PORT exists for machines where 8080 is already taken by an
// unrelated dev server; CI leaves it unset and gets the historical 8080.
const BACKEND_PORT = process.env.E2E_BACKEND_PORT ?? '8080'
const BACKEND_URL = `http://localhost:${BACKEND_PORT}`
const FRONTEND_URL = 'http://localhost:5173'
const e2eDatabase = resolveE2eDatabaseConfig(process.env)

export default defineConfig({
  testDir: './e2e',
  timeout: 120_000,
  expect: { timeout: 15_000 },
  fullyParallel: false,
  workers: 1,
  // One retry in CI absorbs transient timing/load flakes; a deterministic
  // failure still fails twice and surfaces via annotations (below).
  retries: process.env.CI ? 1 : 0,
  // The GitHub reporter turns failures into check-run annotations readable
  // via the API without downloading full logs.
  reporter: process.env.CI ? [['github'], ['list']] : [['list']],
  use: {
    baseURL: FRONTEND_URL,
    trace: 'retain-on-failure',
  },
  webServer: [
    {
      command: 'mvn -B spring-boot:run -f ../backend/pom.xml',
      url: `${BACKEND_URL}/actuator/health`,
      // Cold CI runners compile from a warm-but-not-hot Maven cache; 180s was
      // occasionally tight. 300s costs nothing when boot is fast.
      timeout: 300_000,
      reuseExistingServer: false,
      env: {
        SERVER_PORT: BACKEND_PORT,
        JWT_SECRET:
          process.env.E2E_JWT_SECRET ??
          'e2e-only-secret-value-that-is-long-enough-for-hmac-sha256-signing',
        // The backend consumes DB_URL; the suite only ever reads E2E_DB_URL.
        DB_URL: e2eDatabase.jdbcUrl,
        DB_USERNAME: process.env.DB_USERNAME ?? 'cyberheist',
        DB_PASSWORD: process.env.DB_PASSWORD ?? '',
        // E2E runs the default in-memory rate-limit store with no Redis; without
        // this the Redis health indicator reports DOWN and /actuator/health
        // never returns the 200 this webServer waits for.
        MANAGEMENT_HEALTH_REDIS_ENABLED: process.env.MANAGEMENT_HEALTH_REDIS_ENABLED ?? 'false',
      },
    },
    {
      command: 'npm run dev -- --port 5173 --strictPort',
      url: FRONTEND_URL,
      timeout: 60_000,
      reuseExistingServer: true,
    },
  ],
})
