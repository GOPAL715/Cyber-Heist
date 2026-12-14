import { request } from './apiClient'
import type {
  AuthTokens,
  AuthUser,
  Boss,
  BossDetail,
  BossEncounter,
  BossStageSubmissionPayload,
  ActivityFeedItem,
  ConsumableUseResult,
  DuelPlayView,
  DuelSubmitView,
  DuelView,
  HeadToHeadView,
  EquipmentLoadout,
  FlairView,
  FriendProfile,
  FriendRequestView,
  FriendSummary,
  EquipmentSlot,
  InventoryItem,
  Leaderboard,
  LeaderboardBoardName,
  LiveRoom,
  LiveRoomSubmitResult,
  LoginPayload,
  MasteryOverview,
  MatchmakingStatus,
  Mission,
  MissionCategory,
  MissionDifficulty,
  PuzzleType,
  MissionCompletion,
  MissionStart,
  PlayerProfile,
  PurchaseResult,
  PuzzleChallenge,
  PuzzleSubmission,
  RegisterPayload,
  ShopCatalogue,
  ShopItem,
  SkillTree,
  SkillUnlockResult,
  TournamentHistoryEntry,
  TournamentSeason,
} from '@/types'
import type { Achievement, DailyOverview } from '@/types/phase7'

/** Registration, login, refresh and logout calls. */
export const authService = {
  register(payload: RegisterPayload): Promise<AuthUser> {
    return request<AuthUser>('/api/v1/auth/register', {
      method: 'POST',
      body: payload,
    })
  },

  login(payload: LoginPayload): Promise<AuthTokens> {
    return request<AuthTokens>('/api/v1/auth/login', {
      method: 'POST',
      body: payload,
    })
  },

  /**
   * Refresh presents no argument: the refresh token is the HttpOnly cookie
   * the browser sends automatically, and the rotated cookie comes back the
   * same way. There is no token value for this layer (or any script) to hold.
   */
  refresh(): Promise<AuthTokens> {
    return request<AuthTokens>('/api/v1/auth/refresh', {
      method: 'POST',
    })
  },

  /** Logout revokes and clears the cookie server-side. No body, no token. */
  logout(): Promise<void> {
    return request<void>('/api/v1/auth/logout', {
      method: 'POST',
    })
  },
}

/** Endpoints that act on the authenticated caller only. */
export const userService = {
  me(token: string): Promise<AuthUser> {
    return request<AuthUser>('/api/v1/users/me', { token })
  },
}

/**
 * Player endpoints.
 *
 * <p>No method accepts a user id: the backend always resolves the caller from
 * the access token, so the UI cannot request another player's data.
 */
export const playerService = {
  profile(token: string): Promise<PlayerProfile> {
    return request<PlayerProfile>('/api/v1/player/profile', { token })
  },

  /** Adaptive per-family mastery overview (Phase 123). */
  mastery(token: string): Promise<MasteryOverview> {
    return request<MasteryOverview>('/api/v1/player/mastery', { token })
  },

  /** Permanently deletes the caller's account after password re-authentication (Phase 129). */
  deleteAccount(token: string, password: string): Promise<string> {
    return request<string>('/api/v1/player/account', {
      method: 'DELETE',
      token,
      body: { password },
    })
  },

  /** Registers one mobile push token for the caller (Phase 128). */
  registerDevice(token: string, deviceToken: string, platform: string): Promise<string> {
    return request<string>('/api/v1/player/devices', {
      method: 'POST',
      token,
      body: { token: deviceToken, platform },
    })
  },

  /** Flair picker state: title catalogue outcomes and avatar choices. */
  flair(token: string): Promise<FlairView> {
    return request<FlairView>('/api/v1/player/flair', { token })
  },

  /** Equips an earned title by code. */
  equipTitle(token: string, code: string): Promise<FlairView> {
    return request<FlairView>('/api/v1/player/flair/title', {
      method: 'PUT',
      token,
      body: { code },
    })
  },

  /** Clears the equipped title. */
  clearTitle(token: string): Promise<FlairView> {
    return request<FlairView>('/api/v1/player/flair/title', { method: 'DELETE', token })
  },

  /** Sets the avatar emoji from the server-offered set. */
  setAvatar(token: string, emoji: string): Promise<FlairView> {
    return request<FlairView>('/api/v1/player/avatar', {
      method: 'PUT',
      token,
      body: { emoji },
    })
  },

  /** Clears the avatar. */
  clearAvatar(token: string): Promise<FlairView> {
    return request<FlairView>('/api/v1/player/avatar', { method: 'DELETE', token })
  },
}

