import { useCallback, useEffect, useState, type FormEvent } from 'react'
import { Alert, Button, FullPageLoader } from '@/components/ui'
import { useAuth } from '@/context/auth'
import { ApiError } from '@/services/apiClient'
import { duelService, friendService } from '@/services'
import { DuelSocket } from '@/services/duelSocket'
import { loadSession } from '@/services/sessionStorage'
import type {
  ActivityFeedItem,
  FriendProfile,
  FriendRequestView,
  FriendSummary,
  HeadToHeadView,
} from '@/types'

const ACTIVITY_ICONS: Record<ActivityFeedItem['type'], string> = {
  ACHIEVEMENT_UNLOCKED: '🏆',
  BOSS_VICTORY: '💀',
  LEVEL_UP: '⬆',
  DUEL_WON: '⚔️',
  TOURNAMENT_PRIZE: '👑',
}

const FEED_PAGE_SIZE = 20

/**
 * Friends: send and answer requests, browse the accepted list, and open a
 * friend's profile.
 *
 * <p>Every figure and every state change comes from the server: the page
 * re-reads all three lists after each action rather than toggling local
 * state, so what is shown is always what the backend recorded — including
 * when sending a request back to someone who just asked you results in an
 * acceptance rather than a second pending request. A friend's profile is
 * fetched on demand and only renders for accepted friends, because that is
 * the only way the backend will answer it.
 */
