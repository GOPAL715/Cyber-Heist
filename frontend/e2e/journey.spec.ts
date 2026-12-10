import { execFile } from 'node:child_process'
import { promisify } from 'node:util'
import { expect, test, type APIRequestContext, type Page } from '@playwright/test'
import { resolveE2eDatabaseConfig } from './support/databaseSafety'
import { solvePuzzle, type PuzzleLike } from './support/puzzles'

const execFileAsync = promisify(execFile)

// Mirrors playwright.config.ts: honour E2E_BACKEND_PORT so the journey can
// run on a machine where 8080 is already taken by an unrelated dev server.
const BACKEND_URL = `http://localhost:${process.env.E2E_BACKEND_PORT ?? '8080'}`
const PASSWORD = 'Str0ng!Passw0rd'
const e2eDatabase = resolveE2eDatabaseConfig(process.env)

interface MissionSummary {
  title: string
  puzzleType: string
  xpReward: number
  startable: boolean
  locked: boolean
}

interface EncounterLite {
  status: string
  puzzle?: PuzzleLike
}

/**
 * One full journey through the running stack.
 *
 * Everything a player can do is driven through the real UI: the forms are
 * filled, the buttons are clicked and the answers are typed. The API is read
 * only for two purposes - to see the puzzle the player was just shown (the
 * screen gets the same payload, and no answer is included) and to check
 * server-side state after a UI action. Uncaught page errors, console errors
 * and 5xx responses fail the journey at the end.
 */
test('register, play a mission, beat a boss, shop, upgrade, log out and back in', async ({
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
  const username = `e2e_${suffix}`.slice(0, 30)
  const email = `${username}@example.com`
  const solvedTitles: string[] = []

  await test.step('register a fresh runner', async () => {
    await page.goto('/register')
    await page.getByLabel('Username').fill(username)
    await page.getByLabel('Email').fill(email)
    await page.getByLabel('Password', { exact: true }).fill(PASSWORD)
    await page.getByLabel('Confirm password').fill(PASSWORD)
    await page.getByRole('button', { name: 'Create account' }).click()
    await page.waitForURL(/\/dashboard/)
    await expect(page.getByRole('banner').getByText(username)).toBeVisible()
  })

  await test.step('dashboard and the daily board load from the server', async () => {
    await expect(page.getByLabel('Energy', { exact: true })).toBeVisible()
    await page.getByRole('link', { name: 'Daily' }).click()
    await page.waitForURL(/\/daily/)
    const daily = await apiGet<{ challenges: unknown[] }>(request, page, '/api/v1/player/daily')
    expect(daily.challenges.length, 'three objectives are drawn per day').toBe(3)
  })

  await test.step('solve non-CIPHER missions until the runner reaches level 2', async () => {
    await page.getByRole('link', { name: 'Missions' }).click()
    await page.waitForURL(/\/missions/)

    let profile = await apiGet<{ level: number }>(request, page, '/api/v1/player/profile')
    let attempts = 0
    while (profile.level < 2 && attempts < 3) {
      const missions = await apiGet<MissionSummary[]>(request, page, '/api/v1/player/missions')
      const mission = missions
        .filter(
          (entry) =>
            entry.puzzleType !== 'CIPHER' &&
            entry.startable &&
            !entry.locked &&
            !solvedTitles.includes(entry.title),
        )
        .sort((a, b) => b.xpReward - a.xpReward)[0]
      expect(mission, 'a startable non-CIPHER mission should be available').toBeTruthy()

      await solveMission(page, mission.title)
      solvedTitles.push(mission.title)
      attempts++
      profile = await apiGet<{ level: number }>(request, page, '/api/v1/player/profile')
    }
    expect(
      profile.level,
      'rewards from the solved missions should reach level 2',
    ).toBeGreaterThanOrEqual(2)
  })

  await test.step('defeat The Architect after a level fixture', async () => {
    // Discover the PostgreSQL container by its published E2E port rather than
    // by name: locally compose names it cyber-heist-postgres, but in CI the
    // service container gets a generated name this step cannot know.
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
      `UPDATE player_profiles SET level = 26, energy = 100 WHERE display_name = '${username}'`,
    ])

    await page.getByRole('link', { name: 'Bosses' }).click()
    await page.waitForURL(/\/bosses$/)
    const bossCard = page.getByRole('article', { name: 'The Architect' })
    await expect(bossCard).toBeVisible()

    const [startResponse] = await Promise.all([
      page.waitForResponse(
        (response) => response.url().includes('/start') && response.request().method() === 'POST',
      ),
      bossCard.getByRole('button', { name: 'Enter battle' }).click(),
    ])
    expect(startResponse.ok(), 'entering the boss should succeed').toBeTruthy()
    await page.waitForURL(/\/bosses\/encounter/)

    for (let stage = 1; stage <= 3; stage++) {
      await expect(page.getByText(`Stage ${stage} of 3`)).toBeVisible()
      const encounter = await apiGet<EncounterLite>(
        request,
        page,
        '/api/v1/player/boss/encounter',
      )
      expect(encounter.status).toBe('ACTIVE')
      expect(encounter.puzzle, `stage ${stage} should carry a live puzzle`).toBeTruthy()
      await answerPuzzle(page, encounter.puzzle as PuzzleLike, '/stage/submit')
    }

    await expect(page.getByLabel('Boss outcome')).toContainText('BOSS DEFEATED')
  })

  await test.step('buy an item in the shop and equip it from the inventory', async () => {
    await page.getByRole('link', { name: 'Shop' }).click()
    await page.waitForURL(/\/shop/)

    const catalogue = await apiGet<{
      items: Array<{ name: string; price: number; owned: boolean }>
      coins: number
    }>(request, page, '/api/v1/player/shop')
    const affordable = catalogue.items
      .filter((item) => !item.owned && item.price <= catalogue.coins)
      .sort((a, b) => a.price - b.price)[0]
    expect(affordable, 'the earned coins should afford a catalogue item').toBeTruthy()

    const shopCard = page.getByRole('article', { name: affordable.name })
    await shopCard.getByRole('button', { name: 'Buy' }).click()
    await expect(page.getByText(/purchased for \d+ coins/)).toBeVisible()

    await page.getByRole('link', { name: 'Inventory' }).click()
    await page.waitForURL(/\/inventory/)
    const inventoryCard = page.getByRole('article', { name: affordable.name })
    await expect(inventoryCard).toBeVisible()
    await inventoryCard.getByRole('button', { name: 'Equip' }).click()
    await expect(inventoryCard.getByText('Equipped')).toBeVisible()
  })

  await test.step('upgrade a skill with the point earned from levelling', async () => {
    await page.getByRole('link', { name: 'Skills' }).click()
    await page.waitForURL(/\/skills/)

    const upgrade = page.getByRole('button', { name: 'Upgrade' }).first()
    await expect(upgrade).toBeEnabled()
    const [unlockResponse] = await Promise.all([
      page.waitForResponse(
        (response) => response.url().includes('/unlock') && response.request().method() === 'POST',
      ),
      upgrade.click(),
    ])
    expect(unlockResponse.ok(), 'the unlock should be accepted').toBeTruthy()

    const tree = await apiGet<{ branches: Array<{ skills: Array<{ currentLevel: number }> }> }>(
      request,
      page,
      '/api/v1/player/skills',
    )
    const leveled = tree.branches.some((branch) =>
      branch.skills.some((skill) => skill.currentLevel >= 1),
    )
    expect(leveled, 'the upgraded skill should be level 1').toBeTruthy()
  })

  await test.step('achievements show the milestones earned on the way', async () => {
    await page.getByRole('link', { name: 'Achievements' }).click()
    await page.waitForURL(/\/achievements/)
    await expect(page.getByText(/^[1-9]\d* of \d+ milestones earned$/)).toBeVisible()
    await expect(page.getByText('UNLOCKED').first()).toBeVisible()
  })

  await test.step('profile, logout, guard redirect and sign-in again', async () => {
    await page.getByRole('link', { name: 'Profile' }).click()
    await page.waitForURL(/\/profile/)
    await expect(page.getByText(username).first()).toBeVisible()

    await page.getByRole('button', { name: 'Logout' }).click()
    await page.waitForURL(/\/login/)

    // The protected pages must refuse a signed-out visitor.
    await page.goto('/dashboard')
    await page.waitForURL(/\/login/)
    await page.goto('/achievements')
    await page.waitForURL(/\/login/)

    await page.getByLabel('Email').fill(email)
    await page.getByLabel('Password').fill(PASSWORD)
    await page.getByRole('button', { name: 'Login' }).click()
    await page.waitForURL(/\/dashboard/)
  })

  await test.step('no uncaught errors or failed API responses occurred', () => {
    expect(pageErrors, 'uncaught page errors').toEqual([])
    expect(consoleErrors, 'console errors').toEqual([])
    expect(serverErrors, '5xx responses').toEqual([])
  })
})

