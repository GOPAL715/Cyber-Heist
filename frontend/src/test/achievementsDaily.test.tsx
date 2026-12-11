import { describe, expect, it, vi, beforeEach } from 'vitest'
import { screen, waitFor } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { AchievementsPage } from '@/pages/AchievementsPage'
import { DailyPage } from '@/pages/DailyPage'
import { saveSession } from '@/services/sessionStorage'
import { jsonResponse, renderWithProviders, tokens } from './helpers'
import type { Achievement, DailyOverview } from '@/types/phase7'

/**
 * Phase 7 pages.
 *
 * <p>The recurring theme is the same one the backend enforces: every figure the
 * page shows - progress, requirement, unlocked flag, reward and the business date
 * - comes from the server. These tests assert the page renders what it was sent
 * and never invents a milestone or a completion of its own. The pages must also
 * carry the caller's token, so a session that only exists in local storage still
 * authenticates the request (a regression the earlier version got wrong).
 */

const unlockedAchievement: Achievement = {
  code: 'FIRST_MISSION',
  name: 'First Contact',
  description: 'Solve your first mission.',
  category: 'MISSIONS',
  progress: 1,
  requirement: 1,
  percentComplete: 100,
  unlocked: true,
  unlockedAt: '2026-01-10T12:00:00Z',
  icon: '\u25B6',
  reward: { experience: 50, coins: 25 },
}

/** A coin-only reward, which the gallery must still show. */
const lockedAchievement: Achievement = {
  code: 'SHOPPER_5',
  name: 'Big Spender',
  description: 'Own five items.',
  category: 'ECONOMY',
  progress: 2,
  requirement: 5,
  percentComplete: 40,
  unlocked: false,
  unlockedAt: null,
  icon: '\u25C8',
  reward: { experience: 0, coins: 120 },
}

const overview: DailyOverview = {
  date: '2026-01-15',
  challenges: [
    {
      code: 'DAILY_MISSIONS_2',
      title: 'Complete 2 missions',
      description: 'Run two operations today.',
      requirementType: 'MISSIONS_COMPLETED',
      progress: 1,
      requirement: 2,
      percentComplete: 50,
      completed: false,
      completedAt: null,
      reward: { experience: 40, coins: 30 },
    },
  ],
  streak: {
    current: 2,
    longest: 4,
    milestones: [
      { days: 3, reward: { experience: 0, coins: 25 }, claimed: false, reached: false },
    ],
    nextMilestoneDays: 3,
  },
}

const completedOverview: DailyOverview = {
  date: '2026-01-15',
  challenges: [
    {
      ...overview.challenges[0],
      progress: 2,
      percentComplete: 100,
      completed: true,
      completedAt: '2026-01-15T09:00:00Z',
    },
  ],
  streak: overview.streak,
}

function signIn() {
  saveSession({
    accessToken: tokens.accessToken,
    user: tokens.user,
  })
}

beforeEach(() => {
  vi.restoreAllMocks()
})

describe('AchievementsPage', () => {
  it('renders the gallery the server returns, unlocked and locked alike', async () => {
    signIn()
    vi.spyOn(globalThis, 'fetch')
      .mockResolvedValueOnce(jsonResponse({ success: true, data: tokens.user }))
      .mockResolvedValueOnce(
        jsonResponse({ success: true, data: [unlockedAchievement, lockedAchievement] }),
      )

    renderWithProviders(<AchievementsPage />)

    // "First Contact" also appears in the recently-unlocked strip, so both the
    // gallery card and the strip are asserted.
    expect((await screen.findAllByText('First Contact')).length).toBeGreaterThanOrEqual(1)
    expect(screen.getByText('Big Spender')).toBeInTheDocument()
    expect(screen.getByText(/1 of 2 milestones earned/i)).toBeInTheDocument()
    expect(screen.getByText('UNLOCKED')).toBeInTheDocument()
    expect(screen.getByText('LOCKED')).toBeInTheDocument()
    // Progress is rendered exactly as sent.
    expect(screen.getAllByText('2 / 5').length).toBeGreaterThanOrEqual(1)
  })

  it('shows a coin-only reward rather than hiding it', async () => {
    signIn()
    vi.spyOn(globalThis, 'fetch')
      .mockResolvedValueOnce(jsonResponse({ success: true, data: tokens.user }))
      .mockResolvedValueOnce(jsonResponse({ success: true, data: [lockedAchievement] }))

    renderWithProviders(<AchievementsPage />)

    // Regression: the reward block used to be gated on experience > 0, which hid
    // achievements that paid coins only.
    expect(await screen.findByText('+120 coins')).toBeInTheDocument()
  })

  it('surfaces the server message when the gallery cannot be loaded', async () => {
    signIn()
    vi.spyOn(globalThis, 'fetch')
      .mockResolvedValueOnce(jsonResponse({ success: true, data: tokens.user }))
      .mockResolvedValueOnce(
        jsonResponse({ success: false, message: 'Achievements unavailable' }, 500),
      )

    renderWithProviders(<AchievementsPage />)

    expect(await screen.findByText('Achievements unavailable')).toBeInTheDocument()
  })

  it('sends the stored access token, not an empty one', async () => {
    signIn()
    const fetchSpy = vi
      .spyOn(globalThis, 'fetch')
      .mockResolvedValueOnce(jsonResponse({ success: true, data: tokens.user }))
      .mockResolvedValueOnce(jsonResponse({ success: true, data: [] }))

    renderWithProviders(<AchievementsPage />)

    await screen.findByText(/0 of 0 milestones earned/i)

    // The decisive regression: the request must carry the bearer token from the
    // persisted session. The earlier version read a nonexistent sessionStorage
    // key and always sent an empty token.
    const achievementsCall = fetchSpy.mock.calls.find(([url]) =>
      String(url).includes('/api/v1/player/achievements'),
    )
    expect(achievementsCall).toBeDefined()
    const init = achievementsCall?.[1] as RequestInit
    expect((init.headers as Record<string, string>).Authorization).toBe(
      `Bearer ${tokens.accessToken}`,
    )
  })
})

