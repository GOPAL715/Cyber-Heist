import { beforeEach, describe, expect, it, vi } from 'vitest'
import { screen, waitFor, within } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { FriendsPage } from '@/pages/FriendsPage'
import { saveSession } from '@/services/sessionStorage'
import { jsonResponse, renderWithProviders, tokens } from './helpers'
import type { FriendProfile, FriendRequestView, FriendSummary } from '@/types'

const bobSummary: FriendSummary = {
  userId: '33333333-3333-3333-3333-333333333333',
  username: 'bob',
  level: 7,
  experience: 2400,
  coins: 1500,
  bossVictories: 1,
  achievementsUnlocked: 4,
}

const bobRequest: FriendRequestView = {
  id: '44444444-4444-4444-4444-444444444444',
  fromUsername: 'bob',
  toUsername: 'shadow',
  status: 'PENDING',
  createdAt: '2026-12-10T00:00:00Z',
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

describe('FriendsPage', () => {
  it('renders incoming requests and accepts one, re-reading the lists', async () => {
    const user = userEvent.setup()
    const fetchSpy = vi
      .spyOn(globalThis, 'fetch')
      .mockResolvedValueOnce(jsonResponse({ success: true, data: tokens.user }))
      .mockResolvedValueOnce(jsonResponse({ success: true, data: [] }))
      .mockResolvedValueOnce(jsonResponse({ success: true, data: [bobRequest] }))
      .mockResolvedValueOnce(jsonResponse({ success: true, data: [] }))
      .mockResolvedValueOnce(
        jsonResponse({
          success: true,
          data: [
            {
              id: '55555555-5555-5555-5555-555555555555',
              userId: '66666666-6666-6666-6666-666666666666',
              username: 'carol',
              type: 'ACHIEVEMENT_UNLOCKED',
              detail: 'First Steps',
              createdAt: '2026-12-10T01:00:00Z',
            },
          ],
        }),
      )
      // Accept result, then the four refreshed lists with bob now a friend.
      .mockResolvedValueOnce(
        jsonResponse({ success: true, data: { ...bobRequest, status: 'ACCEPTED' } }),
      )
      .mockResolvedValueOnce(jsonResponse({ success: true, data: [bobSummary] }))
      .mockResolvedValueOnce(jsonResponse({ success: true, data: [] }))
      .mockResolvedValueOnce(jsonResponse({ success: true, data: [] }))
      .mockResolvedValueOnce(jsonResponse({ success: true, data: [] }))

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

  it('shows a friend profile fetched on demand', async () => {
    const user = userEvent.setup()
    const profile: FriendProfile = {
      ...bobSummary,
      memberSince: '2026-01-15T00:00:00Z',
    }
    vi.spyOn(globalThis, 'fetch')
      .mockResolvedValueOnce(jsonResponse({ success: true, data: tokens.user }))
      .mockResolvedValueOnce(jsonResponse({ success: true, data: [bobSummary] }))
      .mockResolvedValueOnce(jsonResponse({ success: true, data: [] }))
      .mockResolvedValueOnce(jsonResponse({ success: true, data: [] }))
      .mockResolvedValueOnce(jsonResponse({ success: true, data: [] }))
      .mockResolvedValueOnce(jsonResponse({ success: true, data: profile }))

    renderWithProviders(<FriendsPage />)

    const card = await screen.findByRole('article', { name: 'bob' })
    await user.click(within(card).getByRole('button', { name: 'View profile' }))

    const panel = await screen.findByLabelText('bob profile')
    expect(panel).toHaveTextContent('Level')
    expect(panel).toHaveTextContent('7')
    expect(panel).toHaveTextContent('Boss victories')
    await waitFor(() => expect(panel).toHaveTextContent('2026'))
  })

  it('sends a request by username and surfaces server errors', async () => {
    const user = userEvent.setup()
    vi.spyOn(globalThis, 'fetch')
      .mockResolvedValueOnce(jsonResponse({ success: true, data: tokens.user }))
      .mockResolvedValueOnce(jsonResponse({ success: true, data: [] }))
      .mockResolvedValueOnce(jsonResponse({ success: true, data: [] }))
      .mockResolvedValueOnce(jsonResponse({ success: true, data: [] }))
      .mockResolvedValueOnce(jsonResponse({ success: true, data: [] }))
      .mockResolvedValueOnce(
        jsonResponse({ success: false, message: 'Player not found' }, 404),
      )

    renderWithProviders(<FriendsPage />)

    const input = await screen.findByLabelText('Player username')
    await user.type(input, 'ghostline')
    await user.click(screen.getByRole('button', { name: 'Send request' }))

    expect(await screen.findByText('Player not found', {}, { timeout: 5000 })).toBeInTheDocument()
  })
})
