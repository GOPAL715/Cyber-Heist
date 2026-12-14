import { execFile } from 'node:child_process'
import { promisify } from 'node:util'
import { expect, test, type APIRequestContext, type Page } from '@playwright/test'
import { resolveE2eDatabaseConfig } from './support/databaseSafety'
import { solvePuzzle, type PuzzleLike } from './support/puzzles'

const execFileAsync = promisify(execFile)

// Mirrors playwright.config.ts / journey.spec.ts.
const BACKEND_URL = `http://localhost:${process.env.E2E_BACKEND_PORT ?? '8080'}`
const PASSWORD = 'Str0ng!Passw0rd'
const e2eDatabase = resolveE2eDatabaseConfig(process.env)

interface MissionSummary {
  id: string
  title: string
  puzzleType: string
  startable: boolean
  locked: boolean
}

/**
 * Browser coverage for the specialised puzzle renderings (Phase 94):
 * the GRID maze board, stacked fractions, and the coordinate plot.
 * Each family is started through the real UI at its level gate (a SQL
 * fixture, as in the journey), its board asserted, then solved through
 * the rendered options and confirmed SOLVED by the server - so the
 * presentation layer is proven not to disturb the values it displays.
 */
test('GRID, FRACTION, SLOPE, COORDS, DISTANCE, MATRIX, COMPLEX, VECTORS, SETS, WORK, RATIOS, INTEREST and GRAPH render and solve in the browser', async ({
  page,
  request,
}) => {
  test.setTimeout(300_000)

  const pageErrors: string[] = []
  const consoleErrors: string[] = []
  const serverErrors: string[] = []
  page.on('pageerror', (error) => pageErrors.push(error.message))
  page.on('console', (message) => {
    if (message.type() === 'error' && !message.text().includes('favicon')) {
      consoleErrors.push(message.text())
    }
  })
  page.on('response', (response) => {
    if (response.status() >= 500) serverErrors.push(`${response.status()} ${response.url()}`)
  })

  const suffix = `${Date.now().toString(36)}${Math.floor(Math.random() * 46_656).toString(36)}`
  const username = `e2e_r_${suffix}`.slice(0, 30)
  const email = `${username}@example.com`

  await test.step('register a fresh runner', async () => {
    await page.goto('/register')
    await page.getByLabel('Username').fill(username)
    await page.getByLabel('Email').fill(email)
    await page.getByLabel('Password', { exact: true }).fill(PASSWORD)
    await page.getByLabel('Confirm password').fill(PASSWORD)
    await page.getByRole('button', { name: 'Create account' }).click()
    await page.waitForURL(/\/dashboard/)
  })

  await test.step('level and energy fixture for the level-9 family gates', async () => {
    const { stdout } = await execFileAsync('docker', [
      'ps',
      '-q',
      '--filter',
      `publish=${e2eDatabase.port}`,
    ])
    const postgresContainer = stdout.trim().split('\n')[0]
    expect(postgresContainer, 'a PostgreSQL container publishing the E2E port').toBeTruthy()

    await execFileAsync('docker', [
      'exec',
      postgresContainer,
      'psql',
      '-U',
      'cyberheist',
      '-d',
      e2eDatabase.databaseName,
      '-c',
      `UPDATE player_profiles SET level = 12, experience = 100000000, energy = 100 WHERE display_name = '${username}'`,
    ])
  })

  // Topped up before every start below: five missions cost more than a
  // full bar, and the fixture keeps each start about the gate, not the grind.

  const topUpEnergy = async () => {
    const { stdout } = await execFileAsync('docker', [
      'ps',
      '-q',
      '--filter',
      `publish=${e2eDatabase.port}`,
    ])
    const postgresContainer = stdout.trim().split('\n')[0]
    await execFileAsync('docker', [
      'exec',
      postgresContainer,
      'psql',
      '-U',
      'cyberheist',
      '-d',
      e2eDatabase.databaseName,
      '-c',
      `UPDATE player_profiles SET energy = 100 WHERE display_name = '${username}'`,
    ])
  }

  const cases: Array<{
    type: string
    assertRendered: (puzzle: PuzzleLike) => Promise<void>
  }> = [
    {
      type: 'GRID',
      assertRendered: async () => {
        await expect(page.getByRole('img', { name: /maze grid/i })).toBeVisible()
        await expect(page.getByText('S', { exact: true })).toBeVisible()
        await expect(page.getByText('T', { exact: true })).toBeVisible()
      },
    },
    {
      type: 'FRACTION',
      assertRendered: async (puzzle) => {
        // The first token arrives slash-formed; stacked rendering must not
        // leave that raw string anywhere on the page.
        const token = puzzle.sequence.find((t) => /^-?\d+\/\d+$/.test(t))
        expect(token, 'a fraction token should be shown').toBeTruthy()
        await expect(page.getByText(token as string, { exact: true })).toHaveCount(0)
      },
    },
    {
      type: 'SLOPE',
      assertRendered: async () => {
        await expect(page.getByRole('img', { name: /coordinate plot/i })).toBeVisible()
      },
    },
    {
      type: 'COORDS',
      assertRendered: async () => {
        await expect(page.getByRole('img', { name: /coordinate plot/i })).toBeVisible()
      },
    },
    {
      type: 'DISTANCE',
      assertRendered: async () => {
        await expect(page.getByRole('img', { name: /coordinate plot/i })).toBeVisible()
      },
    },
    {
      type: 'MATRIX',
      assertRendered: async () => {
        await expect(page.getByRole('img', { name: /2x2 matrix/i })).toBeVisible()
      },
    },
    {
      type: 'COMPLEX',
      assertRendered: async (puzzle) => {
        // Operands render verbatim as chips in the canonical dressing.
        await expect(page.getByText(puzzle.sequence[0], { exact: true })).toBeVisible()
        await expect(page.getByText(puzzle.sequence[1], { exact: true })).toBeVisible()
      },
    },
    {
      type: 'VECTORS',
      assertRendered: async (puzzle) => {
        await expect(page.getByText(puzzle.sequence[0], { exact: true })).toBeVisible()
        await expect(page.getByText(puzzle.sequence[1], { exact: true })).toBeVisible()
      },
    },
    {
      type: 'SETS',
      assertRendered: async (puzzle) => {
        await expect(page.getByText(puzzle.sequence[0], { exact: true })).toBeVisible()
        await expect(page.getByText(puzzle.sequence[1], { exact: true })).toBeVisible()
      },
    },
    {
      type: 'WORK',
      assertRendered: async (puzzle) => {
        await expect(page.getByText(puzzle.sequence[0], { exact: true })).toBeVisible()
        await expect(page.getByText(puzzle.sequence[1], { exact: true })).toBeVisible()
      },
    },
    {
      type: 'RATIOS',
      assertRendered: async (puzzle) => {
        await expect(page.getByText(puzzle.sequence[0], { exact: true })).toBeVisible()
        await expect(page.getByText(puzzle.sequence[1], { exact: true })).toBeVisible()
      },
    },
    {
      type: 'INTEREST',
      assertRendered: async (puzzle) => {
        await expect(page.getByText(puzzle.sequence[0], { exact: true })).toBeVisible()
        await expect(page.getByText(puzzle.sequence[1], { exact: true })).toBeVisible()
      },
    },
    {
      type: 'GRAPH',
      assertRendered: async (puzzle) => {
        await expect(page.getByText(puzzle.sequence[0], { exact: true })).toBeVisible()
        await expect(page.getByText(puzzle.sequence[1], { exact: true })).toBeVisible()
      },
    },
  ]

  for (const { type, assertRendered } of cases) {
    await test.step(`${type} renders its specialised board and solves`, async () => {
      await topUpEnergy()
      const missions = await apiGet<MissionSummary[]>(request, page, '/api/v1/player/missions')
      const mission = missions.find(
        (entry) => entry.puzzleType === type && entry.startable && !entry.locked,
      )
      expect(mission, `a startable ${type} mission should be available`).toBeTruthy()

      await page.getByRole('link', { name: 'Missions' }).click()
      await page.waitForURL(/\/missions/)

      const card = page.getByRole('article', { name: (mission as MissionSummary).title })
      await expect(card).toBeVisible()
      const [startResponse] = await Promise.all([
        page.waitForResponse(
          (response) => response.url().includes('/start') && response.request().method() === 'POST',
        ),
        card.getByRole('button', { name: /Start mission|Restart for a new puzzle/ }).click(),
      ])
      expect(startResponse.ok(), 'starting the mission should succeed').toBeTruthy()
      const started = (await startResponse.json()).data as { puzzle: PuzzleLike }

      await assertRendered(started.puzzle)
      await answerByValue(page, started.puzzle)
      await expect(page.getByRole('dialog')).toContainText('MISSION COMPLETE!')
      await page.getByRole('button', { name: 'Continue' }).click()
      await expect(page.getByRole('dialog')).toBeHidden()
    })
  }

  await test.step('no uncaught errors or failed API responses occurred', () => {
    expect(pageErrors, 'uncaught page errors').toEqual([])
    expect(consoleErrors, 'console errors').toEqual([])
    expect(serverErrors, '5xx responses').toEqual([])
  })
})