describe('DailyPage', () => {
  it('renders the business date, objectives and streak from the server', async () => {
    signIn()
    vi.spyOn(globalThis, 'fetch')
      .mockResolvedValueOnce(jsonResponse({ success: true, data: tokens.user }))
      .mockResolvedValueOnce(jsonResponse({ success: true, data: overview }))

    renderWithProviders(<DailyPage />)

    expect(await screen.findByText(/Business date: 2026-01-15/i)).toBeInTheDocument()
    expect(screen.getByText('Complete 2 missions')).toBeInTheDocument()
    expect(screen.getAllByText('1 / 2').length).toBeGreaterThanOrEqual(1)
    expect(screen.getByText(/2 day streaks/i)).toBeInTheDocument()
    expect(screen.getByText(/Longest: 4/i)).toBeInTheDocument()
    // The streak milestone is shown with the reward ladder from the server.
    expect(screen.getByText('3-day')).toBeInTheDocument()
  })

  it('evaluates on demand and reports what the server completed', async () => {
    signIn()
    const fetchSpy = vi
      .spyOn(globalThis, 'fetch')
      .mockResolvedValueOnce(jsonResponse({ success: true, data: tokens.user }))
      .mockResolvedValueOnce(jsonResponse({ success: true, data: overview }))
      .mockResolvedValueOnce(jsonResponse({ success: true, data: completedOverview }))

    renderWithProviders(<DailyPage />)

    await screen.findByText('Complete 2 missions')
    await userEvent.click(screen.getByRole('button', { name: /refresh progress/i }))

    // The button must actually call the evaluate endpoint, not just re-render.
    await waitFor(() =>
      expect(fetchSpy.mock.calls.some(([url]) =>
        String(url).includes('/api/v1/player/daily/evaluate'),
      )).toBe(true),
    )
    const notice = await screen.findByText(/1 objective completed/i)
    // Success feedback must not be styled as an error.
    expect(notice.closest('[role="alert"]')).toHaveClass('text-lime-300')
    expect(screen.getByText(/1 of 1 completed/i)).toBeInTheDocument()
  })

  it('keeps the loaded objectives when a refresh fails', async () => {
    signIn()
    vi.spyOn(globalThis, 'fetch')
      .mockResolvedValueOnce(jsonResponse({ success: true, data: tokens.user }))
      .mockResolvedValueOnce(jsonResponse({ success: true, data: overview }))
      .mockResolvedValueOnce(
        jsonResponse({ success: false, message: 'Daily engine unavailable' }, 500),
      )

    renderWithProviders(<DailyPage />)

    await screen.findByText('Complete 2 missions')
    await userEvent.click(screen.getByRole('button', { name: /refresh progress/i }))

    // The failure is surfaced without replacing the loaded page with it.
    expect(await screen.findByText('Daily engine unavailable')).toBeInTheDocument()
    expect(screen.getByText('Complete 2 missions')).toBeInTheDocument()
  })

  it('shows a coin-only challenge reward', async () => {
    signIn()
    const coinOnly: DailyOverview = {
      ...overview,
      challenges: [
        { ...overview.challenges[0], reward: { experience: 0, coins: 45 } },
      ],
    }
    vi.spyOn(globalThis, 'fetch')
      .mockResolvedValueOnce(jsonResponse({ success: true, data: tokens.user }))
      .mockResolvedValueOnce(jsonResponse({ success: true, data: coinOnly }))

    renderWithProviders(<DailyPage />)

    expect(await screen.findByText('+45 coins')).toBeInTheDocument()
  })

  it('badges prestige objectives with their tier and scaled figures', async () => {
    signIn()
    const prestigeOverview: DailyOverview = {
      ...overview,
      challenges: [
        {
          ...overview.challenges[0],
          prestigeLevel: 2,
          progress: 3,
          requirement: 8,
          percentComplete: 38,
          reward: { experience: 100, coins: 75 },
        },
      ],
    }
    vi.spyOn(globalThis, 'fetch')
      .mockResolvedValueOnce(jsonResponse({ success: true, data: tokens.user }))
      .mockResolvedValueOnce(jsonResponse({ success: true, data: prestigeOverview }))

    renderWithProviders(<DailyPage />)

    expect(await screen.findByText('PRESTIGE 2')).toBeInTheDocument()
    expect(screen.getAllByText('3 / 8').length).toBeGreaterThanOrEqual(1)
    expect(screen.getByText('+100 XP')).toBeInTheDocument()
  })
})
