import { Fragment, useEffect, useMemo, useState } from 'react'
import { Alert, Button, TextField } from '@/components/ui'
import { CODE_REVEAL_MILLISECONDS, describeInterval, formatCountdown } from '@/components/puzzleConstants'
import { errorHaptic, shareText, successHaptic } from '@/services/native'
import type { PuzzleChallenge } from '@/types'

interface PuzzlePanelProps {
  puzzle: PuzzleChallenge
  /** Mission title and category, shown in the header. */
  missionTitle: string
  missionCategory: string
  isSubmitting: boolean
  onSubmit: (answer: string) => void
  onAbandon: () => void
  /** Label for the secondary exit button; missions keep the default copy. */
  abandonLabel?: string
}

/**
 * The puzzle screen.
 *
 * <p>Holds no game rules. It renders whatever the server sent, collects an
 * answer and reports it; it never decides whether the answer was right, never
 * computes a score and never awards anything. That is the whole point - the
 * server is the only judge, so a tampered client gains nothing.
 *
 * <p>The countdown is presentation only. It is derived from the server's
 * `expiresAt`, and when it reaches zero the panel disables submission and
 * offers a return - but whether a late answer is accepted is still the server's
 * call, made against its own clock.
 */
export function PuzzlePanel({
  puzzle,
  missionTitle,
  missionCategory,
  isSubmitting,
  onSubmit,
  onAbandon,
  abandonLabel = 'Return to missions',
}: PuzzlePanelProps) {
  const [answer, setAnswer] = useState('')
  const [secondsLeft, setSecondsLeft] = useState(() => secondsRemaining(puzzle.expiresAt))
  const [codeHidden, setCodeHidden] = useState(false)

  // Reset per-attempt state when a new puzzle arrives (e.g. a retry), so the
  // player never inherits the previous attempt's answer or countdown. Done by
  // adjusting state during render — React's recommended alternative to an
  // effect for deriving state from changed props.
  const [previousPuzzleId, setPreviousPuzzleId] = useState(puzzle.puzzleId)
  if (previousPuzzleId !== puzzle.puzzleId) {
    setPreviousPuzzleId(puzzle.puzzleId)
    setAnswer('')
    setCodeHidden(false)
    setSecondsLeft(secondsRemaining(puzzle.expiresAt))
  }

  useEffect(() => {
    const tick = window.setInterval(() => {
      setSecondsLeft(secondsRemaining(puzzle.expiresAt))
    }, 1000)
    return () => window.clearInterval(tick)
  }, [puzzle.expiresAt])

  // The timed family shows its code briefly and then goes dark. The server's
  // window keeps running either way, so hiding it changes nothing about what is
  // accepted - it is the challenge.
  useEffect(() => {
    if (puzzle.type !== 'TIMED') return
    const hide = window.setTimeout(() => setCodeHidden(true), CODE_REVEAL_MILLISECONDS)
    return () => window.clearTimeout(hide)
  }, [puzzle.type, puzzle.puzzleId])

  const isTimedOut = secondsLeft <= 0
  const isFreeText = puzzle.options.length === 0
  const canSubmit = !isSubmitting && !isTimedOut && answer.trim().length > 0

  const displayedSequence = useMemo(() => {
    if (puzzle.type === 'TIMED' && codeHidden) {
      return ['• • • •']
    }
    return puzzle.sequence
  }, [puzzle.type, puzzle.sequence, codeHidden])

  const plot = coordinatePlotFor(puzzle.type, displayedSequence)
  const matrix = matrixRowsFor(puzzle.type, displayedSequence)

  function handleSubmit(event: React.FormEvent) {
    event.preventDefault()
    if (!canSubmit) return
    onSubmit(answer.trim())
  }

  return (
    <section className="panel p-6" aria-label="Puzzle">
      <header className="mb-4 flex flex-wrap items-center justify-between gap-2 border-b border-cyan-500/20 pb-3">
        <div>
          <h2 className="text-xs uppercase tracking-[0.3em] text-slate-500">{missionTitle}</h2>
          <p className="text-[0.65rem] uppercase tracking-widest text-slate-500">
            {missionCategory} • {puzzle.difficulty}
          </p>
        </div>

        <span
          className="font-mono text-xl tabular-nums text-neon"
          role="timer"
          aria-live="off"
          aria-label="Time remaining"
        >
          {formatCountdown(secondsLeft)}
        </span>
      </header>

      <h3 className="text-sm font-semibold uppercase tracking-widest text-slate-300">
        {puzzle.title}
      </h3>
      <p className="mt-1 text-sm text-slate-400">{puzzle.question}</p>

      {plot && <CoordinatePlot points={plot.points} mode={plot.mode} />}

      {matrix ? (
        <MatrixView rows={matrix} />
      ) : puzzle.type === 'GRID' && isGridRows(displayedSequence) ? (
        <GridBoard rows={displayedSequence} />
      ) : (
        <ul className="my-5 space-y-2" aria-label="Challenge">
          {displayedSequence.map((token, index) => (
            <li
              key={`${puzzle.puzzleId}-${index}`}
              className="rounded-lg border border-slate-700/70 bg-night/60 px-4 py-3 text-center font-mono text-xl tracking-[0.3em] text-slate-100"
            >
              {renderToken(token)}
            </li>
          ))}
        </ul>
      )}

      {isTimedOut && (
        <Alert>The security system detected inactivity and closed the connection.</Alert>
      )}

      <form onSubmit={handleSubmit} className="mt-4 space-y-4">
        {isFreeText ? (
          <TextField
            label="Your answer"
            value={answer}
            onChange={(event) => setAnswer(event.target.value)}
            placeholder="Type your answer"
            autoComplete="off"
            autoCapitalize="characters"
            spellCheck={false}
            maxLength={200}
            disabled={isSubmitting || isTimedOut}
          />
        ) : (
          <fieldset className="space-y-2" disabled={isSubmitting || isTimedOut}>
            <legend className="field-label">Choose one</legend>
            {puzzle.options.map((option) => (
              <label
                key={option}
                className="flex cursor-pointer items-center gap-3 rounded-lg border border-slate-700 bg-night px-4 py-2.5 text-sm text-slate-200 transition-colors hover:border-neon/50 has-[:checked]:border-neon has-[:checked]:bg-neon/10"
              >
                <input
                  type="radio"
                  name="puzzle-answer"
                  value={option}
                  checked={answer === option}
                  onChange={() => setAnswer(option)}
                  className="accent-neon"
                />
                {renderToken(option)}
              </label>
            ))}
          </fieldset>
        )}

        <div className="flex flex-col gap-2 sm:flex-row">
          <Button type="submit" fullWidth isLoading={isSubmitting} disabled={!canSubmit}>
            {isSubmitting ? 'Submitting' : 'Submit'}
          </Button>
          <Button type="button" variant="secondary" fullWidth onClick={onAbandon}>
            {abandonLabel}
          </Button>
        </div>
      </form>
    </section>
  )
}