/**
 * Derives the answer client-side and submits it by radio VALUE: stacked
 * fraction labels have no single accessible name a reader could match,
 * but the input value is still the exact string the server judges.
 */
async function answerByValue(page: Page, puzzle: PuzzleLike): Promise<void> {
  const answer = solvePuzzle(puzzle)
  expect(answer, `the ${puzzle.type} puzzle should be solvable client-side`).not.toBeNull()

  if (puzzle.options.length > 0) {
    await page.locator(`input[type="radio"][value="${answer}"]`).check()
  } else {
    await page.getByLabel('Your answer').fill(answer as string)
  }

  const [submitResponse] = await Promise.all([
    page.waitForResponse(
      (response) =>
        response.url().includes('/puzzle/submit') && response.request().method() === 'POST',
    ),
    page.getByRole('button', { name: 'Submit' }).click(),
  ])
  expect(submitResponse.ok(), 'the submission should be accepted').toBeTruthy()
  const submission = (await submitResponse.json()).data as { outcome: string }
  expect(submission.outcome, 'the derived answer should be correct').toBe('SOLVED')
}

/** Reads an authenticated API resource; the caller's token comes from the page session. */
async function apiGet<T>(request: APIRequestContext, page: Page, path: string): Promise<T> {
  const token = await page.evaluate(() => {
    const raw = window.localStorage.getItem('cyber-heist.auth')
    return raw ? (JSON.parse(raw).accessToken as string | null) : null
  })
  expect(token, 'the page session should carry an access token').toBeTruthy()
  const response = await request.get(`${BACKEND_URL}${path}`, {
    headers: { Authorization: `Bearer ${token}` },
  })
  expect(response.ok(), `${path} should succeed but returned ${response.status()}`).toBeTruthy()
  return (await response.json()).data as T
}
