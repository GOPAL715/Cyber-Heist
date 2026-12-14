import { useCallback, useEffect, useRef, useState, type FormEvent } from 'react'
import { Alert, Button, TextField } from '@/components/ui'
import { PuzzlePanel } from '@/components/puzzle'
import { PUZZLE_TYPE_LABELS } from '@/components/puzzleConstants'
import { useAuth } from '@/context/auth'
import { ApiError } from '@/services/apiClient'
import { liveRoomService } from '@/services'
import { errorHaptic, shareText, successHaptic } from '@/services/native'
import type {
  LiveRoom,
  LiveRoomPlayerView,
  LiveRoomSubmitResult,
  MissionDifficulty,
  PuzzleType,
} from '@/types'

const PUZZLE_TYPES = Object.keys(PUZZLE_TYPE_LABELS) as PuzzleType[]
const DIFFICULTIES: MissionDifficulty[] = ['EASY', 'MEDIUM', 'HARD', 'ELITE']
const QUESTION_COUNTS = [1, 3, 5, 10, 15, 20]
const POLL_INTERVAL_MILLISECONDS = 2000

function errorMessage(error: unknown, fallback: string): string {
  return error instanceof ApiError ? error.message : fallback
}

function statusText(room: LiveRoom): string {
  if (room.status === 'WAITING') return 'Waiting for players'
  if (room.status === 'ACTIVE') return 'Race live'
  return 'Finished'
}

function finalResultText(room: LiveRoom, currentUserId: string | undefined): string {
  if (room.players.length === 0) return 'This room finished with no seated players.'

  const leader = room.players[0]
  const leaders = room.players.filter(
    (player) => player.points === leader.points && player.correctCount === leader.correctCount,
  )
  if (leaders.length > 1) {
    const names = leaders.map((player) => player.displayName).join(', ')
    return leaders.some((player) => player.userId === currentUserId)
      ? `You tied for first with ${names}.`
      : `${names} tied for first.`
  }
  return leader.userId === currentUserId ? 'You win the room — first place!' : `${leader.displayName} wins the room.`
}

/**
 * Live rooms (Phase 130): the shared-race surface over the Phase 124
 * backend.
 *
 * <p>The page is a renderer for server state. It creates or joins a
 * room by its six-character code, polls the room while it is live,
 * plays whatever challenge the server deals, and renders the podium
 * it reports. Points, advancement and awards are never computed here:
 * a tampered client can only display a race it did not decide.
 */