/**
 * Shop endpoints.
 *
 * <p>`purchase` is the clearest expression of the whole security model in the
 * codebase: it takes an item id and nothing else. There is no price, quantity,
 * rarity or bonus argument, so the client has no way to state what an item
 * costs or what it should pay - those come from the catalogue row the server
 * reads. Sending a body would not help either, since the endpoint declares none.
 */
export const shopService = {
  catalogue(token: string): Promise<ShopCatalogue> {
    return request<ShopCatalogue>('/api/v1/player/shop', { token })
  },

  item(token: string, itemId: string): Promise<ShopItem> {
    return request<ShopItem>(`/api/v1/player/shop/items/${itemId}`, { token })
  },

  /** Buys an item at its server-defined price. */
  purchase(token: string, itemId: string): Promise<PurchaseResult> {
    return request<PurchaseResult>(`/api/v1/player/shop/items/${itemId}/purchase`, {
      method: 'POST',
      token,
    })
  },
}

/**
 * Boss endpoints.
 *
 * <p>`start` sends a boss id and nothing else: the entry cost, the opening
 * phase, the boss integrity and the difficulty are all server decisions with no
 * field a client could fill in. `submitStage` is the same story — a puzzle id
 * and an answer.
 */
export const bossService = {
  list(token: string): Promise<Boss[]> {
    return request<Boss[]>('/api/v1/player/bosses', { token })
  },

  detail(token: string, bossId: string): Promise<BossDetail> {
    return request<BossDetail>(`/api/v1/player/bosses/${bossId}`, { token })
  },

  history(token: string): Promise<BossEncounter[]> {
    return request<BossEncounter[]>('/api/v1/player/bosses/history', { token })
  },

  /**
   * Charges the entry cost and opens an encounter. A normal start sends no
   * body; a prestige start states only its tier - the server proves the
   * unlock from its own victory rows either way.
   */
  start(token: string, bossId: string, prestigeLevel = 0): Promise<BossEncounter> {
    return request<BossEncounter>(`/api/v1/player/bosses/${bossId}/start`, {
      method: 'POST',
      token,
      body: prestigeLevel > 0 ? { prestigeLevel } : undefined,
    })
  },

  /** The live encounter, or a 404 when there is none. */
  current(token: string): Promise<BossEncounter> {
    return request<BossEncounter>('/api/v1/player/boss/encounter', { token })
  },

  /**
   * Answers the live phase's puzzle.
   *
   * <p>The whole attack surface of a boss fight: an id to look up and a string
   * to compare. Damage, integrity, stage and reward are not parameters, so
   * there is nowhere in this call for them to be forged.
   */
  submitStage(
    token: string,
    payload: BossStageSubmissionPayload,
  ): Promise<BossEncounter> {
    return request<BossEncounter>('/api/v1/player/boss/encounter/stage/submit', {
      method: 'POST',
      token,
      body: payload,
    })
  },
}

/**
 * Skill tree endpoints.
 *
 * <p>`unlock` sends a skill id and nothing else. The cost, the level reached,
 * the effect granted and whether the player can afford it are all decided by the
 * server, so there is no request shape here that could state them.
 */
export const skillService = {
  tree(token: string): Promise<SkillTree> {
    return request<SkillTree>('/api/v1/player/skills', { token })
  },

  unlock(token: string, skillId: string): Promise<SkillUnlockResult> {
    return request<SkillUnlockResult>(`/api/v1/player/skills/${skillId}/unlock`, {
      method: 'POST',
      token,
    })
  },
}

/**
 * Inventory and loadout endpoints.
 *
 * <p>Reading the inventory takes no argument beyond the token. Equipping sends
 * one field: which ownership row to put in a slot, which the server checks
 * belongs to the caller before it writes anything.
 */
