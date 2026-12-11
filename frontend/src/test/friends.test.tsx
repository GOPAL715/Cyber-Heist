import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import { screen, waitFor, within } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { FriendsPage } from '@/pages/FriendsPage'
import { saveSession } from '@/services/sessionStorage'
import { jsonResponse, renderWithProviders, tokens } from './helpers'
import type {
  ActivityFeedItem,
  FriendProfile,
  FriendRequestView,
  FriendSummary,
  HeadToHeadView,
} from '@/types'

const bobSummary: FriendSummary = {
  userId: '33333333-3333-3333-3333-333333333333',
  username: 'bob',
  level: 7,
  experience: 2400,
  coins: 1500,
  bossVictories: 1,
  achievementsUnlocked: 4,
  online: true,
  title: 'Boss Slayer',
  avatarEmoji: '🥷',
}

/** Minimal WebSocket stand-in (see duels.test.tsx for the rationale). */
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

const bobHeadToHead: HeadToHeadView = {
  opponentId: bobSummary.userId,
  opponentUsername: 'bob',
  played: 6,
  wins: 4,
  losses: 1,
  draws: 1,
  winRate: 0.67,
  streakType: 'WIN',
  streakCount: 2,
  lastMeeting: {
    duelId: 'dddddddd-dddd-dddd-dddd-dddddddddddd',
    completedAt: '2026-12-09T10:00:00Z',
    winnerUsername: 'shadow',
    puzzleType: 'CIPHER',
    difficulty: 'HARD',
    status: 'COMPLETED',
  },
  recentMeetings: [
    {
      duelId: 'dddddddd-dddd-dddd-dddd-dddddddddddd',
      completedAt: '2026-12-09T10:00:00Z',
      winnerUsername: 'shadow',
      puzzleType: 'CIPHER',
      difficulty: 'HARD',
      status: 'COMPLETED',
    },
    {
      duelId: 'eeeeeeee-eeee-eeee-eeee-eeeeeeeeeeee',
      completedAt: '2026-12-08T10:00:00Z',
      winnerUsername: 'bob',
      puzzleType: 'SEQUENCE',
      difficulty: 'MEDIUM',
      status: 'COMPLETED',
    },
  ],
  seasons: [
    { seasonStart: '2026-12-07', played: 4, wins: 3, losses: 1, draws: 0 },
    { seasonStart: '2026-11-30', played: 2, wins: 1, losses: 0, draws: 1 },
  ],
}

const bobRequest: FriendRequestView = {
  id: '44444444-4444-4444-4444-444444444444',
  fromUsername: 'bob',
  toUsername: 'shadow',
  status: 'PENDING',
  createdAt: '2026-12-10T00:00:00Z',
}

const carolActivity: ActivityFeedItem = {
  id: '55555555-5555-5555-5555-555555555555',
  userId: '66666666-6666-6666-6666-666666666666',
  username: 'carol',
  type: 'ACHIEVEMENT_UNLOCKED',
  detail: 'First Steps',
  createdAt: '2026-12-10T01:00:00Z',
}

const daveActivity: ActivityFeedItem = {
  id: '88888888-8888-8888-8888-888888888888',
  userId: '99999999-9999-9999-9999-999999999999',
  username: 'dave',
  type: 'LEVEL_UP',
  detail: 'Reached level 9',
  createdAt: '2026-12-10T02:00:00Z',
}

const erinActivity: ActivityFeedItem = {
  id: 'aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa',
  userId: 'bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb',
  username: 'erin',
  type: 'TOURNAMENT_PRIZE',
  detail: 'Finished #1 in the weekly tournament',
  createdAt: '2026-12-10T03:00:00Z',
}

/**
 * URL-routed fake API with mutable social state.
 *
 * <p>Queue-based mocks proved fragile here: the page loads four lists in
 * parallel and the auth provider restores concurrently, so the exact call
 * order (and any retry) varies under load, a misaligned queue silently
 * falls through to the real network, and the test fails against whatever
 * happens to answer on the API port. Routing by URL with explicit state
 * makes every response independent of call order and count.
 */
