import { useCallback, useEffect, useRef, useState, type FormEvent } from 'react'
import { Alert, Button, FullPageLoader } from '@/components/ui'
import { PuzzlePanel } from '@/components/puzzle'
import { useAuth } from '@/context/auth'
import { ApiError } from '@/services/apiClient'
import { duelService, friendService } from '@/services'
import { DuelSocket } from '@/services/duelSocket'
import { loadSession } from '@/services/sessionStorage'
import type {
  DuelPlayView,
  DuelSocketMessage,
  DuelView,
  FriendSummary,
  MissionDifficulty,
  PuzzleType,
} from '@/types'

const PUZZLE_TYPES: PuzzleType[] = ['SEQUENCE', 'CIPHER', 'PATTERN', 'LOGIC', 'TIMED']
const DIFFICULTIES: MissionDifficulty[] = ['EASY', 'MEDIUM', 'HARD', 'ELITE']

/**
 * Async puzzle duels against friends.
 *
 * <p>Challenge a friend on chosen terms, accept the challenges sent to you,
 * then play your side whenever you are ready — the server issues your
 * puzzle when you start, judges the answer it stored a seed for, and
 * decides the race by elapsed time. This page renders whatever state the
 * server reports (including waiting on the opponent) and re-reads after
 * every action, so it can never show a result the backend did not decide.
 */
