/** Matches the backend `Role` enum. */
export type Role = 'PLAYER' | 'ADMIN'

/** Safe account representation; the backend never returns a password hash. */
export interface AuthUser {
  id: string
  username: string
  email: string
  role: Role
}

/**
 * Login/refresh response body. The refresh token is deliberately absent: it
 * travels only as an HttpOnly cookie the browser manages itself.
 */
export interface AuthTokens {
  accessToken: string
  tokenType: string
  expiresIn: number
  refreshExpiresIn?: number
  user: AuthUser
}

/** The authenticated account as kept in app state (access token only). */
export interface AuthState {
  accessToken: string
  user: AuthUser
}

/** Envelope used by every successful backend response. */
export interface ApiResponse<T> {
  success: boolean
  data: T
  message: string
  timestamp: string
}

/** Envelope used by every backend error response. */
export interface ApiErrorResponse {
  success: boolean
  message: string
  errors?: Record<string, string>
  path?: string
  timestamp: string
}

/**
 * The calling player's own game state.
 *
 * <p>`xpIntoLevel` and `xpForNextLevel` come from the server so the UI never
 * reimplements the level curve. The energy fields do the same for
 * regeneration, so the header can show "82 / 100" and "+1 every 5 min" without
 * hardcoding either number.
 */
export interface PlayerProfile {
  id: string
  username: string
  displayName: string
  level: number
  /** Total cumulative XP; never reset on level up. */
  experience: number
  xpIntoLevel: number
  xpForNextLevel: number
  coins: number
  /** Refreshed by the server on every read; never computed locally. */
  energy: number
  energyMaximum: number
  energyRegenerationEnabled: boolean
  energyRegenerationAmount: number
  energyRegenerationIntervalSeconds: number
  /** Advisory only. The server re-checks affordability when a mission starts. */
  nextEnergyAt: string | null
  /**
   * Unspent skill points, granted one per level gained.
   *
   * <p>Server-authoritative: there is no endpoint that sets it, so the balance
   * on screen is the balance the unlock path will test.
   */
  skillPoints: number
  /** Equipped display title code/name (Phase 16); absent when none worn. */
  titleCode?: string
  titleName?: string
  avatarEmoji?: string
}

export interface RegisterPayload {
  username: string
  email: string
  password: string
}

export interface LoginPayload {
  email: string
  password: string
}

// ---------------------------------------------------------------------------
// Missions
// ---------------------------------------------------------------------------

export type MissionCategory =
  | 'RECON'
  | 'EXPLOIT'
  | 'CRYPTOGRAPHY'
  | 'NETWORK'
  | 'INTELLIGENCE'

export type MissionDifficulty = 'EASY' | 'MEDIUM' | 'HARD' | 'ELITE'

export type MissionStatus = 'NOT_STARTED' | 'IN_PROGRESS' | 'COMPLETED'

/** The puzzle families the backend engine can generate. */
export type PuzzleType =
  | 'CIPHER'
  | 'SEQUENCE'
  | 'PATTERN'
  | 'LOGIC'
  | 'TIMED'
  | 'ANAGRAM'
  | 'ARITHMETIC'
  | 'MEMORY'
  | 'BINARY'
  | 'COORDS'
  | 'GRID'
  | 'ROMAN'
  | 'CLOCK'
  | 'EQUATION'
  | 'FRACTION'
  | 'PRIME'
  | 'PERCENTAGE'
  | 'GCDLCM'
  | 'TEMPERATURE'
  | 'LENGTH'
  | 'WEIGHT'
  | 'POWERS'
  | 'SPEED'
  | 'COMBINATORICS'
  | 'AREA'
  | 'VOLUME'
  | 'DURATION'
  | 'ROUNDING'
  | 'ROOTS'
  | 'LOGARITHMS'
  | 'STATISTICS'
  | 'FACTORIAL'
  | 'ANGLES'
  | 'A1Z26'
  | 'ZONE'
  | 'FUNCTIONS'
  | 'DISTANCE'
  | 'PROBABILITY'
  | 'VIETA'
  | 'HEX'
  | 'FIBONACCI'
  | 'SLOPE'
  | 'MATRIX'
  | 'COMPLEX'
  | 'VECTORS'
  | 'SETS'
  | 'WORK'
  | 'RATIOS'
  | 'INTEREST'
  | 'GRAPH'
  | 'INEQUALITIES'

