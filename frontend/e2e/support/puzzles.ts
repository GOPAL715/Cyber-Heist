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
  type:
    | 'CIPHER'
    | 'SEQUENCE'
    | 'PATTERN'
    | 'LOGIC'
    | 'TIMED'
    | 'GRID'
    | 'FRACTION'
    | 'SLOPE'
    | 'COORDS'
    | 'DISTANCE'
    | 'MATRIX'
    | 'COMPLEX'
    | 'VECTORS'
    | 'SETS'
    | 'WORK'
    | 'RATIOS'
    | 'INTEREST'
    | 'GRAPH'
  title: string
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
    case 'GRID':
      return solveGrid(puzzle)
    case 'FRACTION':
      return solveFraction(puzzle)
    case 'SLOPE':
      return solveSlope(puzzle)
    case 'COORDS':
      return solveCoords(puzzle)
    case 'DISTANCE':
      return solveDistance(puzzle)
    case 'MATRIX':
      return solveMatrix(puzzle)
    case 'COMPLEX':
      return solveComplex(puzzle)
    case 'VECTORS':
      return solveVectors(puzzle)
    case 'SETS':
      return solveSets(puzzle)
    case 'WORK':
      return solveWork(puzzle)
    case 'RATIOS':
      return solveRatios(puzzle)
    case 'INTEREST':
      return solveInterest(puzzle)
    case 'GRAPH':
      return solveGraph(puzzle)
    default:
      return null
  }
}

/** Determinant a*d - b*c of the shown 2x2, matched to its option by value. */
function solveMatrix(puzzle: PuzzleLike): string | null {
  const rowPattern = /^\[(-?\d+), (-?\d+)\]$/
  const rows = puzzle.sequence.slice(0, 2).map((token) => {
    const match = rowPattern.exec(token)
    return match ? [Number(match[1]), Number(match[2])] : null
  })
  if (rows.some((row) => row === null)) return null
  const [[a, b], [c, d]] = rows as Array<[number, number]>
  return optionWithValue(puzzle.options, a * d - b * c, 1)
}

/** Graph measure by the titled question, recomputed from the shown edges. */
function solveGraph(puzzle: PuzzleLike): string | null {
  if (!puzzle.sequence[0]?.startsWith('Nodes:')) return null
  const nodes = puzzle.sequence[0].slice('Nodes:'.length).trim().split(' ')
  const adjacency = new Map<string, Set<string>>(nodes.map((n) => [n, new Set<string>()]))
  const edges: Array<[string, string]> = []
  for (const token of puzzle.sequence.slice(1)) {
    if (token === '?') continue
    const match = /^([A-Z])-([A-Z])$/.exec(token)
    if (!match) return null
    adjacency.get(match[1])?.add(match[2])
    adjacency.get(match[2])?.add(match[1])
    edges.push([match[1], match[2]])
  }
  let answer: string
  if (puzzle.title === 'Count the edges') {
    answer = String(edges.length)
  } else if (puzzle.title === 'Node degree') {
    const named = /node ([A-Z])\?/.exec(puzzle.question)?.[1]
    if (!named || !adjacency.has(named)) return null
    answer = String(adjacency.get(named)?.size)
  } else if (puzzle.title === 'Count the triangles') {
    let triangles = 0
    for (let i = 0; i < nodes.length; i++) {
      for (let j = i + 1; j < nodes.length; j++) {
        for (let k = j + 1; k < nodes.length; k++) {
          if (
            adjacency.get(nodes[i])?.has(nodes[j]) &&
            adjacency.get(nodes[j])?.has(nodes[k]) &&
            adjacency.get(nodes[i])?.has(nodes[k])
          ) {
            triangles++
          }
        }
      }
    }
    answer = String(triangles)
  } else {
    const seen = new Set<string>()
    let components = 0
    for (const start of nodes) {
      if (seen.has(start)) continue
      components++
      const stack = [start]
      seen.add(start)
      while (stack.length > 0) {
        const current = stack.pop() as string
        for (const next of adjacency.get(current) ?? []) {
          if (!seen.has(next)) {
            seen.add(next)
            stack.push(next)
          }
        }
      }
    }
    answer = String(components)
  }
  return puzzle.options.includes(answer) ? answer : null
}

