import { useCallback, useEffect, useState } from 'react'
import { Alert, FullPageLoader } from '@/components/ui'
import { useAuth } from '@/context/auth'
import { ApiError } from '@/services/apiClient'
import { leaderboardService } from '@/services'
import type { Leaderboard, LeaderboardBoardName, LeaderboardEntry } from '@/types'

const BOARDS: { value: LeaderboardBoardName; label: string }[] = [
  { value: 'level', label: 'Level' },
  { value: 'coins', label: 'Coins' },
  { value: 'bosses', label: 'Bosses' },
  { value: 'achievements', label: 'Achievements' },
]

/**
 * The ranked boards.
 *
 * <p>Every figure is read from the server's ranking over recorded play; the
 * page decides nothing about order. It renders the board it was handed,
 * highlights the caller's own row, and repeats that row as a summary so a
 * player ranked below the top entries still sees their exact standing.
 */
export function LeaderboardPage() {
  const { authorizedRequest, isInitialising, user } = useAuth()

  const [board, setBoard] = useState<LeaderboardBoardName>('level')
  const [data, setData] = useState<Leaderboard | null>(null)
  const [isLoading, setIsLoading] = useState(true)
  const [error, setError] = useState<string | null>(null)

  const load = useCallback(
    async (selected: LeaderboardBoardName) => {
      try {
        setError(null)
        const result = await authorizedRequest((token) => leaderboardService.board(token, selected))
        setData(result)
      } catch (loadError) {
        setError(
          loadError instanceof ApiError ? loadError.message : 'Unable to load the leaderboard right now.',
        )
      } finally {
        setIsLoading(false)
      }
    },
    [authorizedRequest],
  )

  useEffect(() => {
    if (isInitialising) return
    let cancelled = false

    async function fetchBoard() {
      await load(board)
      if (!cancelled) setIsLoading(false)
    }

    void fetchBoard()
    return () => {
      cancelled = true
    }
  }, [isInitialising, load, board])

  function selectBoard(next: LeaderboardBoardName) {
    setData(null)
    setIsLoading(true)
    setBoard(next)
  }

  if (isLoading) return <FullPageLoader />

  return (
    <div className="space-y-6">
      <header>
        <h2 className="text-2xl font-bold text-slate-100">Leaderboards</h2>
        <p className="mt-1 text-sm text-slate-400">
          The top 50 on each board, and where you stand on it.
        </p>
      </header>

      <div className="flex flex-wrap gap-2" role="tablist" aria-label="Leaderboard boards">
        {BOARDS.map((candidate) => (
          <button
            key={candidate.value}
            type="button"
            role="tab"
            aria-selected={board === candidate.value}
            className={board === candidate.value ? 'btn-primary px-4 py-1.5 text-xs' : 'btn-secondary px-4 py-1.5 text-xs'}
            onClick={() => selectBoard(candidate.value)}
          >
            {candidate.label}
          </button>
        ))}
      </div>

      {error && <Alert>{error}</Alert>}

      {data && (
        <>
          {data.self && (
            <p className="text-sm text-slate-300" aria-label="Your rank">
              Your rank: <span className="font-bold text-neon">#{data.self.rank}</span> of{' '}
              {data.totalPlayers} players
            </p>
          )}

          {data.entries.length === 0 ? (
            <p className="text-sm text-slate-500">No players are ranked yet.</p>
          ) : (
            <div className="panel overflow-x-auto p-0">
              <table className="w-full text-left text-sm">
                <thead>
                  <tr className="border-b border-slate-700/60 text-xs uppercase tracking-widest text-slate-500">
                    <th className="px-4 py-3">Rank</th>
                    <th className="px-4 py-3">Player</th>
                    <th className="px-4 py-3">Level</th>
                    <th className="px-4 py-3">XP</th>
                    <th className="px-4 py-3">Coins</th>
                    <th className="px-4 py-3">Bosses</th>
                    <th className="px-4 py-3">Achievements</th>
                  </tr>
                </thead>
                <tbody>
                  {data.entries.map((entry) => (
                    <LeaderboardRow key={entry.userId} entry={entry} isSelf={entry.userId === user?.id} />
                  ))}
                </tbody>
              </table>
            </div>
          )}
        </>
      )}
    </div>
  )
}

function LeaderboardRow({ entry, isSelf }: { entry: LeaderboardEntry; isSelf: boolean }) {
  return (
    <tr className={`border-b border-slate-700/40 last:border-b-0 ${isSelf ? 'bg-neon/10 text-slate-100' : 'text-slate-300'}`}>
      <td className="px-4 py-2.5 font-bold tabular-nums">#{entry.rank}</td>
      <td className="px-4 py-2.5 font-semibold">
        {entry.avatarEmoji && <span className="mr-1.5">{entry.avatarEmoji}</span>}
        {entry.username}
        {entry.title && <span className="ml-2 text-xs font-normal text-slate-500">{entry.title}</span>}
        {isSelf && <span className="ml-2 text-xs uppercase tracking-widest text-neon">(you)</span>}
      </td>
      <td className="px-4 py-2.5 tabular-nums">{entry.level}</td>
      <td className="px-4 py-2.5 tabular-nums">{entry.experience.toLocaleString()}</td>
      <td className="px-4 py-2.5 tabular-nums">{entry.coins.toLocaleString()}</td>
      <td className="px-4 py-2.5 tabular-nums">{entry.bossVictories}</td>
      <td className="px-4 py-2.5 tabular-nums">{entry.achievementsUnlocked}</td>
    </tr>
  )
}