const FRACTION_PATTERN = /^(-?\d+)\/(\d+)$/

/**
 * A fraction set as stacked numerator over denominator with a rule
 * between (Phase 92), instead of the slash form the server emits.
 * Presentation only: the submitted value stays the plain "n/d" string,
 * so judging is exactly as before.
 */
function FractionView({ numerator, denominator }: { numerator: string; denominator: string }) {
  return (
    <span className="mx-1 inline-flex flex-col items-center align-middle leading-tight">
      <span className="px-1">{numerator}</span>
      <span className="my-0.5 w-full border-t-2 border-current" aria-hidden="true" />
      <span className="px-1">{denominator}</span>
    </span>
  )
}

/**
 * Renders one display token, setting any fraction it contains in stacked
 * form. A whole-token fraction stacks; a composite such as the FRACTION
 * family's "3/10 + 1/4" stacks each part around its operator; anything
 * else - including slope point pairs like "(-16, -1)" - is plain text.
 */
function renderToken(token: string) {
  const single = FRACTION_PATTERN.exec(token)
  if (single) {
    return <FractionView numerator={single[1]} denominator={single[2]} />
  }
  if (token.includes(' + ')) {
    return token.split(' + ').map((part, index) => (
      <Fragment key={index}>
        {index > 0 && ' + '}
        {renderToken(part)}
      </Fragment>
    ))
  }
  return token
}