/** Ledger figure by the titled question (interest, total, rate, or principal). */
function solveInterest(puzzle: PuzzleLike): string | null {
  const figures = new Map<string, number>()
  for (const token of puzzle.sequence) {
    if (token === '?') continue
    const colon = token.indexOf(': ')
    if (colon < 0) return null
    figures.set(token.slice(0, colon), Number(token.slice(colon + 2).replace('$', '').replace('%', '')))
  }
  const p = figures.get('Principal')
  const interest = figures.get('Interest')
  const rate = figures.get('Rate')
  const years = figures.get('Years')
  if (years === undefined) return null
  let answer: string
  if (puzzle.title === 'Simple interest' && p !== undefined && rate !== undefined) {
    answer = '$' + (p * rate * years) / 100
  } else if (puzzle.title === 'Total amount' && p !== undefined && rate !== undefined) {
    answer = '$' + (p + (p * rate * years) / 100)
  } else if (puzzle.title === 'Find the rate' && p !== undefined && interest !== undefined) {
    answer = (interest * 100) / (p * years) + '%'
  } else if (puzzle.title === 'Find the principal' && interest !== undefined && rate !== undefined) {
    answer = '$' + (interest * 100) / (rate * years)
  } else {
    return null
  }
  return puzzle.options.includes(answer) ? answer : null
}

/** Missing ratio term: scale the base ratio by the known term's factor. */
function solveRatios(puzzle: PuzzleLike): string | null {
  const baseMatch = /^(\d+) : (\d+)$/.exec(puzzle.sequence[0])
  if (!baseMatch) return null
  const baseFirst = Number(baseMatch[1])
  const baseSecond = Number(baseMatch[2])
  const findSecond = /^(\d+) : \?$/.exec(puzzle.sequence[1])
  if (findSecond) {
    const known = Number(findSecond[1])
    if (known % baseFirst !== 0) return null
    const answer = String(baseSecond * (known / baseFirst))
    return puzzle.options.includes(answer) ? answer : null
  }
  const findFirst = /^\? : (\d+)$/.exec(puzzle.sequence[1])
  if (findFirst) {
    const known = Number(findFirst[1])
    if (known % baseSecond !== 0) return null
    const answer = String(baseFirst * (known / baseSecond))
    return puzzle.options.includes(answer) ? answer : null
  }
  return null
}

/** Combined finishing time: reciprocal of the summed rates, matched by value. */
function solveWork(puzzle: PuzzleLike): string | null {
  const hours: number[] = []
  for (const token of puzzle.sequence) {
    if (token === '?') continue
    const match = /: (\d+) hours?$/.exec(token)
    if (!match) return null
    hours.push(Number(match[1]))
  }
  if (hours.length === 0) return null
  let n = 0
  let d = 1
  for (const h of hours) {
    n = n * h + d
    d *= h
    const divisor = gcd(n, d)
    n /= divisor
    d /= divisor
  }
  const timeN = d
  const timeD = n
  return (
    puzzle.options.find((option) => {
      const parsed = parseValue(option)
      return parsed !== null && parsed[0] * timeD === timeN * parsed[1]
    }) ?? null
  )
}

/** Set operation by the named title, matched to its option as a set. */
function solveSets(puzzle: PuzzleLike): string | null {
  const parseSet = (raw: string): Set<number> | null => {
    const match = /\{([^}]*)\}/.exec(raw)
    if (!match) return null
    const inner = match[1].trim()
    return new Set(inner === '' ? [] : inner.split(',').map((part) => Number(part.trim())))
  }
  const a = parseSet(puzzle.sequence[0])
  const b = parseSet(puzzle.sequence[1])
  if (!a || !b) return null
  const expected = new Set<number>()
  for (const element of new Set([...a, ...b])) {
    let combined: boolean
    if (puzzle.title.includes('Union')) combined = a.has(element) || b.has(element)
    else if (puzzle.title.includes('Intersection')) combined = a.has(element) && b.has(element)
    else if (puzzle.title.includes('Difference')) combined = a.has(element) && !b.has(element)
    else combined = a.has(element) !== b.has(element)
    if (combined) expected.add(element)
  }
  return (
    puzzle.options.find((option) => {
      const parsed = parseSet(option)
      return (
        parsed !== null &&
        parsed.size === expected.size &&
        [...expected].every((element) => parsed.has(element))
      )
    }) ?? null
  )
}