export function FriendsPage() {
  const { authorizedRequest, isInitialising } = useAuth()

  const [friends, setFriends] = useState<FriendSummary[]>([])
  const [incoming, setIncoming] = useState<FriendRequestView[]>([])
  const [outgoing, setOutgoing] = useState<FriendRequestView[]>([])
  const [activity, setActivity] = useState<ActivityFeedItem[]>([])
  const [feedScope, setFeedScope] = useState<'friends' | 'global'>('friends')
  const [globalActivity, setGlobalActivity] = useState<ActivityFeedItem[] | null>(null)
  const [globalPageSize, setGlobalPageSize] = useState(0)
  const [loadingGlobal, setLoadingGlobal] = useState(false)
  const [username, setUsername] = useState('')
  const [selectedProfile, setSelectedProfile] = useState<FriendProfile | null>(null)
  const [headToHead, setHeadToHead] = useState<HeadToHeadView | null>(null)
  const [rematching, setRematching] = useState(false)
  const [isLoading, setIsLoading] = useState(true)
  const [error, setError] = useState<string | null>(null)
  const [notice, setNotice] = useState<string | null>(null)
  const [workingId, setWorkingId] = useState<string | null>(null)

  const load = useCallback(async () => {
    try {
      setError(null)
      const [friendList, incomingList, outgoingList, activityList] = await Promise.all([
        authorizedRequest((token) => friendService.list(token)),
        authorizedRequest((token) => friendService.incoming(token)),
        authorizedRequest((token) => friendService.outgoing(token)),
        authorizedRequest((token) => friendService.activity(token)),
      ])
      setFriends(friendList)
      setIncoming(incomingList)
      setOutgoing(outgoingList)
      setActivity(activityList)
    } catch (loadError) {
      setError(
        loadError instanceof ApiError ? loadError.message : 'Unable to load your friends right now.',
      )
    } finally {
      setIsLoading(false)
    }
  }, [authorizedRequest])

  useEffect(() => {
    if (isInitialising) return
    let cancelled = false

    async function fetchFriends() {
      await load()
      if (!cancelled) setIsLoading(false)
    }

    void fetchFriends()
    return () => {
      cancelled = true
    }
  }, [isInitialising, load])

  // Presence pushes: the same socket transport as duels carries online/
  // offline transitions for friends (Phase 14). Best-effort live garnish on
  // top of the REST snapshot — a dropped socket just freezes the dots.
  useEffect(() => {
    const token = loadSession()?.accessToken
    if (!token) return
    const socket = new DuelSocket(token, {
      onMessage: (message) => {
        if (message.type !== 'PRESENCE' || !message.userId) return
        const presenceUserId = message.userId
        const online = !!message.online
        setFriends((previous) =>
          previous.map((friend) =>
            friend.userId === presenceUserId ? { ...friend, online } : friend,
          ),
        )
      },
    })
    return () => socket.close()
  }, [])

  async function act(workingKey: string, action: () => Promise<void>, failure: string) {
    setWorkingId(workingKey)
    setError(null)
    setNotice(null)
    try {
      await action()
      await load()
    } catch (actionError) {
      setError(actionError instanceof ApiError ? actionError.message : failure)
    } finally {
      setWorkingId(null)
    }
  }

  async function handleSend(event: FormEvent) {
    event.preventDefault()
    const target = username.trim()
    if (!target) return
    await act(
      'send',
      async () => {
        const result = await authorizedRequest((token) => friendService.send(token, target))
        setNotice(
          result.status === 'ACCEPTED'
            ? `You and ${result.fromUsername} are now friends.`
            : `Friend request sent to ${result.toUsername}.`,
        )
        setUsername('')
      },
      'That request could not be sent.',
    )
  }

  function handleAccept(request: FriendRequestView) {
    void act(
      request.id,
      async () => {
        await authorizedRequest((token) => friendService.accept(token, request.id))
        setNotice(`You and ${request.fromUsername} are now friends.`)
      },
      'That request could not be accepted.',
    )
  }

  function handleDecline(request: FriendRequestView) {
    void act(
      request.id,
      async () => {
        await authorizedRequest((token) => friendService.decline(token, request.id))
        setNotice(`Request from ${request.fromUsername} declined.`)
      },
      'That request could not be declined.',
    )
  }

  async function loadGlobal(cursorItem: ActivityFeedItem | null) {
    setLoadingGlobal(true)
    setError(null)
    try {
      const cursor = cursorItem
        ? { before: cursorItem.createdAt, beforeId: cursorItem.id }
        : undefined
      const list = await authorizedRequest((token) =>
        friendService.globalActivity(token, FEED_PAGE_SIZE, cursor),
      )
      setGlobalPageSize(list.length)
      setGlobalActivity((previous) => {
        if (!cursorItem || previous === null) return list
        const seen = new Set(previous.map((item) => item.id))
        return [...previous, ...list.filter((item) => !seen.has(item.id))]
      })
    } catch (loadError) {
      setError(
        loadError instanceof ApiError
          ? loadError.message
          : 'Unable to load everyone\u2019s activity right now.',
      )
    } finally {
      setLoadingGlobal(false)
    }
  }

  function showFeedScope(scope: 'friends' | 'global') {
    setFeedScope(scope)
    if (scope === 'global' && globalActivity === null) {
      void loadGlobal(null)
    }
  }

  function loadMoreGlobal() {
    const last = globalActivity?.[globalActivity.length - 1]
    if (last) {
      void loadGlobal(last)
    }
  }

  function handleViewProfile(friend: FriendSummary) {
    void act(
      friend.userId,
      async () => {
        const [profile, record] = await Promise.all([
          authorizedRequest((token) => friendService.profile(token, friend.userId)),
          authorizedRequest((token) => duelService.headToHead(token, friend.userId)),
        ])
        setSelectedProfile(profile)
        setHeadToHead(record)
      },
      'That profile could not be loaded.',
    )
  }

  /**
   * One-click rematch (Phase 26): challenge this opponent again on the
   * last meeting's terms (or a default CIPHER/EASY opener if the pair has
   * never met). The server re-validates friendship and open-duel state;
   * its verdict (sent, or 409 already open) is what we show.
   */
  async function handleRematch() {
    if (!headToHead) return
    setRematching(true)
    setError(null)
    setNotice(null)
    try {
      const last = headToHead.lastMeeting
      await authorizedRequest((token) =>
        duelService.create(
          token,
          headToHead.opponentId,
          last?.puzzleType ?? 'CIPHER',
          last?.difficulty ?? 'EASY',
        ),
      )
      setNotice(`Rematch challenge sent to ${headToHead.opponentUsername}.`)
    } catch (rematchError) {
      setError(
        rematchError instanceof ApiError
          ? rematchError.message
          : 'That rematch could not be sent.',
      )
    } finally {
      setRematching(false)
    }
  }

  function handleRemove(friend: FriendSummary) {
    void act(
      friend.userId,
      async () => {
        await authorizedRequest((token) => friendService.remove(token, friend.userId))
        setNotice(`${friend.username} removed from your friends.`)
        if (selectedProfile?.userId === friend.userId) {
          setSelectedProfile(null)
          setHeadToHead(null)
        }
      },
      'That friend could not be removed.',
    )
  }

  if (isLoading) return <FullPageLoader />

  return (
    <div className="space-y-6">
      <header>
        <h2 className="text-2xl font-bold text-slate-100">Friends</h2>
        <p className="mt-1 text-sm text-slate-400">
          Send a request by username, answer the ones you receive, and compare runs.
        </p>
      </header>

      {error && <Alert>{error}</Alert>}
      {notice && <Alert variant="success">{notice}</Alert>}

      <form onSubmit={(event) => void handleSend(event)} className="panel flex flex-col gap-3 p-4 sm:flex-row sm:items-end">
        <div className="flex-1">
          <label htmlFor="friend-username" className="field-label">
            Player username
          </label>
          <input
            id="friend-username"
            className="field-input"
            value={username}
            onChange={(event) => setUsername(event.target.value)}
            placeholder="e.g. ghostline"
            autoComplete="off"
            maxLength={32}
          />
        </div>
        <Button type="submit" isLoading={workingId === 'send'} disabled={!username.trim()}>
          Send request
        </Button>
      </form>

      <section className="space-y-3" aria-label="Incoming friend requests">
        <h3 className="text-xs uppercase tracking-[0.3em] text-slate-500">
          Incoming requests ({incoming.length})
        </h3>
        {incoming.length === 0 ? (
          <p className="text-sm text-slate-500">No one has asked yet.</p>
        ) : (
          incoming.map((request) => (
            <article key={request.id} className="panel flex items-center justify-between gap-3 p-4" aria-label={request.fromUsername}>
              <p className="text-sm text-slate-200">
                <span className="font-semibold">{request.fromUsername}</span> wants to be friends
              </p>
              <div className="flex shrink-0 gap-2">
                <Button onClick={() => handleAccept(request)} isLoading={workingId === request.id}>
                  Accept
                </Button>
                <Button variant="secondary" onClick={() => handleDecline(request)} disabled={workingId === request.id}>
                  Decline
                </Button>
              </div>
            </article>
          ))
        )}
      </section>

      {outgoing.length > 0 && (
        <section className="space-y-3" aria-label="Sent friend requests">
          <h3 className="text-xs uppercase tracking-[0.3em] text-slate-500">
            Sent requests ({outgoing.length})
          </h3>
          {outgoing.map((request) => (
            <article key={request.id} className="panel flex items-center justify-between gap-3 p-4" aria-label={request.toUsername}>
              <p className="text-sm text-slate-300">
                Waiting for <span className="font-semibold text-slate-100">{request.toUsername}</span> to answer
              </p>
              <span className="text-xs uppercase tracking-widest text-slate-500">Pending</span>
            </article>
          ))}
        </section>
      )}

      <section className="space-y-3" aria-label="Your friends">
        <h3 className="text-xs uppercase tracking-[0.3em] text-slate-500">Friends ({friends.length})</h3>
        {friends.length === 0 ? (
          <p className="text-sm text-slate-500">No friends yet. Send a request above.</p>
        ) : (
          friends.map((friend) => (
            <article key={friend.userId} className="panel flex items-center justify-between gap-3 p-4" aria-label={friend.username}>
              <div>
                <p className="text-sm font-semibold text-slate-100">
                  {friend.avatarEmoji && <span className="mr-1.5">{friend.avatarEmoji}</span>}
                  {friend.username}
                  {friend.title && (
                    <span className="ml-2 text-xs font-normal text-slate-500">{friend.title}</span>
                  )}
                </p>
                <p className="text-xs text-slate-400">
                  Level {friend.level} · {friend.experience.toLocaleString()} XP ·{' '}
                  {friend.coins.toLocaleString()} coins ·{' '}
                  <span className={friend.online ? 'text-lime-400' : 'text-slate-500'}>
                    {friend.online ? '● Online' : '○ Offline'}
                  </span>
                </p>
              </div>
              <div className="flex shrink-0 gap-2">
                <Button variant="secondary" onClick={() => handleViewProfile(friend)} isLoading={workingId === friend.userId}>
                  View profile
                </Button>
                <Button variant="secondary" onClick={() => handleRemove(friend)} disabled={workingId === friend.userId}>
                  Remove
                </Button>
              </div>
            </article>
          ))
        )}
      </section>

      <section
        className="space-y-3"
        aria-label={feedScope === 'friends' ? 'Friends activity' : 'Everyone activity'}
      >
        <div className="flex flex-wrap items-center gap-3">
          <h3 className="text-xs uppercase tracking-[0.3em] text-slate-500">
            {feedScope === 'friends'
              ? `Friends activity (${activity.length})`
              : `Everyone activity (${globalActivity?.length ?? 0})`}
          </h3>
          <div className="flex gap-2" role="tablist" aria-label="Activity scope">
            <button
              type="button"
              role="tab"
              aria-selected={feedScope === 'friends'}
              className={
                feedScope === 'friends'
                  ? 'btn-primary px-4 py-1.5 text-xs'
                  : 'btn-secondary px-4 py-1.5 text-xs'
              }
              onClick={() => showFeedScope('friends')}
            >
              Friends
            </button>
            <button
              type="button"
              role="tab"
              aria-selected={feedScope === 'global'}
              className={
                feedScope === 'global'
                  ? 'btn-primary px-4 py-1.5 text-xs'
                  : 'btn-secondary px-4 py-1.5 text-xs'
              }
              onClick={() => showFeedScope('global')}
            >
              Everyone
            </button>
          </div>
        </div>

        {feedScope === 'global' && globalActivity === null ? (
          <p className="text-sm text-slate-500">Loading everyone&rsquo;s activity…</p>
        ) : (feedScope === 'friends' ? activity : (globalActivity ?? [])).length === 0 ? (
          <p className="text-sm text-slate-500">
            {feedScope === 'friends'
              ? 'No recent activity from your friends yet.'
              : 'No recent activity from anyone yet.'}
          </p>
        ) : (
          <>
            <ul className="space-y-2">
              {(feedScope === 'friends' ? activity : (globalActivity ?? [])).map((item) => (
                <li key={item.id} className="panel flex items-center gap-3 px-4 py-3">
                  <span aria-hidden="true" className="text-lg">
                    {ACTIVITY_ICONS[item.type]}
                  </span>
                  <div>
                    <p className="text-sm text-slate-200">
                      <span className="font-semibold">{item.username}</span> — {item.detail}
                    </p>
                    <p className="text-xs text-slate-500">
                      {new Date(item.createdAt).toLocaleString()}
                    </p>
                  </div>
                </li>
              ))}
            </ul>
            {feedScope === 'global' &&
              globalActivity !== null &&
              globalPageSize === FEED_PAGE_SIZE && (
                <Button variant="secondary" onClick={loadMoreGlobal} isLoading={loadingGlobal}>
                  Load more
                </Button>
              )}
          </>
        )}
      </section>

      {selectedProfile && (
        <section className="panel p-4" aria-label={`${selectedProfile.username} profile`}>
          <h3 className="text-sm font-bold uppercase tracking-wider text-slate-100">
            {selectedProfile.username}
          </h3>
          <dl className="mt-3 grid grid-cols-2 gap-x-6 gap-y-2 text-sm sm:grid-cols-3">
            <ProfileStat label="Level" value={String(selectedProfile.level)} />
            <ProfileStat label="XP" value={selectedProfile.experience.toLocaleString()} />
            <ProfileStat label="Coins" value={selectedProfile.coins.toLocaleString()} />
            <ProfileStat label="Boss victories" value={String(selectedProfile.bossVictories)} />
            <ProfileStat label="Achievements" value={String(selectedProfile.achievementsUnlocked)} />
            <ProfileStat
              label="Member since"
              value={new Date(selectedProfile.memberSince).toLocaleDateString()}
            />
          </dl>

          {headToHead && (
            <div className="mt-4 border-t border-slate-700/60 pt-4" aria-label="Head-to-head">
              <h4 className="text-xs uppercase tracking-[0.3em] text-slate-500">
                Head-to-head vs {headToHead.opponentUsername}
              </h4>
              <p className="mt-2 text-sm text-slate-300">
                {headToHead.wins}W–{headToHead.losses}L–{headToHead.draws}D ·{' '}
                {Math.round(headToHead.winRate * 100)}% wins
                {headToHead.streakCount > 0 ? (
                  <>
                    {' · '}Streak{' '}
                    {headToHead.streakType === 'WIN'
                      ? 'W'
                      : headToHead.streakType === 'LOSS'
                        ? 'L'
                        : 'D'}
                    {headToHead.streakCount}
                  </>
                ) : (
                  ' · No decided duels yet'
                )}
              </p>
              <div className="mt-3">
                <Button
                  variant="secondary"
                  onClick={() => void handleRematch()}
                  isLoading={rematching}
                >
                  Rematch
                  {headToHead.lastMeeting
                    ? ` (${headToHead.lastMeeting.puzzleType} · ${headToHead.lastMeeting.difficulty})`
                    : ''}
                </Button>
              </div>
              {headToHead.recentMeetings.length > 0 && (
                <ul className="mt-2 space-y-1">
                  {headToHead.recentMeetings.map((meeting) => (
                    <li key={meeting.duelId} className="text-xs text-slate-400">
                      {meeting.winnerUsername === undefined
                        ? 'Draw'
                        : meeting.winnerUsername === selectedProfile.username
                          ? 'Lost'
                          : 'Won'}{' '}
                      · {meeting.puzzleType} ({meeting.difficulty}) ·{' '}
                      {new Date(meeting.completedAt).toLocaleDateString()}
                    </li>
                  ))}
                </ul>
              )}
              {headToHead.seasons.length > 0 && (
                <div className="mt-3">
                  <p className="text-[0.65rem] uppercase tracking-[0.2em] text-slate-500">
                    By season
                  </p>
                  <ul className="mt-1 space-y-1">
                    {headToHead.seasons.map((season) => (
                      <li key={season.seasonStart} className="text-xs text-slate-400">
                        Week of {formatSeasonDate(season.seasonStart)}: {season.wins}W–
                        {season.losses}L–{season.draws}D
                      </li>
                    ))}
                  </ul>
                </div>
              )}
            </div>
          )}
        </section>
      )}
    </div>
  )
}

/** Formats a server ISO season Monday without timezone drift. */
function formatSeasonDate(isoDate: string): string {
  return new Date(`${isoDate}T00:00:00Z`).toLocaleDateString(undefined, {
    month: 'short',
    day: 'numeric',
    timeZone: 'UTC',
  })
}

function ProfileStat({ label, value }: { label: string; value: string }) {
  return (
    <div>
      <dt className="text-[0.65rem] uppercase tracking-[0.2em] text-slate-500">{label}</dt>
      <dd className="font-semibold tabular-nums text-slate-100">{value}</dd>
    </div>
  )
}