export const equipmentService = {
  inventory(token: string): Promise<{ items: InventoryItem[] }> {
    return request<{ items: InventoryItem[] }>('/api/v1/player/inventory', { token })
  },

  loadout(token: string): Promise<EquipmentLoadout> {
    return request<EquipmentLoadout>('/api/v1/player/equipment', { token })
  },

  equip(token: string, slot: EquipmentSlot, inventoryItemId: string): Promise<InventoryItem> {
    return request<InventoryItem>(`/api/v1/player/equipment/${slot}`, {
      method: 'POST',
      token,
      body: { inventoryItemId },
    })
  },

  /** Empties a slot. The item stays in the inventory. */
  unequip(token: string, slot: EquipmentSlot): Promise<void> {
    return request<void>(`/api/v1/player/equipment/${slot}`, {
      method: 'DELETE',
      token,
    })
  },

  /**
   * Uses one unit of an owned consumable. Sends only the inventory row id:
   * whether it is usable and what it grants are catalogue facts the server
   * decides, and the response reports what was actually applied.
   */
  useConsumable(token: string, inventoryItemId: string): Promise<ConsumableUseResult> {
    return request<ConsumableUseResult>(`/api/v1/player/inventory/${inventoryItemId}/use`, {
      method: 'POST',
      token,
    })
  },
}

/** Leaderboard reads. The board name is one of four server-defined values. */
export const leaderboardService = {
  board(token: string, board: LeaderboardBoardName): Promise<Leaderboard> {
    return request<Leaderboard>(`/api/v1/player/leaderboards/${board}`, { token })
  },
}

/**
 * Tournament reads (Phase 18).
 *
 * <p>The season is named by its Monday; the client never computes one. It
 * asks for the current season, then walks backwards week by week from the
 * server-given start date.
 */
export const tournamentService = {
  current(token: string): Promise<TournamentSeason> {
    return request<TournamentSeason>('/api/v1/player/tournaments/current', { token })
  },
  season(token: string, seasonStart: string): Promise<TournamentSeason> {
    return request<TournamentSeason>(`/api/v1/player/tournaments/${seasonStart}`, { token })
  },
  /** The caller's own season-by-season tournament history, newest first. */
  history(token: string): Promise<TournamentHistoryEntry[]> {
    return request<TournamentHistoryEntry[]>('/api/v1/player/tournaments/mine/history', { token })
  },
}

/**
 * Friend graph calls.
 *
 * <p>Sending a request states only a username; accepting and declining
 * state only which request id to answer. Whether the pair ends up friends
 * (including sending back to a pending sender, which accepts) is decided
 * server-side and reported in the response status.
 */
export const friendService = {
  send(token: string, username: string): Promise<FriendRequestView> {
    return request<FriendRequestView>('/api/v1/player/friends/requests', {
      method: 'POST',
      token,
      body: { username },
    })
  },

  incoming(token: string): Promise<FriendRequestView[]> {
    return request<FriendRequestView[]>('/api/v1/player/friends/requests/incoming', { token })
  },

  outgoing(token: string): Promise<FriendRequestView[]> {
    return request<FriendRequestView[]>('/api/v1/player/friends/requests/outgoing', { token })
  },

  accept(token: string, requestId: string): Promise<FriendRequestView> {
    return request<FriendRequestView>(`/api/v1/player/friends/requests/${requestId}/accept`, {
      method: 'POST',
      token,
    })
  },

  decline(token: string, requestId: string): Promise<FriendRequestView> {
    return request<FriendRequestView>(`/api/v1/player/friends/requests/${requestId}/decline`, {
      method: 'POST',
      token,
    })
  },

  list(token: string): Promise<FriendSummary[]> {
    return request<FriendSummary[]>('/api/v1/player/friends', { token })
  },

  profile(token: string, userId: string): Promise<FriendProfile> {
    return request<FriendProfile>(`/api/v1/player/friends/${userId}/profile`, { token })
  },

  remove(token: string, userId: string): Promise<void> {
    return request<void>(`/api/v1/player/friends/${userId}`, {
      method: 'DELETE',
      token,
    })
  },

  /** Friends' recent headline activity, newest first. */
  activity(token: string, limit = 20): Promise<ActivityFeedItem[]> {
    return request<ActivityFeedItem[]>(`/api/v1/player/friends/activity?limit=${limit}`, { token })
  },

  /**
   * Everyone's recent public activity (Phase 20), newest first, clamped
   * server-side. Pass the previous page's last item as `cursor` to walk
   * further with keyset pagination (Phase 23) - no 50-item ceiling.
   */
  globalActivity(
    token: string,
    limit = 20,
    cursor?: { before: string; beforeId: string },
  ): Promise<ActivityFeedItem[]> {
    const params = new URLSearchParams({ limit: String(limit) })
    if (cursor) {
      params.set('before', cursor.before)
      params.set('beforeId', cursor.beforeId)
    }
    return request<ActivityFeedItem[]>(`/api/v1/player/activity/global?${params.toString()}`, { token })
  },
}