/** Add, dot product or magnitude of the difference, by the named title. */
function solveVectors(puzzle: PuzzleLike): string | null {
  const points = pointsOf(puzzle)
  if (!points) return null
  const [a, b] = points
  let answer: string
  if (puzzle.title === 'Add vectors') {
    answer = `(${a.x + b.x}, ${a.y + b.y})`
  } else if (puzzle.title === 'Dot product') {
    answer = String(a.x * b.x + a.y * b.y)
  } else {
    const dx = a.x - b.x
    const dy = a.y - b.y
    answer = String(Math.round(Math.sqrt(dx * dx + dy * dy)))
  }
  return puzzle.options.includes(answer) ? answer : null
}

/** Parses one canonical complex dressing back to [real, imaginary]. */
function parseComplex(token: string): [number, number] | null {
  const inner = token.startsWith('(') && token.endsWith(')') ? token.slice(1, -1) : token
  let match = /^(-?\d+)$/.exec(inner)
  if (match) return [Number(match[1]), 0]
  match = /^(-?\d+)i$/.exec(inner)
  if (match) return [0, Number(match[1])]
  match = /^(-?\d+) \+ (\d+)i$/.exec(inner)
  if (match) return [Number(match[1]), Number(match[2])]
  match = /^(-?\d+) - (\d+)i$/.exec(inner)
  if (match) return [Number(match[1]), -Number(match[2])]
  return null
}

/** Add, subtract or multiply by the named title, matched to its option by value. */
function solveComplex(puzzle: PuzzleLike): string | null {
  const left = parseComplex(puzzle.sequence[0])
  const right = parseComplex(puzzle.sequence[1])
  if (!left || !right) return null
  let expected: [number, number]
  if (puzzle.title.startsWith('Add')) {
    expected = [left[0] + right[0], left[1] + right[1]]
  } else if (puzzle.title.startsWith('Subtract')) {
    expected = [left[0] - right[0], left[1] - right[1]]
  } else {
    expected = [
      left[0] * right[0] - left[1] * right[1],
      left[0] * right[1] + left[1] * right[0],
    ]
  }
  return (
    puzzle.options.find((option) => {
      const parsed = parseComplex(option)
      return parsed !== null && parsed[0] === expected[0] && parsed[1] === expected[1]
    }) ?? null
  )
}

/** Shortest route from S to T over the maze rows, breadth-first. */
function solveGrid(puzzle: PuzzleLike): string | null {
  const rows = puzzle.sequence
  let start: [number, number] | null = null
  let target: [number, number] | null = null
  for (let r = 0; r < rows.length; r++) {
    for (let c = 0; c < rows[r].length; c++) {
      if (rows[r][c] === 'S') start = [r, c]
      if (rows[r][c] === 'T') target = [r, c]
    }
  }
  if (!start || !target) return null

  const seen = new Set<string>([`${start[0]},${start[1]}`])
  const queue: Array<{ r: number; c: number; d: number }> = [{ r: start[0], c: start[1], d: 0 }]
  while (queue.length > 0) {
    const { r, c, d } = queue.shift() as { r: number; c: number; d: number }
    if (r === target[0] && c === target[1]) return String(d)
    for (const [dr, dc] of [[1, 0], [-1, 0], [0, 1], [0, -1]] as const) {
      const nr = r + dr
      const nc = c + dc
      const key = `${nr},${nc}`
      if (nr < 0 || nr >= rows.length || nc < 0 || nc >= rows[0].length) continue
      if (rows[nr][nc] === '#' || seen.has(key)) continue
      seen.add(key)
      queue.push({ r: nr, c: nc, d: d + 1 })
    }
  }
  return null
}

/** Parses "a/b" or a plain integer into [numerator, denominator]. */
function parseValue(raw: string): [number, number] | null {
  const slash = raw.indexOf('/')
  if (slash >= 0) {
    const n = Number(raw.slice(0, slash))
    const d = Number(raw.slice(slash + 1))
    return Number.isInteger(n) && Number.isInteger(d) && d !== 0 ? [n, d] : null
  }
  const n = Number(raw)
  return Number.isInteger(n) ? [n, 1] : null
}

