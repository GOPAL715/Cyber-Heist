import { describe, expect, it } from 'vitest'
import {
  E2E_DATABASE_NAME,
  E2eDatabaseSafetyError,
  resolveE2eDatabaseConfig,
} from '../../e2e/support/databaseSafety'

const SAFE_URL = 'jdbc:postgresql://localhost:5433/heist_e2e'
const SAFE_ENV = {
  E2E_DB_URL: SAFE_URL,
  POSTGRES_PORT: '5433',
  E2E_DB_NAME: E2E_DATABASE_NAME,
  DB_USERNAME: 'cyberheist',
  DB_PASSWORD: 'unused-in-this-test',
}

describe('E2E database safety guard', () => {
  it('accepts a valid explicitly configured E2E URL', () => {
    const config = resolveE2eDatabaseConfig(SAFE_ENV)

    expect(config).toEqual({
      jdbcUrl: SAFE_URL,
      host: 'localhost',
      port: 5433,
      databaseName: 'heist_e2e',
    })
  })

  it('never accepts a generic DB_URL as the E2E URL', () => {
    expect(() =>
      resolveE2eDatabaseConfig({ DB_URL: SAFE_URL, POSTGRES_PORT: '5433' }),
    ).toThrow(/E2E_DB_URL is required/)
    expect(() => resolveE2eDatabaseConfig({ DB_URL: SAFE_URL })).toThrow(
      /E2E_DB_URL is required/,
    )
  })

  it('ignores an application DB_URL when the dedicated E2E URL is valid', () => {
    const config = resolveE2eDatabaseConfig({
      ...SAFE_ENV,
      DB_URL: 'jdbc:postgresql://localhost:5432/cyberheist',
    })

    expect(config.jdbcUrl).toBe(SAFE_URL)
  })

  it('rejects port 5432', () => {
    expect(() =>
      resolveE2eDatabaseConfig({
        ...SAFE_ENV,
        E2E_DB_URL: 'jdbc:postgresql://localhost:5432/heist_e2e',
        POSTGRES_PORT: '5432',
      }),
    ).toThrow(E2eDatabaseSafetyError)
    expect(() =>
      resolveE2eDatabaseConfig({
        ...SAFE_ENV,
        E2E_DB_URL: 'jdbc:postgresql://localhost:5432/heist_e2e',
      }),
    ).toThrow(/port 5432/)
  })

  it('rejects port 55432', () => {
    expect(() =>
      resolveE2eDatabaseConfig({
        ...SAFE_ENV,
        E2E_DB_URL: 'jdbc:postgresql://localhost:55432/heist_e2e',
        POSTGRES_PORT: '55432',
      }),
    ).toThrow(/port 55432/)
  })

  it('rejects a database name other than heist_e2e', () => {
    expect(() =>
      resolveE2eDatabaseConfig({
        ...SAFE_ENV,
        E2E_DB_URL: 'jdbc:postgresql://localhost:5433/cyberheist',
      }),
    ).toThrow(/heist_e2e/)
  })

  it('rejects a non-loopback host', () => {
    expect(() =>
      resolveE2eDatabaseConfig({
        ...SAFE_ENV,
        E2E_DB_URL: 'jdbc:postgresql://db.example.com:5433/heist_e2e',
      }),
    ).toThrow(/loopback/)
  })

  it('rejects a missing E2E URL', () => {
    expect(() => resolveE2eDatabaseConfig({})).toThrow(/E2E_DB_URL is required/)
  })

  it.each([
    ['empty', ''],
    ['wrong scheme', 'postgresql://localhost:5433/heist_e2e'],
    ['missing port', 'jdbc:postgresql://localhost/heist_e2e'],
    ['missing database', 'jdbc:postgresql://localhost:5433'],
    ['extra path', 'jdbc:postgresql://localhost:5433/heist_e2e/extra'],
    ['trailing slash', 'jdbc:postgresql://localhost:5433/heist_e2e/'],
    ['query string', 'jdbc:postgresql://localhost:5433/heist_e2e?sslmode=disable'],
    ['fragment', 'jdbc:postgresql://localhost:5433/heist_e2e#fragment'],
    ['malformed port', 'jdbc:postgresql://localhost:not-a-port/heist_e2e'],
    ['embedded credentials', 'jdbc:postgresql://user:password@localhost:5433/heist_e2e'],
  ])('rejects a malformed URL (%s)', (_label, url) => {
    expect(() =>
      resolveE2eDatabaseConfig({ ...SAFE_ENV, E2E_DB_URL: url }),
    ).toThrow(E2eDatabaseSafetyError)
  })

  it('rejects a missing POSTGRES_PORT', () => {
    expect(() =>
      resolveE2eDatabaseConfig({ E2E_DB_URL: SAFE_URL }),
    ).toThrow(/POSTGRES_PORT is required/)
  })

  it.each([
    ['non-numeric', '5433x'],
    ['empty', ''],
    ['zero', '0'],
    ['out of range', '70000'],
  ])('rejects an invalid POSTGRES_PORT (%s)', (_label, port) => {
    expect(() =>
      resolveE2eDatabaseConfig({ ...SAFE_ENV, POSTGRES_PORT: port }),
    ).toThrow(E2eDatabaseSafetyError)
  })

  it('rejects a POSTGRES_PORT that does not match the E2E URL', () => {
    expect(() =>
      resolveE2eDatabaseConfig({ ...SAFE_ENV, POSTGRES_PORT: '5434' }),
    ).toThrow(/must match the port/)
  })

  it('rejects an unsafe E2E_DB_NAME', () => {
    expect(() =>
      resolveE2eDatabaseConfig({ ...SAFE_ENV, E2E_DB_NAME: 'cyberheist' }),
    ).toThrow(/E2E_DB_NAME/)
    expect(() =>
      resolveE2eDatabaseConfig({ ...SAFE_ENV, E2E_DB_NAME: '' }),
    ).toThrow(/E2E_DB_NAME/)
  })

  it('rejects a conflicting Spring datasource URL', () => {
    expect(() =>
      resolveE2eDatabaseConfig({ ...SAFE_ENV, SPRING_DATASOURCE_URL: SAFE_URL }),
    ).toThrow(/SPRING_DATASOURCE_URL/)
  })

  it('does not echo credentials or the full JDBC URL', () => {
    const unsafeUrl = 'jdbc:postgresql://user:password@localhost:5433/heist_e2e'

    try {
      resolveE2eDatabaseConfig({ ...SAFE_ENV, E2E_DB_URL: unsafeUrl })
      throw new Error('expected the guard to reject the URL')
    } catch (error) {
      expect(error).toBeInstanceOf(E2eDatabaseSafetyError)
      const message = (error as Error).message
      expect(message).not.toContain(unsafeUrl)
      expect(message).not.toContain('password')
    }
  })
})
