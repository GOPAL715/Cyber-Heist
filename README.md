# CYBER HEIST

A cyberpunk-themed browser game.

- **Phase 1** — technical foundation and authentication.
- **Phase 2** — player progression (XP, levels, coins, energy) and the mission system.
- **Phase 3** — the puzzle engine and passive energy regeneration.
- **Phase 4** — the item catalogue, shop, inventory and equipment.
- **Phase 5** — the skill tree and player abilities.
- **Phase 6** — the boss catalogue and multi-stage encounters.
- **Phase 7** — achievements, daily challenges and login/activity streaks.
- **Phase 8** — consumables and leaderboards.
- **Phase 9** — item sets.
- **Phase 10** — friends.
- **Phase 11** — friends activity feed.
- **Phase 12** — async puzzle duels between friends.
- **Phase 13** — realtime duel transport (WebSocket).
- **Phase 14** — random-opponent matchmaking and presence.
- **Phase 15** — generative puzzle families (Anagram, Arithmetic).
- **Phase 16** — profile flair (titles and avatars).
- **Phase 17** — The Oracle boss and elite generative missions.
- **Phase 18** — weekly tournament seasons with settled prizes.
- **Phase 19** — tournament champion titles in profile flair.
- **Phase 20** — everyone activity feed beyond friends.
- **Phase 21** — The Sphinx boss and elite generative missions.
- **Phase 22** — tournament season history on profiles.
- **Phase 23** — cursor pagination for the everyone feed.
- **Phase 24** — The Warden boss and classic-family missions.
- **Phase 25** — head-to-head duel records between players.
- **Phase 26** — one-click duel rematches from the profile panel.
- **Phase 27** — The Singularity capstone boss and final missions.
- **Phase 28** — prestige boss rematches.
- **Phase 29** — prestige tiers (NG+1 to NG+3).
- **Phase 30** — capstone achievement for defeating all nine bosses.
- **Phase 31** — prestige tiers for mission reruns.
- **Phase 32** — prestige capstone achievements.
- **Phase 33** — season-over-season rival history.
- **Phase 34** — prestige ultra-capstone achievements.
- **Phase 35** — MEMORY puzzle family, The Mnemonist boss.
- **Phase 36** — Season MVP titles for dominant tournament wins.
- **Phase 37** — prestige-scaled daily challenges.
- **Phase 38** — BINARY puzzle family, The Overflow boss.
- **Phase 39** — Perfect Prestige Day capstone achievement.
- **Phase 40** — COORDS puzzle family, The Navigator boss.
- **Phase 41** — Perfect Prestige Week capstone achievement.
- **Phase 42** — GRID puzzle family, The Labyrinth boss.
- **Phase 43** — Perfect Prestige Month capstone achievement.
- **Phase 44** — ROMAN puzzle family, The Caesar boss.
- **Phase 45** — Perfect Prestige Year capstone achievement.
- **Phase 46** — CLOCK puzzle family, The Chronometer boss.
- **Phase 47** — EQUATION puzzle family, The Alchemist boss.
- **Phase 48** — FRACTION puzzle family, The Divider boss.
- **Phase 49** — PRIME puzzle family, The Indivisible boss.
- **Phase 50** — PERCENTAGE puzzle family, The Bargain boss.
- **Phase 51** — GCDLCM puzzle family, The Factor boss.
- **Phase 52** — TEMPERATURE puzzle family, The Thermostat boss.
- **Phase 53** — LENGTH puzzle family, The Ruler boss.
- **Phase 54** — WEIGHT puzzle family, The Scale boss.
- **Phase 55** — POWERS puzzle family, The Exponent boss.
- **Phase 56** — SPEED puzzle family, The Velocity boss.
- **Phase 57** — COMBINATORICS puzzle family, The Combinator boss.
- **Phase 58** — AREA puzzle family, The Square boss.
- **Phase 59** — VOLUME puzzle family, The Tank boss.
- **Phase 60** — DURATION puzzle family, The Deadline boss.
- **Phase 61** — ROUNDING puzzle family, The Approximator boss.
- **Phase 62** — ROOTS puzzle family, The Radical boss.
- **Phase 63** — LOGARITHMS puzzle family, The Logarithm boss.
- **Phase 64** — STATISTICS puzzle family, The Average boss.
- **Phase 65** — FACTORIAL puzzle family, The Factorial boss.
- **Phase 66** — The Revenant boss, Second Wind mission.
- **Phase 67** — ANGLES puzzle family, The Protractor boss.
- **Phase 68** — A1Z26 puzzle family, The Codebook boss.
- **Phase 69** — ZONE puzzle family, The Meridian boss.
- **Phase 70** — FUNCTIONS puzzle family, The Function boss.
- **Phase 71** — The Sentinel boss, Night Watch mission.
- **Phase 72** — DISTANCE puzzle family, The Gap boss.
- **Phase 73** — Every Family capstone achievement.
- **Phase 74** — The Gatekeeper boss, Gate Crash mission.
- **Phase 75** — Hot-path indexes for milestone evaluation queries.
- **Phase 76** — PROBABILITY puzzle family, The Odds boss.
- **Phase 77** — The Relic boss, Archive Dig mission.
- **Phase 78** — Every Boss capstone achievement.
- **Phase 79** — VIETA puzzle family, Vieta boss.
- **Phase 80** — HEX puzzle family, The Hexadecimal boss.
- **Phase 81** — The Observer boss, Glass House mission.
- **Phase 82** — FIBONACCI puzzle family, The Golden Ratio boss.
- **Phase 83** — The Curator boss, Vault Tour mission.
- **Phase 84** — Marathon capstone achievement.
- **Phase 85** — Frontend patch sweep: in-range dependency updates (ESLint 10.17, Playwright 1.66, jsdom 31.2, `@testing-library/user-event` 14.6.15, `@types/node` 24.19.5); Spring Boot 4.2.1 not yet released (due 2026-12-17), TypeScript 7 / `@types/node` 26 majors deliberately deferred.
- **Phase 86** — Second hot-path index sweep (V77): composite indexes for boss-encounter victory/prestige measures, cooldown and history lookups, mission-progress completion/prestige counts, player-achievement unlock recency, and the duels-won measure.
- **Phase 87** — SLOPE puzzle family, The Gradient boss.
- **Phase 88** — The Intruder boss, Back Corridor mission.
- **Phase 89** — Every Mission capstone achievement.
- **Phase 90** — Deterministic puzzle windows: attempt instants truncated to millisecond wire precision at construction, eliminating the one-millisecond deadline-representation flake.
- **Phase 91** — GRID puzzles render as a proper maze board (walls, neon start, magenta target) across mission, duel and boss screens, with a plain-token fallback for non-grid shapes.
- **Phase 92** — Fractions render in stacked numerator-over-bar typography in puzzle tokens and options (including composite sums and negative slopes); submitted values remain the plain `n/d` strings.
- **Phase 93** — COORDS, SLOPE and DISTANCE puzzles get an SVG coordinate plot (chain path, extended line, or segment over a faint lattice) above the exact-value chips.
- **Phase 94** — Playwright browser coverage for the specialised renderings: a new rendering journey drives GRID, FRACTION, SLOPE, COORDS and DISTANCE missions through the real UI, asserts each board, and solves through the rendered options (new client-side solvers in the e2e support module).
- **Phase 95** — MATRIX puzzle family (2x2 determinants), The Determinant boss.
- **Phase 96** — The Vigil boss, Dusk Rounds mission.
- **Phase 97** — MATRIX puzzles render as a bracketed 2x2 matrix, with the e2e solver and rendering-journey case to match.
- **Phase 98** — Dashboard daily challenges keyed by code + prestige tier (as DailyPage already did), eliminating the duplicate-key warnings the journey run surfaced.
- **Phase 99** — COMPLEX puzzle family (complex-number arithmetic), The Imaginary boss.
- **Phase 100** — The Herald boss, First Light mission.
- **Phase 101** — COMPLEX joins the Playwright rendering journey (client-side solver + board case), completing browser coverage for every specialised rendering.
- **Phase 102** — VECTORS puzzle family (addition, dot products, magnitudes), The Vector boss.
- **Phase 103** — The Tensor boss, Field Lines mission.
- **Phase 104** — VECTORS joins the Playwright rendering journey (client-side solver + board case).
- **Phase 105** — SETS puzzle family (set operations), The Union boss.
- **Phase 106** — The Venn boss, Overlap Zone mission.
- **Phase 107** — SETS joins the Playwright rendering journey (client-side solver + board case).
- **Phase 108** — WORK puzzle family (combined rates), The Crew boss.
- **Phase 109** — The Foreman boss, Shift Crew mission.
- **Phase 110** — WORK joins the Playwright rendering journey (client-side solver + board case).
- **Phase 111** — RATIOS puzzle family (ratio scaling), The Proportion boss.
- **Phase 112** — The Ratio boss, Ratio Gate mission.
- **Phase 113** — RATIOS joins the Playwright rendering journey (client-side solver + board case).
- **Phase 114** — INTEREST puzzle family (simple interest and its ledger inverses), The Ledger boss.
- **Phase 115** — The Banker boss, Vault Loan mission.
- **Phase 116** — INTEREST joins the Playwright rendering journey (client-side solver + board case).
- **Phase 117** — GRAPH puzzle family (read a shown graph), The Graph boss.
- **Phase 118** — The Node boss, Mesh Router mission.
- **Phase 119** — Concurrency flake root-caused: test H2 lock timeout raised to 10s (the profile-lock queue the concurrency test verifies legitimately exceeds H2's 1s default under load; production PG waits indefinitely).
- **Phase 120** — GRAPH joins the Playwright rendering journey (client-side solver + board case).
- **Phase 121** — INEQUALITIES puzzle family (solve for the exact bound), The Threshold boss.
- **Phase 122** — The Barrier boss, Clear Bar mission.
- **Phase 123** — Adaptive Mastery Engine: per-family mastery estimated from submitted mission history (difficulty-weighted accuracy discounted by evidence volume, with trend and a recommended practice difficulty), surfaced on the dashboard weakest-first.
- **Phase 124** — Live rooms backend: host-created code-joined races through generated puzzles with server-side scoring, lock-serialised advancement, and placement awards (frontend follows).
- **Phase 125** — Mobile foundation: Capacitor Android/iOS shells (com.cyberheist.app, target SDK 37) around the existing web app, branded generated icons/splashes, store-minimal permissions, and a verified local Android build.
- **Phase 126** — Mobile test pass: Pixel-viewport Playwright journey over every surface (found and fixed a 669px nav overflow, a 166px achievements-strip overflow, a CORS block on Capacitor origins, mixed-content blocking on emulator HTTP, and a duel WebSocket subprotocol negotiation failure real browsers hit).
- **Phase 127** — Public backend: Render blueprint CORS widened for Capacitor origins; a temporary tunnelled instance verified end-to-end over public HTTPS.
- **Phase 128** — Native wiring: answer haptics, push-token registration (device_tokens), local streak reminders, share sheet, themed status bar/splash, and an Android back button that navigates instead of exiting.
- **Phase 129** — Store-compliance pack: password-confirmed account deletion (backend + Profile danger zone), public Privacy Policy and Delete-account pages linked from auth screens, iOS PrivacyInfo manifest wired into the Xcode project, env-gated Android release signing, and `docs/STORE.md` with the full submission runbook.
- **Phase 130 (current)** — Live-room frontend: create/join by six-character code across all 51 puzzle families, host-only start/finish controls, live question play with polling, answer feedback, live standings, and final podium results (backend now reports the caller's host seat explicitly).

Implemented gameplay loop:

> View missions → start mission → **receive a puzzle** → solve it → submit →
> server validates → rewards → update XP/coins/energy → level up →
> **earn a skill point** → unlock a skill → **rewards improve**

And, once a player passes a boss's level gate:

> Pick a boss → pay its energy once → **three phases, each a puzzle** →
> server reads the phase's damage and moves the boss's integrity →
> win and be paid, or lose everything and cool down

And, every action feeds the milestone system:

> Play → make progress → **unlock achievement / complete daily** → receive
> reward → continue progress

Social feeds, AI-generated content,
payments and microtransactions are **out of scope**
and are not implemented. The schema and code are laid out so those systems can
be added later without a redesign.

---

## Architecture

Two independent applications behind one versioned REST API.

```text
┌──────────────────────┐        HTTPS / JSON        ┌────────────────────────┐
│  React 19 + Vite SPA │ ───────────────────────▶  │  Spring Boot REST API  │
│  TS · Tailwind · RR  │ ◀───────────────────────  │  Security · JPA        │
└──────────────────────┘                           └───────────┬────────────┘
                                                             │ JDBC
                                                   ┌─────────▼──────────┐
                                                   │   PostgreSQL 17+   │
                                                   │  Flyway migrations │
                                                   └────────────────────┘
```

**Backend layering** — each package has one job:

| Layer | Responsibility |
| --- | --- |
| controller | HTTP in/out only. No business logic. |
| service | Business rules, transactions, ownership checks. |
| repository | Parameterised data access via Spring Data JPA. |
| entity | JPA mappings. Never serialised to JSON directly. |
| dto | The only shapes that cross the API boundary. |
| security | JWT creation/validation, filters, current-user resolution. |
| exception | Typed failures plus one central handler. |

**Frontend layering** — components never call `fetch` directly:

```text
pages / layouts  →  useAuth() context  →  services/  →  apiClient (fetch)
```

`apiClient.ts` is the only file that touches `fetch`; it attaches the bearer
token, unwraps the response envelope and converts failures into a typed
`ApiError`.

### Authentication flow

```text
register ─▶ create User (BCrypt hash, PLAYER) + create PlayerProfile
           └─ one transaction, so a player never exists without game state,
              and the free Basic Laptop is granted and equipped in the same
              transaction

login    ─▶ verify password ─▶ issue JWT access token (body) + opaque
                                  refresh token as an HttpOnly cookie (only
                                  its SHA-256 hash is stored server-side)

refresh  ─▶ read cookie → validate hash → check expiry + revocation →
            revoke the presented token → issue a new access token AND a
            rotated refresh cookie

logout   ─▶ revoke the cookie's token server-side + clear the cookie
```

### Level curve

Advancing **from** level `L` costs `round(baseExperience × growthMultiplier^(L-1))`.
With the defaults (100, 1.5) that is 100, 150, 225, 338, 506, … XP per level.
Those per-level costs sum to the cumulative total needed to *hold* a level:
0, 100, 250, 475, 813, …

**XP is cumulative and never resets.** A player on 90 XP who earns 50 reaches
level 2 holding 140 XP. The stored `experience` column is therefore a running
total and the level is derived from it, so the two can never drift apart.

The curve lives in `LevelCurve` as pure arithmetic with no persistence, is
configurable via `app.progression.*`, and is unit tested independently.

---

## Puzzle engine

### The strategy pattern

Adding a puzzle type is **one new `@Component`**. `MissionService` contains no
`switch` on puzzle type and no knowledge of any individual puzzle.

```text
                        MissionController
                               │
                        MissionService ──── owns the lifecycle, energy,
                               │             progress and rewards
                               ▼
                        PuzzleService ───── registry + generation + validation
                               │
        ┌──────────┬───────────┼───────────┬──────────────┐
        ▼          ▼           ▼           ▼              ▼
   CipherPuzzle  Sequence    Pattern     LogicPuzzle    TimedPuzzle
    Provider      Provider    Provider     Provider       Provider
```

| Type | File | Shape of the challenge | Window (EASY→ELITE) |
| --- | --- | --- | --- |
| `CIPHER` | `puzzle/provider/CipherPuzzleProvider.java` | Caesar-shifted word; decode it | 240–360 s |
| `SEQUENCE` | `puzzle/provider/SequencePuzzleProvider.java` | Arithmetic, multiplicative or alternating rule; the question names the rule | 120–210 s |
| `PATTERN` | `puzzle/provider/PatternPuzzleProvider.java` | 3×3 or 4×4 symbol grid with one gap | 150–300 s |
| `LOGIC` | `puzzle/provider/LogicPuzzleProvider.java` | Node/edge graph; one island head is the answer, all distractors lie on the reachable path | 180–330 s |
| `TIMED` | `puzzle/provider/TimedPuzzleProvider.java` | Recall a displayed code before it is hidden | 45–12 s |
| `ANAGRAM` | `puzzle/provider/AnagramPuzzleProvider.java` | Unscramble a banked word (length by difficulty) | 120–210 s |
| `ARITHMETIC` | `puzzle/provider/ArithmeticPuzzleProvider.java` | Equation with one hidden value (two-step at HARD+) | 90–180 s |
| `MEMORY` | `puzzle/provider/MemoryPuzzleProvider.java` | Memorise a symbol sequence (4–9 tokens by difficulty), pick its exact repeat from one-token mutations | 90–180 s |
| `BINARY` | `puzzle/provider/BinaryPuzzleProvider.java` | Decimal ↔ fixed-width binary conversion (HARD runs binary→decimal) | 120–210 s |
| `COORDS` | `puzzle/provider/CoordsPuzzleProvider.java` | Constant-vector point chain on a grid; choose the next point | 120–210 s |
| `GRID` | `puzzle/provider/GridPuzzleProvider.java` | Shortest S→T route length through an obstacle maze (BFS) | 120–210 s |
| `ROMAN` | `puzzle/provider/RomanPuzzleProvider.java` | Decimal ↔ Roman numeral conversion (HARD runs Roman→decimal) | 120–210 s |
| `CLOCK` | `puzzle/provider/ClockPuzzleProvider.java` | 24-hour clock arithmetic: add/subtract durations, elapsed time (ELITE crosses midnight) | 120–210 s |
| `EQUATION` | `puzzle/provider/EquationPuzzleProvider.java` | Solve ax+b=c (HARD/ELITE: x on both sides); positive-integer solution | 120–210 s |
| `FRACTION` | `puzzle/provider/FractionPuzzleProvider.java` | Simplify to lowest terms, compare, or add fractions (value-guarded distractors) | 120–210 s |
| `PRIME` | `puzzle/provider/PrimePuzzleProvider.java` | Next/previous prime, or spot the one prime among composites | 120–210 s |
| `PERCENTAGE` | `puzzle/provider/PercentagePuzzleProvider.java` | Percent↔fraction, percent-of, signed percent change, reverse percent | 120–210 s |
| `GCDLCM` | `puzzle/provider/GcdLcmPuzzleProvider.java` | Greatest common divisor (pair/triple) or least common multiple | 120–210 s |
| `TEMPERATURE` | `puzzle/provider/TemperaturePuzzleProvider.java` | Convert between °C, °F and K (ELITE chains °F→K) | 120–210 s |
| `LENGTH` | `puzzle/provider/LengthPuzzleProvider.java` | Convert m/cm/km, and inches at the exact 2.54 factor (ELITE) | 120–210 s |
| `WEIGHT` | `puzzle/provider/WeightPuzzleProvider.java` | Convert g/kg, and lb↔kg at the exact 0.45359237 factor | 120–210 s |
| `POWERS` | `puzzle/provider/PowersPuzzleProvider.java` | Evaluate a power, or invert it: name the exponent | 120–210 s |
| `SPEED` | `puzzle/provider/SpeedPuzzleProvider.java` | Convert km/h ↔ m/s, and mph ↔ km/h at the exact 1.609344 factor | 120–210 s |
| `COMBINATORICS` | `puzzle/provider/CombinatoricsPuzzleProvider.java` | Count permutations P(n,r) and combinations C(n,r) | 120–210 s |
| `AREA` | `puzzle/provider/AreaPuzzleProvider.java` | Convert m²/cm²/km²/hectares — squared factors, squared traps | 120–210 s |
| `VOLUME` | `puzzle/provider/VolumePuzzleProvider.java` | Convert ml/l/m³/gallons at the exact 3.785411784 factor | 120–210 s |
| `DURATION` | `puzzle/provider/DurationPuzzleProvider.java` | Convert spans between seconds, minutes and hours | 120–210 s |
| `ROUNDING` | `puzzle/provider/RoundingPuzzleProvider.java` | Round half-up to the nearest 10/100/1,000 or one decimal place | 120–210 s |
| `ROOTS` | `puzzle/provider/RootsPuzzleProvider.java` | Square roots of perfect squares, cube roots of perfect cubes | 120–210 s |
| `LOGARITHMS` | `puzzle/provider/LogarithmPuzzleProvider.java` | Name the exponent: log_b(v) for perfect powers v = b^e | 120–210 s |
| `STATISTICS` | `puzzle/provider/StatisticsPuzzleProvider.java` | Mean, median, mode or range of the shown numbers | 120–210 s |
| `FACTORIAL` | `puzzle/provider/FactorialPuzzleProvider.java` | Factorial arithmetic (n! ±/× tail) and inverse factorials | 120–210 s |
| `ANGLES` | `puzzle/provider/AnglesPuzzleProvider.java` | Degrees↔radians: simplified pi fractions and two-decimal radians | 120–210 s |
| `A1Z26` | `puzzle/provider/A1z26PuzzleProvider.java` | Decode letter-position numbers to words; encode words to numbers (HARD) | 120–210 s |
| `ZONE` | `puzzle/provider/ZonePuzzleProvider.java` | Convert UTC times between zones, half-hours and two-hop routes | 120–210 s |
| `FUNCTIONS` | `puzzle/provider/FunctionsPuzzleProvider.java` | Evaluate f(x) (linear/quadratic), compose f(g(x)), invert f | 120–210 s |
| `DISTANCE` | `puzzle/provider/DistancePuzzleProvider.java` | Axis distance, midpoints, and exact Pythagorean spans | 120–210 s |
| `PROBABILITY` | `puzzle/provider/ProbabilityPuzzleProvider.java` | Exact fraction odds from a shown bag, with/without replacement | 120–210 s |
| `VIETA` | `puzzle/provider/VietaPuzzleProvider.java` | Vieta's formulas: sum/product of roots, the other root | 120–210 s |
| `HEX` | `puzzle/provider/HexPuzzleProvider.java` | Hex↔decimal conversion and hex addition answered in decimal | 120–210 s |
| `FIBONACCI` | `puzzle/provider/FibonacciPuzzleProvider.java` | Continue a generalized Fibonacci recurrence (any two seeds) | 120–210 s |
| `SLOPE` | `puzzle/provider/SlopePuzzleProvider.java` | Slope of the line through two points, in lowest terms | 120–210 s |
| `MATRIX` | `puzzle/provider/MatrixPuzzleProvider.java` | Determinant of a 2x2 matrix | 120–210 s |
| `COMPLEX` | `puzzle/provider/ComplexPuzzleProvider.java` | Add, subtract and multiply complex numbers | 120–210 s |
| `VECTORS` | `puzzle/provider/VectorPuzzleProvider.java` | Vector addition, dot products and magnitudes | 120–210 s |
| `SETS` | `puzzle/provider/SetPuzzleProvider.java` | Union, intersection, difference and symmetric difference of sets | 120–210 s |
| `WORK` | `puzzle/provider/WorkPuzzleProvider.java` | Combined work rates (two and three workers) | 120–210 s |
| `RATIOS` | `puzzle/provider/RatioPuzzleProvider.java` | Scale a coprime ratio and find the missing term | 120–210 s |
| `INTEREST` | `puzzle/provider/InterestPuzzleProvider.java` | Simple interest, totals, and recovering rate/principal | 120–210 s |
| `GRAPH` | `puzzle/provider/GraphPuzzleProvider.java` | Read a shown graph: edges, degrees, triangles, components | 120–210 s |
| `INEQUALITIES` | `puzzle/provider/InequalityPuzzleProvider.java` | Solve a one-variable inequality for its exact bound | 120–210 s |

The contract each provider implements (`puzzle/PuzzleProvider.java`):

```java
PuzzleType       type();                                    // which type it claims
PuzzleChallenge  create(MissionDifficulty d, long seed);   // deterministic challenge
int              timeLimitSeconds(MissionDifficulty d);    // server-side window
```

`PuzzleService` collects every `PuzzleProvider` bean at startup into an
`EnumMap<PuzzleType, PuzzleProvider>` and **fails fast at boot** if a declared
type has no provider, or if two beans claim the same type. A misconfiguration is
a startup crash, never a silent runtime surprise. The startup line to look for:

```text
Puzzle engine ready with providers: [CIPHER, SEQUENCE, PATTERN, LOGIC, TIMED]
```

Mission → puzzle type is a column, not a conditional:

| Mission category | Puzzle type |
| --- | --- |
| `CRYPTOGRAPHY` | `CIPHER` |
| `INTELLIGENCE` | `LOGIC` |
| `NETWORK` | `PATTERN` |
| `RECON` | `SEQUENCE` |
| `EXPLOIT_WEAK_LINK` | `TIMED` |
| any other `EXPLOIT` | `SEQUENCE` |

### Where the answer lives

> **The correct answer is never stored and never sent.**

The challenge is a pure function of `(type, difficulty, seed)`, and **only the
seed is persisted**:

```text
seed (SecureRandom, 64-bit) ──▶ provider.create(difficulty, seed) ──▶ challenge
                                      │
                                      └── a deterministic function of the seed,
                                          using java.util.Random's JDK-fixed algorithm
```

Validating a submission re-derives the challenge from the stored seed and
compares against the freshly derived answer. Consequences:

- A database dump cannot leak an answer — there is nothing to leak.
- DevTools cannot reveal an answer — it is never in a response body.
- There is no hash to crack and no plaintext to store.
- A provider **must** stay deterministic. `PuzzleProviderContractTest` asserts
  this for every registered type across many seeds and all four difficulties.

`PuzzleChallengeView` is the single projection point where the answer is
dropped, which makes it the one file to audit for leakage. It has no `answer`
field at all — not a null one.

The seed is drawn from a single shared `SecureRandom`, not `Random`: a guessable
seed would let a client regenerate the puzzle locally and read the answer off the
objects it builds.

### Difficulty and validated generation

Difficulty is the mission's difficulty, passed straight through to the provider.
`PuzzleGeneratorSupport` validates every generated challenge before it reaches a
player, guaranteeing that:

- the answer is not one of the distractors,
- all options are distinct,
- the answer appears exactly once in the option list,
- there are enough distinct distractors to fill the list.

### Mission lifecycle

```text
POST /missions/{id}/start
   └─ lock player → verify level / reachability / energy → charge energy
      → mark progress IN_PROGRESS → supersede any previous puzzle
      → generate a new puzzle from a fresh seed
   └─ 200 { …mission fields…, puzzle: {…}, attemptCount, player }

POST /missions/{id}/puzzle/submit   { puzzleId, answer }
   1  authenticate                                  → 401
   2  progress must be IN_PROGRESS                  → 400
   3  puzzle must belong to this player AND mission → 404
   4  puzzle must not already be submitted          → 409
   5  window must still be open (server clock)      → 200 EXPIRED
   6  validate the answer server-side               → 200 SOLVED | INCORRECT

   SOLVED ─▶ RewardService ─▶ ProgressionService ─▶ PlayerProfile
        └─ mission COMPLETED, XP + coins granted, level recomputed
```

Every one of those six checks is a decision the server makes. The request body
has exactly two fields (`puzzleId`, `answer`) — there is no `success`, `score`,
`xp` or `coins` field for a client to populate, because a request DTO that can
express them is a request DTO somebody eventually will.

**A mission can only be completed by solving its puzzle.** `POST /{id}/complete`
is retained for backward compatibility but can no longer pay anything: it throws
`400 PuzzleRequiredException` ("Solve the mission's puzzle to complete it") when
the mission is not `COMPLETED`, and otherwise returns zero rewards with
`alreadyCompleted: true`. There is no `start → complete → rewards` path.

**Wrong and expired never pay.** A wrong answer leaves the mission `IN_PROGRESS`
and burns that puzzle; `canRetry: true` tells the client a restart produces a new
one. An expired answer marks the puzzle `EXPIRED`, pays nothing, and also reports
`canRetry: true`: the missed window leaves the mission open, and starting it
again issues a fresh challenge.

**Restarting re-charges.** Starting an `IN_PROGRESS` mission charges energy again
and marks the previous puzzle `EXPIRED`, so only one puzzle per mission is ever
live.

**Repeat submission is not an error.** Submitting again against a puzzle that was
already solved returns `200` with `alreadySolved: true` and zero rewards.
Submitting against a `FAILED`, `EXPIRED` or already-spent puzzle returns `409` — this includes puzzles superseded by a mission restart, which `MissionService` marks `EXPIRED` before issuing a new challenge.

**The active-puzzle endpoint serves only a live attempt.**
`GET /player/missions/{id}/puzzle` returns the most recent puzzle that can still
be answered, and `404` when the latest attempt is `FAILED`, `EXPIRED` or
superseded. This is what makes it a reload-recovery endpoint: a client is never
handed a challenge the server would refuse. The reported `timeLimitSeconds` is
measured from the attempt's own `startedAt`/`expiresAt` — the same instants the
server enforces — so a client countdown cannot be told a different number than
the one it will be judged by.

**One lock order everywhere.** Mutating paths take pessimistic locks as player
profile, then mission progress (or boss encounter), then puzzle attempt.
Submissions lock in that same order — profile first rather than puzzle first —
which is what stops a mission restart (holding the progress row, rewriting the
previous puzzle) from deadlocking against a submission (holding the puzzle,
waiting on the progress row). Submission still checks puzzle ownership and
mission binding *before* taking any lock, so a probe for another player's puzzle
id is answered with the same `404` whether or not the caller started the mission.

### Reward and progression flow

Providers decide only whether an answer is right. They never touch XP, coins,
level, energy or mission progress, and they never see a `PuzzleAttempt`:

```text
PuzzleProvider ─▶ "is this right?" ─▶ MissionService ─▶ RewardService
                                                          │
                                                          ▼
                                                  ProgressionService
                                                          │
                                                          ▼
                                                    PlayerProfile
```

`RewardService` and `ProgressionService` are the Phase 2 classes, unchanged.
Phase 3 reuses them rather than reimplementing any payout arithmetic.

---

## Energy regeneration

Passive, **server-authoritative**, computed lazily. There is no background job
sweeping every player every minute — regeneration is applied when player state is
read or mutated.

```yaml
app:
  energy:
    maximum: 100
    regeneration:
      enabled: true          # ENERGY_REGEN_ENABLED
      amount: 1              # ENERGY_REGEN_AMOUNT
      interval-minutes: 5    # ENERGY_REGEN_INTERVAL_MINUTES
```

The algorithm, executed inside the same transaction that reads or writes the
profile:

```text
elapsed   = serverNow − lastEnergyUpdate
intervals = floor(elapsed / interval)
newEnergy = min(maximum, energy + intervals × amount)
newStamp  = lastEnergyUpdate + intervals × interval     ← not "now"
```

`player_profiles.last_energy_update` is the anchor. Three properties matter, and
each is unit-tested:

- **No lost fractions.** The stamp advances by whole consumed intervals, so the
  remainder carries forward: 4 min then 2 min is +1, not +0 then +0.
- **Never above maximum, never below zero.** Both ends are clamped.
- **A backwards clock cannot mint energy.** If `lastEnergyUpdate` is in the
  future, the anchor is re-set to now instead of subtracting from it.

Concurrency: mission start and every energy read take a **pessimistic write lock**
on the profile row (`PlayerProfileRepository.findByUserIdForUpdate`), so two
simultaneous starts cannot both observe 78 energy and both spend 12.

---

## Skill tree

Phase 5 adds a progression system that costs a different currency from gear.
Coins buy items; skill points buy permanent abilities. Points come from levelling
and cannot be bought, sold or granted by any request.

```text
MISSION ─▶ XP ─▶ LEVEL UP ─▶ +1 SKILL POINT ─▶ UNLOCK SKILL ─▶ BONUS
```

### The trust rule

The frontend is never authoritative for any of the following:

| Value | Decided by |
| --- | --- |
| Skill point balance | `player_profiles.skill_points` |
| Skill level | `player_skills.current_level` |
| Skill cost | `skill_levels.skill_point_cost` |
| Skill effect | `skill_levels.effect_type` / `effect_value` |
| Prerequisites | `skill_prerequisites` |
| Unlock status | `SkillTreeService` |

The unlock endpoint declares **no request body at all**. "Take this skill to the
next level" is the whole message; there is no DTO for a cost, a level, an effect
or a prerequisite to bind to. A body carrying
`{"cost": 1, "level": 5, "effectValue": 999999, "skillPoints": 9999}` is not
"ignored" — it has nowhere to go.

There is deliberately **no `PUT /player/skill-points`**. Points are granted by
`ProgressionService` and spent by `SkillTreeService`; neither direction is
something a client may state. `PUT`/`PATCH` on the collection return `405`.

### Earning points

One point per level gained, granted in `ProgressionService.awardExperience` —
the single place a level changes, and therefore the single place a point is
earned. Hooking it there rather than in `RewardService` means every future XP
source gets the grant for free.

The amount is **`levelsGained`, not 1**, so one large award pays for every
threshold it crosses:

| Award | Result | Points |
| --- | --- | --- |
| 100 XP from level 1 | level 2 | +1 |
| 250 XP from level 1 | level 3 (two thresholds) | **+2** |
| 813 XP from level 1 | level 5 (four thresholds) | **+4** |

Existing players get `0` from the migration's column default; new players get `0`
from the entity constructor. Nobody can start with points they did not earn.

### The tree

Four branches of three skills, five levels each. `Rapid Execution 1/5` means the
first of five levels is taken; the next level is a bigger number of the same
bonus, never a different one.

| Branch | Skills | Theme |
| --- | --- | --- |
| `SPEED` | Rapid Execution → Quick Response → Overclock | Move faster, last longer |
| `INTELLIGENCE` | Cipher Mastery → Pattern Analysis → Neural Processing | Read the target, earn more XP |
| `DEFENSE` | Energy Shield → Efficient Systems → Hardened Core | Absorb the cost of a run |
| `NETWORK` | Signal Tracing → Packet Analysis → Deep Access | Reach further, take more |

**Prerequisites** are edges, not columns: each skill may have several
requirements, and `skill_id` is the gated skill while `required_skill_id` is what
must be reached first. Each skill needs level 2 of the one before it, and the
third needs level 3 of the second, so no branch can be rushed on its own.

All prerequisite evaluation lives in `SkillTreeService`. No other service
consults a prerequisite or a cost, so a rule cannot be enforced on one path and
forgotten on another.

### Balance lives in the database

`skill_levels` holds one row per level with its cost and its effect. Nothing about
the numbers is hardcoded in Java, so re-tuning the tree is a migration and
`SkillTreeService` never has to know that level 4 costs two points — it reads the
row. That is the same reasoning that put item effects in a table in Phase 4.

### Levels, not sums

A skill at level *n* contributes the value defined for level *n*, not the sum of
levels 1..*n*. Each row is the total that level grants, which keeps the ladder
readable in the table and makes aggregation one lookup per skill rather than a
prefix sum.

### The economy

A player earns one point per level and the level cap is 100, so **99 points
exist** across a full run. Each skill costs `1+1+2+2+3 = 9` points to max, and
there are 12 skills: **108 points of content against 99 available.**

The tree is deliberately larger than the currency, so a player cannot max
everything and has to choose. Prerequisite levels compound that: a single branch
needs 27 points, more than a quarter of a lifetime's earnings. Costs are modest
and rise with level so the first level of anything is reachable early.

### Combining gear and skills

Phase 4 had one source of bonuses; Phase 5 adds a second, and
`PlayerBonusService` is what stops that becoming two competing answers:

```text
EquipmentBonusService  ─┐
                        ├─▶ PlayerBonusService ─▶ Missions / Energy
SkillBonusService      ─┘
```

Each source returns **raw, uncapped** totals; `PlayerBonusService` sums them and
caps the combined result once. Capping each source separately would let equipment
and skills each reach 50% XP for a combined 100%, quietly doubling the ceiling
Phase 4 balanced against. Summing first preserves the original economy ceiling,
which the ceilings table above still states.

The skill tree can genuinely reach it: maxing the four XP skills grants 61 raw,
which is applied as 50.

### Mission effects: speed and puzzle bonus

Phase 5 left `MISSION_SPEED` and `PUZZLE_BONUS` stored, aggregated, capped and
displayed but wired into nothing. Both now change how a mission is played.

**`MISSION_SPEED` shortens the puzzle window.** The provider's base window is
scaled to whole seconds by `EquipmentBonusService.applySpeedBonus`:

```text
window = (baseSeconds × (100 − percent) + 50) / 100      // percent clamped to 30
```

The shortened deadline is written to the attempt row once, so the database, the
start response's `timeLimitSeconds`, the active-puzzle endpoint and the client
countdown all describe the same instant — a disagreement would mean the server
rejected a submission the timer said was live. A 120s EASY SEQUENCE window is
114s for the free starter laptop (+5%), 102s with that laptop plus a maxed
`RAPID_EXECUTION` (+15% total), and 90s for the strongest legal loadout (+25%).
Rounding happens once, in seconds, rather than in milliseconds: the API reports
a whole number and the countdown draws whole numbers, so a sub-second remainder
would only be silently dropped later. Note the direction: the bonus makes the
run **harder**. It behaves as a constraint the loadout has opted into, not a
buff, which is the literal reading of the effect and the skill's own description
("Trim every avoidable second from a run"). The advisory
`estimatedDurationSeconds` in the catalogue is presentation only and is
deliberately untouched.

**`PUZZLE_BONUS` raises the XP a solved puzzle pays.** A mission's XP is the
mission reward for exactly one solve, so `MissionService.submitPuzzle` calls
`RewardService.applyPuzzleSolveBonuses`, which adds `PUZZLE_BONUS` to the XP
percentage and applies the sum in the single multiplication the reward rule has
always used. Summing before rounding matters: +10% XP and +10% puzzle bonus is
one +20% step (50 XP → 60), not two compounded steps (50 → 55 → 61, a figure no
table ever showed). Coins are untouched — the confirmed mechanic is XP only.
Every other payout keeps calling plain `applyBonuses`: a boss victory is paid
for defeating the encounter, a milestone is paid for its own condition, and
neither solved a puzzle, so the puzzle bonus cannot leak into them. Because the
bonus lands in the one `RewardService.grant` every solve already used, it is
paid exactly once: a duplicate submission hits the already-solved branch and
pays nothing at all.

Neither 30% ceiling is reachable with the shipped catalogue. Mission speed peaks
at **25%** (`CYBER_PHANTOM_DECK` 15 + `RAPID_EXECUTION` 10) and puzzle bonus at
**20%** (`INTRUSION_SUITE` 10 + `CIPHER_MASTERY` 10). The clamps are still
enforced and unit-tested at the boundary; no legal loadout can reach them from
the outside. Puzzle providers were **not** modified: the bonus is applied to the
reward after validation, so the Phase 3 purity rule stands.

### Cycle safety

A cyclic prerequisite graph would make skills permanently unreachable. Self-
reference and duplicate edges are impossible by CHECK constraint and primary
key; a cycle across several rows cannot be expressed as a CHECK, so
`SkillTreeService` validates the whole graph at startup and **fails the boot**
if it finds one — the same fail-fast approach `PuzzleService` takes for an
unclaimed puzzle type. A broken catalogue is a deployment fault, not something a
player should discover mid-run.

The walk is iterative, so a deep chain cannot overflow the stack.

### Representation of "not learned"

**A missing `player_skills` row means level 0.** Rows are created on the first
upgrade and never pre-seeded, so the table holds only what was actually learned
rather than a row per player per skill. It also means a skill added in a later
phase needs no backfill: existing players simply have no row for it.

### Unlock flow

```text
POST /player/skills/{skillId}/unlock        request body: none
   1  authenticate                             → 401
   2  skill must exist and be active          → 404
   3  LOCK the player's profile row           (pessimistic write)
   4  not already at max level                 → 400
   5  every prerequisite met at its level      → 400
   6  balance covers skill_levels.cost         → 400
   7  deduct points + raise the level          (one transaction)
```

The profile lock is taken first, which serialises both competing cases: two
requests spending the same points, and two requests taking the same level of the
same skill. It is also the order the rest of the application uses — profile before
anything else — so no request can hold a skill lock while waiting for the
profile. Every rejection happens before the first write.

---

## Boss encounters

Phase 6 adds a boss catalogue: sixty-nine bosses today, each a fixed three-phase fight. Unlike a
mission, a boss is not one puzzle. It is three, in order, against an integrity bar
that only the server moves.

### The catalogue is data

`bosses` and `boss_stages` hold every number that defines a fight: the level gate,
the energy cost, the stage count, the XP and coin rewards, and each stage's puzzle
family, difficulty, time limit and damage value. There is no boss logic in Java and
nothing hard-coded per boss.

| code | level | energy | stages | xp | coins |
|---|---|---|---|---|---|
| `THE_FIREWALL` | 6 | 30 | 3 | 350 | 220 |
| `ZERO_DAY` | 6 | 30 | 3 | 250 | 150 |
| `THE_PHANTOM` | 10 | 40 | 3 | 650 | 400 |
| `BLACK_ICE` | 20 | 50 | 3 | 1200 | 750 |
| `THE_ARCHITECT` | 26 | 50 | 3 | 1100 | 700 |
| `THE_ORACLE` | 16 | 45 | 3 | 950 | 600 |
| `THE_SPHINX` | 22 | 45 | 3 | 1050 | 650 |
| `THE_WARDEN` | 18 | 45 | 3 | 1000 | 625 |
| `THE_SINGULARITY` | 30 | 50 | 3 | 1500 | 900 |
| `THE_MNEMONIST` | 14 | 40 | 3 | 750 | 450 |
| `THE_OVERFLOW` | 12 | 40 | 3 | 700 | 420 |
| `THE_NAVIGATOR` | 24 | 45 | 3 | 900 | 550 |
| `THE_LABYRINTH` | 26 | 45 | 3 | 950 | 600 |
| `THE_CAESAR` | 28 | 45 | 3 | 1000 | 650 |
| `THE_CHRONOMETER` | 29 | 45 | 3 | 1050 | 700 |
| `THE_ALCHEMIST` | 27 | 45 | 3 | 1100 | 700 |
| `THE_DIVIDER` | 25 | 45 | 3 | 1150 | 720 |
| `THE_INDIVISIBLE` | 26 | 45 | 3 | 1200 | 750 |
| `THE_BARGAIN` | 23 | 45 | 3 | 1250 | 780 |
| `THE_FACTOR` | 21 | 45 | 3 | 1300 | 800 |
| `THE_THERMOSTAT` | 22 | 45 | 3 | 1350 | 820 |
| `THE_RULER` | 19 | 45 | 3 | 1400 | 850 |
| `THE_SCALE` | 17 | 45 | 3 | 1450 | 900 |
| `THE_EXPONENT` | 15 | 45 | 3 | 1500 | 950 |
| `THE_VELOCITY` | 13 | 45 | 3 | 1550 | 980 |
| `THE_COMBINATOR` | 11 | 45 | 3 | 1600 | 1000 |
| `THE_SQUARE` | 9 | 45 | 3 | 1650 | 1050 |
| `THE_TANK` | 8 | 45 | 3 | 1700 | 1100 |
| `THE_DEADLINE` | 7 | 45 | 3 | 1750 | 1150 |
| `THE_APPROXIMATOR` | 20 | 45 | 3 | 1800 | 1200 |
| `THE_RADICAL` | 28 | 45 | 3 | 1850 | 1250 |
| `THE_LOGARITHM` | 18 | 45 | 3 | 1900 | 1300 |
| `THE_AVERAGE` | 24 | 45 | 3 | 1950 | 1350 |
| `THE_FACTORIAL` | 26 | 45 | 3 | 2000 | 1400 |
| `THE_REVENANT` | 29 | 45 | 3 | 2100 | 1500 |
| `THE_PROTRACTOR` | 14 | 45 | 3 | 2050 | 1450 |
| `THE_CODEBOOK` | 10 | 45 | 3 | 2100 | 1500 |
| `THE_MERIDIAN` | 22 | 45 | 3 | 2150 | 1550 |
| `THE_FUNCTION` | 19 | 45 | 3 | 2200 | 1600 |
| `THE_SENTINEL` | 24 | 45 | 3 | 2250 | 1650 |
| `THE_GATEKEEPER` | 27 | 45 | 3 | 2350 | 1750 |
| `THE_ODDS` | 21 | 45 | 3 | 2400 | 1800 |
| `THE_RELIC` | 26 | 45 | 3 | 2450 | 1850 |
| `THE_VIETA` | 23 | 45 | 3 | 2500 | 1900 |
| `THE_HEXADECIMAL` | 19 | 45 | 3 | 2550 | 1950 |
| `THE_OBSERVER` | 20 | 45 | 3 | 2600 | 2000 |
| `THE_GOLDEN_RATIO` | 27 | 45 | 3 | 2650 | 2050 |
| `THE_CURATOR` | 25 | 45 | 3 | 2700 | 2100 |
| `THE_GRADIENT` | 26 | 45 | 3 | 2750 | 2150 |
| `THE_INTRUDER` | 28 | 50 | 3 | 2850 | 2250 |
| `THE_DETERMINANT` | 27 | 45 | 3 | 2800 | 2200 |
| `THE_VIGIL` | 29 | 40 | 3 | 2900 | 2300 |
| `THE_IMAGINARY` | 25 | 45 | 3 | 2700 | 2150 |
| `THE_HERALD` | 30 | 45 | 3 | 2950 | 2350 |
| `THE_VECTOR` | 23 | 45 | 3 | 2550 | 1950 |
| `THE_TENSOR` | 28 | 45 | 3 | 2875 | 2275 |
| `THE_UNION` | 24 | 45 | 3 | 2600 | 2000 |
| `THE_VENN` | 27 | 45 | 3 | 2825 | 2225 |
| `THE_CREW` | 22 | 45 | 3 | 2500 | 1900 |
| `THE_FOREMAN` | 26 | 45 | 3 | 2780 | 2180 |
| `THE_PROPORTION` | 26 | 45 | 3 | 2750 | 2125 |
| `THE_RATIO` | 29 | 45 | 3 | 2925 | 2325 |
| `THE_LEDGER` | 24 | 45 | 3 | 2625 | 2025 |
| `THE_BANKER` | 27 | 45 | 3 | 2850 | 2250 |
| `THE_GRAPH` | 25 | 45 | 3 | 2700 | 2100 |
| `THE_NODE` | 29 | 45 | 3 | 2880 | 2280 |
| `THE_THRESHOLD` | 24 | 45 | 3 | 2650 | 2050 |
| `THE_BARRIER` | 28 | 45 | 3 | 2900 | 2300 |
| `THE_GAP` | 25 | 45 | 3 | 2300 | 1700 |

Stage puzzles are handed to `PuzzleService` exactly as mission puzzles are, by
`puzzle_type` and `difficulty`. **No boss has a puzzle provider of its own** — a
`CIPHER` phase is the same engine a `CRYPTOGRAPHY` mission uses, at the boss's
difficulty. `THE_SPHINX` is built entirely from the Phase 15 generative families
(ARITHMETIC → ANAGRAM → ARITHMETIC), while `THE_ORACLE` mixes those with CIPHER,
and `THE_WARDEN` runs the classic PATTERN/TIMED families no earlier boss used.
`THE_SINGULARITY` crowns the ladder at level 30 with three all-ELITE classic
stages (SEQUENCE → CIPHER → LOGIC). Phase 28 adds **prestige rematches**:
any boss once defeated can be refought with every stage generated one
difficulty tier up (ELITE stays ELITE) for a 1.5× victory payout — unlocked
from the caller's own VICTORY rows, stated to the server only as a flag
on the start request, and shown as a Prestige button/tag on the board,
in the encounter header, and in history. Phase 29 tiers the ladder:
prestige tiers 1–3 (each unlocked by a victory at the previous tier)
bump difficulties that many tiers and pay (2+tier)/2 × base — ×1.5, ×2,
×2.5 — with the board offering the highest unlocked tier per boss.
Phase 31 mirrors the ladder for missions: a completed mission can be
rerun at prestige tiers 1–3 (same bump and payout formula, charged
again, tier carried on the attempt row and the highest tier completed
on the progress row) — a prestige solve counts as a solved puzzle and
pays real XP/coins, but does not re-count the daily mission-completion
objective.
Phase 30 caps the ladder with the **Complete the Ladder** achievement
(and its *Ladder Lord* title): a new `DISTINCT_BOSSES_DEFEATED`
requirement counts distinct boss ids beaten, so farming one boss nine
times cannot fake it — all nine bosses must fall. Phase 32 caps both
prestige ladders the same derived way: *Prestige Master* (any mission
completed at tier 3) and *Triple Prestige* (any boss defeated at
tier 3), each measured by the highest tier recorded for that player
and each granting its title — *Prestige Master* and *Triple Crown*.
Phase 34 extends both to the whole catalogue at tier 3:
*Grand Tour* (all 25 missions) and *Prestige Conqueror* (all nine
bosses, distinct), granting *Grand Tourer* and *Prestige Conqueror*.
Phase 39 caps the daily ladder (Phase 37) the same way:
*Perfect Prestige Day* — every objective completed at tier 3 in a
single business day, counted per date — granting *Perfect Day*.
Phase 41 extends it to a week: *Perfect Prestige Week* — a full
tier-3 sweep on seven different business days — granting
*Perfect Week*. Phase 43 stretches the same count to a month:
*Perfect Prestige Month* — thirty different perfect days —
granting *Perfect Month*. Phase 45 caps the ladder at a year:
*Perfect Prestige Year* — 365 different perfect days — granting
*Perfect Year*. Phase 73 adds the completionist capstone:
*Every Family* — one solve in each of the 37 families — granting
*Completionist*. Phase 78 adds the boss-slayer capstone:
*Every Boss* — 44 distinct victories — granting *Vanquisher*.
Phase 84 adds the volume capstone: *Marathon* — 1,000 solved
puzzles — granting *Marathoner*. Phase 89 adds the obligation
capstone: *Every Mission* — each of the 67 missions completed at
least once — granting *Finisher*.
The phase's damage is the number the `boss_stages` row carries, read at
the moment of a correct answer and never sent by the client.

### Boss windows are deliberately not shortened

`MISSION_SPEED` applies to mission puzzles only. A stage's `time_limit_seconds`
is the budget the encounter was balanced around — integrity, damage and stage
count were all chosen together against it — so shortening it by a player's
equipment would retune a fight the catalogue never balanced for that build, and
it would do so only for players holding the right gear. Boss stage windows
therefore keep the catalogue value, and the phase's own `time_limit_seconds`
stays the single source of truth for them. `PUZZLE_BONUS` is excluded from a
boss's victory reward for the same class of reason: that XP is paid for
defeating the encounter, not for the final keystroke, so it is not a
solved-puzzle reward and uses plain `applyBonuses`.

### The trust rule

A boss fight is the most expensive thing in the game, so the client is trusted with
the least. The submission body is two fields:

```json
{ "puzzleId": "…", "answer": "…" }
```

No damage value, no integrity total, no stage number, no reward. Given that pair
the server regenerates the puzzle from its stored seed, decides whether it was
right, reads the stage's damage from the database, applies it, and returns the
whole new encounter state. The client renders what it is told. There is no code
path that advances an encounter from a client-supplied number.

### Fight lifecycle

```
POST /bosses/{id}/start
  1  player at or above required_level      → 400
  2  no other ACTIVE encounter               → 400
  3  not inside a cooldown window            → 400
  4  energy covers energy_cost               → 400
  5  charge energy, create encounter at stage 1, issue the phase puzzle
     (one transaction, profile locked)
```

```
POST /boss/encounter/stage/submit
  1  there is an ACTIVE encounter             → 404
  2  the puzzle belongs to this encounter    → 400
  3  the puzzle is unanswered                → 400
  4  the puzzle has not expired               → DEFEATED
  5  the answer is wrong                     → DEFEATED
  6  correct: subtract the stage's damage,
     advance, issue the next phase puzzle,
     or on the last phase award and set VICTORY
```

Statuses are `ACTIVE`, `VICTORY`, `DEFEATED` and `EXPIRED`. **One wrong answer or
one missed window loses the whole fight** — there is no retry, no partial credit and
no refund of the entry energy. A defeat pays nothing and applies the defeat
cooldown (30 minutes by default); a victory pays the catalogue rewards and applies
the much longer victory cooldown (720 minutes). Both are computed from server time,
and both live in `bosses` so they can be tuned without a code change.

An abandoned encounter becomes `EXPIRED` lazily: the next read or submission finds
the deadline passed, closes the encounter, applies the cooldown and reports it.
Nothing runs on a timer. The cooldown is anchored to the instant the window
actually closed, not to the lazy-resolution time, so an encounter abandoned an
hour ago has already been cooling down for that hour and does not hand the
returning player a fresh 30-minute wait.

### Concurrency

Two players may fight different bosses at once; one player may not fight two bosses
at once. The profile lock is taken first, as everywhere else in the application, so
two simultaneous starts serialise on the same row. The database backs that up:

```sql
UNIQUE (user_id, active_marker)   -- active_marker = 1 while ACTIVE, else NULL
```

A second concurrent start fails on the unique constraint rather than on a race in
Java. Rewards are granted inside the same locked transaction that flips the
encounter to `VICTORY`, so a replayed final submission finds the encounter already
settled and pays nothing a second time — `BossConcurrencyIntegrationTest` fires
those races and asserts the balance moves exactly once. A second `CHECK` makes the
payout unrepresentable unless the row says `VICTORY`.

### Puzzle ownership

Boss phases reuse `puzzle_attempts` rather than adding a second attempt table. That
required exactly one schema change: `mission_id` became nullable and
`boss_encounter_id` was added, with a `CHECK` requiring precisely one of the two to
be set. A puzzle attempt belongs to a mission or to a boss phase and to nothing
else, which the database enforces. `MissionService` was made null-safe as a result.

---

## Achievements, daily challenges and streaks

Phase 7 adds the milestone and retention layer on top of everything before it.
Nothing about how missions pay, how puzzles grade or how bosses fight changes;
this phase only *observes* those events, measures what they did, and pays its own
rewards through the same `RewardService` / `ProgressionService` /
`PlayerBonusService` pipeline every other system uses.

```text
PLAY → MAKE PROGRESS → UNLOCK ACHIEVEMENT / COMPLETE DAILY → RECEIVE REWARD → CONTINUE PROGRESS
```

### The one rule

The frontend never decides whether an achievement was earned, what a challenge's
progress is, what a streak counts or what anything pays. The backend is
authoritative for the catalogue, the requirement, the measured progress, the
unlock state and the reward. There is no request shape anywhere in this phase
that states progress, a streak count, a last-activity date or a reward amount.

### Achievement catalogue — `achievements`

Thirty permanent milestones, one row each. Requirement types are a closed set
of VARCHAR codes with CHECK constraints, not executable expressions.

### Achievement progress is derived, never incremented

`AchievementService` re-measures every counter from the tables that already
record what happened — mission progress, puzzle attempts, inventory, equipment,
skills, boss encounters — each time achievements are evaluated. Nothing
accumulates, so a retried request cannot inflate a count.

Thirty milestones span eight categories (`MISSIONS`, `PUZZLES`, `PROGRESSION`,
`ECONOMY`, `EQUIPMENT`, `SKILLS`, `BOSSES`, `DAILY`) and sixteen requirement
codes. A player's row exists only once they have been evaluated against a
milestone, so a `player_achievements` row is a record of a measurement, not of a
claim, and an unlock is never revoked. The unique key
`(user_id, achievement_id)` is what makes an unlock physically impossible to
write twice.

### Daily challenges — `daily_challenges`

Three objectives are drawn per business date from an authored pool of nine, so a
requirement can never be randomly impossible. The set is materialised once per
date as frozen copies rather than a view onto the definitions, so retuning the
pool mid-day cannot change what a player is already being asked for or already
paid for. Selection is a pure function of the business date, so **every player
sees the same three objectives on the same day**.

Unlike achievement progress, daily progress *is* a counter — a daily requirement
is scoped to one business date and cannot be recovered from a lifetime total.
Real events increment `player_daily_counters`, keyed
`(user_id, business_date, metric)`, inside the transaction that performed them.
Keying by date is what removes the need for a midnight job: a row for yesterday
is simply never read again. There is no scheduler, no per-player timer and no
reset sweep anywhere in this phase.

### Streaks — `player_streaks`

One row per player, holding the current and longest run of consecutive business
days on which they were active, plus the last activity *date*. Whether two
touches fall on the same business day, or on consecutive ones, is decided by the
server from `app.game.timezone`, never by the client's clock. Milestones at 3, 7
and 14 days pay through the same reward pipeline as everything else, and
`streak_milestone_awards` — uniquely keyed `(user_id, milestone_days)` — is what
makes each one payable **once for the lifetime of the account**, not once per
streak.

### The business date

`BusinessCalendar` turns the server clock into a business date in the configured
timezone (`app.game.timezone`, default `UTC`, overridable with `GAME_TIMEZONE`).
Every date-dependent decision — which objectives today has, which counters count
toward them, whether a streak continues or resets — reads that one value, so
there is a single definition of "today" and no code path that consults the
browser's clock.

### Everything is paid through one pipeline

A milestone reward is not a second reward engine. `MilestoneRewardService` runs
the payout through `PlayerBonusService` and `RewardService` exactly as a mission
reward does, so it is subject to the same level curve, the same bonuses and the
same skill-point grant on a level-up. The store records the **post-bonus**
figures that were actually credited, so the ledger and the balance cannot
disagree.

Because `RewardService` only mutates the in-memory profile and never persists,
each path that pays must save the profile itself. `AchievementService` and
`DailyChallengeService` do so when they unlock or complete; `StreakService` does
so when it pays a streak milestone. A streak-only payout (a request whose only
milestone that day is a streak) would otherwise record the award row and silently
lose the balance — `StreakIntegrationTest` and `MilestoneConcurrencyIntegrationTest`
guard that specifically.

### The trust rule

The frontend never decides whether an achievement was earned, what a challenge's
progress is, what a streak counts or what anything pays. `POST
/player/daily/evaluate` **declares no request body at all**: the client cannot
say "I did three missions" or "give me today's 100 XP" because there is nowhere
to put either. There is no request shape in this phase that states progress, an
unlock, a streak count, a last-activity date or a reward amount.

### Concurrency

Evaluation can run from several requests at once, and every one of them may reach
the same milestone. The design does not rely on timing: the unique keys on
`player_achievements`, `daily_challenge_progress` and `streak_milestone_awards`
are the backstop, and the profile row lock (when a profile is not already held)
serialises concurrent award-and-save. A losing racer is refused rather than
double-paying — `MilestoneConcurrencyIntegrationTest` fires the races and asserts
the balance moves exactly once.

---

## Inventory, equipment and the shop

Phase 4 gives coins a purpose: the shop sells a server-owned catalogue of items,
the inventory records what a player owns, and five equipment slots decide which
of those items are actually active.

```text
MISSION ─▶ XP + coins ─▶ SHOP ─▶ item enters INVENTORY ─▶ EQUIP ─▶ bonuses
                        ▲                                                     │
                        └─────────────────────────────────────────────────────┘
```

### The trust rule

The frontend is never authoritative for any of the following. Each is decided by
the server from its own tables:

| Value | Decided by |
| --- | --- |
| Coin balance | `player_profiles.coins`, changed only by `RewardService` and `PurchaseService` |
| Item ownership | `player_inventory`, written only by `PurchaseService` and `StarterEquipmentService` |
| Item price | `items.price` |
| Equipped state | `player_equipment`, written only by `EquipmentService` |
| Item rarity | `items.rarity` |
| Item bonuses | `item_effects.effect_value`, aggregated by `EquipmentBonusService` |
| Purchase success | `PurchaseService`, in one transaction |
| Equipment effects | `EquipmentBonusService`, the only aggregation in the codebase |

The purchase endpoint is the clearest expression of this. It takes an item id
and **nothing else** — there is no request DTO, so a body carrying
`{"price": 1, "coins": 1000000, "bonus": 999999}` has no field it could bind to.
The client does not supply a price that gets ignored; it has no way to supply
one at all.

### Categories, rarity and slots

| | Values |
| --- | --- |
| **Category** | `DEVICE`, `PROCESSOR`, `SECURITY`, `SOFTWARE`, `NETWORK` |
| **Rarity** | `COMMON`, `UNCOMMON`, `RARE`, `EPIC`, `LEGENDARY` (no `MYTHIC` yet) |
| **Slot** | `MAIN_DEVICE`, `PROCESSOR`, `SECURITY`, `SOFTWARE`, `NETWORK` |

An item's category determines its slot, and rarity is a property of the item
definition. Neither is ever chosen by a client. Adding a category or a slot later
means a new enum constant, a new CHECK constraint in a new migration, and a seed
row — no redesign, because nothing else keys off the closed set.

### Item effects

Effects are **typed and relational**, not a JSON blob: these values drive reward
and energy arithmetic, so they need a foreign key, CHECK constraints and an index
that free-form JSON would not give.

| Effect type | Applies to |
| --- | --- |
| `EXPERIENCE_BONUS` | Mission XP payout |
| `COIN_BONUS` | Mission coin payout |
| `ENERGY_EFFICIENCY` | Mission energy **cost** (a discount) |
| `MISSION_SPEED` | The mission puzzle's window (shorter) |
| `PUZZLE_BONUS` | The XP paid for a solved mission puzzle |

All five are now applied mechanics. `MISSION_SPEED` scales the provider's
window to whole seconds and the shortened deadline is stored on the attempt
row; `PUZZLE_BONUS` is summed with `EXPERIENCE_BONUS` and applied in the one
rounding step of a solved mission's XP. The two caps, the arithmetic and the
scoping (why boss stages and milestone payouts are excluded) are in
"Mission effects: speed and puzzle bonus". Puzzle providers were **not**
modified to read equipment.

### Bonus calculation and caps

`EquipmentBonusService` is the single place an equipped item's percentage is
read. Every mechanic that a bonus touches goes through it, so there is exactly
one definition of what a player's loadout is worth.

Totals are clamped per effect type before anyone sees them:

| Effect | Cap |
| --- | --- |
| `EXPERIENCE_BONUS` | 50% |
| `COIN_BONUS` | 50% |
| `ENERGY_EFFICIENCY` | 30% |
| `MISSION_SPEED` | 30% |
| `PUZZLE_BONUS` | 30% |

The caps live in Java rather than in the database because a database cannot
constrain a sum across rows. Without them, five legendary items would stack
without limit; with them, +50% XP is the ceiling no matter how the loadout is
built.

### Rounding

All arithmetic is integer, and halves round **up**:

```text
final  = base + (base × percent + 50) / 100          // XP, coins
cost   = (base × (100 − percent) + 50) / 100, min 1  // energy
window = (base × (100 − percent) + 50) / 100, min 1  // puzzle seconds
```

Floating point is rejected deliberately: `50 × 0.10` is not exactly `5` in
binary floating point, and a payout that varied with the representation of a
decimal would be a rounding bug waiting to be reported as a wrong reward. 50 XP
at +10% is 55; 50 XP at +5% is 53; a 20-energy mission at +10% efficiency costs
18, and never less than 1; a 120s window at +5% is 114s and at +25% is 90s. The
window is scaled in whole seconds because that is the unit the API reports and
the client draws — rounding anywhere else would leave a remainder that is
computed once and then silently dropped.

### Purchase flow

```text
POST /player/shop/items/{itemId}/purchase          request body: none
   1  authenticate                             → 401
   2  item must exist                          → 404
   3  item must be active                      → 400
   4  LOCK the player's profile row            (pessimistic write)
   5  player must not already own it           → 409
   6  balance must cover items.price           → 400
   7  deduct coins + insert the inventory row  (one transaction)
```

Steps 5–7 happen under the profile lock, so two simultaneous requests cannot
both pass the affordability check, and the duplicate-ownership check cannot be
lost to a race. Every rejection occurs before the first write, so a refused
purchase costs the player nothing and leaves no trace. There is no
catch-the-constraint-violation fallback, because a failed statement marks the
transaction rollback-only and the retry could not commit either.

### Equip / unequip flow

```text
POST   /player/equipment/{slot}   { "inventoryItemId": "…" }
DELETE /player/equipment/{slot}
```

Equip locks the profile row first (serialising all loadout changes for that
player), then verifies ownership **by id and owner in one query**, then the slot,
then writes. An inventory row belonging to another player is simply not found, so
the response cannot confirm that a guessed id is real. Unequip deletes only the
loadout row: the item stays owned and the bonus disappears because aggregation
reads the loadout, not the inventory. Unequipping an empty slot is a no-op, so a
double-click cannot produce an error the player cannot act on.

### Starting equipment

Every newly registered player is granted a free **Basic Laptop** and it is
equipped immediately. `StarterEquipmentService` looks it up by a hard-coded code,
so a registration request cannot name or choose a starter item, and the grant
runs inside the registration transaction, so a failure rolls the account back
rather than leaving a player with no gear.

The rationale: bonuses only matter once something is equipped. Without a free
device a new player would see five empty slots and no bonuses anywhere, with no
way to tell what the system is for. Equipping it costs nothing and grants a small
mission-speed bonus from the very first loadout screen.

### The catalogue and the economy

15 seeded items. Each has exactly one effect, so the first loadout a player builds
reads as a set of distinct trade-offs rather than a stack of the same number.

| Rarity | Items | Price | Roughly |
| --- | --- | --- | --- |
| `COMMON` | Basic Laptop, Basic Processor, Basic Firewall | 0 / 40 / 60 | 2–3 missions |
| `UNCOMMON` | Recon Laptop, Encrypted Processor, Adaptive Firewall | 150 / 180 / 220 | 4–9 missions |
| `RARE` | Stealth Laptop, Neural Processor, Advanced Intrusion Suite | 550 / 650 / 750 | 6–14 missions |
| `EPIC` | Quantum Processor, Ghost Protocol, Military Firewall | 1200 / 1350 / 1500 | 13+ missions |
| `LEGENDARY` | Cyber Phantom Deck, Quantum Core, Zero-Day Toolkit | 3200 / 4000 / 5000 | 35–60 missions |

Measured against the Phase 2 rewards — 15 missions paying **1133 coins** in total,
25 to 190 each, with a new player starting on 100:

- The full catalogue costs **18,850**, so nothing past `EPIC` is reachable without
  replaying the board. The player is always saving for something.
- A minimal five-slot loadout, cheapest item per slot, costs **1,950** (the
  starter laptop is free). The strongest possible loadout costs **15,050**.
- Early gear arrives within a session; the top of the catalogue is a long-term
  goal rather than a purchase.

Item ids are fixed rather than generated, so tests and later phases can address
an item by a stable id.

---

## Consumables and leaderboards (Phase 8)

**Consumables** are stackable `CONSUMABLE` items with no equipment slot.
Buying one again increments the quantity on the single inventory row
instead of conflicting as a duplicate; using one (`POST
/player/inventory/{inventoryItemId}/use`, no body) consumes a single unit
and applies its one catalogue effect immediately:

| Item | Price | Effect |
| --- | --- | --- |
| Small Energy Cell | 50 | `ENERGY_RESTORE` 30 energy |
| Energy Cell | 120 | `ENERGY_RESTORE` 60 energy |
| Data Spike | 400 | `EXPERIENCE_FLAT` 100 XP (bonuses apply) |
| Overcharge Cell | 250 | `ENERGY_RESTORE` 100 energy |

Energy is clamped to the maximum after regeneration is refreshed under the
profile lock; XP pays through the same bonus-and-grant pipeline as milestone
rewards. Uses increment the lifetime `consumables_used` counter (two
achievements read it) and the `CONSUMABLES_USED` daily metric, through the
same `PlayerMilestoneService` door as every other action. There is
deliberately no coin-granting consumable: bought with coins, it would be an
infinite-money loop by construction.

**Leaderboards** (`GET /player/leaderboards/{board}`) rank recorded play —
profiles, boss encounters, achievements — with one window-function query
per board: `level`, `coins`, `bosses`, `achievements`. Each response holds
the top 50 plus the caller's own row and exact rank, and the total player
count. Boards are a closed set; an unknown name is a 400.

**Item sets** (Phase 9) group gear by `items.set_code`. Equipping pieces of
one set grants cumulative threshold bonuses from `set_effects` (3-piece and
5-piece), summed raw with equipment and skill bonuses by
`PlayerBonusService` and capped once like every other source. Three sets
are seeded — Scavenger, Ghost, Singularity — and the loadout screen reports
each set's progress and which thresholds are active.

**Friends** (Phase 10) are one directed `friend_requests` row per pair:
send by username, and sending back to a pending sender accepts theirs
instead of creating a second row. Declined requests can be re-sent.
Profiles are visible only to accepted friends (everyone else gets a 404),
and unfriending deletes the row. Friends also see an activity feed
(achievement unlocks, boss victories, level-ups) recorded at the single
doors those events pass through. Phase 20 adds an everyone feed beside
it (`GET /player/activity/global`): the same recorded public event
summaries — now including duel wins and tournament prizes — from every
enabled account but the caller's, authenticated-only and limit-clamped
like the friends feed, so a new player with no friends still sees the
circuit moving. The Friends page toggles between the two scopes, and
Phase 23 pages the everyone feed by keyset cursor (`before` +
`beforeId` from the previous page's last item) — stable under new
arrivals and past the old 50-item ceiling.

**Async puzzle duels** (Phase 12) are best-of-one races against a friend:
the challenger picks puzzle type and difficulty, the opponent accepts, and
each side then plays the same kind of puzzle — own seed, own window —
whenever they're ready. The faster correct answer wins (wrong answer or
expired window loses; a duel unresolved 24h after activation expires,
solver wins by forfeit or it draws). Attempts reuse `puzzle_attempts` with
`duel_id` as the third owner; wins pay through the ordinary reward pipeline
and count toward the `DUELS_WON` daily metric, achievements and feed. The
duel socket at `/api/v1/ws/duels` (Phase 13) carries the same lifecycle
live — subscribe, start, submit — authenticated by the access token in the
handshake (`Authorization` header, or `Sec-WebSocket-Protocol` from
browsers), with personalized state broadcasts to both seats on every
transition. REST remains the source of truth and the fallback transport;
no broker is involved, so the socket layer is single-instance today (see
`DuelSocketRegistry`). Phase 25 adds the pair's head-to-head record
(`GET /player/duels/head-to-head/{opponentId}`): wins/losses/draws, win
rate, current streak and the five most recent meetings, derived live
from decided duels in either direction — shown on a friend's profile
panel, and equally valid against matchmaking rivals; Phase 33 splits it
by tournament season week (newest first) on the same panel. Phase 36
adds the **Season MVP** title for a champion whose settled season points
at least double the runner-up's (with a 9-point floor) — derived from the
award rows and the same standings, worn like every other title.
Phase 26 adds a
one-click **Rematch** there: it re-challenges the same opponent on the
last meeting's terms (CIPHER/EASY if the pair never met) through the
ordinary duel-creation endpoint, so friendship and open-duel checks
still decide whether the challenge goes out.

**Weekly tournaments** (Phase 18) turn duel results into a season: each
business week (Monday to Monday) is a circuit, scored from the duels table
itself — win 3 points, draw 1 — so standings
(`GET /player/tournaments/current`, or `/{seasonStart}` for any past Monday)
always agree with the duels actually played. When a season ends, the first
tournament read settles it lazily (no scheduler): the top three players with
at least one win are paid 500/300/150 XP and 1,000/600/300 coins through the
ordinary bonus-and-grant pipeline, exactly once — the settlement and award
tables' unique constraints make a second payment impossible, and the settled
view shows the snapshot amounts that were credited. A player who has not
played this season has no standing rather than an invented rank. Settled
finishes also grant wearable flair (Phase 19): top-three finishes earn
*Podium Finisher*, a season win *Circuit Champion*, three season wins
*Three-Time Champion* — ownership derived from the award rows in the same
profile picker as the achievement titles, so a champion's title shows on
their profile, the leaderboards and friend lists like any other. Phase 22
adds the caller's own season-by-season history
(`GET /player/tournaments/mine/history`, newest first, capped at 52
seasons) on the Profile page: rank, points and W/L/D per season with the
amounts actually credited once settled — derived from the same standings,
so history can never disagree with the boards.

---

**Backend**

| Concern | Choice |
| --- | --- |
| Language | Java 25 |
| Framework | Spring Boot 4.2 (Spring Framework 7, Hibernate 7, Jackson 3) |
| Security | Spring Security + JJWT 0.12 (HS256) |
| Persistence | Spring Data JPA / Hibernate |
| Database | PostgreSQL 17+ (18 in Docker; requires the `flyway-database-postgresql` module, declared in the POM) |
| Migrations | Flyway 12 |
| Password hashing | BCrypt (cost 12) |
| Build | Maven |
| Tests | JUnit 5, MockMvc, AssertJ |

**Frontend**

| Concern | Choice |
| --- | --- |
| Framework | React 19 + TypeScript |
| Build | Vite 8 |
| Styling | Tailwind CSS 4 (Vite plugin, CSS-first `@theme`) |
| Routing | React Router 7 |
| Tests | Vitest + Testing Library + jsdom |
| Lint | ESLint 10 |

No state-management or HTTP library beyond `fetch` is used — the requirements do
not justify them yet.

---

## Prerequisites

| Tool | Version used |
| --- | --- |
| Java | 25 |
| Maven | 3.9+ |
| Node.js | 20+ (tested on 24) |
| npm | 10+ |
| PostgreSQL | 17+ |
| Docker | optional, for PostgreSQL only |

---

## Environment variables

Copy the example file and edit it:

```bash
cp .env.example .env
```

`.env` is git-ignored. **Never commit real credentials.**

| Variable | Required | Default | Purpose |
| --- | --- | --- | --- |
| `DB_URL` | yes | `jdbc:postgresql://localhost:5432/cyberheist` | JDBC URL |
| `DB_USERNAME` | yes | `cyberheist` | Database user |
| `DB_PASSWORD` | yes | — | Database password |
| `JWT_SECRET` | **yes, no default** | — | HMAC signing key, ≥ 32 bytes |
| `JWT_ISSUER` | no | `cyber-heist` | `iss` claim |
| `JWT_ACCESS_EXPIRATION` | no | `PT15M` | Access token lifetime (ISO-8601) |
| `REFRESH_TOKEN_EXPIRATION` | no | `P7D` | Refresh token lifetime |
| `CORS_ALLOWED_ORIGINS` | no | `http://localhost:5173` | Comma-separated origins |
| `AUTH_RATE_LIMIT_ENABLED` | no | `true` | Toggle auth rate limiting |
| `AUTH_RATE_LIMIT_MAX_ATTEMPTS` | no | `20` | Attempts per window |
| `AUTH_RATE_LIMIT_WINDOW` | no | `PT1M` | Window length |
| `AUTH_RATE_LIMIT_STORE` | no | `memory` | `memory` (per-instance) or `redis` (shared counters across instances; falls back to in-memory if Redis is unreachable) |
| `REDIS_HOST` / `REDIS_PORT` | no | `localhost` / `6379` | Redis for the `redis` rate-limit store |
| `LOG_STRUCTURED_FORMAT` | no | `ecs` | Structured log format (`ecs`, `logstash`, `gelf`) |
| `COOKIE_SECURE` | no | `false` | `Secure` flag on the refresh cookie — set `true` in production (HTTPS) |
| `PROMETHEUS_ENABLED` | no | `true` | Prometheus metrics export |
| `AUTH_RATE_LIMIT_TRUSTED_PROXIES` | no | - | Comma-separated reverse proxies whose `X-Forwarded-For` is trusted (address or CIDR) |
| `ENERGY_REGEN_ENABLED` | no | `true` | Toggle energy regeneration |
| `ENERGY_REGEN_AMOUNT` | no | `1` | Energy per interval |
| `ENERGY_REGEN_INTERVAL_MINUTES` | no | `5` | Interval length |
| `SERVER_PORT` | no | `8080` | HTTP port |
| `VITE_API_BASE_URL` | no | `http://localhost:8080` | API URL seen by the browser |

The application **refuses to start** if `JWT_SECRET` is missing or shorter than
32 bytes. Generating one:

```bash
openssl rand -base64 64
```

---

## Observability

- **Logs** are single-line JSON (ECS) by default, ready to ship to a
  collector as-is. `LOG_STRUCTURED_FORMAT` switches between `ecs`,
  `logstash` and `gelf`.
- **Health** (`GET /actuator/health`) is public for orchestrator probes,
  including the liveness/readiness groups.
- **Metrics** (`/actuator/metrics`) and the **Prometheus** scrape endpoint
  (`/actuator/prometheus`, toggled by `PROMETHEUS_ENABLED`) require an
  `ADMIN` token — they expose JVM, HTTP-timing and pool internals. Nothing
  in the API can mint an admin, so promote an operator account directly and
  sign in again for the new role to take effect:

  ```sql
  UPDATE users SET role = 'ADMIN' WHERE email = 'operator@example.com';
  ```

---

## Running PostgreSQL

**Option A — Docker (recommended for a fresh machine)**

```bash
cp .env.example .env      # then set POSTGRES_PASSWORD
docker compose up -d postgres
```

**Option B — an existing local PostgreSQL**

```sql
CREATE DATABASE cyberheist;
CREATE USER cyberheist WITH PASSWORD 'choose-a-strong-password';
GRANT ALL PRIVILEGES ON DATABASE cyberheist TO cyberheist;
```

Migrations are applied automatically on startup, so no manual DDL is needed.

> **Upgrading an existing PostgreSQL 17 volume to 18:** the PG18 server cannot
> open a PG17 data directory in place. Either `pg_dump` the old database,
> reset the volume (`docker compose down -v`), and restore — or just reset
> the volume if the data is disposable development data.

---

## Running the full stack in Docker

This brings up PostgreSQL, the backend and the frontend together:

```bash
cp .env.example .env      # then set POSTGRES_PASSWORD and JWT_SECRET
docker compose up --build
```

- PostgreSQL 18 on `${POSTGRES_PORT:-5432}` (backend health-gated on it)
- Backend on `${BACKEND_PORT:-8080}` — Flyway migrates the schema on boot,
  and the Actuator health endpoint is at `/actuator/health`
- Frontend (nginx) on `${FRONTEND_PORT:-8081}` — open
  <http://localhost:8081>. nginx serves the built SPA and reverse-proxies
  `/api/` to the backend, so the browser works against a single origin and
  the Docker build intentionally uses an empty `VITE_API_BASE_URL` (the
  host-dev value in `.env` is ignored for the image build)
- Redis (internal only, no published port) — the backend runs with
  `AUTH_RATE_LIMIT_STORE=redis`, so auth rate-limit counters are shared
  across instances (with AOF persistence)

`docker compose up -d postgres` (Option A above) still starts only the
database. Stop everything with `docker compose down` (add `-v` to also
delete the database volume).

### Deploying to Render + Vercel

The hosted split is **Render** for the backend and PostgreSQL, **Vercel**
for the SPA. Both are wired as config-as-code in this repo; nothing is
hard-coded to a domain.

1. **Render (backend first).** Dashboard → *New → Blueprint* → select this
   repo. `render.yaml` creates the free PostgreSQL database and the Docker
   web service (health-checked at `/actuator/health`, listening on the
   injected `$PORT`). Flyway migrates on first boot. Note the service URL
   Render assigns (`https://cyber-heist-backend.onrender.com`-style).
2. **Vercel (frontend).** Import this repo with **Root Directory =
   `frontend`** (the `vercel.json` lives there: `npm ci` / `npm run build`
   / `dist`, SPA rewrite to `index.html`). Before the first production
   build, set the environment
   variable **`VITE_API_BASE_URL`** to the Render service URL from step 1
   (it is baked in at build time). Deploy, then note the production domain
   (`https://<project>.vercel.app`).
3. **CORS + cookies.** Set `CORS_ALLOWED_ORIGINS` on the Render service to
   the Vercel production origin and redeploy/restart it. The Blueprint
   already sets `COOKIE_SECURE=true` and `COOKIE_SAME_SITE=None`: SPA and
   API are different sites, so the refresh cookie only travels cross-site
   with `None` + `Secure` (the server refuses to boot with `None` alone).
   The duel WebSocket uses the same allowed-origins list.
4. **Free-plan caveats.** The Render free web service sleeps when idle
   (first request wakes it, slowly), and free PostgreSQL expires 30 days
   after creation — upgrade the database plan before recycling an
   established save. Rate limiting runs on the in-memory store (the
   documented single-instance fallback).

---

## Running the backend

```bash
cd backend

# export the required secrets first
export DB_USERNAME=cyberheist
export DB_PASSWORD='choose-a-strong-password'
export JWT_SECRET="$(openssl rand -base64 64)"

mvn spring-boot:run
```

Expected startup output:

```text
Flyway: Migrating schema "public" to version "1 - create core schema"
Flyway: Migrating schema "public" to version "5 - inventory equipment shop"
Puzzle engine ready with providers: [CIPHER, SEQUENCE, PATTERN, LOGIC, TIMED]
Started CyberHeistApplication
```

The API listens on <http://localhost:8080>.

---

## Running the frontend

```bash
cd frontend
npm install
npm run dev
```

Open <http://localhost:5173>. The browser calls the API directly at
`VITE_API_BASE_URL`, so that URL must be listed in `CORS_ALLOWED_ORIGINS`.

---

## Running the tests

```bash
# Backend — 587 tests across 54 classes
cd backend
mvn test

# Backend production jar
mvn clean package

# Frontend — typecheck, lint, unit tests, production build
cd frontend
npm run typecheck
npm run lint
npm test
npm run build
```

GitHub Actions (`.github/workflows/ci.yml`) runs all of the above on every
push and pull request — backend tests, the frontend checks, and the
Playwright journey against a disposable `heist_e2e` database — so a red
suite blocks a broken upgrade from landing.

The backend suite runs against an in-memory H2 database in **PostgreSQL mode**
and applies the *same* Flyway migrations (V1–V8), so no external service is
required and the schema under test is the schema that ships.

The same suite also runs against a real PostgreSQL server. Point the
`SPRING_DATASOURCE_*` variables at a disposable database **named exactly
`heist_test`**, published on an explicitly approved loopback port, set
`HEIST_TEST_RESET_DB=true` and `HEIST_TEST_RESET_DB_PORT` to that same port, and
`IntegrationTestSupport` drops and recreates the `public` schema before Flyway
rebuilds it — so the suite is rerunnable against the same database:

```powershell
$env:HEIST_TEST_RESET_DB = 'true'
$env:HEIST_TEST_RESET_DB_PORT = '5433'
$env:SPRING_DATASOURCE_URL = 'jdbc:postgresql://localhost:5433/heist_test'
$env:SPRING_DATASOURCE_USERNAME = 'cyberheist'
$env:SPRING_DATASOURCE_PASSWORD = '<password>'
$env:SPRING_DATASOURCE_DRIVER_CLASS_NAME = 'org.postgresql.Driver'
$env:SPRING_JPA_DATABASE_PLATFORM = 'org.hibernate.dialect.PostgreSQLDialect'
mvn test
```

The reset reads the **effective** `spring.datasource.url` that Spring will use,
not a separate variable, and runs only when every guard holds: the flag is
exactly `true`, the URL is the canonical `jdbc:postgresql://` form with an
explicit loopback host (`localhost`, `127.0.0.1` or `[::1]`) and explicit port,
the path is exactly `/heist_test`, the approved port matches, and no datasource
URL override disagrees. The name must be exact, so `heist_test_backup` is
refused; port 5432 is always refused, and no other port is assumed safe —
`HEIST_TEST_RESET_DB_PORT` is the operator's explicit approval. The documented
disposable setup publishes PostgreSQL on 5433 (Compose defaults to 5432, which
the guard refuses). Any other database is refused rather than touched, and error
messages never repeat the URL or credentials.

The frontend suite runs 171 tests across 14 files (`npm test`), all in jsdom
against a mocked `fetch`.

Current run of this repository: **backend 587 tests across 54 classes, 0 failures / 0 errors**
(29 added for the mission effects: 13 window rules and 6 solved-puzzle reward
rules in `EquipmentBonusRulesTest`, 10 end-to-end cases in
`MissionEffectsIntegrationTest`; 4 added in the security audit: 3 client-key
trust tests in `AuthRateLimitFilterTest` and 1 oversized-answer test in
`BossSecurityIntegrationTest`; 19 added for the boss daily puzzle total: 14 in
`BossDailyPuzzleMetricIntegrationTest`, 2 in
`BossDailyMetricRollbackIntegrationTest`, 1 in `BossDailyMetricTimezoneIntegrationTest`
and 2 in `BossEncounterServiceLockOrderTest`); **frontend typecheck clean, lint clean, 171/171
tests, production build OK**; **all four live scripts green — 28 + 20 + 22 + 25
= 95 checks, 0 failed**; **the Playwright browser journey green twice in a row
against one reused `heist_e2e` database**. The backend suite has additionally
been run against a real PostgreSQL 17 server — **the then-current 509-test
suite passed twice in a row against the same disposable `heist_test`
database**; tests added since have not been re-run against PostgreSQL.

What the Phase 4 suites cover:

| Suite | Covers |
| --- | --- |
| `ShopCatalogueIntegrationTest` | Active items only, inactive hidden, item detail, unknown id, auth required, owned flags |
| `PurchaseIntegrationTest` | Success, server price, insufficient coins, retired item, duplicate `409` with no charge, price/body tampering, caller's balance only |
| `ShopOwnershipIntegrationTest` | Inventory scoping, cannot equip another's row, cannot unequip another's slot, cannot spend another's coins, client-supplied `userId` ignored |
| `EquipmentIntegrationTest` | Equip, equipped state, slot replacement, incompatible slot, unknown slot, retired item, unequip keeps the item, idempotent unequip, re-equip |
| `ConcurrentPurchaseIntegrationTest` | Two simultaneous purchases of different items against insufficient funds; two of the same item; two equips into one slot |
| `EquipmentBonusRulesTest` | Rounding table, determinism sweep, energy floor at 1, mission-window scaling table and clamp sweep, cap clamping, reward modification incl. the solved-puzzle XP rules |
| `StarterAndBonusIntegrationTest` | Free starter item, auto-equipped, grants a bonus, mission reward = base + bonus, unequip removes it, energy discount, bonus injection ignored |

Every Phase 1–4 regression test still passes. No test was removed or weakened;
the Phase 5 count is 376 against a 332 baseline.

The Phase 5 suites cover:

| Suite | Covers |
| --- | --- |
| `SkillTreeIntegrationTest` | Four branches in order, level and cost reporting, locked reasons, prerequisites with progress, per-source bonus breakdown, no skill-point setter (`405`) |
| `SkillUnlockIntegrationTest` | Success, table cost honoured, insufficient points, prerequisite enforced, required *level* enforced, max level refused, unknown and malformed ids, body tampering, per-player isolation |
| `SkillPointProgressionIntegrationTest` | One point per level, **one per level crossed** on a multi-level jump, large jumps, nothing without a level-up, accumulation, immediate spendability |
| `PlayerBonusIntegrationTest` | Combined capping in isolation, ceilings unchanged per type, equipment+skill stacking, a maxed skill tree still capped at 50%, skill energy discount reaching a mission, caller-scoped bonuses |
| `MissionEffectsIntegrationTest` | The window a player actually gets for the starter, unequipped, maxed-skill and strongest-catalogue loadouts (114/120/102/90s) agreeing across the response, the active endpoint and the stored row; an expired window paying nothing even with speed skills; solved-puzzle XP at 0%, 2%, 10%, 7% and 12% with milestone deltas reconstructed from the reward path; a duplicate submission paying the bonus exactly once |

The Phase 6 suites cover:

| Suite | Covers |
| --- | --- |
| `BossCatalogueIntegrationTest` | Five seeded bosses in order, server-defined costs/rewards/stage counts, per-stage damage, availability derived from the real profile, level gate reasons, detail and cooldown minutes |
| `BossEncounterIntegrationTest` | Start charges energy once, stage-by-stage integrity from `boss_stages`, phase advance, victory rewards through `RewardService` and skill points from levels gained, one wrong answer defeats with no reward and no refund, expiry, cooldowns |
| `BossSecurityIntegrationTest` | Encounter and history isolation between players, another player's puzzle id refused, forged damage/integrity/stage/reward fields ignored, unknown and malformed ids |
| `BossConcurrencyIntegrationTest` | Two simultaneous starts admit one encounter, a replayed final submission pays nothing twice, the balance moves exactly once |
| `BossDailyPuzzleMetricIntegrationTest` | A solved boss stage counts exactly one puzzle against today's total; every stage of a fight is counted including the one that wins it; today's objectives are measured against that count; a wrong answer counts nothing; a sequential duplicate, a concurrent duplicate, a retry after the fight was won, a finished encounter, a lapsed encounter and a stage the encounter has left all count nothing; the count is filed under the business date; a mission's puzzle still counts exactly one and a replay still counts none |
| `BossDailyMetricTimezoneIntegrationTest` | The count is filed under the configured business day, not the system's: the suite runs under a business timezone that is deliberately not the system's, and the configured date is deliberately a different one from the system clock's |
| `BossDailyMetricRollbackIntegrationTest` | A failure while crediting the daily total rolls the stage back with it: no solved stage, no count row, and the encounter still standing on the stage it was on - and the same stage answerable again once the failure is gone |
| `BossEncounterServiceLockOrderTest` | The count is taken after the profile, the encounter and the puzzle are locked; a stage that has already been answered never reaches the count |

The Phase 7 suites cover:

| Suite | Covers |
| --- | --- |
| `BusinessCalendarTest` | Timezone boundary, half-open business day, UTC fallback |
| `DailyChallengeSelectorTest` | Deterministic selection, three distinct objectives, seed key |
| `AchievementIntegrationTest` | Full catalogue, pay-once on retry, retroactive credit for a player who already qualifies, detail and recent, `404`, `401`, cross-player isolation |
| `DailyChallengeIntegrationTest` | Same distinct set for every player, progress from real events, evaluate-once, a forged body ignored, `401` |
| `StreakIntegrationTest` | Starts at one, extends on the next day, gap resets, the 3-day milestone pays exactly once **and credits the balance**, lifetime 7-day, streak view and ladder |
| `MilestoneConcurrencyIntegrationTest` | Two simultaneous evaluations pay a streak milestone once and a completed daily set once; the balance moves exactly once |

### Live HTTP verification

Two scripts start the real application and exercise the API over HTTP with real
bearer tokens:

```bash
cd backend
mvn clean package
mvn dependency:build-classpath -Dmdep.outputFile=target/cp.txt
powershell -File verify-live.ps1         # Phase 4: shop, inventory, equipment (28 checks)
powershell -File verify-live-skills.ps1  # Phase 5: skill tree (20 checks)
powershell -File verify-live-bosses.ps1  # Phase 6: boss catalogue and gating (22 checks)
powershell -File verify-live-achievements.ps1  # Phase 7: achievements, daily, streaks (25 checks)
```

The Phase 5 script covers registration, a zero starting balance, the tree and its
server-defined values, prerequisite and affordability refusals, **points earned
by actually playing missions**, an unlock charged at the catalogue cost, a skill
bonus reaching a live mission's energy cost (20 → 19 at +3%), equipment and
skill bonuses combining to the capped effective total, a forged cost/level/
effect/balance being ignored, `PUT` returning `405`, per-player isolation,
authentication and unknown ids.

The Phase 6 script covers the catalogue and its server-defined figures, the stage
list with its per-stage damage values, every boss reporting `LOCKED` for a fresh
player, the level gate refusing a start with `Requires level 6`, a refused start
leaving no encounter and no history row, **the level gate tracking real
progress** (it plays solvable missions through the real reward path, then
confirms the next boss above the player's real level reports `LOCKED`, names its
own requirement in the refusal, and that the highest boss names its own, higher
gate), the detail endpoint's cooldown minutes, a submission with no encounter
returning `404`, per-player isolation in both directions and authentication.
Because Phase 7 milestone payouts add XP during those missions, the loop can
now carry the player past level 6 — so the gate checks are anchored to the
level the player actually reached rather than a hard-coded 5.

The Phase 6 script deliberately stops at the level gate, and says so in its own
output. Its puzzle solvers derive answers for `SEQUENCE`, `PATTERN`, `LOGIC` and
`TIMED` by reading each prompt and applying the rule the prompt names, but
`CIPHER` plaintexts are generated from the alphabet rather than a word list, so
there is nothing to reason from. The encounter lifecycle itself — the single
energy charge, a real defeat, the defeat cooldown, the history row and the
victory award path — is covered by `BossEncounterIntegrationTest` against the
real service with a level-6 fixture instead of being faked here.

The Phase 7 script covers the full catalogue and its server-defined figures, the
starter loadout already satisfying the equip milestone while the mission and
puzzle milestones stay locked, lookup by code, `404` for an unknown code, the
daily page returning three objectives and a date with the streak at one, the
streak ladder and the next threshold, **a forged evaluate body changing nothing**
and evaluation crediting no reward on its own, **real missions solved through the
ordinary reward path** unlocking `FIRST_STEPS` and `FIRST_SOLVE` and advancing
daily objectives on the next read, recent unlocks, per-player isolation in both
directions, and authentication on both surfaces. It deliberately does not fake a
multi-day streak: crossing the 3/7/14-day thresholds needs real days to pass, so
those transitions are covered by `StreakIntegrationTest` and
`MilestoneConcurrencyIntegrationTest` instead.

All four scripts point the application at its own empty H2 in-memory database in
PostgreSQL mode, so repeated runs are independent. **This verifies the API and
the business rules, not PostgreSQL** — the real-PostgreSQL runs are the test
suite with `HEIST_TEST_RESET_DB` (see *Running the tests*) and the browser
journey below.

The concurrency test is the one that matters most economically. With 800 coins,
it fires two simultaneous requests for items costing 750 and 550 — 1300 coins of
intent against 800 of balance — and asserts that exactly one succeeds, exactly one
inventory row is created beyond the starter laptop, and the balance reflects one
price and never goes negative.

> **PostgreSQL verification status.** The migrations have been executed against
> a real PostgreSQL 17 instance (the `cyber-heist-postgres` Docker container, and
> a separate PostgreSQL 17.6 server for the most recent run)
> twice in a row against the same disposable `heist_test` database — the
> then-current 509-test suite passed 509/509 both times — and the browser
> journey also runs against a real PostgreSQL
> database (`heist_e2e`). A rehearsal on a copy of real production data is
> still worth doing before deploying.

### Browser end-to-end (Playwright)

`frontend/e2e/journey.spec.ts` drives a real Chromium browser against the real
stack — the backend started through Maven, the Vite dev server, and a dedicated
disposable PostgreSQL database (`heist_e2e`) — and plays the principal journey
through the UI: register, dashboard and daily board, missions solved through
their on-screen puzzles until level 2, **The Architect defeated stage by
stage**, a shop purchase and equip, a skill upgraded with the earned point, an
achievement unlocking, the profile page, logout, guarded routes redirecting,
and signing back in. The journey fails on any uncaught page error, console
error or 5xx response.

```bash
# one-time: publish PostgreSQL on a non-default host port and create the database
# (Compose defaults to 5432, which the fail-closed E2E database guard refuses)
$env:POSTGRES_PORT = '5433'
docker compose up -d postgres
docker exec cyber-heist-postgres psql -U cyberheist -d postgres \
  -c "CREATE DATABASE heist_e2e OWNER cyberheist"
cd frontend
npx playwright install chromium

# each run: the dedicated E2E URL and matching Compose host port are required
# (the application DB_URL is ignored by the E2E suite)
$env:E2E_DB_URL = 'jdbc:postgresql://localhost:5433/heist_e2e'
$env:POSTGRES_PORT = '5433'
$env:DB_PASSWORD = '<password>'
npm run test:e2e
```

Limitations, documented rather than papered over: `CIPHER` is intentionally not
covered (its plaintext is generated from the alphabet, so no client-side solver
can answer it), so the mission step picks a non-CIPHER mission and the boss is
**The Architect**, whose stages are pattern, logic and timed only. The boss
level gate (26) and the energy top-up are SQL fixtures against the disposable
database rather than hours of replay. The journey leaves its rows behind;
reruns stay safe because every run registers unique usernames against a
database meant to be dropped.

### Live HTTP verification

`backend/verify-live.ps1` starts the real application and exercises the Phase 4
API over HTTP with real bearer tokens, then shuts it down:

```bash
cd backend
mvn clean package
mvn dependency:build-classpath -Dmdep.outputFile=target/cp.txt
powershell -File verify-live.ps1
```

It runs 28 checks covering registration, login, starting coins and gear, the
catalogue, item detail, purchase and deduction, equipping, the loadout, bonus
aggregation, a full mission played to a server-calculated payout, unequipping,
duplicate purchase, price tampering, bonus tampering, cross-player access in both
directions, insufficient coins, retired items and unauthenticated access.

---

## Database schema

Managed entirely by Flyway. Hibernate runs with `ddl-auto: validate` and never
creates or alters anything — `create` and `update` are deliberately not used.

| Migration | Contents |
| --- | --- |
| `V1__create_core_schema.sql` | `users`, `player_profiles`, `refresh_tokens` |
| `V2__create_mission_system.sql` | `missions`, `mission_progress` |
| `V3__seed_missions.sql` | 15 seeded missions across 5 categories |
| `V4__puzzle_attempts_and_energy_regen.sql` | `missions.puzzle_type`, `player_profiles.last_energy_update`, `puzzle_attempts` |
| `V5__inventory_equipment_shop.sql` | `items`, `item_effects`, `player_inventory`, `player_equipment` + 15 seeded items |
| `V6__skill_tree.sql` | `skills`, `skill_levels`, `skill_prerequisites`, `player_skills`, `player_profiles.skill_points` + 12 seeded skills |
| `V7__boss_system.sql` | `bosses`, `boss_stages`, `boss_encounters`, `puzzle_attempts.boss_encounter_id` + 5 seeded bosses |
| `V8__achievements_and_daily.sql` | `achievements`, `player_achievements`, `player_streaks`, `player_daily_counters`, `daily_challenge_definitions`, `daily_challenges`, `daily_challenge_progress`, `streak_milestone_awards`, `player_profiles.coins_earned` + 30 achievements and 9 daily definitions |

V1–V7 are never modified; Phases 3 through 7 are entirely additive (V8 adds one
additive column and one check constraint to `player_profiles`, nothing is altered
or dropped).

### `users`

| Column | Type | Notes |
| --- | --- | --- |
| `id` | `UUID` | Primary key |
| `username` | `VARCHAR(32)` | Unique |
| `email` | `VARCHAR(255)` | Unique (stored lower-cased) |
| `password_hash` | `VARCHAR(100)` | BCrypt hash only |
| `role` | `VARCHAR(20)` | `PLAYER` \| `ADMIN`, check-constrained |
| `enabled` | `BOOLEAN` | Disabled accounts cannot sign in |
| `created_at` / `updated_at` | `TIMESTAMPTZ` | |

### `player_profiles`

| Column | Type | Initial value |
| --- | --- | --- |
| `id` | `UUID` | |
| `user_id` | `UUID` | Unique, FK → `users` (cascade) |
| `display_name` | `VARCHAR(32)` | Copy of the username |
| `level` | `INTEGER` | `1` |
| `experience` | `BIGINT` | `0` |
| `coins` | `BIGINT` | `100` |
| `energy` | `INTEGER` | `100` |
| `last_energy_update` | `TIMESTAMPTZ` | **added in V4** — regeneration anchor |
| `skill_points` | `INTEGER` | **added in V6**, default `0`, `>= 0` |
| `coins_earned` | `BIGINT` | **added in V8**, lifetime coins credited, `>= 0` |

Created in the same transaction as the user, ready for future game systems.
`skill_points` is granted only by `ProgressionService` on a level-up and spent
only by `SkillTreeService`; the entity exposes no public setter for it.
`coins_earned` never decreases when coins are spent, so it answers "how much has
this player ever earned", which the economy achievements and the `COINS_EARNED`
daily requirement both need.

### `refresh_tokens`

| Column | Type | Notes |
| --- | --- | --- |
| `id` | `UUID` | Primary key |
| `user_id` | `UUID` | FK → `users` (cascade) |
| `token_hash` | `VARCHAR(64)` | Unique **SHA-256** of the token |
| `expires_at` | `TIMESTAMPTZ` | |
| `revoked` | `BOOLEAN` | Set by logout and by rotation |
| `created_at` | `TIMESTAMPTZ` | |

Indexes on `user_id` and `expires_at`.

### `missions`

Server-owned catalogue. These columns are the authoritative reward values the
backend applies; there is no endpoint that creates or edits them.

| Column | Type | Notes |
| --- | --- | --- |
| `id` | `UUID` | Primary key |
| `code` | `VARCHAR(64)` | Unique, stable external id |
| `title` | `VARCHAR(120)` | |
| `description` | `VARCHAR(500)` | |
| `category` | `VARCHAR(32)` | `RECON` \| `EXPLOIT` \| `CRYPTOGRAPHY` \| `NETWORK` \| `INTELLIGENCE` |
| `difficulty` | `VARCHAR(16)` | `EASY` \| `MEDIUM` \| `HARD` \| `ELITE` |
| `puzzle_type` | `VARCHAR(16)` | **added in V4** — `CIPHER` \| `SEQUENCE` \| `PATTERN` \| `LOGIC` \| `TIMED` |
| `required_level` | `INTEGER` | ≥ 1; `403` when the player is below it |
| `xp_reward` | `INTEGER` | ≥ 0 |
| `coin_reward` | `BIGINT` | ≥ 0 |
| `energy_cost` | `INTEGER` | 0–1000, charged on start |
| `estimated_duration_seconds` | `INTEGER` | > 0, advisory only |
| `active` | `BOOLEAN` | Inactive missions are hidden and cannot be started |

CHECK constraints enforce every enum and range. Indexed on `category`,
`difficulty` and `active`.

### `mission_progress`

| Column | Type | Notes |
| --- | --- | --- |
| `id` | `UUID` | Primary key |
| `user_id` | `UUID` | FK → `users` (cascade) |
| `mission_id` | `UUID` | FK → `missions` (cascade) |
| `status` | `VARCHAR(16)` | `NOT_STARTED` \| `IN_PROGRESS` \| `COMPLETED` |
| `started_at` | `TIMESTAMPTZ` | Null until started |
| `completed_at` | `TIMESTAMPTZ` | Set on completion |
| `attempt_count` | `INTEGER` | ≥ 0, incremented on each start |

**`UNIQUE (user_id, mission_id)`** — the guarantee that a player can never hold
two independent progress rows for the same mission, even under concurrent
starts. A CHECK constraint requires both timestamps on any `COMPLETED` row.

Ownership is derived from the authenticated principal: no client supplies
`user_id`.

### `puzzle_attempts`

One generated puzzle, owned by one player, belonging to one mission.

| Column | Type | Notes |
| --- | --- | --- |
| `id` | `UUID` | Primary key |
| `user_id` | `UUID` | FK → `users` (cascade) |
| `mission_id` | `UUID` | FK → `missions` (cascade) |
| `puzzle_id` | `UUID` | **Unique.** The id handed to the client |
| `puzzle_type` | `VARCHAR(16)` | Which provider generated it |
| `difficulty` | `VARCHAR(16)` | The mission's difficulty |
| `seed` | `BIGINT` | The **only** input the challenge is derived from |
| `status` | `VARCHAR(16)` | `ACTIVE` \| `SUCCEEDED` \| `FAILED` \| `EXPIRED` |
| `started_at` | `TIMESTAMPTZ` | Server time the challenge was issued |
| `expires_at` | `TIMESTAMPTZ` | Server time the window closes |
| `submitted_at` | `TIMESTAMPTZ` | Null until the one allowed submission |
| `attempt_number` | `INTEGER` | ≥ 1, incremented per restart |

**There is no `answer` column.** That is the whole point: the answer is
re-derived from `seed` rather than stored.

Constraints that make duplicate reward structurally impossible:

- `UNIQUE (puzzle_id)` — a puzzle has exactly one addressable id.
- `UNIQUE (user_id, mission_id, attempt_number)` — one attempt number per player
  per mission.
- `CHECK (expires_at > started_at)` — a window cannot be inverted.
- `CHECK (attempt_number >= 1)` plus CHECK constraints on every enum column.
- Indexes on `user_id`, `mission_id` and `status`.

### `items`

The **server-owned catalogue**. It defines items; it holds no player state.
There is no endpoint that creates, edits or prices an item.

| Column | Type | Notes |
| --- | --- | --- |
| `id` | `UUID` | Primary key, fixed per seeded item |
| `code` | `VARCHAR(64)` | **Unique**, stable external id |
| `name` | `VARCHAR(120)` | |
| `description` | `VARCHAR(500)` | |
| `category` | `VARCHAR(32)` | `DEVICE` \| `PROCESSOR` \| `SECURITY` \| `SOFTWARE` \| `NETWORK` |
| `rarity` | `VARCHAR(16)` | `COMMON` \| `UNCOMMON` \| `RARE` \| `EPIC` \| `LEGENDARY` |
| `equipment_slot` | `VARCHAR(16)` | The slot the item goes in |
| `price` | `BIGINT` | ≥ 0; **the only price the server will ever charge** |
| `active` | `BOOLEAN` | Inactive items are hidden and cannot be bought |
| `stackable` | `BOOLEAN` | Always `false` in Phase 4; reserved for consumables |
| `created_at` / `updated_at` | `TIMESTAMPTZ` | |

CHECK constraints enforce the category, rarity, slot, non-negative price and both
booleans. Indexed on `active`, `category` and `rarity`.

### `item_effects`

| Column | Type | Notes |
| --- | --- | --- |
| `id` | `UUID` | Primary key |
| `item_id` | `UUID` | FK → `items` (cascade) |
| `effect_type` | `VARCHAR(32)` | The five controlled effect types |
| `effect_value` | `INTEGER` | 0–100, a percentage |

**`UNIQUE (item_id, effect_type)`** — one row per effect per item, so aggregation
cannot double count. `CHECK (effect_value >= 0 AND effect_value <= 100)`, and the
type is CHECK-constrained. Indexed on `item_id`.

### `player_inventory`

| Column | Type | Notes |
| --- | --- | --- |
| `id` | `UUID` | Primary key; this is the `inventoryItemId` an equip request sends |
| `user_id` | `UUID` | FK → `users` (cascade) |
| `item_id` | `UUID` | FK → `items` (**restrict**) |
| `quantity` | `INTEGER` | `> 0`; fixed at 1 in Phase 4 |
| `created_at` / `updated_at` | `TIMESTAMPTZ` | |

**`UNIQUE (user_id, item_id)`** — the Phase 4 rule that a player owns at most one
copy of any item, and the reason a duplicate purchase is a `409` rather than a
second row. `ON DELETE RESTRICT` on the item means an item still owned by a player
cannot be deleted out from under their inventory.

The `quantity` column exists only so a future consumable needs no schema redesign;
equipment never increments it.

### `player_equipment`

| Column | Type | Notes |
| --- | --- | --- |
| `id` | `UUID` | Primary key |
| `user_id` | `UUID` | FK → `users` (cascade) |
| `slot` | `VARCHAR(16)` | CHECK-constrained to the five slots |
| `inventory_item_id` | `UUID` | FK → `player_inventory` (cascade) |
| `equipped_at` | `TIMESTAMPTZ` | Replaced in place on a swap |

- **`UNIQUE (user_id, slot)`** — one item per slot.
- **`UNIQUE (inventory_item_id)`** — the same ownership row cannot occupy two slots.

The row references an *inventory* row rather than an item, so the join back to
the item definition is explicit and the loadout cannot point at something the
player does not own.

### `skills`

The server-owned skill definitions. Written by migration alone — no endpoint
creates, edits or retires a skill.

| Column | Type | Notes |
| --- | --- | --- |
| `id` | `UUID` | Primary key, fixed per seeded skill |
| `code` | `VARCHAR(64)` | **Unique**, stable external id |
| `name` | `VARCHAR(120)` | |
| `description` | `VARCHAR(500)` | |
| `branch` | `VARCHAR(20)` | `SPEED` \| `INTELLIGENCE` \| `DEFENSE` \| `NETWORK` |
| `max_level` | `INTEGER` | `> 0` and `<= 100` |
| `active` | `BOOLEAN` | |

### `skill_levels`

The balance table: what each level costs and grants.

| Column | Type | Notes |
| --- | --- | --- |
| `id` | `UUID` | Primary key |
| `skill_id` | `UUID` | FK → `skills` (cascade) |
| `level` | `INTEGER` | `> 0` |
| `skill_point_cost` | `INTEGER` | `> 0` — level 1 must be affordable |
| `effect_type` | `VARCHAR(32)` | The same five controlled types as `item_effects` |
| `effect_value` | `INTEGER` | 0–100, the **total this level** grants |

**`UNIQUE (skill_id, level)`** — one definition per level, so a lookup is
unambiguous and a level's effect cannot depend on insertion order.

### `skill_prerequisites`

| Column | Type | Notes |
| --- | --- | --- |
| `skill_id` | `UUID` | The **gated** skill |
| `required_skill_id` | `UUID` | What must be reached first |
| `required_level` | `INTEGER` | `> 0` |

Composite primary key `(skill_id, required_skill_id)`, so a duplicate edge is
rejected by the database. `CHECK (skill_id <> required_skill_id)` blocks
self-reference. Cycles across several rows cannot be expressed as a CHECK and are
rejected at startup by `SkillTreeService`.

### `player_skills`

| Column | Type | Notes |
| --- | --- | --- |
| `id` | `UUID` | Primary key |
| `user_id` | `UUID` | FK → `users` (cascade) |
| `skill_id` | `UUID` | FK → `skills` (cascade) |
| `current_level` | `INTEGER` | `> 0` — a row exists only once level 1 is reached |

**`UNIQUE (user_id, skill_id)`**. No row means level 0, so the table holds only
what was actually learned and a skill added later needs no backfill.

### `bosses`

| Column | Type | Notes |
| --- | --- | --- |
| `id` | `UUID` | Primary key |
| `code` | `VARCHAR(64)` | **UNIQUE** — `THE_FIREWALL` |
| `name` | `VARCHAR(120)` | |
| `description` | `VARCHAR(500)` | |
| `difficulty` | `VARCHAR(16)` | `EASY`–`ELITE` |
| `required_level` | `INTEGER` | `> 0` — the level gate |
| `energy_cost` | `INTEGER` | Charged once, at start |
| `stage_count` | `INTEGER` | `> 0` |
| `xp_reward` | `BIGINT` | Victory only |
| `coin_reward` | `BIGINT` | Victory only |
| `cooldown_victory_minutes` | `INTEGER` | After a win |
| `cooldown_defeat_minutes` | `INTEGER` | After a loss |
| `active` | `BOOLEAN` | Retiring a boss hides it without deleting history |

### `boss_stages`

| Column | Type | Notes |
| --- | --- | --- |
| `id` | `UUID` | Primary key |
| `boss_id` | `UUID` | FK → `bosses` (cascade) |
| `stage_number` | `INTEGER` | `> 0` |
| `name`, `description` | `VARCHAR(120)`, `VARCHAR(500)` | |
| `puzzle_type` | `VARCHAR(16)` | One of the five engine families |
| `difficulty` | `VARCHAR(16)` | Handed to `PuzzleService` |
| `time_limit_seconds` | `INTEGER` | `> 0` and `<= 3600` |
| `damage_value` | `INTEGER` | `> 0` — integrity removed on a correct answer |

**`UNIQUE (boss_id, stage_number)`**. There is deliberately no upper bound tying
`stage_number` to three: `bosses.stage_count` already carries the length, so a
fourth phase needs no migration and no constraint change.

### `boss_encounters`

| Column | Type | Notes |
| --- | --- | --- |
| `id` | `UUID` | Primary key |
| `user_id` | `UUID` | FK → `users` (cascade) |
| `boss_id` | `UUID` | FK → `bosses` |
| `status` | `VARCHAR(16)` | `ACTIVE`/`VICTORY`/`DEFEATED`/`EXPIRED` |
| `current_stage` | `INTEGER` | `> 0` |
| `boss_integrity` | `INTEGER` | `0`–`100` |
| `reached_stage` | `INTEGER` | Highest stage answered |
| `xp_awarded`, `coin_awarded` | `BIGINT` | What was actually paid |
| `started_at` | `TIMESTAMPTZ` | |
| `completed_at`, `failed_at` | `TIMESTAMPTZ` | `NULL` until the fight ends |
| `expires_at` | `TIMESTAMPTZ` | `CHECK (expires_at > started_at)` |
| `cooldown_until` | `TIMESTAMPTZ` | `NULL` until the fight ends |
| `active_marker` | `INTEGER` | `1` while `ACTIVE`, `NULL` once ended |

**`UNIQUE (user_id, active_marker)`** — one live fight per player, enforced by the
database. `NULL`s never collide in a unique index, so a player can hold any number
of finished encounters but only one live one. A partial unique index
(`WHERE status = 'ACTIVE'`) would say this more directly, but it is not portable to
the H2 build the suite runs against; the application enforces the same rule by
locking the profile row first.

Two `CHECK`s carry the economic guarantees:

```sql
-- Zero rewards unless the encounter was actually won.
CONSTRAINT ck_boss_encounters_rewards CHECK (
    (status = 'VICTORY' AND xp_awarded > 0 AND coin_awarded > 0)
 OR (status <> 'VICTORY' AND xp_awarded = 0 AND coin_awarded = 0)
)
```

So a lost, expired or abandoned fight cannot hold a payout, and even a bug that
re-entered the victory branch would find the row already marked and the rewards
already spent.

---

## API overview

All endpoints are under `/api/v1`. Success bodies use
`{ "success": true, "data": ..., "message": ... }`; errors use
`{ "success": false, "message": "...", "errors": { "field": "..." } }`.

| Method | Endpoint | Auth | Success | Description |
| --- | --- | --- | --- | --- |
| `POST` | `/auth/register` | none | `201` | Create a player account |
| `POST` | `/auth/login` | none | `200` | Exchange credentials for tokens |
| `POST` | `/auth/refresh` | none | `200` | Rotate tokens, new access token |
| `POST` | `/auth/logout` | none | `200` | Revoke a refresh token |
| `GET` | `/users/me` | bearer | `200` | The authenticated account |
| `GET` | `/player/profile` | bearer | `200` | Profile **and** live energy state |
| `GET` | `/player/missions` | bearer | `200` | Mission catalogue (optional `?category=`) |
| `GET` | `/player/missions/{id}` | bearer | `200` | One mission with the caller's status |
| `GET` | `/player/missions/{id}/progress` | bearer | `200` | The caller's progress on that mission |
| `POST` | `/player/missions/{id}/start` | bearer | `200` | Start a mission, spend energy, **return the puzzle** |
| `GET` | `/player/missions/{id}/puzzle` | bearer | `200` | Re-read the active puzzle after a reload |
| `POST` | `/player/missions/{id}/puzzle/submit` | bearer | `200` | Submit an answer for that mission's puzzle |
| `POST` | `/player/missions/{id}/complete` | bearer | `200` | **Cannot pay.** Kept for compatibility |
| `GET` | `/player/shop` | bearer | `200` | Active item catalogue + balance + owned flags |
| `GET` | `/player/shop/items/{itemId}` | bearer | `200` | One item's server-defined detail |
| `POST` | `/player/shop/items/{itemId}/purchase` | bearer | `201` | Buy at the catalogue price. **No request body** |
| `GET` | `/player/inventory` | bearer | `200` | Owned items with rarity, effects, equipped state |
| `GET` | `/player/equipment` | bearer | `200` | All five slots plus the aggregated bonuses |
| `POST` | `/player/equipment/{slot}` | bearer | `200` | Equip `{ inventoryItemId }`, replacing the slot |
| `DELETE` | `/player/equipment/{slot}` | bearer | `200` | Empty a slot; the item stays owned |
| `GET` | `/player/skills` | bearer | `200` | The skill tree: balance, every skill, levels, prerequisites, bonuses |
| `POST` | `/player/skills/{skillId}/unlock` | bearer | `200` | Take the next level. **No request body** |
| `GET` | `/player/bosses` | bearer | `200` | Boss catalogue with the caller's availability per boss |
| `GET` | `/player/bosses/history` | bearer | `200` | The caller's past encounters, newest first |
| `GET` | `/player/bosses/{bossId}` | bearer | `200` | One boss's detail and its cooldown minutes |
| `POST` | `/player/bosses/{bossId}/start` | bearer | `200` | Charge energy, open an encounter, **return phase 1**. **No request body** |
| `GET` | `/player/boss/encounter` | bearer | `200` | The caller's live encounter, or `404` |
| `POST` | `/player/boss/encounter/stage/submit` | bearer | `200` | Submit a phase answer, **return the whole new encounter state** |

Energy is exposed on `/player/profile` rather than through a separate endpoint,
so the client needs one request to draw the meter and decide whether a mission
is startable.

**No mission endpoint accepts a user id or a reward amount.** The puzzle submit
body has exactly `puzzleId` and `answer`.

`403` from a mission endpoint means the player is below `requiredLevel`.
`409` from `start` means the mission is already completed.

### `POST /api/v1/auth/register`

```json
{ "username": "shadow", "email": "shadow@example.com", "password": "StrongPassword123!" }
```

Validation: username 3–32 chars of `[a-zA-Z0-9_]`; valid email; password 8–72
chars containing a lowercase letter, an uppercase letter, a digit and a symbol.
Duplicate username or email → `409`.

> There is **no** `role` field in the request. `PLAYER` is assigned server-side.

### `POST /api/v1/auth/login`

```json
{ "email": "shadow@example.com", "password": "StrongPassword123!" }
```

Returns `accessToken`, `refreshToken`, `tokenType`, `expiresIn`,
`refreshExpiresIn` and the `user` summary. Emails are normalised to lower case.

### `GET /api/v1/player/missions`

Filters: `?category=RECON|EXPLOIT|CRYPTOGRAPHY|NETWORK|INTELLIGENCE`. An unknown
value is rejected with `400`. Inactive missions are hidden entirely. Each entry
now carries `puzzleType` so the board can label the challenge before starting.

`lockReason` is a player-safe explanation such as `"Requires level 7"` — it never
exposes internals.

### `GET /api/v1/player/profile`

```json
{
  "success": true,
  "data": {
    "id": "…",
    "username": "shadow",
    "displayName": "shadow",
    "level": 2,
    "experience": 140,
    "xpIntoLevel": 40,
    "xpForNextLevel": 150,
    "coins": 125,
    "energy": 82,
    "energyMaximum": 100,
    "energyRegenerationEnabled": true,
    "energyRegenerationAmount": 1,
    "energyRegenerationIntervalSeconds": 300,
    "nextEnergyAt": "2026-10-06T04:32:16.977Z"
  }
}
```

`energy` is always the **regenerated** value: reading the profile applies pending
regeneration before responding. `nextEnergyAt` lets the client show a hint
without reimplementing the rule. `experience` is cumulative.

### `POST /api/v1/player/missions/{id}/start`

Request body: **none**. The response is deliberately **flattened** — every
Phase 2 mission field is repeated at the top level and `puzzle` is added, so a
deployed Phase 2 client sees a strict superset rather than a reshaped body.

```json
{
  "success": true,
  "data": {
    "id": "…",
    "code": "RECON_PERIMETER",
    "title": "Scan the Perimeter",
    "description": "…",
    "category": "RECON",
    "difficulty": "EASY",
    "puzzleType": "SEQUENCE",
    "requiredLevel": 1,
    "xpReward": 50,
    "coinReward": 25,
    "energyCost": 10,
    "estimatedDurationSeconds": 180,
    "status": "IN_PROGRESS",
    "locked": false,
    "startable": true,
    "puzzle": {
      "puzzleId": "…",
      "type": "SEQUENCE",
      "difficulty": "EASY",
      "title": "Find the next number",
      "question": "Each term is multiplied by the same factor. What number comes next?",
      "sequence": ["2", "4", "8", "16", "?"],
      "options": ["32", "33", "31", "34"],
      "startedAt": "2026-10-06T04:18:28.915Z",
      "expiresAt": "2026-10-06T04:20:28.915Z",
      "timeLimitSeconds": 120,
      "multipleChoice": true
    },
    "attemptCount": 1,
    "player": {
      "energy": 90,
      "maximum": 100,
      "regenerationEnabled": true,
      "regenerationAmount": 1,
      "regenerationIntervalSeconds": 300,
      "nextRegenerationAt": "2026-10-06T04:23:26.640Z",
      "full": false
    }
  },
  "message": "Mission started"
}
```

`sequence` carries display tokens for **every** type — the ciphertext, the terms,
the grid rows, the nodes and edges, the code — so the client renders a type
without special-casing the payload shape. `options` is empty for types that are
typed rather than chosen. `timeLimitSeconds` is for drawing a countdown only;
whether the window has actually closed is decided by the server.

**There is no `answer`, `correctAnswer` or `seed` field anywhere in this
response.**

### `GET /api/v1/player/missions/{id}/puzzle`

Re-reads the active puzzle so a page reload does not lose it. Same
client-safe shape, no answer. Serves only an attempt that can still be answered
— the latest `FAILED`, `EXPIRED` or superseded attempt is never returned, and
with none live the endpoint is a `404`. `timeLimitSeconds` is derived from that
attempt's stored start and expiry, so it always matches the enforced deadline.

### `POST /api/v1/player/missions/{id}/puzzle/submit`

```json
{ "puzzleId": "…", "answer": "32" }
```

Solved:

```json
{
  "success": true,
  "data": {
    "mission": { "id": "…", "code": "RECON_PERIMETER", "title": "Scan the Perimeter" },
    "puzzleType": "SEQUENCE",
    "outcome": "SOLVED",
    "message": "Security bypassed.",
    "rewards": { "experience": 50, "coins": 25 },
    "progression": {
      "levelBefore": 1,
      "levelAfter": 2,
      "experience": 140,
      "xpIntoLevel": 40,
      "xpForNextLevel": 150,
      "leveledUp": true,
      "levelsGained": 1
    },
    "player": { "energy": 80, "maximum": 100, "…": "…" },
    "missionCompleted": true,
    "alreadySolved": false,
    "canRetry": false
  }
}
```

Rejected:

```json
{
  "outcome": "INCORRECT",
  "message": "Incorrect answer. No rewards earned.",
  "rewards": { "experience": 0, "coins": 0 },
  "missionCompleted": false,
  "alreadySolved": false,
  "canRetry": true
}
```

| `outcome` | Meaning | Rewards | `canRetry` |
| --- | --- | --- | --- |
| `SOLVED` | Correct answer, mission completed | granted | `false` |
| `INCORRECT` | Wrong answer, puzzle spent, mission still open | zero | `true` |
| `EXPIRED` | Window closed on the server clock, mission still open | zero | `true` |

`canRetry` is true in exactly the two cases where starting the mission again
issues a new puzzle. A failed submission tells the player it was wrong, **not
what the right answer was**, so the challenge keeps its value on a retry.
Headlines match the result screen: `MISSION COMPLETE` / `ACCESS DENIED` /
`CONNECTION TIMEOUT`.

### Status codes

| Code | Used for |
| --- | --- |
| `200` | Successful read or token operation, including a rejected answer |
| `201` | Account created, **item purchased** |
| `400` | Validation failure, malformed JSON, energy too low, not started, inactive mission/item, **not enough coins**, **not enough skill points, prerequisite unmet or skill maxed**, item does not fit the slot, unknown slot |
| `401` | Missing/invalid/expired token, bad credentials |
| `403` | Authenticated but below the mission's required level |
| `404` | Unknown endpoint or resource, **including a puzzle that is not this player's or not this mission's, or an inventory row belonging to someone else** |
| `405` | **Known path, unsupported verb** — e.g. `PUT /player/skills`, which does not and must not exist |
| `409` | Duplicate username or email, mission already completed, puzzle already submitted, **item already owned** |
| `429` | Too many authentication attempts |
| `500` | Unexpected error (details logged, never returned) |

### `GET /api/v1/player/shop`

```json
{
  "success": true,
  "data": {
    "items": [
      {
        "id": "21111111-0000-4000-8000-000000000008",
        "code": "NEURAL_PROCESSOR",
        "name": "Neural Processor",
        "description": "Predicts a lock before it resolves.",
        "category": "PROCESSOR",
        "rarity": "RARE",
        "slot": "PROCESSOR",
        "price": 750,
        "owned": false,
        "effects": [{ "type": "EXPERIENCE_BONUS", "value": 10 }]
      }
    ],
    "coins": 1250
  }
}
```

Inactive items are excluded by the query, not by a display filter, so a retired
item cannot leak through a sorting or paging bug. `coins` is included so the shop
screen does not need a second round trip that could disagree with the prices on
screen.

### `POST /api/v1/player/shop/items/{itemId}/purchase`

Request body: **none**. The response echoes the server's own arithmetic:

```json
{
  "success": true,
  "data": {
    "inventoryId": "…",
    "itemId": "21111111-0000-4000-8000-000000000008",
    "code": "NEURAL_PROCESSOR",
    "name": "Neural Processor",
    "pricePaid": 750,
    "coins": 500
  },
  "message": "Purchased NEURAL_PROCESSOR"
}
```

`pricePaid` is read from `items.price`, never from the request. Rejections:

| Situation | Status |
| --- | --- |
| No such item | `404` |
| Item retired | `400` |
| Already owned — nothing charged | `409` |
| Not enough coins — nothing deducted | `400` |

### `GET /api/v1/player/inventory`

```json
{
  "success": true,
  "data": {
    "items": [
      {
        "inventoryId": "…",
        "itemId": "21111111-0000-4000-8000-000000000008",
        "code": "NEURAL_PROCESSOR",
        "name": "Neural Processor",
        "description": "…",
        "category": "PROCESSOR",
        "rarity": "RARE",
        "slot": "PROCESSOR",
        "quantity": 1,
        "equipped": false,
        "equippedIn": null,
        "effects": [{ "type": "EXPERIENCE_BONUS", "value": 10 }]
      }
    ]
  }
}
```

`equipped` is derived from the loadout rather than stored on the inventory row, so
the two can never disagree. `inventoryId` is the only value a client sends back,
and the server verifies it belongs to the caller.

### `GET /api/v1/player/equipment`

Every slot is returned, including empty ones, in a fixed order:

```json
{
  "success": true,
  "data": {
    "equipment": [
      { "slot": "MAIN_DEVICE", "item": { "code": "BASIC_LAPTOP", "…": "…" } },
      { "slot": "PROCESSOR", "item": null },
      { "slot": "SECURITY", "item": null },
      { "slot": "SOFTWARE", "item": null },
      { "slot": "NETWORK", "item": null }
    ],
    "bonuses": [
      { "type": "EXPERIENCE_BONUS", "percent": 10 },
      { "type": "MISSION_SPEED", "percent": 5 }
    ]
  }
}
```

`bonuses` are the **capped aggregates the server actually applies** to rewards and
energy. A client that re-summed the item effects could disagree with the engine —
and would be wrong whenever an item was capped.

### `POST /api/v1/player/equipment/{slot}`

```json
{ "inventoryItemId": "…" }
```

That is the entire body. It cannot express a rarity, a bonus, a price or an
ownership claim. An unknown slot name is rejected as a bad path variable before
any service runs.

### `POST /api/v1/player/bosses/{bossId}/start`

Request body: **none**. Energy, the stage and the first puzzle are all decided by
the server.

### `POST /api/v1/player/boss/encounter/stage/submit`

```json
{ "puzzleId": "…", "answer": "…" }
```

Two fields, and the response is the authoritative new state:

```json
{
  "success": true,
  "data": {
    "encounterId": "…",
    "bossCode": "THE_FIREWALL",
    "bossName": "The Firewall",
    "status": "ACTIVE",
    "currentStage": 2,
    "stageCount": 3,
    "bossIntegrity": 80,
    "bossIntegrityPercent": 80,
    "reachedStage": 1,
    "stageName": "Break the Cipher",
    "outcomeMessage": "STAGE 1 CLEARED. Integrity 80. NEXT PHASE.",
    "xpAwarded": 0,
    "coinAwarded": 0,
    "puzzle": { "puzzleId": "…", "type": "CIPHER", "sequence": ["…"] }
  }
}
```

A wrong answer returns `200` with `status: "DEFEATED"`, `xpAwarded: 0` and the
defeat cooldown — a loss is a successful request that reports a lost fight, not an
error. Only `404` (no encounter, or it is not yours) and `400` (malformed body,
unanswered puzzle, unknown puzzle) are errors.

---

## Security model

| Concern | Implementation |
| --- | --- |
| Answer secrecy | The answer is never stored and never serialised. Only a seed is persisted; the challenge is re-derived to validate. |
| Client trust | The submit DTO has two fields. No score, XP, coins, success flag or client timer is accepted anywhere. |
| Timing | Expiry is judged with the server `Clock`. A client-supplied elapsed time does not exist in the API. |
| Puzzle ownership | A puzzle is found by `(puzzleId, userId, missionId)`. Wrong player, wrong mission and fake id all return the identical `404 "Puzzle not found for this mission"` — the response does not confirm that the id exists. |
| Duplicate reward | `UNIQUE (puzzle_id)` plus a single `status` transition out of `ACTIVE`; a solved puzzle replayed returns `alreadySolved: true` with zero rewards. |
| Bypass | `/complete` cannot award without `COMPLETED` status, which only a solved puzzle can produce. |
| Energy integrity | Energy is only ever changed by `PlayerProfile`; the timestamp anchor is server-set; regeneration is clamped at both ends. |
| Concurrency | Pessimistic write locks, always taken in the order profile → progress → puzzle attempt, so concurrent starts cannot double-spend. |
| Password storage | BCrypt, cost 12. Plaintext is never stored or logged. |
| Access tokens | HS256 JWT, 15-minute default. Claims are only `sub`, `role`, `iat`, `exp`, `iss`, `typ`, `jti` — no email or username. |
| Refresh tokens | 256-bit random opaque strings. Only the SHA-256 hash is persisted, so a database leak cannot be replayed. |
| Token rotation | Every refresh revokes the presented token and issues a new one. Reuse is detected and revokes every session for that user. |
| Logout | Revokes the refresh token server-side; not merely a client-side state wipe. |
| Client-side role selection | Impossible — no `role` field exists in the registration request. |
| Ownership | `/player/profile` takes no user id; the caller is resolved from the security context. |
| Item price | Read from `items.price`. The purchase endpoint declares no request body, so no price, coin total or quantity can be supplied. |
| Item rarity and effects | Read from `items` and `item_effects`. No endpoint writes either table, so there is no path by which a client can influence a bonus. |
| Inventory ownership | Every query is keyed on the authenticated `userId`. Another player's `inventoryId` is not found, and the identical `404` is returned for a guessed id that exists nowhere. |
| Equipped state | Written only by `EquipmentService`, which locks the profile row and verifies ownership and slot compatibility before writing. |
| Duplicate purchase | `UNIQUE (user_id, item_id)` plus a check under the profile lock, so two simultaneous attempts cannot both succeed. Rejection charges nothing. |
| Purchase atomicity | Coin deduction and inventory insert commit together or not at all, so a player is never charged for an item they did not receive. |
| Bonus aggregation | Exactly one implementation, capped per effect type. No mechanic may add a percentage to a reward on its own. |
| Deterministic payouts | Integer arithmetic with halves rounding up; no floating point in any reward or cost calculation. |
| Starter item | Granted by a hard-coded code inside the registration transaction. A registration request cannot name or choose it. |
| Skill point balance | Granted only by `ProgressionService` on a level-up, one per level **crossed**, and spent only by `SkillTreeService`. The entity has no public setter and no endpoint writes the column. |
| Skill cost and effect | Read from `skill_levels`. The unlock endpoint declares no request body, so no cost, level or effect can be supplied. |
| Prerequisites | Evaluated only in `SkillTreeService`, under the profile lock, immediately before the write. |
| Prerequisite cycles | Rejected at startup: a cyclic graph would make skills permanently unreachable, so the boot fails rather than a player discovering it. |
| Concurrent unlocks | The profile row is locked first, so two requests cannot spend the same points or take the same level twice. |
| No skill-point setter | `PUT`/`PATCH` on `/player/skills` return `405`. There is no route that can mint points. |
| Bonus aggregation | Exactly one implementation (`PlayerBonusService`), summing equipment and skills and capping the combined total once. No mechanic may add a percentage on its own. |
| User enumeration | Unknown accounts and wrong passwords return an identical `401` message, and the unknown-account path still performs a hash comparison so timings match. |
| Disabled accounts | Rejected at login, and any already-issued access token stops working immediately. |
| Error leakage | Stack traces, SQL and JWT internals are logged server-side only. |
| CORS | Explicit origin list. Never `*`. |
| CSRF | Disabled by design: the API is stateless bearer-token only, with no ambient credential to ride on. |
| Rate limiting | Fixed-window counter per client IP on `/auth/login` and `/auth/register`; only failures count, so a correct login never locks a user out. Failed registrations count too (a duplicate username/email is the `409` case that matters), so username/email enumeration is throttled; a successful registration deliberately does not clear the window. The client key is the peer address, unless the peer is a proxy named in `AUTH_RATE_LIMIT_TRUSTED_PROXIES` — this deployment has no proxy, so a header from any peer is ignored. A configured proxy's `X-Forwarded-For` is read as a chain, and the client is the right-most entry that is not itself a configured proxy, so a client cannot choose its own key by sending the header. An unconfigured proxy puts every client behind it in one shared bucket, which the server logs so the misconfiguration is visible. |
| SQL injection | Not possible — all access goes through parameterised JPA queries. |

---

## Frontend

```text
MISSION BOARD  ──start──▶  PUZZLE SCREEN  ──submit──▶  RESULT
                                                        │
                        ┌───────────────────────────────┤
                   SOLVED (rewards,        INCORRECT / EXPIRED
                   level-up, CONTINUE)     (TRY AGAIN / back to missions)
```

| Component | Role |
| --- | --- |
| `components/MissionBoard.tsx` | Owns the board → puzzle → result state machine |
| `components/puzzle.tsx` | `PuzzlePanel`, `PuzzleResultOverlay`, `EnergyMeter` |
| `components/puzzleConstants.ts` | Type labels, outcome headlines, countdown formatting |
| `components/missions.tsx` | Mission card, now labelled with its puzzle type |
| `components/equipment.tsx` | `ShopItemCard`, `InventoryItemCard`, `LoadoutPanel`, `RarityBadge`, `EffectList`, `BonusChip` |
| `components/equipmentConstants.ts` | Slot labels, effect labels, rarity colours. **No prices or bonuses** |
| `components/skills.tsx` | `SkillCard`, `SkillBranchColumn` |
| `components/skillConstants.ts` | Branch headings, effect colours, level wording. **No costs or percentages** |
| `components/bosses.tsx` | `BossCard`, `BossIntegrityBar`, `BossOutcomePanel`. **No damage or integrity arithmetic** |
| `components/bossConstants.ts` | Difficulty labels, availability wording. **No costs or damage values** |

Routes are `/dashboard`, `/missions`, `/shop`, `/skills`, `/bosses`,
`/bosses/encounter`, `/inventory` and `/profile`, all inside the authenticated
layout. Missions remain the primary action on the dashboard; the shop, inventory,
skill tree and boss board are reachable from the navigation, and the dashboard's
"next boss" panel points at whichever boss the server says is open.

The frontend holds **no price table, no rarity list, no point cost and no bonus
arithmetic**. Rarity colours, branch headings and slot labels are the only things
it decides. Prices come from the catalogue response, point costs come from the
tree response, affordability is the server's `canUnlock` verdict rather than a
local comparison, and the bonuses shown are the server's capped effective totals
rather than a local sum. Nothing is patched locally: the shop, the inventory and
the tree all re-read after an action, so a rejected request cannot leave the
screen claiming otherwise.

The result screen shows rewards and level-ups on success, and never reveals the
correct answer on failure. The energy meter renders `⚡ 82 / 100` with
`+1 every 5 min` underneath, and the insufficient-energy panel states what is
required, what is available, and that regeneration is running. The frontend
countdown is presentation only — it never decides an outcome, and the client
re-reads authoritative state from the backend rather than trusting its own tick.

---

## Project layout

```text
cyber-heist/
├── backend/
│   ├── src/main/java/com/cyberheist/
│   │   ├── config/        Security, CORS, rate limit, progression, energy properties
│   │   ├── security/      JWT provider, filters, CurrentUser
│   │   ├── auth/          Auth controller, services, tokens, DTOs
│   │   ├── user/          User entity, repository, /users/me
│   │   ├── player/        Profile entity, repository, /player/profile
│   │   ├── mission/       Mission + progress, controller, service, DTOs
│   │   ├── puzzle/        PuzzleType, PuzzleProvider, PuzzleService, PuzzleAttempt
│   │   │   ├── provider/  The five providers + shared PuzzleGeneratorSupport
│   │   │   └── dto/       PuzzleChallengeView — the answer is dropped here
│   │   ├── energy/        EnergyService, EnergySnapshot — lazy regeneration
│   │   ├── shop/          Item catalogue, inventory, equipment, ShopController
│   │   ├── skill/         Skill catalogue, SkillTreeService, SkillBonusService, controller
│   │   ├── bonus/         PlayerBonusService — equipment + skills, capped once
│   │   ├── reward/        RewardService — the single payout path
│   │   ├── progression/   LevelCurve, ProgressionService, ProgressionResult
│   │   ├── common/        ApiResponse, ApiErrorResponse, auditing base
│   │   └── exception/     Domain exceptions + GlobalExceptionHandler
│   ├── src/main/resources/
│   │   ├── application.yml
│   │   └── db/migration/  V1 core · V2 mission system · V3 seed · V4 puzzles + regen
│   │                      · V5 inventory + equipment + shop · V6 skill tree
│   │                      · V7 boss encounters · V8 achievements + daily challenges
│   ├── src/test/          587 tests across 54 classes
│   ├── verify-live-achievements.ps1  Phase 7 live HTTP verification
│   ├── verify-live-bosses.ps1   Phase 6 live HTTP verification
│   ├── verify-live-skills.ps1  Phase 5 live HTTP verification
│   ├── verify-live.ps1         Phase 4 live HTTP verification
│   ├── Dockerfile
│   └── pom.xml
├── frontend/
│   ├── src/
│   │   ├── components/    UI primitives, MissionBoard, puzzle.tsx, equipment.tsx, skills.tsx, bosses.tsx
│   │   ├── pages/         Login, Register, Dashboard, Missions, Shop, Skills, Inventory,
│   │   │                  BossBoard, BossEncounter, Profile, 404
│   │   ├── layouts/       Auth and dashboard shells (incl. main navigation)
│   │   ├── services/      apiClient, auth/user/player/mission/shop/skill/equipment/boss services
│   │   ├── context/       AuthContext (incl. transparent token refresh)
│   │   ├── routes/        Route table and auth guards
│   │   ├── types/         Shared TypeScript types
│   │   ├── utils/         Client-side validation
│   │   └── test/          Vitest suites — 171 tests
│   └── package.json
├── docker-compose.yml
├── .env.example
└── README.md
```

### Adding a new puzzle type

1. Add the constant to `PuzzleType` and a CHECK constraint to a new migration.
2. Create `puzzle/provider/YourPuzzleProvider.java` as a `@Component`
   implementing `PuzzleProvider`. `create()` **must** be a pure function of
   `(difficulty, seed)` — the whole no-stored-answer design depends on it.
3. Extend `PuzzleGeneratorSupport` if the type needs distractors or options, so
   generation is validated the same way as the others.
4. Map a mission category to the new type, or seed missions with it directly.

`PuzzleService` picks the bean up automatically and refuses to start if the type
is unclaimed. `MissionService`, the controller, the DTOs and the database need
no change. Add a contract test to `PuzzleProviderContractTest` and a provider
test; the shared contract suite will check determinism and option validity for
the new type for free.

`PlayerBonusService` sums equipment and skills and caps the combined result once,
so Phase 4's ceiling survives the addition of a second source. Nothing else needs
changing.

### Adding a new item, category, slot or effect

1. Add the constant to `ItemCategory`, `ItemRarity`, `EquipmentSlot` or
   `ItemEffectType`, and extend the matching CHECK constraint in a **new**
   migration. Never edit V1–V6.
2. Seed the item row, and its `item_effects` rows after it, so the foreign key can
   be satisfied.
3. Nothing else changes. The shop, inventory and loadout read the tables
   generically, and `LoadoutService` iterates `EquipmentSlot.values()`.

If the new effect type should modify a mechanic, apply it in
`PlayerBonusService` **and only there** — add a ceiling, then have the owning
service read `bonusFor(userId, TYPE)`. Do not add a percentage in a second place,
and do not read equipment or skills from inside a puzzle provider.

### Adding a new skill or branch

1. Add the branch constant to `SkillBranch` if needed, and extend its CHECK
   constraint in a new migration.
2. Seed the `skills` row, then its `skill_levels` rows with a cost and effect for
   every level up to `max_level`, then any `skill_prerequisites` edges.
3. Nothing else changes. The tree is read generically and `SkillTreeService`
   iterates `SkillBranch.values()`.

A cyclic prerequisite graph will now fail the boot rather than ship, which is
the intended outcome — check the edges before migrating them.

### Adding a Phase 4-style reward source

Grant XP or coins through `RewardService.grant`, having first applied equipment
with `RewardService.applyBonuses(base, bonusesFor(userId))`. That keeps the
"base, then equipment, then final" rule in one implementation and means a new
source gets equipment bonuses without any change of its own.

---

## Known limitations

- **PostgreSQL has been verified, but only against disposable local
  databases.** The migrations and the full suite ran through Flyway against a
  real PostgreSQL 17 server (the then-current 509-test suite passed, twice in a
  row on one reused `heist_test` database) and the browser journey runs against
  `heist_e2e`. A rehearsal on a copy of real production data is still worth
  doing before deploying.
- `MISSION_SPEED` and `PUZZLE_BONUS` are now applied, but neither 30% cap is
  reachable with the shipped catalogue (mission speed peaks at 25%, puzzle bonus
  at 20%), so anything balanced explicitly for the ceilings is untested ground.
  The constants are clamped and unit-tested regardless. Mission speed is also a
  trade-off rather than a buff — it shortens the player's own puzzle window —
  and no loadout balance has been playtested.
- The skill tree is linear per branch — three skills in a chain. There are no
  alternative paths, no respec, and no way to refund a point. A player who
  invests early in the wrong branch is committed.
- Skill points have no other source than levelling. There is no way to earn them
  from missions, achievements or purchases, so a player who maxes what they can
  reach has nothing left to spend them on.
- With 99 points available against 108 points of content, the tree is
  intentionally not completable. That is a balance decision, not an oversight,
  but it has not been playtested.
- A player can own only one copy of each item, so equipment cannot be stacked
  and there is nothing to upgrade. The `quantity` column and the
  `UNIQUE (user_id, item_id)` constraint would both need revisiting if stacking
  or consumables are ever introduced.
- There is no selling, refunding or trading, so coins are a one-way sink. A
  player who buys the wrong item keeps it.
- The catalogue is seeded by migration and has no admin surface. Retiring an item
  means a migration or a direct database edit; `items.active` exists and is
  honoured everywhere, but nothing writes it at runtime.
- **The encounter lifecycle is not covered by the live HTTP script.** It plays
  solvable missions through the real reward path, then asserts the level gate
  against whichever boss is next above the level reached — with Phase 7 milestone
  payouts adding XP along the way that can be above level 6, which is why the
  script no longer assumes it stops at level 5. CIPHER missions are excluded
  because their plaintexts are random letters rather than words and cannot be
  solved from the prompt, so the script does not attempt to cross every gate. The
  energy charge, a real defeat, the defeat cooldown, the history row and the
  victory award path are covered by the integration suites against the real
  service instead. Nothing was written directly to the database to get past the
  gate.
- Boss fights are all-or-nothing and every boss has three phases, so the first
  encounter a player reaches is three puzzles from cold. There is no way to abandon
  and restart, and a defeat costs 30–50 energy plus a cooldown, which is a
  punishing first impression that has not been playtested.
- Expired encounters are closed lazily on the next read or submission rather than
  by a scheduler, so a `COOLDOWN` shown on the board is computed from
  `cooldown_until`, but an abandoned encounter's final row is not written until the
  player returns.
- Items cannot be traded or bound to an account permanently, and there is no
  cooldown on re-equipping, which makes loadout swapping free.
- The economy has been sanity-checked against mission rewards but not playtested
  at scale; prices are plausible, not tuned by telemetry.
- Every puzzle type is currently multiple-choice or short-answer with one fixed
  rule family. There is no adaptive difficulty, no hint system, and no scoring
  beyond the binary correct/incorrect that the mission reward depends on.
- Restarting an in-progress mission charges energy again and supersedes the
  previous puzzle. That makes double-clicking a deliberate cost, but an
  interrupted player pays twice to resume.
- A player who runs out of energy mid-mission cannot retry until regeneration
  catches up; there is no consumable or level-up refill yet.
- Rate limiting state is in memory, so it is per-instance. Moving to a shared
  store (Redis) is required before running multiple backend instances.
- Access and refresh tokens are held in `localStorage` for convenience. That is
  acceptable for this game, but a production deployment handling real money or
  PII should prefer an `httpOnly` cookie with CSRF protection.
- Refresh tokens are not yet garbage-collected; `RefreshTokenRepository` exposes
  `deleteByExpiresAtBefore` for a scheduled cleanup job in a later phase.
- There is no "forgot password" or email verification flow.
- `@EnableMethodSecurity` is configured and `ROLE_ADMIN` exists, but no
  admin-only endpoints are exposed yet — mission CRUD is not exposed at all.

---

## License

Private project. All rights reserved.