export function LiveRoomsPage() {
  const { authorizedRequest, isInitialising, user } = useAuth()

  const [room, setRoom] = useState<LiveRoom | null>(null)
  const [joinCode, setJoinCode] = useState('')
  const [puzzleType, setPuzzleType] = useState<PuzzleType>('SEQUENCE')
  const [difficulty, setDifficulty] = useState<MissionDifficulty>('MEDIUM')
  const [questionCount, setQuestionCount] = useState(5)
  const [working, setWorking] = useState<string | null>(null)
  const [isSubmittingAnswer, setIsSubmittingAnswer] = useState(false)
  // Keyed by room code + status: the confirmation disarms itself when
  // the room changes underneath it, with no effect-driven reset.
  const [finishArmKey, setFinishArmKey] = useState<string | null>(null)
  const [error, setError] = useState<string | null>(null)
  const [notice, setNotice] = useState<string | null>(null)
  const [lastResult, setLastResult] = useState<LiveRoomSubmitResult | null>(null)

  const roomRequestRef = useRef(0)
  const appliedRoomRequestRef = useRef(0)

  const acceptRoom = useCallback((next: LiveRoom, requestId: number) => {
    if (requestId < appliedRoomRequestRef.current) return false
    appliedRoomRequestRef.current = requestId
    setRoom(next)
    return true
  }, [])

  const fetchRoom = useCallback(
    async (code: string, requestId: number): Promise<LiveRoom> => {
      const next = await authorizedRequest((token) => liveRoomService.get(token, code))
      acceptRoom(next, requestId)
      return next
    },
    [acceptRoom, authorizedRequest],
  )

  const roomCode = room?.code
  const roomStatus = room?.status
  const finishArmed = room !== null && finishArmKey === `${room.code}:${room.status}`

  // Poll only while a room is open and unfinished. A failed tick is
  // silent: transient network blips retry on the next tick instead of
  // flashing errors over the race.
  useEffect(() => {
    if (!roomCode || roomStatus === 'FINISHED') return
    const timer = window.setInterval(() => {
      void fetchRoom(roomCode, ++roomRequestRef.current).catch(() => undefined)
    }, POLL_INTERVAL_MILLISECONDS)
    return () => window.clearInterval(timer)
  }, [fetchRoom, roomCode, roomStatus])

  async function runRoomAction(
    key: string,
    action: () => Promise<LiveRoom>,
    failure: string,
  ): Promise<LiveRoom | null> {
    const requestId = ++roomRequestRef.current
    setWorking(key)
    setError(null)
    setNotice(null)
    try {
      const next = await action()
      acceptRoom(next, requestId)
      return next
    } catch (actionError) {
      setError(errorMessage(actionError, failure))
      return null
    } finally {
      setWorking(null)
    }
  }

  async function handleCreate(event: FormEvent) {
    event.preventDefault()
    const created = await runRoomAction(
      'create',
      () =>
        authorizedRequest((token) =>
          liveRoomService.create(token, { difficulty, puzzleType, questionCount }),
        ),
      'That live room could not be created.',
    )
    if (created) {
      setJoinCode('')
      setLastResult(null)
      setNotice(`Room ${created.code} created. Share the code and start the race when everyone is in.`)
    }
  }

  async function handleJoin(event: FormEvent) {
    event.preventDefault()
    const code = joinCode.trim().toUpperCase()
    if (code.length !== 6) {
      setError('Enter the six-character room code.')
      return
    }
    const joined = await runRoomAction(
      'join',
      () => authorizedRequest((token) => liveRoomService.join(token, code)),
      'That room could not be joined.',
    )
    if (joined) {
      setLastResult(null)
      setNotice(`You joined room ${joined.code}.`)
    }
  }

  async function handleStart() {
    if (!room) return
    const started = await runRoomAction(
      'start',
      () => authorizedRequest((token) => liveRoomService.start(token, room.code)),
      'The room could not be started.',
    )
    if (started) setNotice(`Room ${started.code} is live — good luck, racer.`)
  }

  async function handleFinish() {
    if (!room) return
    const finished = await runRoomAction(
      'finish',
      () => authorizedRequest((token) => liveRoomService.finish(token, room.code)),
      'The room could not be finished.',
    )
    if (finished) {
      setLastResult(null)
      setNotice('Room finished. XP and coins have been awarded.')
    }
  }

  async function handleRefresh() {
    if (!room) return
    setWorking('refresh')
    setError(null)
    try {
      await fetchRoom(room.code, ++roomRequestRef.current)
    } catch (refreshError) {
      setError(errorMessage(refreshError, 'The room could not be refreshed.'))
    } finally {
      setWorking(null)
    }
  }

  async function handleSubmitAnswer(answer: string) {
    if (!room || isSubmittingAnswer) return
    const code = room.code
    const requestId = ++roomRequestRef.current
    setIsSubmittingAnswer(true)
    setError(null)
    setNotice(null)
    try {
      const result = await authorizedRequest((token) => liveRoomService.submit(token, code, answer))
      acceptRoom(result.room, requestId)
      setLastResult(result)
      setFinishArmKey(null)
      if (result.duplicate) {
        setNotice('That answer was already recorded for this question.')
      } else if (result.correct) {
        setNotice(`Correct — +${result.pointsAwarded} points.`)
        void successHaptic()
      } else {
        setNotice('Not quite — no points for that answer.')
        void errorHaptic()
      }
    } catch (submitError) {
      setError(errorMessage(submitError, 'That answer could not be submitted.'))
    } finally {
      setIsSubmittingAnswer(false)
    }
  }

  function handleShareCode() {
    if (!room) return
    void shareText(
      'Cyber Heist live room',
      `Race me in Cyber Heist! Join live room ${room.code} and outscore me.`,
    )
  }

  function handleCloseRoom() {
    setRoom(null)
    setLastResult(null)
    setFinishArmKey(null)
    setJoinCode('')
    setError(null)
    setNotice(null)
  }

  if (isInitialising) return null

  const progressPercent = room
    ? Math.min(
        100,
        Math.max(
          0,
          room.status === 'FINISHED'
            ? 100
            : room.questionCount === 0
              ? 0
              : (room.currentQuestion / room.questionCount) * 100,
        ),
      )
    : 0

  return (
    <div className="space-y-6">
      <header>
        <h2 className="text-2xl font-bold text-slate-100">Live Rooms</h2>
        <p className="mt-1 text-sm text-slate-400">
          Race friends through the same run of puzzles. The fastest correct answers earn the biggest
          bonus — up to 150 points a question — and the server settles every score.
        </p>
      </header>

      {error && <Alert>{error}</Alert>}
      {notice && <Alert variant="success">{notice}</Alert>}

      {!room ? (
        <>
          <div className="grid items-start gap-6 lg:grid-cols-2">
            <form
              onSubmit={(event) => void handleCreate(event)}
              className="panel space-y-4 p-5"
              aria-label="Create a live room"
            >
              <h3 className="text-xs uppercase tracking-[0.3em] text-slate-500">Create a room</h3>
              <div>
                <label htmlFor="live-room-type" className="field-label">
                  Puzzle family
                </label>
                <select
                  id="live-room-type"
                  className="field-input"
                  value={puzzleType}
                  onChange={(event) => setPuzzleType(event.target.value as PuzzleType)}
                >
                  {PUZZLE_TYPES.map((type) => (
                    <option key={type} value={type}>
                      {PUZZLE_TYPE_LABELS[type]}
                    </option>
                  ))}
                </select>
              </div>
              <div className="grid grid-cols-2 gap-3">
                <div>
                  <label htmlFor="live-room-difficulty" className="field-label">
                    Difficulty
                  </label>
                  <select
                    id="live-room-difficulty"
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
                <div>
                  <label htmlFor="live-room-questions" className="field-label">
                    Questions
                  </label>
                  <select
                    id="live-room-questions"
                    className="field-input"
                    value={questionCount}
                    onChange={(event) => setQuestionCount(Number(event.target.value))}
                  >
                    {QUESTION_COUNTS.map((count) => (
                      <option key={count} value={count}>
                        {count}
                      </option>
                    ))}
                  </select>
                </div>
              </div>
              <Button type="submit" isLoading={working === 'create'} fullWidth>
                Create room
              </Button>
            </form>

            <form
              onSubmit={(event) => void handleJoin(event)}
              className="panel space-y-4 p-5"
              aria-label="Join a live room"
            >
              <h3 className="text-xs uppercase tracking-[0.3em] text-slate-500">Join with a code</h3>
              <TextField
                label="Room code"
                value={joinCode}
                onChange={(event) => setJoinCode(event.target.value.toUpperCase().slice(0, 6))}
                placeholder="ABC123"
                hint="Six characters — your host shares it."
                autoComplete="off"
                autoCapitalize="characters"
                autoCorrect="off"
                spellCheck={false}
                maxLength={6}
              />
              <Button type="submit" isLoading={working === 'join'} fullWidth>
                Join room
              </Button>
            </form>
          </div>

          <section className="panel p-5" aria-label="How live rooms work">
            <h3 className="text-xs uppercase tracking-[0.3em] text-slate-500">How races work</h3>
            <ol className="mt-4 grid gap-4 text-sm text-slate-400 sm:grid-cols-3">
              <li>
                <span className="font-semibold text-slate-200">1. Gather racers.</span> Create a
                room and share its code, or join one a friend already opened — up to 50 seats.
              </li>
              <li>
                <span className="font-semibold text-slate-200">2. Race the questions.</span> The
                host starts, everyone answers the same question, and speed adds up to 50 bonus
                points on top of the 100 for a correct answer.
              </li>
              <li>
                <span className="font-semibold text-slate-200">3. Take the podium.</span> The room
                advances when everyone has answered, and finishing pays XP and coins by placement.
              </li>
            </ol>
          </section>
        </>
      ) : (
        <section className="space-y-6" aria-label="Current live room">
          <div className="panel space-y-4 p-5">
            <div className="flex flex-wrap items-start justify-between gap-3">
              <div>
                <p className="text-xs uppercase tracking-[0.3em] text-slate-500">
                  Live room · {statusText(room)}
                </p>
                <p className="mt-1 font-mono text-4xl font-bold tracking-[0.2em] text-neon">{room.code}</p>
                <p className="mt-2 text-sm text-slate-400">
                  {PUZZLE_TYPE_LABELS[room.puzzleType]} · {room.difficulty} · {room.players.length}{' '}
                  {room.players.length === 1 ? 'racer' : 'racers'}
                  {room.status === 'ACTIVE'
                    ? ` · Question ${room.currentQuestion} of ${room.questionCount}`
                    : ` · ${room.questionCount} questions`}
                </p>
              </div>
              <div className="flex flex-wrap gap-2">
                {room.status !== 'FINISHED' && (
                  <Button variant="secondary" onClick={() => void handleRefresh()} isLoading={working === 'refresh'}>
                    Refresh
                  </Button>
                )}
                <Button variant="secondary" onClick={handleShareCode}>
                  Share code
                </Button>
              </div>
            </div>

            <div
              className="h-2 overflow-hidden rounded-full bg-slate-800"
              role="progressbar"
              aria-valuemin={0}
              aria-valuemax={100}
              aria-valuenow={Math.round(progressPercent)}
              aria-label="Room progress"
            >
              <div className="h-full bg-neon transition-all" style={{ width: `${progressPercent}%` }} />
            </div>

            <dl className="grid grid-cols-3 gap-3 text-center">
              <div className="rounded-lg bg-night/60 px-3 py-2">
                <dt className="text-[0.65rem] uppercase tracking-widest text-slate-500">My points</dt>
                <dd className="mt-1 font-mono text-xl text-slate-100">{room.myPoints}</dd>
              </div>
              <div className="rounded-lg bg-night/60 px-3 py-2">
                <dt className="text-[0.65rem] uppercase tracking-widest text-slate-500">Correct</dt>
                <dd className="mt-1 font-mono text-xl text-slate-100">{room.myCorrectCount}</dd>
              </div>
              <div className="rounded-lg bg-night/60 px-3 py-2">
                <dt className="text-[0.65rem] uppercase tracking-widest text-slate-500">Answered</dt>
                <dd className="mt-1 font-mono text-xl text-slate-100">{room.myAnsweredCount}</dd>
              </div>
            </dl>

            {room.status === 'WAITING' &&
              (room.host ? (
                <div className="flex flex-wrap items-center gap-3 rounded-lg border border-neon/30 bg-neon/10 px-4 py-3">
                  <p className="flex-1 text-sm text-slate-200">
                    Everyone is in? Start the race whenever you're ready.
                  </p>
                  <Button onClick={() => void handleStart()} isLoading={working === 'start'}>
                    Start race
                  </Button>
                </div>
              ) : (
                <Alert variant="info">You're in — waiting for the host to start the race.</Alert>
              ))}

            {room.status === 'ACTIVE' && room.host &&
              (finishArmed ? (
                <div className="flex flex-wrap items-center gap-3 rounded-lg border border-rose-500/40 bg-rose-500/10 px-4 py-3">
                  <p className="flex-1 text-sm text-rose-200">
                    Finish now? Standings settle instantly and XP and coins are awarded.
                  </p>
                  <Button onClick={() => void handleFinish()} isLoading={working === 'finish'}>
                    Finish &amp; award prizes
                  </Button>
                  <Button variant="secondary" onClick={() => setFinishArmKey(null)}>
                    Keep racing
                  </Button>
                </div>
              ) : (
                <div className="flex justify-end">
                  <Button
                    variant="secondary"
                    onClick={() => setFinishArmKey(`${room.code}:${room.status}`)}
                  >
                    Finish room…
                  </Button>
                </div>
              ))}

            {room.status === 'FINISHED' && (
              <Alert variant="success">{finalResultText(room, user?.id)}</Alert>
            )}
          </div>

          <div className="grid items-start gap-6 lg:grid-cols-[minmax(0,1fr)_340px]">
            <div>
              {room.status === 'WAITING' && (
                <section className="panel space-y-3 p-5" aria-label="Live room lobby">
                  <h3 className="text-sm font-bold uppercase tracking-widest text-slate-200">Lobby</h3>
                  <p className="text-sm text-slate-400">
                    Share code <span className="font-mono font-semibold text-neon">{room.code}</span> with
                    your racers. The room goes live the moment the host starts it.
                  </p>
                  <Button variant="secondary" onClick={handleCloseRoom}>
                    Close room
                  </Button>
                </section>
              )}

              {room.status === 'ACTIVE' && room.challenge && !room.answeredCurrent && (
                <PuzzlePanel
                  puzzle={room.challenge}
                  missionTitle={`Live room ${room.code}`}
                  missionCategory={`Question ${room.currentQuestion} of ${room.questionCount}`}
                  isSubmitting={isSubmittingAnswer}
                  onSubmit={(answer) => void handleSubmitAnswer(answer)}
                  onAbandon={handleCloseRoom}
                  abandonLabel="Close room"
                />
              )}

              {room.status === 'ACTIVE' && room.answeredCurrent && (
                <section className="panel space-y-3 p-5" aria-label="Waiting for other racers">
                  <h3 className="text-sm font-bold uppercase tracking-widest text-slate-200">
                    Answer locked in
                  </h3>
                  <p className="text-sm text-slate-400">
                    {lastResult?.duplicate
                      ? 'Your answer is already recorded for this question.'
                      : lastResult?.correct
                        ? `Correct — +${lastResult.pointsAwarded} points banked.`
                        : lastResult
                          ? 'That one drew no points, but the race moves on.'
                          : 'Your answer is recorded.'}{' '}
                    The next question deals automatically once every racer has answered.
                  </p>
                  <Button variant="secondary" onClick={handleCloseRoom}>
                    Close room
                  </Button>
                </section>
              )}

              {room.status === 'ACTIVE' && !room.challenge && !room.answeredCurrent && (
                <section className="panel p-5" aria-label="Question loading">
                  <p className="text-sm text-slate-300" role="status">
                    Dealing the next question…
                  </p>
                </section>
              )}

              {room.status === 'FINISHED' && (
                <section className="panel space-y-3 p-5" aria-label="Room result">
                  <h3 className="text-sm font-bold uppercase tracking-widest text-slate-200">Race over</h3>
                  <p className="text-sm text-slate-400">
                    {finalResultText(room, user?.id)} XP and coins from this race are already in your
                    profile.
                  </p>
                  <Button variant="secondary" onClick={handleCloseRoom}>
                    Create or join another room
                  </Button>
                </section>
              )}
            </div>

            <Standings room={room} currentUserId={user?.id} />
          </div>
        </section>
      )}
    </div>
  )
}