/**
 * A mission as the server presents it, already decorated with the caller's
 * level-gating. The client never computes rewards or eligibility.
 */
export interface Mission {
  id: string
  code: string
  title: string
  description: string
  category: MissionCategory
  difficulty: MissionDifficulty
  requiredLevel: number
  xpReward: number
  coinReward: number
  energyCost: number
  estimatedDurationSeconds: number
  status: MissionStatus
  locked: boolean
  lockReason: string | null
  startable: boolean
  blockedReason: string | null
  /** Which puzzle family this mission serves, so the board can label it. */
  puzzleType: PuzzleType
  /**
   * Highest prestige tier completed (Phase 31). On a start response this is
   * the tier of the run just started instead.
   */
  prestigeLevel?: number
  /** Highest prestige tier startable now (completed missions only). */
  prestigeTierUnlocked?: number
}

/**
 * A puzzle as the player is shown it.
 *
 * There is deliberately no `answer` or `correctAnswer` field, and the backend
 * does not send one: the answer is re-derived on the server from a seed that is
 * never transmitted, so it cannot be read out of devtools, the network tab or a
 * database dump.
 *
 * `sequence` carries the display tokens for every family - ciphertext, sequence
 * terms, grid rows, the node/edge list, the code - so each one renders without
 * special-casing the payload shape.
 */
export interface PuzzleChallenge {
  puzzleId: string
  type: PuzzleType
  difficulty: MissionDifficulty
  title: string
  question: string
  sequence: string[]
  /** Empty when the player types the answer instead of choosing. */
  options: string[]
  startedAt: string
  expiresAt: string
  /** For drawing the countdown. The server decides whether time is up. */
  timeLimitSeconds: number
}

/**
 * The response to starting a mission.
 *
 * Deliberately flat: it repeats every `Mission` field so a Phase 2 client
 * keeps working, and adds the puzzle. Nesting the mission under a key would
 * silently move every existing field.
 */
export type MissionStart = Mission & {
  puzzle: PuzzleChallenge
  attemptCount: number
  player: EnergySnapshot
}

/** Server-computed energy figures, returned with the profile and after actions. */
export interface EnergySnapshot {
  energy: number
  maximum: number
  regenerationEnabled: boolean
  regenerationAmount: number
  regenerationIntervalSeconds: number
  nextRegenerationAt: string | null
}

/** The result of completing a mission, with every value computed server-side. */
export interface MissionCompletion {
  mission: {
    id: string
    code: string
    title: string
  }
  rewards: {
    experience: number
    coins: number
  }
  progression: {
    levelBefore: number
    levelAfter: number
    experience: number
    xpIntoLevel: number
    xpForNextLevel: number
    leveledUp: boolean
    levelsGained: number
  }
  player: {
    level: number
    experience: number
    coins: number
    energy: number
  }
  alreadyCompleted: boolean
}

/**
 * What the server decided about a submitted answer.
 *
 * Only `SOLVED` carries a reward. A wrong answer does not reveal what the right
 * one was, so the challenge keeps its value on a retry.
 */
export type PuzzleOutcome = 'SOLVED' | 'INCORRECT' | 'EXPIRED'

export interface PuzzleSubmission {
  mission: {
    id: string
    code: string
    title: string
  }
  puzzleType: PuzzleType
  outcome: PuzzleOutcome
  message: string
  rewards: {
    experience: number
    coins: number
  }
  progression: {
    levelBefore: number
    levelAfter: number
    experience: number
    xpIntoLevel: number
    xpForNextLevel: number
    leveledUp: boolean
    levelsGained: number
  }
  player: EnergySnapshot
  missionCompleted: boolean
  /** True for a repeat submission: reported honestly, paid nothing. */
  alreadySolved: boolean
  /** True when starting the mission again produces a new puzzle. */
  canRetry: boolean
}
// ---------------------------------------------------------------------------
// Items, inventory and equipment (Phase 4)
//
// Every value below is decided by the server. The client renders what it is
// told and never derives a price, a rarity or a bonus: those live in the
// `items` and `item_effects` tables and reach the UI only through these DTOs.
// ---------------------------------------------------------------------------