const MATRIX_ROW_PATTERN = /^\[(-?\d+), (-?\d+)\]$/

/**
 * The two rows of a MATRIX puzzle's matrix, or null when the family is
 * not MATRIX or the first two tokens are not "[a, b]" / "[c, d]" rows.
 */
function matrixRowsFor(
  type: PuzzleChallenge['type'],
  tokens: string[],
): [[number, number], [number, number]] | null {
  if (type !== 'MATRIX' || tokens.length < 2) return null
  const rows = tokens.slice(0, 2).map((token) => {
    const match = MATRIX_ROW_PATTERN.exec(token)
    return match ? ([Number(match[1]), Number(match[2])] as [number, number]) : null
  })
  return rows[0] && rows[1] ? ([rows[0], rows[1]] as [[number, number], [number, number]]) : null
}

/**
 * A MATRIX determinant puzzle as a bracketed 2x2 (Phase 97) instead of
 * two bracket-text chips. Purely presentational - the determinant is
 * still the player's to compute - and announced as one labelled image.
 */
function MatrixView({ rows }: { rows: [[number, number], [number, number]] }) {
  const label = `2x2 matrix: ${rows[0][0]}, ${rows[0][1]}; ${rows[1][0]}, ${rows[1][1]}`
  return (
    <div className="my-5 flex justify-center">
      <span
        role="img"
        aria-label={label}
        className="inline-grid grid-cols-2 gap-x-5 gap-y-1 rounded-sm border-l-[3px] border-r-[3px] border-slate-300/80 px-3 py-2"
      >
        {rows.flatMap((row, rowIndex) =>
          row.map((entry, entryIndex) => (
            <span
              key={`${rowIndex}-${entryIndex}`}
              className="min-w-8 text-center font-mono text-xl text-slate-100"
            >
              {entry}
            </span>
          )),
        )}
      </span>
    </div>
  )
}

/**
 * True when every token is a maze row of the same width over the cell
 * alphabet the GRID provider emits ('.' open, '#' blocked, 'S' start,
 * 'T' target). Anything else falls back to plain token chips.
 */
function isGridRows(tokens: string[]): boolean {
  if (tokens.length === 0) return false
  const width = tokens[0].length
  if (width < 2) return false
  return tokens.every(
    (row) => row.length === width && [...row].every((cell) => '.#ST'.includes(cell)),
  )
}

const GRID_CELL_STYLES: Record<string, string> = {
  '#': 'border-slate-700 bg-slate-800 text-slate-400',
  S: 'border-neon/60 bg-neon/15 font-bold text-neon',
  T: 'border-magenta/60 bg-magenta/15 font-bold text-magenta',
  '.': 'border-slate-800 bg-night/60 text-slate-600',
}

/**
 * The GRID maze as a board of cells (Phase 91) rather than one text row
 * per chip: blocked cells read as walls, the start burns neon and the
 * target magenta. Purely presentational - the server still owns the
 * shortest-path answer - and announced as a single labelled image so
 * assistive tech is not read a grid of punctuation.
 */
function GridBoard({ rows }: { rows: string[] }) {
  return (
    <div
      className="my-5 flex flex-col items-center gap-1"
      role="img"
      aria-label="Maze grid. S is where you start, T is the target, # cells are blocked."
    >
      {rows.map((row, rowIndex) => (
        <div key={rowIndex} className="flex gap-1" aria-hidden="true">
          {[...row].map((cell, cellIndex) => (
            <span
              key={cellIndex}
              className={`flex h-8 w-8 items-center justify-center rounded border font-mono text-sm ${GRID_CELL_STYLES[cell] ?? ''}`}
            >
              {cell}
            </span>
          ))}
        </div>
      ))}
    </div>
  )
}

interface CoordinatePoint {
  x: number
  y: number
}

type PlotMode = 'path' | 'line' | 'segment'

/** Families whose tokens are coordinate points get a plot (Phase 93). */
const PLOT_MODES: Partial<Record<PuzzleChallenge['type'], PlotMode>> = {
  COORDS: 'path',
  SLOPE: 'line',
  DISTANCE: 'segment',
}