function Standings({ room, currentUserId }: { room: LiveRoom; currentUserId: string | undefined }) {
  return (
    <section className="panel p-5" aria-label="Live room standings">
      <h3 className="text-xs uppercase tracking-[0.3em] text-slate-500">
        Standings {room.status === 'FINISHED' ? '· final' : ''}
      </h3>
      {room.players.length === 0 ? (
        <p className="mt-3 text-sm text-slate-500">No racers seated yet.</p>
      ) : (
        <ol className="mt-3 space-y-2">
          {room.players.map((player, index) => (
            <StandingRow
              key={player.userId}
              player={player}
              rank={index + 1}
              isMe={player.userId === currentUserId}
              isHost={player.userId === room.hostUserId}
            />
          ))}
        </ol>
      )}
    </section>
  )
}

function StandingRow({
  player,
  rank,
  isMe,
  isHost,
}: {
  player: LiveRoomPlayerView
  rank: number
  isMe: boolean
  isHost: boolean
}) {
  return (
    <li
      className={`flex items-center gap-3 rounded-lg px-3 py-2 ${
        isMe ? 'border border-neon/40 bg-neon/10' : 'border border-slate-700/50 bg-night/50'
      }`}
    >
      <span className="w-8 shrink-0 font-mono text-sm font-bold text-slate-400">#{rank}</span>
      <span className="min-w-0 flex-1">
        <span className="block truncate text-sm font-semibold text-slate-100">
          {player.displayName}
          {isMe && (
            <span className="ml-2 rounded-full bg-neon/15 px-2 py-0.5 text-[0.65rem] font-bold uppercase tracking-wider text-neon">
              You
            </span>
          )}
          {isHost && (
            <span className="ml-2 rounded-full bg-slate-700/70 px-2 py-0.5 text-[0.65rem] font-bold uppercase tracking-wider text-slate-300">
              Host
            </span>
          )}
        </span>
        <span className="block text-xs text-slate-500">
          {player.correctCount} correct · {player.answeredCount} answered
        </span>
      </span>
      <span className="shrink-0 font-mono text-sm font-bold text-neon">{player.points} pts</span>
    </li>
  )
}