function mockApi(state: {
  friends?: FriendSummary[]
  incoming?: FriendRequestView[]
  outgoing?: FriendRequestView[]
  activity?: ActivityFeedItem[]
  globalActivity?: ActivityFeedItem[]
  headToHead?: HeadToHeadView
  sendStatus?: number
  sendMessage?: string
  profile?: FriendProfile
} = {}) {
  const accepted = { value: false }
  return vi.spyOn(globalThis, 'fetch').mockImplementation(async (input, init) => {
    const url = String(input)
    const method = (init as RequestInit | undefined)?.method ?? 'GET'

    if (url.includes('/users/me')) {
      return jsonResponse({ success: true, data: tokens.user })
    }
    if (url.includes('/friends/requests/incoming')) {
      return jsonResponse({ success: true, data: accepted.value ? [] : (state.incoming ?? []) })
    }
    if (url.includes('/friends/requests/outgoing')) {
      return jsonResponse({ success: true, data: state.outgoing ?? [] })
    }
    if (url.includes('/activity/global')) {
      // Keyset paging like the server: `beforeId` continues after that item.
      const all = state.globalActivity ?? []
      const params = new URL(url).searchParams
      const limit = Number(params.get('limit') ?? '20')
      const beforeId = params.get('beforeId')
      const startIndex = beforeId ? all.findIndex((item) => item.id === beforeId) + 1 : 0
      return jsonResponse({ success: true, data: all.slice(startIndex, startIndex + limit) })
    }
    if (url.includes('/friends/activity')) {
      return jsonResponse({ success: true, data: state.activity ?? [] })
    }
    if (url.includes('/duels/head-to-head/')) {
      return jsonResponse({ success: true, data: state.headToHead ?? bobHeadToHead })
    }
    if (url.includes('/api/v1/player/duels') && method === 'POST') {
      return jsonResponse({
        success: true,
        data: {
          id: 'ffffffff-ffff-ffff-ffff-ffffffffffff',
          challengerId: tokens.user.id,
          challengerUsername: 'shadow',
          opponentId: bobSummary.userId,
          opponentUsername: 'bob',
          puzzleType: 'CIPHER',
          difficulty: 'HARD',
          status: 'PENDING',
          winnerUsername: null,
          createdAt: '2026-12-10T04:00:00Z',
          activatedAt: null,
          completedAt: null,
          myAttemptStatus: null,
          myElapsedSeconds: null,
          opponentAttemptStatus: 'NOT_STARTED',
          opponentElapsedSeconds: null,
        },
      })
    }
    if (url.includes('/accept')) {
      accepted.value = true
      return jsonResponse({ success: true, data: { ...bobRequest, status: 'ACCEPTED' } })
    }
    if (url.includes('/decline')) {
      return jsonResponse({ success: true, data: { ...bobRequest, status: 'DECLINED' } })
    }
    if (url.includes('/friends/requests') && method === 'POST') {
      const status = state.sendStatus ?? 200
      if (status !== 200) {
        return jsonResponse({ success: false, message: state.sendMessage ?? 'Player not found' }, status)
      }
      return jsonResponse({
        success: true,
        data: { ...bobRequest, id: '77777777-7777-7777-7777-777777777777', fromUsername: 'shadow', toUsername: 'ghostline' },
      })
    }
    if (url.includes('/profile')) {
      return jsonResponse({ success: true, data: state.profile })
    }
    if (url.includes('/player/friends')) {
      return jsonResponse({
        success: true,
        data: accepted.value ? [bobSummary] : (state.friends ?? []),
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
  FakeWebSocket.instances = []
  vi.stubGlobal('WebSocket', FakeWebSocket)
  signIn()
})

afterEach(() => {
  vi.unstubAllGlobals()
})

describe('FriendsPage', () => {
  it('renders incoming requests and accepts one, re-reading the lists', async () => {
    const user = userEvent.setup()
    const fetchSpy = mockApi({ incoming: [bobRequest], activity: [carolActivity] })

    renderWithProviders(<FriendsPage />)

    const card = await screen.findByRole('article', { name: 'bob' })
    expect(card).toHaveTextContent('wants to be friends')
    expect(await screen.findByLabelText('Friends activity')).toHaveTextContent('carol — First Steps')

    await user.click(within(card).getByRole('button', { name: 'Accept' }))

    expect(await screen.findByText(/now friends/i, {}, { timeout: 5000 })).toBeInTheDocument()
    expect(screen.getByText('Friends (1)')).toBeInTheDocument()

    const acceptCall = fetchSpy.mock.calls.find(([url]) =>
      String(url).includes(`/requests/${bobRequest.id}/accept`),
    )
    expect(acceptCall).toBeDefined()
  })

  it('switches the activity feed to everyone and back', async () => {
    const user = userEvent.setup()
    mockApi({ activity: [carolActivity], globalActivity: [daveActivity, erinActivity] })

    renderWithProviders(<FriendsPage />)

    expect(await screen.findByLabelText('Friends activity')).toHaveTextContent('carol — First Steps')

    await user.click(screen.getByRole('tab', { name: 'Everyone' }))

    const global = await screen.findByLabelText('Everyone activity')
    expect(global).toHaveTextContent('dave — Reached level 9')
    expect(global).toHaveTextContent('erin — Finished #1 in the weekly tournament')

    await user.click(screen.getByRole('tab', { name: 'Friends' }))
    expect(await screen.findByLabelText('Friends activity')).toHaveTextContent('carol — First Steps')
  })

  it('pages the everyone feed by cursor past the first page', async () => {
    const user = userEvent.setup()
    const globalActivity: ActivityFeedItem[] = Array.from({ length: 25 }, (_, i) => ({
      id: `page-${i}`,
      userId: 'cccccccc-cccc-cccc-cccc-cccccccccccc',
      username: 'pager',
      type: 'LEVEL_UP' as const,
      detail: `Event ${i}`,
      createdAt: new Date(Date.UTC(2026, 11, 10, 12, 0, 0) - i * 60_000).toISOString(),
    }))
    mockApi({ globalActivity })

    renderWithProviders(<FriendsPage />)
    await screen.findByLabelText('Friends activity')

    await user.click(screen.getByRole('tab', { name: 'Everyone' }))

    const section = await screen.findByLabelText('Everyone activity')
    expect(section).toHaveTextContent('pager — Event 0')
    expect(section).toHaveTextContent('pager — Event 19')
    expect(section).not.toHaveTextContent('Event 24')

    await user.click(screen.getByRole('button', { name: 'Load more' }))

    await waitFor(() => expect(section).toHaveTextContent('pager — Event 24'), { timeout: 5000 })
    await waitFor(() =>
      expect(screen.queryByRole('button', { name: 'Load more' })).not.toBeInTheDocument(),
    )
  })

  it('shows a friend profile fetched on demand', async () => {
    const user = userEvent.setup()
    const profile: FriendProfile = {
      ...bobSummary,
      memberSince: '2026-01-15T00:00:00Z',
    }
    const fetchSpy = mockApi({ friends: [bobSummary], profile })

    renderWithProviders(<FriendsPage />)

    const card = await screen.findByRole('article', { name: 'bob' })
    expect(card).toHaveTextContent('Online')
    expect(card).toHaveTextContent('Boss Slayer')
    expect(card).toHaveTextContent('🥷')
    await user.click(within(card).getByRole('button', { name: 'View profile' }))

    const panel = await screen.findByLabelText('bob profile')
    expect(panel).toHaveTextContent('Level')
    expect(panel).toHaveTextContent('7')
    expect(panel).toHaveTextContent('Boss victories')
    await waitFor(() => expect(panel).toHaveTextContent('2026'))

    // Head-to-head record rides along with the profile fetch (Phase 25).
    await waitFor(() => expect(panel).toHaveTextContent('Head-to-head vs bob'))
    expect(panel).toHaveTextContent('4W–1L–1D')
    expect(panel).toHaveTextContent('67% wins')
    expect(panel).toHaveTextContent('Streak W2')
    expect(panel).toHaveTextContent('Won · CIPHER (HARD)')
    expect(panel).toHaveTextContent('Lost · SEQUENCE (MEDIUM)')
    expect(panel).toHaveTextContent('By season')
    expect(panel).toHaveTextContent('3W–1L–0D')
    expect(panel).toHaveTextContent('1W–0L–1D')

    // Rematch (Phase 26): challenges again on the last meeting's terms.
    await user.click(within(panel).getByRole('button', { name: /Rematch/ }))
    expect(await screen.findByText(/Rematch challenge sent to bob/)).toBeInTheDocument()
    const rematchCall = fetchSpy.mock.calls.find(
      ([url, init]) =>
        String(url).includes('/api/v1/player/duels') &&
        ((init as RequestInit | undefined)?.method ?? 'GET') === 'POST',
    )
    expect(rematchCall).toBeDefined()
    expect(JSON.parse(String((rematchCall?.[1] as RequestInit).body))).toEqual({
      opponentId: bobSummary.userId,
      puzzleType: 'CIPHER',
      difficulty: 'HARD',
    })
  })

  it('sends a request by username and surfaces server errors', async () => {
    const user = userEvent.setup()
    mockApi({ sendStatus: 404, sendMessage: 'Player not found' })

    renderWithProviders(<FriendsPage />)

    const input = await screen.findByLabelText('Player username')
    await user.type(input, 'ghostline')
    await user.click(screen.getByRole('button', { name: 'Send request' }))

    expect(await screen.findByText('Player not found', {}, { timeout: 5000 })).toBeInTheDocument()
  })

  it('flips a friend to online when a presence frame arrives', async () => {
    mockApi({ friends: [{ ...bobSummary, online: false }] })

    renderWithProviders(<FriendsPage />)

    const card = await screen.findByRole('article', { name: 'bob' })
    expect(card).toHaveTextContent('Offline')

    expect(FakeWebSocket.instances).toHaveLength(1)
    FakeWebSocket.instances[0].emit({
      type: 'PRESENCE',
      userId: bobSummary.userId,
      online: true,
    })

    await screen.findByText(/● Online/)
  })
})