/** Item categories, mirroring the backend `ItemCategory` enum. */
export type ItemCategory =
  | 'DEVICE'
  | 'PROCESSOR'
  | 'SECURITY'
  | 'SOFTWARE'
  | 'NETWORK'
  | 'CONSUMABLE'

/** Item rarities, mirroring the backend `ItemRarity` enum. */
export type ItemRarity = 'COMMON' | 'UNCOMMON' | 'RARE' | 'EPIC' | 'LEGENDARY'

/**
 * Equipment slots. Each slot holds at most one item, so a rarity or an effect
 * can be presented against a fixed row of five without the UI inventing one.
 */
export type EquipmentSlot =
  | 'MAIN_DEVICE'
  | 'PROCESSOR'
  | 'SECURITY'
  | 'SOFTWARE'
  | 'NETWORK'

/** The bonus kinds an item can grant, mirroring the backend `ItemEffectType`. */
export type ItemEffectType =
  | 'MISSION_SPEED'
  | 'EXPERIENCE_BONUS'
  | 'COIN_BONUS'
  | 'ENERGY_EFFICIENCY'
  | 'PUZZLE_BONUS'
  | 'ENERGY_RESTORE'
  | 'EXPERIENCE_FLAT'

/**
 * One bonus on an item, as a percentage.
 *
 * <p>The value is the item's own contribution. The aggregate a player actually
 * receives after caps is a separate figure the server computes in
 * `EquipmentLoadout.bonuses`, and that is the one the game applies - the UI adds
 * nothing up.
 */
export interface ItemEffect {
  type: ItemEffectType
  value: number
}

/** A shop item, priced and described entirely by the server. */
export interface ShopItem {
  id: string
  code: string
  name: string
  description: string
  category: ItemCategory
  rarity: ItemRarity
  /** The slot this item goes in; consumables have none (field omitted). */
  slot?: EquipmentSlot
  /** Authoritative cost in coins. Never computed on the client. */
  price: number
  /** Set code when the item belongs to a set (Phase 9); omitted otherwise. */
  setCode?: string
  /** True when the caller already owns it. Gear cannot be bought again; consumables stack. */
  owned: boolean
  effects: ItemEffect[]
}

/** The catalogue plus the caller's balance, returned by GET /player/shop. */
export interface ShopCatalogue {
  items: ShopItem[]
  coins: number
}

/**
 * The result of a purchase.
 *
 * <p>`pricePaid` and `coins` are echoed from the server's own arithmetic so the
 * UI can confirm the charge rather than guessing at it.
 */
export interface PurchaseResult {
  inventoryId: string
  itemId: string
  code: string
  name: string
  pricePaid: number
  coins: number
}

/** The server-reported outcome of using one consumable unit. */
export interface ConsumableUseResult {
  inventoryItemId: string
  itemCode: string
  effectType: ItemEffectType
  effectValue: number
  /** XP actually credited after bonuses; 0 for energy consumables. */
  experienceGranted: number
  quantityRemaining: number
  energy: number
  coins: number
  experience: number
  level: number
}

/** The boards the leaderboard endpoint serves, by path value. */
export type LeaderboardBoardName = 'level' | 'coins' | 'bosses' | 'achievements'

/** One ranked player. Ranks are unique ordinal positions on the board. */
export interface LeaderboardEntry {
  rank: number
  userId: string
  username: string
  level: number
  experience: number
  coins: number
  bossVictories: number
  achievementsUnlocked: number
  /** Equipped title display name (Phase 16), when worn. */
  title?: string
  avatarEmoji?: string
}

/** A board's top entries plus the caller's own standing on it. */
export interface Leaderboard {
  board: LeaderboardBoardName
  entries: LeaderboardEntry[]
  self: LeaderboardEntry | null
  totalPlayers: number
}

/** One ranked player in a tournament season. Points: 3 per win, 1 per draw. */
export interface TournamentEntry {
  rank: number
  userId: string
  username: string
  level: number
  points: number
  wins: number
  losses: number
  draws: number
  played: number
  /** Prize tier in line for (1..3), or 0 when none. Server-assigned. */
  prizeRank: number
  /** Base prize for that tier, before the winner's bonuses. */
  prizeExperience: number
  prizeCoins: number
  /** Equipped title display name (Phase 16), when worn. */
  title?: string
  avatarEmoji?: string
}