/** Starts a mission through the UI and answers its live puzzle correctly. */
async function solveMission(page: Page, title: string): Promise<void> {
  const card = page.getByRole('article', { name: title })
  await expect(card).toBeVisible()

  const [startResponse] = await Promise.all([
    page.waitForResponse(
      (response) => response.url().includes('/start') && response.request().method() === 'POST',
    ),
    card.getByRole('button', { name: /Start mission|Restart for a new puzzle/ }).click(),
  ])
  expect(startResponse.ok(), 'starting the mission should succeed').toBeTruthy()
  const started = (await startResponse.json()).data as { puzzle: PuzzleLike }

  await answerPuzzle(page, started.puzzle)
  await expect(page.getByRole('dialog')).toContainText('MISSION COMPLETE!')
  await page.getByRole('button', { name: 'Continue' }).click()
  await expect(page.getByRole('dialog')).toBeHidden()
}

/** Derives the answer client-side and submits it through the puzzle UI. */
async function answerPuzzle(
  page: Page,
  puzzle: PuzzleLike,
  submitPath = '/puzzle/submit',
): Promise<void> {
  const answer = solvePuzzle(puzzle)
  expect(answer, `the ${puzzle.type} puzzle should be solvable client-side`).not.toBeNull()

  if (puzzle.options.length > 0) {
    await page.getByRole('radio', { name: answer as string }).check()
  } else {
    await page.getByLabel('Your answer').fill(answer as string)
  }

  const [submitResponse] = await Promise.all([
    page.waitForResponse(
      (response) => response.url().includes(submitPath) && response.request().method() === 'POST',
    ),
    page.getByRole('button', { name: 'Submit' }).click(),
  ])
  expect(submitResponse.ok(), 'the submission should be accepted').toBeTruthy()

  if (submitPath === '/puzzle/submit') {
    const submission = (await submitResponse.json()).data as { outcome: string }
    expect(submission.outcome, 'the derived answer should be correct').toBe('SOLVED')
  }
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