const POINT_PATTERN = /^\((-?\d+), (-?\d+)\)$/

/**
 * The points to plot, or null when the family is not a plotting one or
 * any non-"?" token is not a point. The chips below the plot stay: they
 * carry the exact coordinates the plot only shows approximately.
 */
function coordinatePlotFor(
  type: PuzzleChallenge['type'],
  tokens: string[],
): { points: CoordinatePoint[]; mode: PlotMode } | null {
  const mode = PLOT_MODES[type]
  if (!mode) return null
  const points: CoordinatePoint[] = []
  for (const token of tokens) {
    if (token === '?') continue
    const match = POINT_PATTERN.exec(token)
    if (!match) return null
    points.push({ x: Number(match[1]), y: Number(match[2]) })
  }
  return points.length >= 2 ? { points, mode } : null
}

const PLOT_STROKES: Record<PlotMode, string> = {
  path: 'stroke-neon',
  line: 'stroke-magenta',
  segment: 'stroke-amber',
}

/**
 * An SVG scatter of the puzzle's points (Phase 93): the COORDS chain as
 * a connected path, the SLOPE pair on their extended line, the DISTANCE
 * pair as a segment, over faint lattice dots when the range is small
 * enough for them to mean anything. Purely presentational - the server
 * still owns every answer - and announced as one labelled image.
 */
function CoordinatePlot({ points, mode }: { points: CoordinatePoint[]; mode: PlotMode }) {
  const minX = Math.min(...points.map((p) => p.x))
  const maxX = Math.max(...points.map((p) => p.x))
  const minY = Math.min(...points.map((p) => p.y))
  const maxY = Math.max(...points.map((p) => p.y))
  const lx = minX - Math.max(1, (maxX - minX) * 0.15)
  const hx = maxX + Math.max(1, (maxX - minX) * 0.15)
  const ly = minY - Math.max(1, (maxY - minY) * 0.15)
  const hy = maxY + Math.max(1, (maxY - minY) * 0.15)

  const W = 280
  const H = 200
  const M = 30
  const unit = Math.min((W - 2 * M) / (hx - lx), (H - 2 * M) / (hy - ly))
  const originX = M + (W - 2 * M - (hx - lx) * unit) / 2
  const originY = M + (H - 2 * M - (hy - ly) * unit) / 2
  const px = (x: number) => originX + (x - lx) * unit
  const py = (y: number) => originY + (hy - y) * unit

  const lattice: CoordinatePoint[] = []
  if (hx - lx <= 16 && hy - ly <= 16) {
    for (let x = Math.ceil(lx); x <= Math.floor(hx); x++) {
      for (let y = Math.ceil(ly); y <= Math.floor(hy); y++) {
        lattice.push({ x, y })
      }
    }
  }

  const first = points[0]
  const last = points[points.length - 1]
  const label = `Coordinate plot of ${points.map((p) => `(${p.x}, ${p.y})`).join(', ')}`

  return (
    <div className="my-5 flex justify-center">
      <svg
        viewBox={`0 0 ${W} ${H}`}
        className="w-full max-w-sm rounded-lg border border-slate-700/70 bg-night/60"
        role="img"
        aria-label={label}
      >
        {lattice.map((dot, index) => (
          <circle key={index} cx={px(dot.x)} cy={py(dot.y)} r={1.2} className="fill-slate-600" />
        ))}
        {lx <= 0 && hx >= 0 && (
          <line x1={px(0)} y1={py(hy)} x2={px(0)} y2={py(ly)} className="stroke-slate-600" strokeWidth={1} />
        )}
        {ly <= 0 && hy >= 0 && (
          <line x1={px(lx)} y1={py(0)} x2={px(hx)} y2={py(0)} className="stroke-slate-600" strokeWidth={1} />
        )}
        {mode === 'path' && (
          <polyline
            points={points.map((p) => `${px(p.x)},${py(p.y)}`).join(' ')}
            fill="none"
            strokeWidth={2}
            strokeLinecap="round"
            strokeLinejoin="round"
            className={PLOT_STROKES[mode]}
          />
        )}
        {mode === 'line' && (
          <line
            x1={px(first.x - (last.x - first.x) * 0.3)}
            y1={py(first.y - (last.y - first.y) * 0.3)}
            x2={px(last.x + (last.x - first.x) * 0.3)}
            y2={py(last.y + (last.y - first.y) * 0.3)}
            strokeWidth={2}
            strokeLinecap="round"
            className={PLOT_STROKES[mode]}
          />
        )}
        {mode === 'segment' && (
          <line
            x1={px(first.x)}
            y1={py(first.y)}
            x2={px(last.x)}
            y2={py(last.y)}
            strokeWidth={2}
            strokeLinecap="round"
            className={PLOT_STROKES[mode]}
          />
        )}
        {points.map((point, index) => {
          const nearRightEdge = px(point.x) > W - 76
          return (
            <g key={index}>
              <circle cx={px(point.x)} cy={py(point.y)} r={4.5} className="fill-neon text-neon" fill="currentColor" />
              <text
                x={nearRightEdge ? px(point.x) - 7 : px(point.x) + 7}
                y={py(point.y) - 7}
                textAnchor={nearRightEdge ? 'end' : 'start'}
                fontSize={10}
                className="fill-slate-300 font-mono"
              >
                {`(${point.x}, ${point.y})`}
              </text>
            </g>
          )
        })}
      </svg>
    </div>
  )
}