/** What a prize rank pays, before bonuses. */
export interface TournamentPrizeInfo {
  rank: number
  experience: number
  coins: number
}

/** A prize as settled: amounts actually credited under the final snapshot. */
export interface TournamentAward {
  prizeRank: number
  userId: string
  username: string
  points: number
  wins: number
  experienceAwarded: number
  coinsAwarded: number
}

/**
 * One tournament season. `self` is absent (not a fabricated rank) when the
 * caller has not played a decided duel this season; `awards` is empty
 * until the season settles.
 */
export interface TournamentSeason {
  seasonStart: string
  seasonEnd: string
  status: 'LIVE' | 'SETTLED' | 'PENDING_SETTLEMENT'
  entries: TournamentEntry[]
  self: TournamentEntry | null
  totalPlayers: number
  prizeCatalogue: TournamentPrizeInfo[]
  awards: TournamentAward[]
}

/**
 * The caller's own line in one past/live season (Phase 22), newest first.
 * Awarded amounts are absent until the season settles with a prize.
 */
export interface TournamentHistoryEntry {
  seasonStart: string
  seasonEnd: string
  status: 'LIVE' | 'SETTLED' | 'PENDING_SETTLEMENT'
  rank: number
  points: number
  wins: number
  losses: number
  draws: number
  played: number
  prizeRank: number
  prizeExperienceAwarded?: number
  prizeCoinsAwarded?: number
}

/** One directed friend request, as either side sees it. */
export interface FriendRequestView {
  id: string
  fromUsername: string
  toUsername: string
  status: 'PENDING' | 'ACCEPTED' | 'DECLINED'
  createdAt: string
}

/** A friend's headline standing, as shown in the friends list. */
export interface FriendSummary {
  userId: string
  username: string
  level: number
  experience: number
  coins: number
  bossVictories: number
  achievementsUnlocked: number
  online: boolean
  /** Equipped title display name (Phase 16), when one is worn. */
  title?: string
  avatarEmoji?: string
}

/** One title in the flair catalogue, with ownership as the server derives it. */
export interface TitleView {
  code: string
  name: string
  description: string
  owned: boolean
  equipped: boolean
}

/** The flair picker state: catalogue outcomes, avatar choices, what is worn. */
export interface FlairView {
  titles: TitleView[]
  avatarOptions: string[]
  currentTitleCode: string | null
  currentAvatarEmoji: string | null
}

/** One family's adaptive mastery line (Phase 123): volume-discounted weighted accuracy. */
export interface FamilyMastery {
  type: PuzzleType
  label: string
  attempts: number
  solves: number
  mastery: number
  trend: 'IMPROVING' | 'STEADY' | 'DECLINING' | 'INSUFFICIENT_DATA'
  recommendedDifficulty: MissionDifficulty
}

/** The caller's mastery overview: overall score plus every family, weakest first. */
export interface MasteryOverview {
  overallMastery: number
  attemptedFamilies: number
  families: FamilyMastery[]
}

/** The caller's matchmaking queue state after an enter/poll/cancel. */
export interface MatchmakingStatus {
  state: 'WAITING' | 'MATCHED' | 'IDLE' | 'TIMEOUT'
  duelId: string | null
  puzzleType: PuzzleType | null
  difficulty: MissionDifficulty | null
  waitingSince: string | null
}

/** A friend's profile (visible only to accepted friends). */
export interface FriendProfile extends FriendSummary {
  memberSince: string
}

/** One async puzzle duel, as one participant sees it. */
export interface DuelView {
  id: string
  challengerId: string
  challengerUsername: string
  opponentId: string
  opponentUsername: string
  puzzleType: PuzzleType
  difficulty: MissionDifficulty
  status: 'PENDING' | 'ACTIVE' | 'COMPLETED' | 'DECLINED' | 'EXPIRED'
  winnerUsername: string | null
  createdAt: string
  activatedAt: string | null
  completedAt: string | null
  myAttemptStatus: string | null
  myElapsedSeconds: number | null
  opponentAttemptStatus: string
  opponentElapsedSeconds: number | null
}

