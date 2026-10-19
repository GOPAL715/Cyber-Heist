const JDBC_PREFIX = 'jdbc:postgresql://'
export const E2E_DATABASE_NAME = 'heist_e2e'

const LOOPBACK_HOSTS = new Set(['localhost', '127.0.0.1', '[::1]', '::1'])
const FORBIDDEN_PORTS = new Set([5432, 55432])

export interface E2eDatabaseConfig {
  readonly jdbcUrl: string
  readonly host: string
  readonly port: number
  readonly databaseName: typeof E2E_DATABASE_NAME
}

export class E2eDatabaseSafetyError extends Error {
  constructor(message: string) {
    super(`E2E database safety: ${message}`)
    this.name = 'E2eDatabaseSafetyError'
  }
}

function fail(message: string): never {
  throw new E2eDatabaseSafetyError(message)
}

function parseUrl(raw: string): URL {
  try {
    return new URL(`postgresql://${raw.slice(JDBC_PREFIX.length)}`)
  } catch {
    return fail('E2E_DB_URL is not a valid PostgreSQL JDBC URL.')
  }
}

function assertPostgresPort(value: string | undefined, urlPort: number): void {
  if (value === undefined || value === '') {
    fail('POSTGRES_PORT is required and must match the port in E2E_DB_URL.')
  }
  if (!/^[0-9]+$/.test(value)) {
    fail('POSTGRES_PORT must be numeric.')
  }

  const port = Number(value)
  if (!Number.isInteger(port) || port < 1 || port > 65_535) {
    fail('POSTGRES_PORT is invalid.')
  }
  if (port !== urlPort) {
    fail('POSTGRES_PORT must match the port in E2E_DB_URL.')
  }
}

/**
 * Validates the dedicated E2E database before Playwright starts webServer or
 * the journey fixture touches PostgreSQL.
 *
 * E2E_DB_URL is deliberately separate from the application's DB_URL so an
 * existing application setting can never become the E2E target; there is no
 * DB_URL fallback. Compose publishes PostgreSQL on `${POSTGRES_PORT:-5432}`,
 * and the guard refuses 5432/55432, so the disposable E2E database must be
 * published on an explicit non-default host port, with POSTGRES_PORT matching
 * the port in E2E_DB_URL. Errors never include the URL or credentials.
 */
export function resolveE2eDatabaseConfig(
  env: Readonly<Record<string, string | undefined>>,
): E2eDatabaseConfig {
  const raw = env.E2E_DB_URL
  if (!raw) {
    fail(`E2E_DB_URL is required and must name the disposable ${E2E_DATABASE_NAME} database.`)
  }
  if (raw !== raw.trim()) {
    fail('E2E_DB_URL must not contain leading or trailing whitespace.')
  }
  if (!raw.startsWith(JDBC_PREFIX)) {
    fail(`E2E_DB_URL must use the ${JDBC_PREFIX} scheme.`)
  }

  const url = parseUrl(raw)
  if (url.protocol !== 'postgresql:') {
    fail('E2E_DB_URL must use the PostgreSQL JDBC scheme.')
  }
  if (url.username !== '' || url.password !== '') {
    fail('E2E_DB_URL must not embed credentials.')
  }
  if (raw.includes('?') || raw.includes('#')) {
    fail('E2E_DB_URL must not include query parameters or fragments.')
  }
  if (!LOOPBACK_HOSTS.has(url.hostname)) {
    fail('E2E_DB_URL host must be loopback (localhost, 127.0.0.1 or [::1]).')
  }
  if (url.port === '') {
    fail('E2E_DB_URL must include an explicit non-5432 host port.')
  }

  const port = Number(url.port)
  if (!Number.isInteger(port) || port < 1 || port > 65_535) {
    fail('E2E_DB_URL port is invalid.')
  }
  if (FORBIDDEN_PORTS.has(port)) {
    fail(`E2E_DB_URL must not target PostgreSQL port ${port}.`)
  }
  if (url.pathname !== `/${E2E_DATABASE_NAME}`) {
    fail(`E2E_DB_URL database path must be exactly /${E2E_DATABASE_NAME}.`)
  }
  if (env.E2E_DB_NAME !== undefined && env.E2E_DB_NAME !== E2E_DATABASE_NAME) {
    fail(`E2E_DB_NAME must be unset or exactly ${E2E_DATABASE_NAME}.`)
  }

  assertPostgresPort(env.POSTGRES_PORT, port)

  if (env.SPRING_DATASOURCE_URL !== undefined) {
    fail('SPRING_DATASOURCE_URL must be unset because it can override the validated URL.')
  }

  return {
    jdbcUrl: raw,
    host: url.hostname,
    port,
    databaseName: E2E_DATABASE_NAME,
  }
}
