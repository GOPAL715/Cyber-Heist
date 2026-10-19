/**
 * Client-side puzzle solvers for the E2E suite.
 *
 * The API never returns an answer, so the suite reads each puzzle the way a
 * player does - the prompt, the tokens and the rule the question names - and
 * derives the answer itself. This mirrors the derivation the live verification
 * scripts use. CIPHER deliberately has no solver: its plaintext is generated
 * from the alphabet rather than reasoned from the prompt, so there is nothing
 * to derive. Journeys therefore steer clear of CIPHER missions.
 */
export interface PuzzleLike {
  type: 'CIPHER' | 'SEQUENCE' | 'PATTERN' | 'LOGIC' | 'TIMED'
  question: string
  sequence: string[]
  options: string[]
}

export function solvePuzzle(puzzle: PuzzleLike): string | null {
  switch (puzzle.type) {
    case 'SEQUENCE':
      return solveSequence(puzzle)
    case 'PATTERN':
      return solvePattern(puzzle)
    case 'LOGIC':
      return solveLogic(puzzle)
    case 'TIMED':
      return puzzle.sequence[0] ?? null
    default:
      return null
  }
}

/** Reads the rule out of the question and extends the series by it. */
function solveSequence(puzzle: PuzzleLike): string | null {
  const terms = puzzle.sequence.filter((token) => token !== '?').map(Number)
  if (terms.length < 3 || terms.some(Number.isNaN)) return null

  if (puzzle.question.includes('increases by the same amount')) {
    return String(terms[terms.length - 1] + (terms[1] - terms[0]))
  }
  if (puzzle.question.includes('multiplied by the same factor')) {
    return String(terms[terms.length - 1] * (terms[1] / terms[0]))
  }
  if (puzzle.question.includes('operations alternate')) {
    const add = terms[1] - terms[0]
    const factor = terms[2] / terms[1]
    const nextIsMultiplication = terms.length % 2 === 0
    return String(
      nextIsMultiplication ? terms[terms.length - 1] * factor : terms[terms.length - 1] + add,
    )
  }
  return null
}

/**
 * A grid whose rows shift each symbol back one column. The step is read off
 * column 0 - the hole is never in the last column, so column 0 is visible -
 * and the gap is filled with the same step.
 */
function solvePattern(puzzle: PuzzleLike): string | null {
  const letters = 'ABCDEFGH'
  const rows = puzzle.sequence.map((line) => line.split(' '))
  if (rows.length < 2 || rows[0].length !== rows.length) return null

  const indexOf = (symbol: string) => letters.indexOf(symbol)
  const step = (indexOf(rows[1][0]) - indexOf(rows[0][0]) + letters.length) % letters.length
  if (step === 0) return null

  let gapRow = -1
  let gapColumn = -1
  for (let row = 0; row < rows.length; row++) {
    for (let column = 0; column < rows[row].length; column++) {
      if (rows[row][column] === '?') {
        gapRow = row
        gapColumn = column
      }
    }
  }
  if (gapRow < 0) return null

  const origin = indexOf(rows[0][0])
  const value =
    ((origin + gapRow * step - gapColumn * step) % letters.length + letters.length) %
    letters.length
  return letters[value]
}

/** Directed reachability: report the option the walk from the start never hits. */
function solveLogic(puzzle: PuzzleLike): string | null {
  const start = /Starting at (\S+?), which node/.exec(puzzle.question)?.[1]
  if (!start) return null

  const edges = new Map<string, string[]>()
  for (const line of puzzle.sequence) {
    const edge = /^\s*(\S+)\s*->\s*(\S+)\s*$/.exec(line)
    if (!edge) continue
    edges.set(edge[1], [...(edges.get(edge[1]) ?? []), edge[2]])
  }

  const seen = new Set([start])
  const queue = [start]
  while (queue.length > 0) {
    const node = queue.shift() as string
    for (const next of edges.get(node) ?? []) {
      if (!seen.has(next)) {
        seen.add(next)
        queue.push(next)
      }
    }
  }

  return puzzle.options.find((option) => !seen.has(option)) ?? null
}
