import { useCallback, useEffect, useState } from 'react'
import { Link } from 'react-router-dom'
import { Alert, Button, FullPageLoader } from '@/components/ui'
import { useAuth } from '@/context/auth'
import { ApiError } from '@/services/apiClient'
import { tournamentService } from '@/services'
import type { TournamentEntry, TournamentSeason } from '@/types'

/**
 * The weekly tournament circuit (Phase 18).
 *
 * <p>The page decides nothing about scoring or prizes: it renders the
 * server's standings for the season it was handed, walks backwards one
 * week at a time from the server-given Monday, and repeats the caller's
 * own row so a player outside the top entries still sees their standing
 * (or, honestly, that they have none yet this season).
 */
export function TournamentsPage() {
  const { authorizedRequest, isInitialising, user } = useAuth()

  const [data, setData] = useState<TournamentSeason | null>(null)
  const [isLoading, setIsLoading] = useState(true)
  const [error, setError] = useState<string | null>(null)
  const [viewingPast, setViewingPast] = useState(false)

  const load = useCallback(
    async (seasonStart: string | null) => {
      try {
        setError(null)
        const result = seasonStart
          ? await authorizedRequest((token) => tournamentService.season(token, seasonStart))
          : await authorizedRequest((token) => tournamentService.current(token))
        setData(result)
        setViewingPast(result.status === 'SETTLED' || seasonStart !== null)
      } catch (loadError) {
        setError(
          loadError instanceof ApiError
            ? loadError.message
            : 'Unable to load the tournament right now.',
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

    async function fetchSeason() {
      await load(null)
      if (!cancelled) setIsLoading(false)
    }

    void fetchSeason()
    return () => {
      cancelled = true
    }
  }, [isInitialising, load])

  function showWeek(seasonStart: string | null) {
    setData(null)
    setIsLoading(true)
    void load(seasonStart)
  }

  if (isLoading) return <FullPageLoader />

  const awardByUser = new Map((data?.awards ?? []).map((award) => [award.userId, award]))

  return (
    <div className="space-y-6">
      <header>
        <h2 className="text-2xl font-bold text-slate-100">Weekly Tournament</h2>
        <p className="mt-1 text-sm text-slate-400">
          Duel wins and draws decide the circuit. Win = 3 points, draw = 1. The top three
          players with a win split the prize pool when the season settles on Monday.
        </p>
      </header>

      {error && <Alert>{error}</Alert>}

      {data && (
        <>
          <div className="flex flex-wrap items-center gap-3">
            <p className="text-sm text-slate-300">
              Week of {formatSeasonDate(data.seasonStart)} – {formatSeasonDate(data.seasonEnd)}
              {data.status === 'SETTLED' ? (
                <span className="ml-2 text-xs uppercase tracking-widest text-lime-300">
                  Settled — prizes paid
                </span>
              ) : (
                <span className="ml-2 text-xs uppercase tracking-widest text-neon">Live</span>
              )}
            </p>
            <Button
              variant="secondary"
              onClick={() => showWeek(shiftSeasonStart(data.seasonStart, -7))}
            >
              Previous week
            </Button>
            {viewingPast && (
              <Button variant="secondary" onClick={() => showWeek(null)}>
                This week
              </Button>
            )}
          </div>

          {data.self ? (
            <p className="text-sm text-slate-300" aria-label="Your standing">
              Your standing:{' '}
              <span className="font-bold text-neon">#{data.self.rank}</span> of {data.totalPlayers}{' '}
              players · {data.self.points} pts ({data.self.wins}W–{data.self.losses}L–
              {data.self.draws}D)
              {data.self.prizeRank > 0 && (
                <> · in line for prize #{data.self.prizeRank}</>
              )}
            </p>
          ) : (
            <p className="text-sm text-slate-300" aria-label="Your standing">
              Unranked this season —{' '}
              <Link to="/duels" className="text-neon underline">
                win a duel
              </Link>{' '}
              to enter the circuit.
            </p>
          )}

          <section className="panel space-y-2 p-4" aria-label="Prizes">
            <h3 className="text-xs uppercase tracking-[0.3em] text-slate-500">Prizes</h3>
            {data.prizeCatalogue.map((prize) => (
              <p key={prize.rank} className="text-sm text-slate-300">
                <span className="font-bold text-slate-100">#{prize.rank}</span> —{' '}
                {prize.coins.toLocaleString()} coins · {prize.experience.toLocaleString()} XP
              </p>
            ))}
            <p className="text-xs text-slate-500">
              Paid when the season settles; equipment and skill bonuses may add more.
            </p>
          </section>

          {data.entries.length === 0 ? (
            <p className="text-sm text-slate-500">No decided duels this season yet.</p>
          ) : (
            <div className="panel overflow-x-auto p-0">
              <table className="w-full text-left text-sm">
                <thead>
                  <tr className="border-b border-slate-700/60 text-xs uppercase tracking-widest text-slate-500">
                    <th className="px-4 py-3">Rank</th>
                    <th className="px-4 py-3">Player</th>
                    <th className="px-4 py-3">Pts</th>
                    <th className="px-4 py-3">W</th>
                    <th className="px-4 py-3">L</th>
                    <th className="px-4 py-3">D</th>
                    <th className="px-4 py-3">Prize</th>
                  </tr>
                </thead>
                <tbody>
                  {data.entries.map((entry) => (
                    <StandingRow
                      key={entry.userId}
                      entry={entry}
                      isSelf={entry.userId === user?.id}
                      paidCoins={awardByUser.get(entry.userId)?.coinsAwarded}
                    />
                  ))}
                </tbody>
              </table>
            </div>
          )}

          {data.awards.length > 0 && (
            <section className="panel space-y-2 p-4" aria-label="Prizes paid">
              <h3 className="text-xs uppercase tracking-[0.3em] text-slate-500">Prizes paid</h3>
              {data.awards.map((award) => (
                <p key={award.userId} className="text-sm text-slate-300">
                  <span className="font-bold text-slate-100">#{award.prizeRank} {award.username}</span>{' '}
                  — +{award.coinsAwarded.toLocaleString()} coins · +
                  {award.experienceAwarded.toLocaleString()} XP ({award.points} pts, {award.wins}{' '}
                  wins)
                </p>
              ))}
            </section>
          )}
        </>
      )}
    </div>
  )
}

function StandingRow({
  entry,
  isSelf,
  paidCoins,
}: {
  entry: TournamentEntry
  isSelf: boolean
  paidCoins?: number
}) {
  return (
    <tr
      className={`border-b border-slate-700/40 last:border-b-0 ${
        isSelf ? 'bg-neon/10 text-slate-100' : 'text-slate-300'
      }`}
    >
      <td className="px-4 py-2.5 font-bold tabular-nums">#{entry.rank}</td>
      <td className="px-4 py-2.5 font-semibold">
        {entry.avatarEmoji && <span className="mr-1.5">{entry.avatarEmoji}</span>}
        {entry.username}
        {entry.title && (
          <span className="ml-2 text-xs font-normal text-slate-500">{entry.title}</span>
        )}
        {isSelf && (
          <span className="ml-2 text-xs uppercase tracking-widest text-neon">(you)</span>
        )}
      </td>
      <td className="px-4 py-2.5 font-bold tabular-nums">{entry.points}</td>
      <td className="px-4 py-2.5 tabular-nums">{entry.wins}</td>
      <td className="px-4 py-2.5 tabular-nums">{entry.losses}</td>
      <td className="px-4 py-2.5 tabular-nums">{entry.draws}</td>
      <td className="px-4 py-2.5 text-slate-400">
        {paidCoins !== undefined
          ? `Paid ${paidCoins.toLocaleString()}`
          : entry.prizeRank > 0
            ? `#${entry.prizeRank} prize`
            : '—'}
      </td>
    </tr>
  )
}

/** Formats a server ISO season date without timezone drift. */
function formatSeasonDate(isoDate: string): string {
  return new Date(`${isoDate}T00:00:00Z`).toLocaleDateString(undefined, {
    month: 'short',
    day: 'numeric',
    timeZone: 'UTC',
  })
}

/** Shifts a season Monday by whole weeks, staying in UTC date terms. */
function shiftSeasonStart(isoDate: string, days: number): string {
  const date = new Date(`${isoDate}T00:00:00Z`)
  date.setUTCDate(date.getUTCDate() + days)
  return date.toISOString().slice(0, 10)
}