/** One decided meeting in a head-to-head record. Winner absent on a draw. */
export interface HeadToHeadMeeting {
  duelId: string
  completedAt: string
  winnerUsername?: string
  puzzleType: PuzzleType
  difficulty: MissionDifficulty
  status: 'COMPLETED' | 'EXPIRED'
}

/** The caller's record within one tournament season week (Phase 33). */
export interface HeadToHeadSeason {
  seasonStart: string
  played: number
  wins: number
  losses: number
  draws: number
}

/** The caller's duel record against one opponent (Phase 25), server-derived. */
export interface HeadToHeadView {
  opponentId: string
  opponentUsername: string
  played: number
  wins: number
  losses: number
  draws: number
  winRate: number
  streakType: 'WIN' | 'LOSS' | 'DRAW' | 'NONE'
  streakCount: number
  lastMeeting: HeadToHeadMeeting | null
  recentMeetings: HeadToHeadMeeting[]
  /** Per-season splits, newest first (Phase 33). */
  seasons: HeadToHeadSeason[]
}

/** Duel state plus the caller's live puzzle, when they have one to play. */
export interface DuelPlayView {
  duel: DuelView
  puzzle: PuzzleChallenge | null
}

/** The server-reported outcome of one duel submission. */
export interface DuelSubmitView {
  duel: DuelView
  outcome: 'WAITING_FOR_OPPONENT' | 'WON' | 'LOST' | 'DRAW' | 'INCORRECT'
}

/** One realtime duel socket frame, either direction. */
export interface DuelSocketMessage {
  type: 'SUBSCRIBE_DUEL' | 'START' | 'SUBMIT' | 'PING' | 'DUEL_STATE' | 'PUZZLE' | 'SUBMIT_RESULT' | 'PONG' | 'ERROR' | 'PRESENCE'
  duelId?: string
  duel?: DuelView
  puzzle?: PuzzleChallenge | null
  outcome?: string
  message?: string
  userId?: string
  online?: boolean
}

/** Lifecycle of a live room (Phase 124): lobby, racing, or settled. */
export type LiveRoomStatus = 'WAITING' | 'ACTIVE' | 'FINISHED'

/** One seat's standing inside a live room. */
export interface LiveRoomPlayerView {
  userId: string
  displayName: string
  points: number
  correctCount: number
  answeredCount: number
}

/**
 * Full live-room state for the signed-in participant (Phase 124).
 *
 * `host` is resolved by the server for this caller, so the UI can show
 * start/finish controls only to the seat that may use them; the server
 * still enforces both operations. The current challenge carries no
 * answer field, and disappears once the room finishes.
 */
export interface LiveRoom {
  code: string
  hostUserId: string
  host: boolean
  status: LiveRoomStatus
  puzzleType: PuzzleType
  difficulty: MissionDifficulty
  questionCount: number
  /** One-based while racing; zero in the lobby. */
  currentQuestion: number
  questionExpiresAt: string | null
  challenge: PuzzleChallenge | null
  players: LiveRoomPlayerView[]
  answeredCurrent: boolean
  myPoints: number
  myCorrectCount: number
  myAnsweredCount: number
}

/** The server-reported outcome of one live-room answer submission. */
export interface LiveRoomSubmitResult {
  correct: boolean
  pointsAwarded: number
  duplicate: boolean
  room: LiveRoom
}

/** One entry in an activity feed (friends-scoped or everyone, Phase 20). */
export interface ActivityFeedItem {
  id: string
  userId: string
  username: string
  type: 'ACHIEVEMENT_UNLOCKED' | 'BOSS_VICTORY' | 'LEVEL_UP' | 'DUEL_WON' | 'TOURNAMENT_PRIZE'
  detail: string
  createdAt: string
}

/** An owned item, with its equipped state resolved server-side. */
export interface InventoryItem {
  /** Identifies the ownership row. This is what an equip request sends. */
  inventoryId: string
  itemId: string
  code: string
  name: string
  description: string
  category: ItemCategory
  rarity: ItemRarity
  /** Slot for equipment; consumables have none (field omitted by the API). */
  slot?: EquipmentSlot
  /** Set code when the item belongs to a set (Phase 9); omitted otherwise. */
  setCode?: string
  quantity: number
  equipped: boolean
  /** The slot it occupies, or null when it is not equipped. */
  equippedIn: EquipmentSlot | null
  effects: ItemEffect[]
}

