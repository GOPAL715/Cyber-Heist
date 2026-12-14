import { expect, test, devices, type APIRequestContext, type Page } from '@playwright/test'
import { execFile } from 'node:child_process'
import { promisify } from 'node:util'
import { resolveE2eDatabaseConfig } from './support/databaseSafety'
import { solvePuzzle, type PuzzleLike } from './support/puzzles'

const execFileAsync = promisify(execFile)

// Mirrors playwright.config.ts / journey.spec.ts.
const BACKEND_URL = `http://localhost:${process.env.E2E_BACKEND_PORT ?? '8080'}`
const PASSWORD = 'Str0ng!Passw0rd'
const e2eDatabase = resolveE2eDatabaseConfig(process.env)

// The whole suite runs in a Pixel 7 device profile: touch viewport,
// mobile pixel ratio, and the responsive layout a phone actually gets
// (Phase 126 mobile feature pass).
test.use({ ...devices['Pixel 7'] })

interface MissionSummary {
  id: string
  title: string
  puzzleType: string
  xpReward: number
  startable: boolean
  locked: boolean
}

/**
 * One mobile pass over the shipped features (Phase 126): register on a
 * phone viewport, play a mission by tapping through the puzzle UI,
 * then walk every major surface - dashboard mastery, daily, boss
 * board, shop, skills, achievements, leaderboards, tournaments,
 * duels, friends, profile/flair - asserting each renders on the
 * small screen with no horizontal overflow and no console/page errors.
 */
test('register and play on a phone viewport, then walk every surface', async ({ page, request }) => {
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
  const username = `e2e_m_${suffix}`.slice(0, 30)
  const email = `${username}@example.com`

  const assertNoHorizontalOverflow = async (where: string) => {
    const overflow = await page.evaluate(
      () => document.documentElement.scrollWidth - document.documentElement.clientWidth,
    )
    expect(overflow, `no horizontal overflow on ${where}`).toBeLessThanOrEqual(1)
  }

  await test.step('register on the phone viewport', async () => {
    await page.goto('/register')
    await page.getByLabel('Username').fill(username)
    await page.getByLabel('Email').fill(email)
    await page.getByLabel('Password', { exact: true }).fill(PASSWORD)
    await page.getByLabel('Confirm password').fill(PASSWORD)
    await page.getByRole('button', { name: 'Create account' }).tap()
    await page.waitForURL(/\/dashboard/)
    await expect(page.getByText(/welcome back/i)).toBeVisible()
    await assertNoHorizontalOverflow('dashboard after register')
  })

  await test.step('dashboard renders progress, energy and the mastery panel', async () => {
    await expect(page.getByLabel('Energy', { exact: true })).toBeVisible()
    await expect(page.getByLabel('Mastery')).toBeVisible()
    await expect(page.getByText(/play missions to build your mastery map/i)).toBeVisible()
  })

  await test.step('play a mission by touch and solve it', async () => {
    await page.getByRole('link', { name: 'Missions' }).tap()
    await page.waitForURL(/\/missions/)

    const missions = await apiGet<MissionSummary[]>(request, page, '/api/v1/player/missions')
    const mission = missions
      .filter((entry) => entry.puzzleType !== 'CIPHER' && entry.startable && !entry.locked)
      .sort((a, b) => b.xpReward - a.xpReward)[0]
    expect(mission, 'a startable solvable mission exists').toBeTruthy()

    const card = page.getByRole('article', { name: mission.title })
    await expect(card).toBeVisible()
    const [startResponse] = await Promise.all([
      page.waitForResponse(
        (response) => response.url().includes('/start') && response.request().method() === 'POST',
      ),
      card.getByRole('button', { name: /Start mission|Restart for a new puzzle/ }).tap(),
    ])
    expect(startResponse.ok()).toBeTruthy()
    const started = (await startResponse.json()).data as { puzzle: PuzzleLike }
    await assertNoHorizontalOverflow('puzzle screen')

    const answer = solvePuzzle(started.puzzle)
    expect(answer, `the ${started.puzzle.type} puzzle is solvable`).not.toBeNull()
    if (started.puzzle.options.length > 0) {
      await page.locator(`input[type="radio"][value="${answer}"]`).check()
    } else {
      await page.getByLabel('Your answer').fill(answer as string)
    }
    const [submitResponse] = await Promise.all([
      page.waitForResponse(
        (response) =>
          response.url().includes('/puzzle/submit') && response.request().method() === 'POST',
      ),
      page.getByRole('button', { name: 'Submit' }).tap(),
    ])
    expect(submitResponse.ok()).toBeTruthy()
    const submission = (await submitResponse.json()).data as { outcome: string }
    expect(submission.outcome).toBe('SOLVED')
    await expect(page.getByRole('dialog')).toContainText('MISSION COMPLETE!')
    await page.getByRole('button', { name: 'Continue' }).tap()
    await expect(page.getByRole('dialog')).toBeHidden()
  })

  const surfaces: Array<{ name: string; path: RegExp; heading: RegExp }> = [
    { name: 'Daily', path: /\/daily/, heading: /today's objectives|daily/i },
    { name: 'Bosses', path: /\/bosses$/, heading: /boss/i },
    { name: 'Shop', path: /\/shop/, heading: /shop|items/i },
    { name: 'Skills', path: /\/skills/, heading: /skill/i },
    { name: 'Achievements', path: /\/achievements/, heading: /milestone|achievement/i },
    { name: 'Leaderboards', path: /\/leaderboards/, heading: /leaderboard/i },
    { name: 'Tournaments', path: /\/tournaments/, heading: /tournament/i },
    { name: 'Duels', path: /\/duels/, heading: /duel/i },
    { name: 'Live Rooms', path: /\/live-rooms/, heading: /live rooms/i },
    { name: 'Friends', path: /\/friends/, heading: /friend/i },
    { name: 'Inventory', path: /\/inventory/, heading: /inventory/i },
    { name: 'Profile', path: /\/profile/, heading: /profile|title|avatar/i },
  ]

  for (const surface of surfaces) {
    await test.step(`${surface.name} renders on the phone viewport`, async () => {
      await page.getByRole('link', { name: surface.name }).tap()
      await page.waitForURL(surface.path)
      await expect(page.getByText(surface.heading).first()).toBeVisible()
      await assertNoHorizontalOverflow(surface.name)
    })
  }

  await test.step('mastery reflects the solved mission', async () => {
    await page.goto('/dashboard')
    await page.waitForURL(/\/dashboard/)
    await expect(page.getByLabel('Mastery')).toBeVisible()
    await expect(page.getByText(/overall/i)).toBeVisible()
  })

  await test.step('no uncaught errors or failed API responses occurred', () => {
    expect(pageErrors, 'uncaught page errors').toEqual([])
    expect(consoleErrors, 'console errors').toEqual([])
    expect(serverErrors, '5xx responses').toEqual([])
  })
})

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

// Referenced to keep the SQL-fixture imports honest for future steps that
// need a level gate (boss fights) without a fresh import edit.
void execFileAsync
void e2eDatabase