/**
 * Async duel calls.
 *
 * <p>Creation states the opponent and the race terms; submission states a
 * puzzle id and an answer. Seeds, windows, elapsed times, the winner and
 * the payout are all server-derived and reported back, never computed here.
 */
export const duelService = {
  create(
    token: string,
    opponentId: string,
    puzzleType: PuzzleType,
    difficulty: MissionDifficulty,
  ): Promise<DuelView> {
    return request<DuelView>('/api/v1/player/duels', {
      method: 'POST',
      token,
      body: { opponentId, puzzleType, difficulty },
    })
  },

  mine(token: string): Promise<DuelView[]> {
    return request<DuelView[]>('/api/v1/player/duels', { token })
  },

  /** The caller's head-to-head record against one opponent (Phase 25). */
  headToHead(token: string, opponentId: string): Promise<HeadToHeadView> {
    return request<HeadToHeadView>(`/api/v1/player/duels/head-to-head/${opponentId}`, { token })
  },

  get(token: string, duelId: string): Promise<DuelPlayView> {
    return request<DuelPlayView>(`/api/v1/player/duels/${duelId}`, { token })
  },

  accept(token: string, duelId: string): Promise<DuelView> {
    return request<DuelView>(`/api/v1/player/duels/${duelId}/accept`, { method: 'POST', token })
  },

  decline(token: string, duelId: string): Promise<DuelView> {
    return request<DuelView>(`/api/v1/player/duels/${duelId}/decline`, { method: 'POST', token })
  },

  start(token: string, duelId: string): Promise<DuelPlayView> {
    return request<DuelPlayView>(`/api/v1/player/duels/${duelId}/start`, { method: 'POST', token })
  },

  submit(token: string, duelId: string, puzzleId: string, answer: string): Promise<DuelSubmitView> {
    return request<DuelSubmitView>(`/api/v1/player/duels/${duelId}/submit`, {
      method: 'POST',
      token,
      body: { puzzleId, answer },
    })
  },

  /** Enters the random-opponent queue on these terms (or reports the match). */
  matchmakingEnter(
    token: string,
    puzzleType: PuzzleType,
    difficulty: MissionDifficulty,
  ): Promise<MatchmakingStatus> {
    return request<MatchmakingStatus>('/api/v1/player/duels/matchmaking', {
      method: 'POST',
      token,
      body: { puzzleType, difficulty },
    })
  },

  /** Polls the caller's queue state; may complete a match as a side effect. */
  matchmakingStatus(token: string): Promise<MatchmakingStatus> {
    return request<MatchmakingStatus>('/api/v1/player/duels/matchmaking', { token })
  },

  /** Leaves the queue (a matched duel cannot be abandoned this way). */
  matchmakingCancel(token: string): Promise<MatchmakingStatus> {
    return request<MatchmakingStatus>('/api/v1/player/duels/matchmaking', {
      method: 'DELETE',
      token,
    })
  },
}

/**
 * Live-room calls (Phase 130).
 *
 * <p>Rooms live under `/api/v1/live-rooms`, not beneath `/player`: the
 * six-character code is the join credential and every response is the
 * caller's own seat in the room. Start and finish are host-only on the
 * server; this client merely renders the controls the response allows.
 */