/** Whole seconds left before {@code expiresAt}, measured against the browser clock. */
function secondsRemaining(expiresAt: string): number {
  const expiry = Date.parse(expiresAt)
  if (Number.isNaN(expiry)) return 0
  return Math.ceil((expiry - Date.now()) / 1000)
}

interface PuzzleResultOverlayProps {
  outcome: 'SOLVED' | 'INCORRECT' | 'EXPIRED'
  headline: string
  missionTitle: string
  message: string
  rewards: { experience: number; coins: number }
  leveledUp: boolean
  levelBefore: number
  levelAfter: number
  canRetry: boolean
  onPrimaryAction: () => void
}

/**
 * The result screen after a submission.
 *
 * <p>Every figure shown comes from the server response; the client adds
 * nothing. A wrong or expired attempt deliberately does not reveal the answer -
 * showing it would let a player learn the solution by failing, which is the
 * opposite of a challenge.
 */
export function PuzzleResultOverlay({
  outcome,
  headline,
  missionTitle,
  message,
  rewards,
  leveledUp,
  levelBefore,
  levelAfter,
  canRetry,
  onPrimaryAction,
}: PuzzleResultOverlayProps) {
  const isSolved = outcome === 'SOLVED'

  // Native answer haptics (Phase 128): a success buzz or an error thud,
  // no-ops on the web build.
  useEffect(() => {
    if (isSolved) {
      void successHaptic()
    } else {
      void errorHaptic()
    }
  }, [isSolved])

  return (
    <div
      className="fixed inset-0 z-50 flex items-center justify-center bg-black/80 p-4"
      role="dialog"
      aria-modal="true"
      aria-labelledby="puzzle-result-title"
    >
      <div className="panel w-full max-w-sm p-6 text-center shadow-neon">
        <h2
          id="puzzle-result-title"
          className={`text-lg font-bold tracking-[0.2em] ${
            isSolved ? 'neon-text' : 'text-magenta'
          }`}
        >
          {headline}
        </h2>
        <p className="mt-1 text-sm text-slate-400">{missionTitle}</p>

        {isSolved ? (
          <div className="mt-6 space-y-3">
            <div className="flex items-center justify-between text-sm">
              <span className="uppercase tracking-widest text-slate-400">Experience</span>
              <span className="font-bold text-neon">+{rewards.experience} XP</span>
            </div>
            <div className="flex items-center justify-between text-sm">
              <span className="uppercase tracking-widest text-slate-400">Coins</span>
              <span className="font-bold text-amber">+{rewards.coins}</span>
            </div>
          </div>
        ) : (
          <div className="mt-6 space-y-2">
            <p className="text-sm text-slate-300">{message}</p>
            <p className="text-sm font-semibold text-amber">No rewards earned.</p>
          </div>
        )}

        {isSolved && leveledUp && (
          <div className="mt-6 rounded-lg border border-magenta/40 bg-magenta/10 p-4">
            <p className="text-xs font-bold uppercase tracking-[0.3em] text-magenta">Level up!</p>
            <p className="mt-1 text-lg font-bold text-slate-100">
              Level {levelBefore} → Level {levelAfter}
            </p>
          </div>
        )}

        {isSolved && (
          <p className="mt-4 text-xs text-slate-500">
            Energy was spent when the mission started; it regenerates over time.
          </p>
        )}

        {isSolved && (
          <div className="mt-3">
            <Button
              variant="secondary"
              fullWidth
              onClick={() =>
                void shareText(
                  'Cyber Heist',
                  `I just scored +${rewards.experience} XP on ${missionTitle} in Cyber Heist!`,
                )
              }
            >
              Share result
            </Button>
          </div>
        )}

        <div className="mt-6">
          <Button fullWidth onClick={onPrimaryAction}>
            {isSolved ? 'Continue' : canRetry ? 'Try again' : 'Return to missions'}
          </Button>
        </div>
      </div>
    </div>
  )
}