/** One slot of the loadout. `item` is null for an empty slot. */
export interface EquipmentSlotView {
  slot: EquipmentSlot
  item: InventoryItem | null
}

/**
 * An aggregate bonus after caps, as a percentage.
 *
 * <p>This is the figure the server applies to rewards and energy costs. Showing
 * anything else would misreport what the player is actually earning.
 */
export interface ActiveBonus {
  type: ItemEffectType
  percent: number
}

/** One cumulative set threshold and the bonuses it grants when met. */
export interface LoadoutSetThreshold {
  piecesRequired: number
  effects: ActiveBonus[]
  active: boolean
}

/** One set's standing in the loadout: pieces equipped and thresholds met. */
export interface LoadoutSetView {
  code: string
  name: string
  description: string
  equippedPieces: number
  totalPieces: number
  thresholds: LoadoutSetThreshold[]
}

/** The whole loadout, including empty slots and the active bonuses. */
export interface EquipmentLoadout {
  equipment: EquipmentSlotView[]
  bonuses: ActiveBonus[]
  sets: LoadoutSetView[]
}

// ---------------------------------------------------------------------------
// Skills (Phase 5)
//
// Every figure below is server-defined. The client renders the tree and sends
// nothing but a skill id when the player wants the next level, so there is no
// request shape in which a cost, level, effect or prerequisite could be forged.
// ---------------------------------------------------------------------------

/** Skill branches, mirroring the backend `SkillBranch` enum. */
export type SkillBranch = 'SPEED' | 'INTELLIGENCE' | 'DEFENSE' | 'NETWORK'

/**
 * One level of a skill: what it costs and what it grants.
 *
 * <p>`effectValue` is the total that level grants, not an increment on the
 * level below it, so the tree can show each level in isolation.
 */
export interface SkillLevelCost {
  level: number
  cost: number
  effectType: ItemEffectType
  effectValue: number
}

/** A prerequisite and the caller's progress against it. */
export interface SkillPrerequisite {
  skillId: string
  code: string
  name: string
  requiredLevel: number
  currentLevel: number
}

/**
 * One skill, and the caller's relationship with it.
 *
 * <p>`canUnlock` is the server's verdict and is used directly for the button, so
 * the screen cannot offer something the backend would refuse.
 */
export interface Skill {
  id: string
  code: string
  name: string
  description: string
  branch: SkillBranch
  /** 0 until the first level is taken; there is no row for it server-side. */
  currentLevel: number
  maxLevel: number
  levels: SkillLevelCost[]
  /** Points the next level costs. Absent when the skill is maxed. */
  nextCost?: number
  nextEffectType?: ItemEffectType
  nextEffectValue?: number
  canUnlock: boolean
  /** True when a prerequisite is unmet. */
  locked: boolean
  /** Player-safe reason the skill cannot be taken. Absent when it can. */
  blockedReason?: string
  prerequisites: SkillPrerequisite[]
}

export interface SkillBranchView {
  branch: SkillBranch
  skills: Skill[]
}

/**
 * What equipment and skills each contribute, before the shared cap is applied.
 *
 * <p>Attribution only. The numbers the game actually applies come from the
 * capped totals, which is why this is presented as "what this source adds"
 * rather than as the player's bonus.
 */
export interface BonusBreakdown {
  equipment: Partial<Record<ItemEffectType, number>>
  skills: Partial<Record<ItemEffectType, number>>
}

export interface SkillTree {
  /** Unspent points. Server-authoritative; there is no endpoint to set it. */
  skillPoints: number
  branches: SkillBranchView[]
  /** Per-source attribution, before the shared cap. Presentation only. */
  bonuses: BonusBreakdown
  /**
   * The capped, combined totals the game actually applies.
   *
   * <p>This - not the uncapped split - is what the screen shows as the player's
   * active bonuses, so the number on screen is the number in the payout.
   */
  effectiveBonuses: ActiveBonus[]
}