export function DuelsPage() {
  const { authorizedRequest, isInitialising, user } = useAuth()

  const [duels, setDuels] = useState<DuelView[]>([])
  const [friends, setFriends] = useState<FriendSummary[]>([])
  const [opponentId, setOpponentId] = useState('')
  const [puzzleType, setPuzzleType] = useState<PuzzleType>('SEQUENCE')
  const [difficulty, setDifficulty] = useState<MissionDifficulty>('EASY')
  const [playView, setPlayView] = useState<DuelPlayView | null>(null)
  const [isSubmittingPuzzle, setIsSubmittingPuzzle] = useState(false)
  const [isLoading, setIsLoading] = useState(true)
  const [error, setError] = useState<string | null>(null)
  const [notice, setNotice] = useState<string | null>(null)
  const [workingId, setWorkingId] = useState<string | null>(null)
  const [mmType, setMmType] = useState<PuzzleType>('SEQUENCE')
  const [mmDifficulty, setMmDifficulty] = useState<MissionDifficulty>('EASY')
  const [mmSearching, setMmSearching] = useState(false)
  const socketRef = useRef<DuelSocket | null>(null)
  const pollRef = useRef<number | undefined>(undefined)

  const load = useCallback(async () => {
    try {
      setError(null)
      const [duelList, friendList] = await Promise.all([
        authorizedRequest((token) => duelService.mine(token)),
        authorizedRequest((token) => friendService.list(token)),
      ])
      setDuels(duelList)
      setFriends(friendList)
    } catch (loadError) {
      setError(
        loadError instanceof ApiError ? loadError.message : 'Unable to load your duels right now.',
      )
    } finally {
      setIsLoading(false)
    }
  }, [authorizedRequest])

  useEffect(() => {
    if (isInitialising) return
    let cancelled = false

    async function fetchDuels() {
      await load()
      if (!cancelled) setIsLoading(false)
    }

    void fetchDuels()
    return () => {
      cancelled = true
    }
  }, [isInitialising, load])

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

  async function handleCreate(event: FormEvent) {
    event.preventDefault()
    if (!opponentId) return
    await act(
      'create',
      async () => {
        await authorizedRequest((token) => duelService.create(token, opponentId, puzzleType, difficulty))
        setNotice('Duel challenge sent.')
      },
      'That duel could not be created.',
    )
  }

  function handleAccept(duel: DuelView) {
    void act(
      duel.id,
      async () => {
        await authorizedRequest((token) => duelService.accept(token, duel.id))
        setNotice(`Duel against ${duel.challengerUsername} accepted — your move, whenever you're ready.`)
      },
      'That duel could not be accepted.',
    )
  }

  function handleDecline(duel: DuelView) {
    void act(
      duel.id,
      async () => {
        await authorizedRequest((token) => duelService.decline(token, duel.id))
        setNotice(`Duel from ${duel.challengerUsername} declined.`)
      },
      'That duel could not be declined.',
    )
  }

  // Live duel frames: the server pushes personalized state on every
  // transition (start, submit, decision), so this page mostly renders what
  // arrives. PUZZLE frames carry the caller's own challenge; DUEL_STATE and
  // SUBMIT_RESULT carry the duel view in the recipient's perspective.
  function handleSocketMessage(message: DuelSocketMessage) {
    if (message.type === 'ERROR') {
      setIsSubmittingPuzzle(false)
      setError(message.message ?? 'Duel connection error')
      return
    }
    const duelState = message.duel
    if (!duelState) return
    setPlayView((previous) => {
      if (!previous || previous.duel.id !== duelState.id) return previous
      return {
        duel: duelState,
        puzzle:
          message.type === 'PUZZLE' && message.puzzle
            ? message.puzzle
            : duelState.status === 'ACTIVE'
              ? previous.puzzle
              : null,
      }
    })
    if (message.type === 'SUBMIT_RESULT') {
      setIsSubmittingPuzzle(false)
      if (message.outcome === 'WAITING_FOR_OPPONENT') {
        setNotice('Correct — now waiting for your opponent to play.')
      }
      void load()
    }
  }

  function connectSocket(duelId: string, initialStatus: string) {
    const token = loadSession()?.accessToken
    socketRef.current?.close()
    socketRef.current = null
    if (!token) return
    const socket = new DuelSocket(token, {
      onMessage: handleSocketMessage,
      onClose: () => {
        if (socketRef.current === socket) {
          socketRef.current = null
        }
      },
    })
    socketRef.current = socket
    socket.send({ type: 'SUBSCRIBE_DUEL', duelId })
    if (initialStatus === 'ACTIVE') {
      socket.send({ type: 'START', duelId })
    }
  }

  function closePlay() {
    socketRef.current?.close()
    socketRef.current = null
    setPlayView(null)
  }

  useEffect(() => {
    return () => {
      socketRef.current?.close()
      socketRef.current = null
      window.clearInterval(pollRef.current)
    }
  }, [])

  function stopSearching() {
    window.clearInterval(pollRef.current)
    pollRef.current = undefined
    setMmSearching(false)
  }

  async function openMatchedDuel(duelId: string) {
    const view = await authorizedRequest((token) => duelService.get(token, duelId))
    setPlayView(view)
    connectSocket(duelId, 'ACTIVE')
    setNotice('Matched — your duel is ready.')
    await load()
  }

  async function pollMatchmaking() {
    try {
      const status = await authorizedRequest((token) => duelService.matchmakingStatus(token))
      if (status.state === 'MATCHED' && status.duelId) {
        stopSearching()
        await openMatchedDuel(status.duelId)
      } else if (status.state === 'TIMEOUT') {
        stopSearching()
        setNotice('No opponent found in time — try again.')
      } else if (status.state === 'IDLE') {
        stopSearching()
      }
    } catch {
      // A transient poll failure retries on the next tick.
    }
  }

  async function handleFindMatch(event: FormEvent) {
    event.preventDefault()
    setError(null)
    setNotice(null)
    try {
      const status = await authorizedRequest((token) =>
        duelService.matchmakingEnter(token, mmType, mmDifficulty),
      )
      if (status.state === 'MATCHED' && status.duelId) {
        await openMatchedDuel(status.duelId)
        return
      }
      setMmSearching(true)
      pollRef.current = window.setInterval(() => void pollMatchmaking(), 1500)
    } catch (findError) {
      setError(findError instanceof ApiError ? findError.message : 'That search could not be started.')
    }
  }

  function handleCancelSearch() {
    stopSearching()
    void authorizedRequest((token) => duelService.matchmakingCancel(token)).catch(() => {
      // Leaving the queue is best-effort locally; a stale entry expires on its own.
    })
    setNotice('Search cancelled.')
  }

  function handleOpen(duel: DuelView) {
    void act(
      duel.id,
      async () => {
        const view =
          duel.status === 'ACTIVE'
            ? await authorizedRequest((token) => duelService.start(token, duel.id))
            : await authorizedRequest((token) => duelService.get(token, duel.id))
        setPlayView(view)
        connectSocket(duel.id, duel.status)
      },
      'That duel could not be opened.',
    )
  }

  async function handleSubmitAnswer(answer: string) {
    if (!playView?.puzzle) return
    const puzzleId = playView.puzzle.puzzleId
    const duelId = playView.duel.id

    // Live path: the socket submission is answered with SUBMIT_RESULT (and
    // the duel broadcast reaches both seats). REST remains the fallback
    // whenever the socket is not open.
    const socket = socketRef.current
    if (socket?.isOpen) {
      setIsSubmittingPuzzle(true)
      setError(null)
      socket.send({ type: 'SUBMIT', duelId, puzzleId, answer })
      return
    }

    setIsSubmittingPuzzle(true)
    setError(null)
    try {
      const result = await authorizedRequest((token) =>
        duelService.submit(token, duelId, puzzleId, answer),
      )
      setPlayView({ duel: result.duel, puzzle: null })
      if (result.outcome === 'WAITING_FOR_OPPONENT') {
        setNotice('Correct — now waiting for your opponent to play.')
      }
      await load()
    } catch (submitError) {
      setError(
        submitError instanceof ApiError ? submitError.message : 'That answer could not be submitted.',
      )
    } finally {
      setIsSubmittingPuzzle(false)
    }
  }

  function refreshPlayView() {
    if (!playView) return
    handleOpen(playView.duel)
  }

  if (isLoading) return <FullPageLoader />

  const incoming = duels.filter(
    (duel) => duel.status === 'PENDING' && duel.opponentId === user?.id,
  )
  const duel = playView?.duel ?? null
  const resultBanner = duelResultBanner(duel, user?.username)

  return (
    <div className="space-y-6">
      <header>
        <h2 className="text-2xl font-bold text-slate-100">Puzzle Duels</h2>
        <p className="mt-1 text-sm text-slate-400">
          Challenge a friend to the same kind of puzzle. Faster correct answer wins — play your side
          whenever you're ready.
        </p>
      </header>

      {error && <Alert>{error}</Alert>}
      {notice && <Alert variant="success">{notice}</Alert>}

      <form
        onSubmit={(event) => void handleFindMatch(event)}
        className="panel flex flex-col gap-3 p-4 sm:flex-row sm:items-end"
        aria-label="Find a random opponent"
      >
        <div>
          <label htmlFor="mm-type" className="field-label">
            Puzzle
          </label>
          <select
            id="mm-type"
            className="field-input"
            value={mmType}
            onChange={(event) => setMmType(event.target.value as PuzzleType)}
          >
            {PUZZLE_TYPES.map((type) => (
              <option key={type} value={type}>
                {type}
              </option>
            ))}
          </select>
        </div>
        <div>
          <label htmlFor="mm-difficulty" className="field-label">
            Difficulty
          </label>
          <select
            id="mm-difficulty"
            className="field-input"
            value={mmDifficulty}
            onChange={(event) => setMmDifficulty(event.target.value as MissionDifficulty)}
          >
            {DIFFICULTIES.map((level) => (
              <option key={level} value={level}>
                {level}
              </option>
            ))}
          </select>
        </div>
        {mmSearching ? (
          <>
            <p className="text-sm text-slate-300" role="status">
              Searching for an opponent…
            </p>
            <Button type="button" variant="secondary" onClick={handleCancelSearch}>
              Cancel search
            </Button>
          </>
        ) : (
          <Button type="submit">Find a duel</Button>
        )}
      </form>

      <form
        onSubmit={(event) => void handleCreate(event)}
        className="panel flex flex-col gap-3 p-4 sm:flex-row sm:items-end"
      >
        <div className="flex-1">
          <label htmlFor="duel-opponent" className="field-label">
            Friend
          </label>
          <select
            id="duel-opponent"
            className="field-input"
            value={opponentId}
            onChange={(event) => setOpponentId(event.target.value)}
          >
            <option value="">Choose a friend…</option>
            {friends.map((friend) => (
              <option key={friend.userId} value={friend.userId}>
                {friend.username}
              </option>
            ))}
          </select>
        </div>
        <div>
          <label htmlFor="duel-type" className="field-label">
            Puzzle
          </label>
          <select
            id="duel-type"
            className="field-input"
            value={puzzleType}
            onChange={(event) => setPuzzleType(event.target.value as PuzzleType)}
          >
            {PUZZLE_TYPES.map((type) => (
              <option key={type} value={type}>
                {type}
              </option>
            ))}
          </select>
        </div>
        <div>
          <label htmlFor="duel-difficulty" className="field-label">
            Difficulty
          </label>
          <select
            id="duel-difficulty"
            className="field-input"
            value={difficulty}
            onChange={(event) => setDifficulty(event.target.value as MissionDifficulty)}
          >
            {DIFFICULTIES.map((level) => (
              <option key={level} value={level}>
                {level}
              </option>
            ))}
          </select>
        </div>
        <Button type="submit" isLoading={workingId === 'create'} disabled={!opponentId}>
          Challenge
        </Button>
      </form>

      {incoming.length > 0 && (
        <section className="space-y-3" aria-label="Incoming duels">
          <h3 className="text-xs uppercase tracking-[0.3em] text-slate-500">
            Challenges for you ({incoming.length})
          </h3>
          {incoming.map((challenge) => (
            <article
              key={challenge.id}
              className="panel flex items-center justify-between gap-3 p-4"
              aria-label={challenge.challengerUsername}
            >
              <p className="text-sm text-slate-200">
                <span className="font-semibold">{challenge.challengerUsername}</span> challenged you:{' '}
                {challenge.puzzleType} · {challenge.difficulty}
              </p>
              <div className="flex shrink-0 gap-2">
                <Button onClick={() => handleAccept(challenge)} isLoading={workingId === challenge.id}>
                  Accept
                </Button>
                <Button
                  variant="secondary"
                  onClick={() => handleDecline(challenge)}
                  disabled={workingId === challenge.id}
                >
                  Decline
                </Button>
              </div>
            </article>
          ))}
        </section>
      )}

      {playView && duel && (
        <section className="space-y-3" aria-label="Open duel">
          {resultBanner && <Alert variant={resultBanner.kind === 'won' ? 'success' : undefined}>{resultBanner.text}</Alert>}
          {playView.puzzle ? (
            <PuzzlePanel
              puzzle={playView.puzzle}
              missionTitle={`Duel vs ${opponentNameOf(duel, user?.id)}`}
              missionCategory={`${duel.puzzleType} duel · ${duel.difficulty}`}
              isSubmitting={isSubmittingPuzzle}
              onSubmit={(answer) => void handleSubmitAnswer(answer)}
              onAbandon={closePlay}
            />
          ) : (
            <div className="panel flex items-center justify-between gap-3 p-4">
              <p className="text-sm text-slate-300">
                {duel.status === 'ACTIVE'
                  ? `Waiting for ${opponentNameOf(duel, user?.id)} to play their side.`
                  : `This duel is ${duel.status.toLowerCase()}.`}
              </p>
              <div className="flex shrink-0 gap-2">
                {duel.status === 'ACTIVE' && (
                  <Button variant="secondary" onClick={refreshPlayView} isLoading={workingId === duel.id}>
                    Refresh
                  </Button>
                )}
                <Button variant="secondary" onClick={closePlay}>
                  Close
                </Button>
              </div>
            </div>
          )}
        </section>
      )}

      <section className="space-y-3" aria-label="Your duels">
        <h3 className="text-xs uppercase tracking-[0.3em] text-slate-500">Your duels ({duels.length})</h3>
        {duels.length === 0 ? (
          <p className="text-sm text-slate-500">
            No duels yet. Challenge a friend above — you need at least one friend first.
          </p>
        ) : (
          duels.map((entry) => (
            <article
              key={entry.id}
              className="panel flex items-center justify-between gap-3 p-4"
              aria-label={opponentNameOf(entry, user?.id)}
            >
              <div>
                <p className="text-sm font-semibold text-slate-100">
                  vs {opponentNameOf(entry, user?.id)}
                </p>
                <p className="text-xs text-slate-400">
                  {entry.puzzleType} · {entry.difficulty} · {entry.status}
                  {entry.winnerUsername ? ` · won by ${entry.winnerUsername}` : ''}
                  {entry.myElapsedSeconds != null ? ` · you ${entry.myElapsedSeconds}s` : ''}
                  {entry.opponentElapsedSeconds != null ? ` · them ${entry.opponentElapsedSeconds}s` : ''}
                </p>
              </div>
              <div className="flex shrink-0 gap-2">
                <Button variant="secondary" onClick={() => handleOpen(entry)} isLoading={workingId === entry.id}>
                  {entry.status === 'ACTIVE' ? 'Play' : 'View'}
                </Button>
              </div>
            </article>
          ))
        )}
      </section>
    </div>
  )
}

function opponentNameOf(duel: DuelView, userId: string | undefined): string {
  return duel.challengerId === userId ? duel.opponentUsername : duel.challengerUsername
}

function duelResultBanner(
  duel: DuelView | null,
  myUsername: string | undefined,
): { kind: 'won' | 'lost' | 'draw'; text: string } | null {
  if (!duel || duel.status === 'ACTIVE' || duel.status === 'PENDING') return null
  if (duel.status === 'DECLINED') return { kind: 'draw', text: 'This duel was declined.' }
  if (!duel.winnerUsername) return { kind: 'draw', text: "It's a draw — no winner this time." }
  return duel.winnerUsername === myUsername
    ? { kind: 'won', text: 'You won the duel!' }
    : { kind: 'lost', text: `${duel.winnerUsername} won the duel.` }
}