export const liveRoomService = {
  create(
    token: string,
    options: { difficulty: MissionDifficulty; puzzleType: PuzzleType; questionCount: number },
  ): Promise<LiveRoom> {
    return request<LiveRoom>('/api/v1/live-rooms', {
      method: 'POST',
      token,
      body: options,
    })
  },

  join(token: string, code: string): Promise<LiveRoom> {
    return request<LiveRoom>('/api/v1/live-rooms/join', {
      method: 'POST',
      token,
      body: { code: normalizeRoomCode(code) },
    })
  },

  get(token: string, code: string): Promise<LiveRoom> {
    return request<LiveRoom>(`/api/v1/live-rooms/${encodeURIComponent(normalizeRoomCode(code))}`, { token })
  },

  start(token: string, code: string): Promise<LiveRoom> {
    return request<LiveRoom>(`/api/v1/live-rooms/${encodeURIComponent(normalizeRoomCode(code))}/start`, {
      method: 'POST',
      token,
    })
  },

  submit(token: string, code: string, answer: string): Promise<LiveRoomSubmitResult> {
    return request<LiveRoomSubmitResult>(
      `/api/v1/live-rooms/${encodeURIComponent(normalizeRoomCode(code))}/submit`,
      {
        method: 'POST',
        token,
        body: { answer },
      },
    )
  },

  finish(token: string, code: string): Promise<LiveRoom> {
    return request<LiveRoom>(`/api/v1/live-rooms/${encodeURIComponent(normalizeRoomCode(code))}/finish`, {
      method: 'POST',
      token,
    })
  },
}

function normalizeRoomCode(code: string): string {
  return code.trim().toUpperCase()
}

/**
 * Mission and puzzle endpoints.
 *
 * <p>Start sends no body at all and now returns the mission plus its puzzle.
 * Submission is the only call in the game loop that sends a body, and what it
 * sends is exactly two fields: a puzzle id and the player's answer. There is no
 * method that could pass a user id, a reward amount or a success flag - the
 * server decides all three.
 */
export const missionService = {
  list(token: string, category?: MissionCategory): Promise<Mission[]> {
    const query = category ? `?category=${encodeURIComponent(category)}` : ''
    return request<Mission[]>(`/api/v1/player/missions${query}`, { token })
  },

  detail(token: string, missionId: string): Promise<Mission> {
    return request<Mission>(`/api/v1/player/missions/${missionId}`, { token })
  },

  /**
   * Starts a mission, spends its energy and returns the generated puzzle.
   * A prestige start (tier > 0) states only that tier; the server proves
   * the unlock from its own progress rows.
   */
  start(token: string, missionId: string, prestigeLevel = 0): Promise<MissionStart> {
    return request<MissionStart>(`/api/v1/player/missions/${missionId}/start`, {
      method: 'POST',
      token,
      body: prestigeLevel > 0 ? { prestigeLevel } : undefined,
    })
  },

  /**
   * Re-reads the caller's live puzzle, so a page reload does not cost a
   * restart. The server re-derives it from the stored seed and sends no answer.
   */
  puzzle(token: string, missionId: string): Promise<PuzzleChallenge> {
    return request<PuzzleChallenge>(`/api/v1/player/missions/${missionId}/puzzle`, { token })
  },

  /**
   * Submits an answer.
   *
   * <p>The whole attack surface of the game loop: a puzzle id to look up and a
   * string to compare. Everything the response reports is computed server-side.
   */
  submitPuzzle(
    token: string,
    missionId: string,
    puzzleId: string,
    answer: string,
  ): Promise<PuzzleSubmission> {
    return request<PuzzleSubmission>(`/api/v1/player/missions/${missionId}/puzzle/submit`, {
      method: 'POST',
      token,
      body: { puzzleId, answer },
    })
  },

  /**
   * Legacy completion call, kept for Phase 2 clients.
   *
   * <p>It can no longer pay anything: only a solved puzzle completes a mission.
   */
  complete(token: string, missionId: string): Promise<MissionCompletion> {
    return request<MissionCompletion>(`/api/v1/player/missions/${missionId}/complete`, {
      method: 'POST',
      token,
    })
  },
}

/** Milestone endpoints. */
export const achievementService = {
  list(token: string): Promise<Achievement[]> {
    return request<Achievement[]>('/api/v1/player/achievements', { token })
  },

  detail(token: string, code: string): Promise<Achievement> {
    return request<Achievement>(`/api/v1/player/achievements/${code}`, { token })
  },

  recent(token: string): Promise<Achievement[]> {
    return request<Achievement[]>('/api/v1/player/achievements/recent', { token })
  },
}

/** Daily challenge endpoints. */
export const dailyService = {
  today(token: string): Promise<DailyOverview> {
    return request<DailyOverview>('/api/v1/player/daily', { token })
  },

  evaluate(token: string): Promise<DailyOverview> {
    return request<DailyOverview>('/api/v1/player/daily/evaluate', {
      method: 'POST',
      token,
    })
  },
}