/** The result of taking one level, with the server's own arithmetic. */
export interface SkillUnlockResult {
  skillId: string
  code: string
  name: string
  currentLevel: number
  maxLevel: number
  /** Points the server actually charged. */
  cost: number
  effectType: ItemEffectType
  effectValue: number
  /** Points remaining after the charge. */
  balance: number
  /** The player's effective bonuses after the change, already capped. */
  bonuses: ActiveBonus[]
}

// ---------------------------------------------------------------------------
// Bosses (Phase 6)
//
// A boss fight is orchestrated server-side, so nothing here describes a boss
// the way the client would like it to be. The board renders `canStart` and
// `availability` verbatim; the encounter screen submits a puzzle id and an answer
// and nothing else.
// ---------------------------------------------------------------------------

/** Mirror of the backend `MissionDifficulty`, which bosses share. */
export type BossDifficulty = 'EASY' | 'MEDIUM' | 'HARD' | 'ELITE'

/** Mirror of the backend `EncounterStatus`. */
export type EncounterStatus = 'ACTIVE' | 'VICTORY' | 'DEFEATED' | 'EXPIRED'

/** What the caller may currently do with a boss. Server-decided. */
export type BossAvailability = 'AVAILABLE' | 'LOCKED' | 'COOLDOWN' | 'ACTIVE'

/** One phase of a boss. */
export interface BossStage {
  stageNumber: number
  name: string
  description: string
  puzzleType: PuzzleType
  /** Server-applied on success. There is no way to send a different value. */
  damageValue: number
}

/**
 * One boss on the board.
 *
 * `canStart` and `blockedReason` are the server's verdict, used directly for
 * the button, so the screen can never offer a fight the backend would refuse.
 */
export interface Boss {
  id: string
  code: string
  name: string
  description: string
  difficulty: BossDifficulty
  requiredLevel: number
  /** Base entry cost; efficiency may reduce the amount actually charged. */
  energyCost: number
  stageCount: number
  xpReward: number
  coinReward: number
  availability: BossAvailability
  canStart: boolean
  blockedReason?: string
  cooldownUntil?: string
  /** The live encounter, when one is running. */
  activeEncounterId?: string
  /**
   * Highest prestige tier (0..3, Phase 29) the caller may start against
   * this boss: tier N needs a victory at tier N-1.
   */
  prestigeTierUnlocked?: number
  stages: BossStage[]
}

export interface BossDetail extends Omit<Boss, 'activeEncounterId'> {
  cooldownVictoryMinutes: number
  cooldownDefeatMinutes: number
  timesDefeated?: number
}

/** What a victory paid, echoed from the server's own arithmetic. */
export interface BossRewards {
  experience: number
  coins: number
}

/**
 * The level change a reward caused.
 *
 * `skillPointsGained` is reported rather than derived, because the points are
 * awarded inside the same progression step as the level change.
 */
export interface BossProgression {
  levelBefore: number
  levelAfter: number
  levelsGained: number
  skillPointsGained: number
}

/**
 * The state of a boss encounter.
 *
 * The puzzle is attached only while a phase is live, and never carries an
 * answer. A terminal encounter reports what it paid and nothing to answer.
 */
export interface BossEncounter {
  encounterId: string
  bossId: string
  bossCode: string
  bossName: string
  bossDifficulty: BossDifficulty
  /** Any prestige run (Phase 28+): bumped difficulties, multiplied payout. */
  prestige?: boolean
  /** Prestige tier 0..3 (Phase 29); payout multiplier is (2 + tier) / 2. */
  prestigeLevel?: number
  status: EncounterStatus
  currentStage: number
  stageCount: number
  bossIntegrity: number
  /** Integrity as a percentage, derived server-side. */
  bossIntegrityPercent: number
  reachedStage: number
  puzzle?: PuzzleChallenge
  stageName?: string
  stageDescription?: string
  xpAwarded: number
  coinAwarded: number
  startedAt: string
  expiresAt: string
  cooldownUntil?: string
  /** Player-safe narration of what just happened. */
  outcomeMessage?: string
  /** Present only on a victory. */
  rewards?: BossRewards
  progression?: BossProgression
}

/** Request body for a boss stage submission: two fields, deliberately. */
export interface BossStageSubmissionPayload {
  puzzleId: string
  answer: string
}
