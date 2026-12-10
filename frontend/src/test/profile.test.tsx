import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import { screen, waitFor, within } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { ProfilePage } from '@/pages/ProfilePage'
import { saveSession } from '@/services/sessionStorage'
import { jsonResponse, renderWithProviders, tokens } from './helpers'

/**
 * Profile flair (Phase 16): the picker renders ownership from the server,
 * equipping re-reads the resulting state, and the avatar choice round-trips
 * through the allowed set the server offers.
 */
class FakeWebSocket {
  static readonly OPEN = 1
  onmessage: ((event: { data: string }) => void) | null = null
  onclose: ((event: CloseEvent) => void) | null = null
  onopen: (() => void) | null = null
  readyState = 1
  send(): void {}
  close(): void {}
}

const profileBase = {
  id: tokens.user.id,
  username: 'shadow',
  displayName: 'shadow',
  level: 3,
  experience: 300,
  xpIntoLevel: 50,
  xpForNextLevel: 225,
  coins: 250,
  energy: 90,
  energyMaximum: 100,
  energyRegenerationEnabled: true,
  energyRegenerationAmount: 1,
  energyRegenerationIntervalSeconds: 300,
  nextEnergyAt: new Date(Date.now() + 120_000).toISOString(),
  skillPoints: 2,
}

function mockApi() {
  const state = { titleCode: null as string | null, avatar: null as string | null }
  const flairData = () => ({
    titles: [
      {
        code: 'FIRST_STEPS',
        name: 'Trailblazer',
        description: 'Complete your first mission.',
        owned: true,
        equipped: state.titleCode === 'FIRST_STEPS',
      },
      {
        code: 'LEGEND',
        name: 'Legend',
        description: 'Reach level 50.',
        owned: false,
        equipped: false,
      },
      {
        code: 'CIRCUIT_CHAMPION',
        name: 'Circuit Champion',
        description: 'Win a weekly tournament season.',
        owned: true,
        equipped: state.titleCode === 'CIRCUIT_CHAMPION',
      },
    ],
    avatarOptions: ['🥷', '🦊'],
    currentTitleCode: state.titleCode,
    currentAvatarEmoji: state.avatar,
  })
  return vi.spyOn(globalThis, 'fetch').mockImplementation(async (input, init) => {
    const url = String(input)
    const method = (init as RequestInit | undefined)?.method ?? 'GET'
    if (url.includes('/api/v1/users/me')) {
      return jsonResponse({ success: true, data: tokens.user })
    }
    if (url.includes('/api/v1/player/flair/title') && method === 'PUT') {
      const body = JSON.parse(String((init as RequestInit).body)) as { code: string }
      state.titleCode = body.code
      return jsonResponse({ success: true, data: flairData() })
    }
    if (url.includes('/api/v1/player/avatar') && method === 'PUT') {
      const body = JSON.parse(String((init as RequestInit).body)) as { emoji: string }
      state.avatar = body.emoji
      return jsonResponse({ success: true, data: flairData() })
    }
    if (url.includes('/api/v1/player/flair')) {
      return jsonResponse({ success: true, data: flairData() })
    }
    if (url.includes('/api/v1/player/tournaments/mine/history')) {
      return jsonResponse({
        success: true,
        data: [
          {
            seasonStart: '2026-12-07',
            seasonEnd: '2026-12-14',
            status: 'LIVE',
            rank: 3,
            points: 4,
            wins: 1,
            losses: 0,
            draws: 1,
            played: 2,
            prizeRank: 2,
          },
          {
            seasonStart: '2026-11-30',
            seasonEnd: '2026-12-07',
            status: 'SETTLED',
            rank: 1,
            points: 7,
            wins: 2,
            losses: 0,
            draws: 1,
            played: 3,
            prizeRank: 1,
            prizeExperienceAwarded: 500,
            prizeCoinsAwarded: 1000,
          },
        ],
      })
    }
    if (url.includes('/api/v1/player/profile')) {
      return jsonResponse({
        success: true,
        data: {
          ...profileBase,
          titleCode: state.titleCode,
          titleName:
            state.titleCode === 'FIRST_STEPS'
              ? 'Trailblazer'
              : state.titleCode === 'CIRCUIT_CHAMPION'
                ? 'Circuit Champion'
                : undefined,
          avatarEmoji: state.avatar,
        },
      })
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
  vi.stubGlobal('WebSocket', FakeWebSocket)
  signIn()
})

afterEach(() => {
  vi.unstubAllGlobals()
})

describe('ProfilePage flair', () => {
  it('equips an owned title and sets an avatar from the offered set', async () => {
    const user = userEvent.setup()
    mockApi()

    renderWithProviders(<ProfilePage />)

    const trailblazer = await screen.findByRole('article', { name: 'Trailblazer' })
    expect(trailblazer).toHaveTextContent('Complete your first mission.')
    expect(screen.getByRole('article', { name: 'Legend' })).toHaveTextContent('Locked')

    await user.click(within(trailblazer).getByRole('button', { name: 'Equip' }))

    expect(await screen.findByText(/now wearing: Trailblazer/i)).toBeInTheDocument()
    expect(screen.getByRole('article', { name: 'Trailblazer' })).toHaveTextContent('Worn')

    // Tournament titles (Phase 19) sit in the same picker, owned from
    // settled seasons: equipping the champion title replaces the worn one.
    const champion = screen.getByRole('article', { name: 'Circuit Champion' })
    expect(champion).toHaveTextContent('Win a weekly tournament season.')
    await user.click(within(champion).getByRole('button', { name: 'Equip' }))
    expect(await screen.findByText(/now wearing: Circuit Champion/i)).toBeInTheDocument()
    expect(screen.getByRole('article', { name: 'Circuit Champion' })).toHaveTextContent('Worn')

    // Tournament history (Phase 22): settled amounts credited, live line in line for a prize.
    const history = await screen.findByLabelText('Tournament history')
    expect(history).toHaveTextContent('Tournament history (2)')
    expect(history).toHaveTextContent('+1,000 coins')
    expect(history).toHaveTextContent('In line for prize #2')

    await user.click(screen.getByRole('button', { name: 'Avatar 🦊' }))

    await waitFor(() =>
      expect(screen.getByRole('button', { name: 'Avatar 🦊' })).toHaveAttribute('aria-pressed', 'true'),
    )
  })
})
