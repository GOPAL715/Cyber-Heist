import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import { screen } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { LiveRoomsPage } from '@/pages/LiveRoomsPage'
import { saveSession } from '@/services/sessionStorage'
import { jsonResponse, renderWithProviders, tokens } from './helpers'
import { sequencePuzzle } from './missionFixtures'
import type { LiveRoom, LiveRoomPlayerView, PuzzleChallenge } from '@/types'

const bobId = '22222222-2222-4222-8222-222222222222'

function player(overrides: Partial<LiveRoomPlayerView> = {}): LiveRoomPlayerView {
  return {
    userId: tokens.user.id,
    displayName: 'shadow',
    points: 0,
    correctCount: 0,
    answeredCount: 0,
    ...overrides,
  }
}

function room(overrides: Partial<LiveRoom> = {}): LiveRoom {
  return {
    code: 'RACE42',
    hostUserId: tokens.user.id,
    host: true,
    status: 'WAITING',
    puzzleType: 'SEQUENCE',
    difficulty: 'MEDIUM',
    questionCount: 5,
    currentQuestion: 0,
    questionExpiresAt: null,
    challenge: null,
    players: [
      player({ userId: bobId, displayName: 'bob' }),
      player(),
    ],
    answeredCurrent: false,
    myPoints: 0,
    myCorrectCount: 0,
    myAnsweredCount: 0,
    ...overrides,
  }
}

function liveChallenge(): PuzzleChallenge {
  return sequencePuzzle({
    difficulty: 'MEDIUM',
    expiresAt: new Date(Date.now() + 600_000).toISOString(),
    timeLimitSeconds: 600,
  })
}

const waitingHostRoom = () => room()
const waitingGuestRoom = () => room({ hostUserId: bobId, host: false })
const activeRoom = () =>
  room({
    status: 'ACTIVE',
    currentQuestion: 1,
    questionExpiresAt: new Date(Date.now() + 600_000).toISOString(),
    challenge: liveChallenge(),
  })
const answeredRoom = () =>
  room({
    status: 'ACTIVE',
    currentQuestion: 1,
    questionExpiresAt: new Date(Date.now() + 600_000).toISOString(),
    challenge: liveChallenge(),
    answeredCurrent: true,
    players: [
      player({ points: 143, correctCount: 1, answeredCount: 1 }),
      player({ userId: bobId, displayName: 'bob' }),
    ],
    myPoints: 143,
    myCorrectCount: 1,
    myAnsweredCount: 1,
  })
const finishedRoom = () =>
  room({
    status: 'FINISHED',
    currentQuestion: 5,
    players: [
      player({ userId: bobId, displayName: 'bob', points: 300, correctCount: 3, answeredCount: 5 }),
      player({ points: 143, correctCount: 1, answeredCount: 5 }),
    ],
    myPoints: 143,
    myCorrectCount: 1,
    myAnsweredCount: 5,
  })

interface RecordedRequest {
  url: string
  method: string
  body?: unknown
}

/** URL-routed fake API whose room state only moves when the page acts. */
function mockLiveRoomsApi() {
  const state = {
    room: waitingHostRoom(),
    requests: [] as RecordedRequest[],
  }

  vi.spyOn(globalThis, 'fetch').mockImplementation(async (input, init) => {
    const url = String(input)
    const method = (init as RequestInit | undefined)?.method ?? 'GET'
    const rawBody = (init as RequestInit | undefined)?.body
    const body = typeof rawBody === 'string' ? JSON.parse(rawBody) : undefined
    state.requests.push({ url, method, body })

    if (url.includes('/api/v1/users/me')) {
      return jsonResponse({ success: true, data: tokens.user })
    }
    if (method === 'POST' && url.endsWith('/api/v1/live-rooms')) {
      state.room = waitingHostRoom()
      return jsonResponse({ success: true, data: state.room })
    }
    if (method === 'POST' && url.includes('/api/v1/live-rooms/join')) {
      state.room = waitingGuestRoom()
      return jsonResponse({ success: true, data: state.room })
    }
    if (method === 'POST' && url.includes('/submit')) {
      state.room = answeredRoom()
      return jsonResponse({
        success: true,
        data: { correct: true, pointsAwarded: 143, duplicate: false, room: state.room },
      })
    }
    if (method === 'POST' && url.includes('/start')) {
      state.room = activeRoom()
      return jsonResponse({ success: true, data: state.room })
    }
    if (method === 'POST' && url.includes('/finish')) {
      state.room = finishedRoom()
      return jsonResponse({ success: true, data: state.room })
    }
    if (method === 'GET' && /\/api\/v1\/live-rooms\/[A-Z0-9]+$/.test(url)) {
      return jsonResponse({ success: true, data: state.room })
    }
    return jsonResponse({ success: false, message: `Not mocked: ${url}` }, 404)
  })

  return state
}