interface EnergyMeterProps {
  energy: number
  maximum: number
  regenerationEnabled: boolean
  regenerationAmount: number
  regenerationIntervalSeconds: number
  nextRegenerationAt: string | null
}

/**
 * The energy readout.
 *
 * <p>Displays what the server last reported and nothing it worked out itself.
 * The countdown to `nextRegenerationAt` is a convenience for the player, but
 * the server recomputes the balance whenever state is read or a mission is
 * started, so a stale client figure can never overdraw an account - the start
 * call would simply be refused with the real number.
 */
export function EnergyMeter({
  energy,
  maximum,
  regenerationEnabled,
  regenerationAmount,
  regenerationIntervalSeconds,
  nextRegenerationAt,
}: EnergyMeterProps) {
  const percentage = maximum <= 0 ? 0 : Math.min(100, Math.round((energy / maximum) * 100))
  const isLow = energy <= 0

  return (
    <div className="panel p-4" aria-label="Energy">
      <div className="flex items-baseline justify-between gap-3">
        <span className="text-xs uppercase tracking-widest text-slate-400">Energy</span>
        <span className="text-lg font-bold tabular-nums text-neon">
          ⚡ {energy} / {maximum}
        </span>
      </div>

      <div
        role="progressbar"
        aria-valuenow={energy}
        aria-valuemin={0}
        aria-valuemax={maximum}
        aria-label="Energy remaining"
        className="mt-2 h-2 w-full overflow-hidden rounded-full bg-slate-800"
      >
        <div
          className={`h-full transition-[width] duration-500 ${
            isLow ? 'bg-rose-400' : 'bg-gradient-to-r from-neon to-magenta'
          }`}
          style={{ width: `${percentage}%` }}
        />
      </div>

      {regenerationEnabled ? (
        <p className="mt-2 text-[0.65rem] text-slate-500">
          +{regenerationAmount} every {describeInterval(regenerationIntervalSeconds)}
          {nextRegenerationAt ? (
            <>
              {' · '}
              <NextRegeneration at={nextRegenerationAt} />
            </>
          ) : null}
        </p>
      ) : (
        <p className="mt-2 text-[0.65rem] text-slate-500">Regeneration is switched off.</p>
      )}

      {isLow && <p className="mt-1 text-[0.65rem] text-amber">Not enough energy to start a mission.</p>}
    </div>
  )
}

/** The wait until the next unit, or nothing once it is due. */
function NextRegeneration({ at }: { at: string }) {
  const target = Date.parse(at)
  const [remaining, setRemaining] = useState(() => Math.ceil((target - Date.now()) / 1000))

  useEffect(() => {
    const tick = window.setInterval(() => {
      setRemaining(Math.ceil((target - Date.now()) / 1000))
    }, 1000)
    return () => window.clearInterval(tick)
  }, [target])

  if (remaining <= 0) return <span>regenerating</span>
  return <span>next in {formatCountdown(remaining)}</span>
}