/** The option whose value equals n/d, however it is dressed (e.g. "1/1" vs "1"). */
function optionWithValue(options: string[], n: number, d: number): string | null {
  return (
    options.find((option) => {
      const parsed = parseValue(option)
      return parsed !== null && parsed[0] * d === n * parsed[1]
    }) ?? null
  )
}

function gcd(a: number, b: number): number {
  let x = Math.abs(a)
  let y = Math.abs(b)
  while (y !== 0) {
    const t = x % y
    x = y
    y = t
  }
  return x
}

/** Simplify, compare or add, told apart by the named question - as a player tells them. */
function solveFraction(puzzle: PuzzleLike): string | null {
  const tokens = puzzle.sequence.filter((token) => token !== '?')
  if (puzzle.question.includes('greater')) {
    const left = parseValue(tokens[0])
    const right = parseValue(tokens[1])
    if (!left || !right) return null
    const cross = left[0] * right[1] - right[0] * left[1]
    const symbol = cross === 0 ? '=' : cross > 0 ? '>' : '<'
    return puzzle.options.includes(symbol) ? symbol : null
  }
  if (puzzle.question.includes('Add the fractions')) {
    const parts = tokens[0].split(' + ').map(parseValue)
    if (parts.length !== 2 || parts.some((p) => p === null)) return null
    const [a, b] = parts as Array<[number, number]>
    const n = a[0] * b[1] + b[0] * a[1]
    const d = a[1] * b[1]
    return optionWithValue(puzzle.options, n, d)
  }
  const only = parseValue(tokens[0])
  if (!only) return null
  return optionWithValue(puzzle.options, only[0], only[1])
}

const POINT_PATTERN = /^\((-?\d+), (-?\d+)\)$/

function pointsOf(puzzle: PuzzleLike): Array<{ x: number; y: number }> | null {
  const points: Array<{ x: number; y: number }> = []
  for (const token of puzzle.sequence) {
    if (token === '?') continue
    const match = POINT_PATTERN.exec(token)
    if (!match) return null
    points.push({ x: Number(match[1]), y: Number(match[2]) })
  }
  return points.length >= 2 ? points : null
}

/** Rise over run between the two shown points, matched to the answering option. */
function solveSlope(puzzle: PuzzleLike): string | null {
  const points = pointsOf(puzzle)
  if (!points) return null
  const dx = points[1].x - points[0].x
  const dy = points[1].y - points[0].y
  if (dx === 0) return null
  const divisor = gcd(dy, dx) || 1
  let n = dy / divisor
  let d = dx / divisor
  if (d < 0) {
    n = -n
    d = -d
  }
  return optionWithValue(puzzle.options, n, d)
}

/** The chain's next point: last shown plus the step between the first two. */
function solveCoords(puzzle: PuzzleLike): string | null {
  const points = pointsOf(puzzle)
  if (!points) return null
  const stepX = points[1].x - points[0].x
  const stepY = points[1].y - points[0].y
  const last = points[points.length - 1]
  const answer = `(${last.x + stepX}, ${last.y + stepY})`
  return puzzle.options.includes(answer) ? answer : null
}

/** Distance (always a whole number by construction) or midpoint, by the named question. */
function solveDistance(puzzle: PuzzleLike): string | null {
  const points = pointsOf(puzzle)
  if (!points) return null
  if (puzzle.question.includes('midpoint')) {
    const formatHalf = (doubled: number) =>
      doubled % 2 === 0
        ? String(doubled / 2)
        : `${doubled < 0 ? '-' : ''}${Math.floor(Math.abs(doubled) / 2)}.5`
    const answer = `(${formatHalf(points[0].x + points[1].x)}, ${formatHalf(points[0].y + points[1].y)})`
    return puzzle.options.includes(answer) ? answer : null
  }
  const dx = points[1].x - points[0].x
  const dy = points[1].y - points[0].y
  const distance = Math.round(Math.sqrt(dx * dx + dy * dy))
  return puzzle.options.includes(String(distance)) ? String(distance) : null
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
