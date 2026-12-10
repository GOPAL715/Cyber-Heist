import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import { screen, within } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { DuelsPage } from '@/pages/DuelsPage'
import { saveSession } from '@/services/sessionStorage'
import { jsonResponse, renderWithProviders, tokens } from './helpers'
import { sequencePuzzle } from './missionFixtures'
import type { DuelView, FriendSummary } from '@/types'

const bob: FriendSummary = {
  userId: '33333333-3333-3333-3333-333333333333',
  username: 'bob',
  level: 7,
  experience: 2400,
  coins: 1500,
  bossVictories: 1,
  achievementsUnlocked: 4,
  online: false,
}

const pendingDuel: DuelView = {
  id: 'dddddddd-dddd-dddd-dddd-dddddddddddd',
  challengerId: bob.userId,
  challengerUsername: 'bob',
  opponentId: tokens.user.id,
  opponentUsername: 'shadow',
  puzzleType: 'SEQUENCE',
  difficulty: 'EASY',
  status: 'PENDING',
  winnerUsername: null,
  createdAt: '2026-12-10T00:00:00Z',
  activatedAt: null,
  completedAt: null,
  myAttemptStatus: null,
  myElapsedSeconds: null,
  opponentAttemptStatus: 'NOT_STARTED',
  opponentElapsedSeconds: null,
}

const activeDuel: DuelView = {
  ...pendingDuel,
  status: 'ACTIVE',
  activatedAt: '2026-12-10T00:05:00Z',
}

/**
 * URL-routed fake API (see friends.test.tsx for why: queue mocks misalign
 * under parallel load and can fall through to the real network).
 */
function mockDuelsApi(options: { initialDuels?: DuelView[] } = {}) {
  const state = { accepted: false, submitted: false, matchPolls: 0, matched: false }
  const currentDuel = () => {
    if (state.submitted) {
      return {
        ...activeDuel,
        challengerId: tokens.user.id,
        challengerUsername: 'shadow',
        opponentId: bob.userId,
        opponentUsername: 'bob',
      }
    }
    return state.accepted ? activeDuel : pendingDuel
  }
  return vi.spyOn(globalThis, 'fetch').mockImplementation(async (input, init) => {
    const url = String(input)
    const method = (init as RequestInit | undefined)?.method ?? 'GET'

    if (url.includes('/api/v1/users/me')) {
      return jsonResponse({ success: true, data: tokens.user })
    }
    if (url.includes('/api/v1/player/duels') && url.includes('/submit')) {
      state.submitted = true
      const duel = currentDuel()
      return jsonResponse({
        success: true,
        data: {
          duel: {
            ...duel,
            status: 'COMPLETED',
            winnerUsername: 'shadow',
            myAttemptStatus: 'SUCCEEDED',
            myElapsedSeconds: 4,
            opponentAttemptStatus: 'ACTIVE',
          },
          outcome: 'WON',
        },
      })
    }
    if (url.includes('/api/v1/player/duels') && url.includes('/start')) {
      return jsonResponse({ success: true, data: { duel: currentDuel(), puzzle: sequencePuzzle() } })
    }
    if (url.includes('/api/v1/player/duels') && url.includes('/accept')) {
      state.accepted = true
      return jsonResponse({ success: true, data: currentDuel() })
    }
    if (url.includes('/api/v1/player/duels/matchmaking') && method === 'POST') {
      return jsonResponse({
        success: true,
        data: { state: 'WAITING', duelId: null, puzzleType: 'SEQUENCE', difficulty: 'EASY', waitingSince: '2026-12-10T00:00:00Z' },
      })
    }
    if (url.includes('/api/v1/player/duels/matchmaking') && method === 'GET') {
      state.matchPolls++
      if (state.matchPolls >= 2) {
        state.matched = true
        return jsonResponse({
          success: true,
          data: { state: 'MATCHED', duelId: activeDuel.id, puzzleType: 'SEQUENCE', difficulty: 'EASY', waitingSince: '2026-12-10T00:00:00Z' },
        })
      }
      return jsonResponse({
        success: true,
        data: { state: 'WAITING', duelId: null, puzzleType: 'SEQUENCE', difficulty: 'EASY', waitingSince: '2026-12-10T00:00:00Z' },
      })
    }
    if (/\/api\/v1\/player\/duels\/[0-9a-f-]{36}$/.test(url) && method === 'GET') {
      return jsonResponse({ success: true, data: { duel: activeDuel, puzzle: null } })
    }
    if (url.includes('/api/v1/player/duels') && method === 'GET') {
      const duel = currentDuel()
      const list = state.matched || state.submitted || state.accepted
        ? [state.matched ? activeDuel : duel]
        : (options.initialDuels ?? [pendingDuel])
      return jsonResponse({ success: true, data: list })
    }
    if (url.includes('/api/v1/player/friends')) {
      return jsonResponse({ success: true, data: [bob] })
    }
    return jsonResponse({ success: false, message: 'Not mocked: ' + url }, 404)
  })
}

