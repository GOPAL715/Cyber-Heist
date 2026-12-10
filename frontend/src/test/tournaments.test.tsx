import { beforeEach, describe, expect, it, vi } from 'vitest'
import { screen, waitFor } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { TournamentsPage } from '@/pages/TournamentsPage'
import { saveSession } from '@/services/sessionStorage'
import type { TournamentEntry, TournamentSeason } from '@/types'
import { jsonResponse, renderWithProviders, tokens } from './helpers'

/**
 * The tournament page renders the server's season faithfully: live
 * standings with the caller's own row repeated, the prize catalogue, and
 * - one week back - the settled snapshot with what was actually paid.
 * Week navigation is driven by the server-given Monday, shifted in UTC.
 */

const OTHER_ID = '22222222-2222-2222-2222-222222222222'

function entry(overrides: Partial<TournamentEntry> = {}): TournamentEntry {
  return {
    rank: 1,
    userId: OTHER_ID,
    username: 'circuitking',
    level: 14,
    points: 10,
    wins: 3,
    losses: 0,
    draws: 1,
    played: 4,
    prizeRank: 1,
    prizeExperience: 500,
    prizeCoins: 1000,
    title: 'Boss Slayer',
    avatarEmoji: '🥷',
    ...overrides,
  }
}

const selfEntry = entry({
  rank: 2,
  userId: tokens.user.id,
  username: tokens.user.username,
  points: 6,
  wins: 2,
  losses: 1,
  draws: 0,
  played: 3,
  prizeRank: 2,
  prizeExperience: 300,
  prizeCoins: 600,
})

const prizeCatalogue = [
  { rank: 1, experience: 500, coins: 1000 },
  { rank: 2, experience: 300, coins: 600 },
  { rank: 3, experience: 150, coins: 300 },
]

function liveSeason(): TournamentSeason {
  return {
    seasonStart: '2026-12-07',
    seasonEnd: '2026-12-14',
    status: 'LIVE',
    entries: [entry(), selfEntry],
    self: selfEntry,
    totalPlayers: 9,
    prizeCatalogue,
    awards: [],
  }
}

function settledSeason(): TournamentSeason {
  return {
    seasonStart: '2026-11-30',
    seasonEnd: '2026-12-07',
    status: 'SETTLED',
    entries: [entry(), selfEntry],
    self: selfEntry,
    totalPlayers: 9,
    prizeCatalogue,
    awards: [
      {
        prizeRank: 1,
        userId: OTHER_ID,
        username: 'circuitking',
        points: 10,
        wins: 3,
        experienceAwarded: 500,
        coinsAwarded: 1000,
      },
      {
        prizeRank: 2,
        userId: tokens.user.id,
        username: tokens.user.username,
        points: 6,
        wins: 2,
        experienceAwarded: 300,
        coinsAwarded: 600,
      },
    ],
  }
}

function mockApi(live: TournamentSeason) {
  return vi.spyOn(globalThis, 'fetch').mockImplementation(async (input) => {
    const url = String(input)
    if (url.includes('/api/v1/users/me')) {
      return jsonResponse({ success: true, data: tokens.user })
    }
    if (url.includes('/api/v1/player/tournaments/current')) {
      return jsonResponse({ success: true, data: live })
    }
    if (url.includes('/api/v1/player/tournaments/2026-11-30')) {
      return jsonResponse({ success: true, data: settledSeason() })
    }
    return jsonResponse({ success: false, message: 'Not mocked: ' + url }, 404)
  })
}

function signIn() {
  saveSession({
    accessToken: tokens.accessToken,
    user: tokens.user,
  })
}

beforeEach(() => {
  vi.restoreAllMocks()
  signIn()
})

describe('TournamentsPage', () => {
  it('renders the live season, the caller standing, and the prize catalogue', async () => {
    mockApi(liveSeason())

    renderWithProviders(<TournamentsPage />)

    expect(await screen.findByText('circuitking')).toBeInTheDocument()
    expect(screen.getByText('(you)')).toBeInTheDocument()
    expect(screen.getByLabelText('Your standing')).toHaveTextContent('#2')
    expect(screen.getByLabelText('Your standing')).toHaveTextContent('9 players')
    expect(screen.getByLabelText('Your standing')).toHaveTextContent('6 pts (2W–1L–0D)')
    expect(screen.getByText(/1,000 coins/)).toBeInTheDocument()
    expect(screen.getAllByText(/Boss Slayer/).length).toBeGreaterThan(0)
    expect(screen.getAllByText(/🥷/).length).toBeGreaterThan(0)
    expect(screen.getByText(/Live/)).toBeInTheDocument()
  })

  it('walks back to the settled week and shows what was paid', async () => {
    const user = userEvent.setup()
    mockApi(liveSeason())

    renderWithProviders(<TournamentsPage />)
    await screen.findByText('circuitking')

    await user.click(screen.getByRole('button', { name: 'Previous week' }))

    expect(await screen.findByText(/Settled — prizes paid/)).toBeInTheDocument()
    expect(screen.getByLabelText('Prizes paid')).toHaveTextContent('circuitking')
    expect(screen.getByLabelText('Prizes paid')).toHaveTextContent('+1,000 coins')
    expect(screen.getAllByText(/Paid 1,000/).length).toBeGreaterThan(0)

    await user.click(screen.getByRole('button', { name: 'This week' }))

    await waitFor(() => expect(screen.getByText(/Live/)).toBeInTheDocument())
  })

  it('tells an unranked player honestly that they have no standing yet', async () => {
    mockApi({
      ...liveSeason(),
      entries: [],
      self: null,
      totalPlayers: 0,
    })

    renderWithProviders(<TournamentsPage />)

    expect(await screen.findByText(/Unranked this season/)).toBeInTheDocument()
    expect(screen.getByText(/No decided duels this season yet/)).toBeInTheDocument()
  })
})
