import { beforeEach, describe, expect, it, vi } from 'vitest'
import { screen, waitFor } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { LeaderboardPage } from '@/pages/LeaderboardPage'
import { saveSession } from '@/services/sessionStorage'
import { jsonResponse, renderWithProviders, tokens } from './helpers'
import type { LeaderboardBoardName, LeaderboardEntry } from '@/types'

/**
 * The leaderboard page renders the server's ranking as handed over: entries
 * in order, the caller's own row highlighted, and the caller's rank repeated
 * even when it falls beyond the displayed entries.
 */

function entry(overrides: Partial<LeaderboardEntry> = {}): LeaderboardEntry {
  return {
    rank: 1,
    userId: '22222222-2222-2222-2222-222222222222',
    username: 'ghostline',
    level: 12,
    experience: 4750,
    coins: 3200,
    bossVictories: 3,
    achievementsUnlocked: 9,
    title: 'Boss Slayer',
    avatarEmoji: '👾',
    ...overrides,
  }
}

function boardData(board: LeaderboardBoardName, entries: LeaderboardEntry[], self: LeaderboardEntry | null) {
  return { board, entries, self, totalPlayers: 37 }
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

describe('LeaderboardPage', () => {
  it('renders the level board with the caller highlighted and their rank summarised', async () => {
    const self = entry({
      rank: 2,
      userId: tokens.user.id,
      username: tokens.user.username,
      level: 9,
      experience: 2000,
    })
    vi.spyOn(globalThis, 'fetch')
      .mockResolvedValueOnce(jsonResponse({ success: true, data: tokens.user }))
      .mockResolvedValueOnce(
        jsonResponse({ success: true, data: boardData('level', [entry(), self], self) }),
      )

    renderWithProviders(<LeaderboardPage />)

    expect(await screen.findByText('ghostline')).toBeInTheDocument()
    expect(screen.getByText('(you)')).toBeInTheDocument()
    expect(screen.getByLabelText('Your rank')).toHaveTextContent('#2')
    expect(screen.getByLabelText('Your rank')).toHaveTextContent('37')
    // Figures are the server's, rendered faithfully.
    expect(screen.getByText('4,750')).toBeInTheDocument()
    expect(screen.getAllByText(/Boss Slayer/).length).toBeGreaterThan(0)
    expect(screen.getAllByText(/👾/).length).toBeGreaterThan(0)
  })

  it('switches boards on tab click and refetches', async () => {
    const user = userEvent.setup()
    vi.spyOn(globalThis, 'fetch')
      .mockResolvedValueOnce(jsonResponse({ success: true, data: tokens.user }))
      .mockResolvedValueOnce(
        jsonResponse({ success: true, data: boardData('level', [entry()], entry()) }),
      )
      .mockResolvedValueOnce(
        jsonResponse({
          success: true,
          data: boardData(
            'coins',
            [entry({ username: 'richdev', coins: 99999, bossVictories: 0, achievementsUnlocked: 1 })],
            entry({ rank: 41, userId: tokens.user.id, username: tokens.user.username, coins: 12 }),
          ),
        }),
      )

    renderWithProviders(<LeaderboardPage />)
    expect(await screen.findByText('ghostline')).toBeInTheDocument()

    await user.click(screen.getByRole('tab', { name: 'Coins' }))

    expect(await screen.findByText('richdev')).toBeInTheDocument()
    await waitFor(() =>
      expect(screen.getByLabelText('Your rank')).toHaveTextContent('#41'),
    )
  })

  it('surfaces the server message when a board cannot be loaded', async () => {
    vi.spyOn(globalThis, 'fetch')
      .mockResolvedValueOnce(jsonResponse({ success: true, data: tokens.user }))
      .mockResolvedValueOnce(
        jsonResponse({ success: false, message: 'Leaderboard unavailable' }, 500),
      )

    renderWithProviders(<LeaderboardPage />)

    expect(await screen.findByText('Leaderboard unavailable')).toBeInTheDocument()
  })
})