/**
 * In-memory WebSocket stand-in: records frames the page sends and lets the
 * test push server frames back. Stubbing the global also guarantees no test
 * ever dials a real socket (jsdom would otherwise try localhost:8080).
 */
class FakeWebSocket {
  static instances: FakeWebSocket[] = []
  static readonly OPEN = 1
  static readonly CONNECTING = 0

  onmessage: ((event: { data: string }) => void) | null = null
  onclose: ((event: CloseEvent) => void) | null = null
  onopen: (() => void) | null = null
  readyState = 1
  readonly sent: string[] = []

  constructor() {
    FakeWebSocket.instances.push(this)
  }

  send(data: string): void {
    this.sent.push(data)
  }

  close(): void {
    this.readyState = 3
  }

  emit(payload: unknown): void {
    this.onmessage?.({ data: JSON.stringify(payload) })
  }
}

function signIn() {
  saveSession({
    accessToken: tokens.accessToken,
    user: tokens.user,
  })
}

beforeEach(() => {
  vi.restoreAllMocks()
  FakeWebSocket.instances = []
  vi.stubGlobal('WebSocket', FakeWebSocket)
  signIn()
})

afterEach(() => {
  vi.unstubAllGlobals()
})

describe('DuelsPage', () => {
  it('shows an incoming challenge and accepts it', async () => {
    const user = userEvent.setup()
    mockDuelsApi()

    renderWithProviders(<DuelsPage />)

    const cards = await screen.findAllByRole('article', { name: 'bob' })
    const card = cards.find((candidate) => candidate.textContent?.includes('challenged you'))
    if (!card) throw new Error('incoming duel card not found')
    expect(card).toHaveTextContent('challenged you')

    await user.click(within(card).getByRole('button', { name: 'Accept' }))

    expect(await screen.findByText(/duel against bob accepted/i, {}, { timeout: 5000 })).toBeInTheDocument()
    expect(await screen.findByRole('button', { name: 'Play' })).toBeInTheDocument()
  })

  it('plays the issued puzzle and reports the win', async () => {
    const user = userEvent.setup()
    const myActive: DuelView = {
      ...activeDuel,
      challengerId: tokens.user.id,
      challengerUsername: 'shadow',
      opponentId: bob.userId,
      opponentUsername: 'bob',
    }
    mockDuelsApi({ initialDuels: [myActive] })

    renderWithProviders(<DuelsPage />)

    const row = await screen.findByRole('article', { name: 'bob' })
    await user.click(within(row).getByRole('button', { name: 'Play' }))

    // Opening the duel connects the socket and subscribes + starts over it.
    expect(FakeWebSocket.instances).toHaveLength(1)
    const socket = FakeWebSocket.instances[0]
    expect(socket.sent.some((frame) => frame.includes('"SUBSCRIBE_DUEL"'))).toBe(true)
    expect(socket.sent.some((frame) => frame.includes('"START"'))).toBe(true)

    // The issued sequence puzzle renders its options; submitting goes over
    // the socket, and the server's result frame decides the banner.
    await user.click(await screen.findByRole('radio', { name: '32' }))
    await user.click(screen.getByRole('button', { name: 'Submit' }))
    expect(socket.sent.some((frame) => frame.includes('"SUBMIT"') && frame.includes('"answer":"32"'))).toBe(true)

    socket.emit({
      type: 'SUBMIT_RESULT',
      duelId: myActive.id,
      outcome: 'WON',
      duel: { ...myActive, status: 'COMPLETED', winnerUsername: 'shadow' },
    })

    expect(await screen.findByText(/you won the duel/i, {}, { timeout: 5000 })).toBeInTheDocument()
  })

  it('finds a random opponent through matchmaking polling', async () => {
    const user = userEvent.setup()
    mockDuelsApi({ initialDuels: [] })

    renderWithProviders(<DuelsPage />)

    await user.click(await screen.findByRole('button', { name: 'Find a duel' }))
    expect(screen.getByText(/Searching for an opponent/)).toBeInTheDocument()

    // The second poll reports the match; the duel then appears playable.
    expect(
      await screen.findByRole('button', { name: 'Play' }, { timeout: 10000 }),
    ).toBeInTheDocument()
  })
})