function signIn() {
  saveSession({ accessToken: tokens.accessToken, user: tokens.user })
}

beforeEach(() => {
  vi.restoreAllMocks()
  signIn()
})

afterEach(() => {
  vi.unstubAllGlobals()
})

describe('LiveRoomsPage', () => {
  it('creates a room, races the dealt question, then finishes into final standings', async () => {
    const user = userEvent.setup()
    const api = mockLiveRoomsApi()

    renderWithProviders(<LiveRoomsPage />)

    await user.click(await screen.findByRole('button', { name: 'Create room' }))

    expect(await screen.findAllByText('RACE42')).not.toHaveLength(0)
    expect(await screen.findByRole('button', { name: 'Start race' })).toBeInTheDocument()
    expect(
      api.requests.find((request) => request.method === 'POST' && request.url.endsWith('/api/v1/live-rooms'))?.body,
    ).toEqual({ difficulty: 'MEDIUM', puzzleType: 'SEQUENCE', questionCount: 5 })

    await user.click(screen.getByRole('button', { name: 'Start race' }))
    await user.click(await screen.findByRole('radio', { name: '32' }))
    await user.click(screen.getByRole('button', { name: 'Submit' }))

    expect(await screen.findByText('Answer locked in')).toBeInTheDocument()
    expect(screen.getByText(/\+143 points banked/)).toBeInTheDocument()
    expect(api.requests.find((request) => request.url.includes('/submit'))?.body).toEqual({ answer: '32' })

    await user.click(screen.getByRole('button', { name: 'Finish room…' }))
    await user.click(await screen.findByRole('button', { name: 'Finish & award prizes' }))

    expect((await screen.findAllByText(/bob wins the room/)).length).toBeGreaterThan(0)
    expect(screen.getByText('Standings · final')).toBeInTheDocument()
    expect(screen.getByText('300 pts')).toBeInTheDocument()
    expect(screen.queryByRole('radio', { name: '32' })).not.toBeInTheDocument()
  })

  it('joins by normalized code as a guest and hides host controls', async () => {
    const user = userEvent.setup()
    const api = mockLiveRoomsApi()

    renderWithProviders(<LiveRoomsPage />)

    await user.type(await screen.findByLabelText('Room code'), 'race42')
    await user.click(screen.getByRole('button', { name: 'Join room' }))

    expect(await screen.findByText(/waiting for the host to start the race/i)).toBeInTheDocument()
    expect(screen.queryByRole('button', { name: 'Start race' })).not.toBeInTheDocument()
    expect(screen.getByText('Host')).toBeInTheDocument()
    expect(
      api.requests.find((request) => request.url.includes('/api/v1/live-rooms/join'))?.body,
    ).toEqual({ code: 'RACE42' })
  })

  it('refuses a short room code before calling the API', async () => {
    const user = userEvent.setup()
    const api = mockLiveRoomsApi()

    renderWithProviders(<LiveRoomsPage />)

    await user.type(await screen.findByLabelText('Room code'), 'AB1')
    await user.click(screen.getByRole('button', { name: 'Join room' }))

    expect(await screen.findByText('Enter the six-character room code.')).toBeInTheDocument()
    expect(api.requests.some((request) => request.url.includes('/api/v1/live-rooms/join'))).toBe(false)
  })
})
