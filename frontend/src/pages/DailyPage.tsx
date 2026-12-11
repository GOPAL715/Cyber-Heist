import { useCallback, useEffect, useState } from 'react'
import { Link } from 'react-router-dom'
import { Alert, FullPageLoader } from '@/components/ui'
import { ProgressBar } from '@/components/game'
import { useAuth } from '@/context/auth'
import { ApiError } from '@/services/apiClient'
import { dailyService } from '@/services'
import type { DailyOverview } from '@/types/phase7'

/**
 * Today's objectives and the caller's streak.
 *
 * <p>The page reports the server's business date rather than the browser's, which
 * is the whole reason the backend has a configured timezone: a player in another
 * zone cannot roll the day over early or see a different set of objectives.
 *
 * <p>Progress is always the server's. The refresh control asks the server to
 * re-evaluate from its own counters (`POST /player/daily/evaluate`); it does not
 * compute or claim anything locally. A freshly completed objective is announced
 * using the streak-then-completion counts the two responses provide.
 */
export function DailyPage() {
  const { authorizedRequest, isInitialising } = useAuth()

  const [overview, setOverview] = useState<DailyOverview | null>(null)
  const [isLoading, setIsLoading] = useState(true)
  const [error, setError] = useState<string | null>(null)
  const [notice, setNotice] = useState<string | null>(null)
  const [isRefreshing, setIsRefreshing] = useState(false)

  const loadDaily = useCallback(async () => {
    try {
      setError(null)
      setOverview(await authorizedRequest((token) => dailyService.today(token)))
    } catch (loadError) {
      setError(
        loadError instanceof ApiError ? loadError.message : "Unable to load today's challenges.",
      )
    } finally {
      setIsLoading(false)
    }
  }, [authorizedRequest])

  useEffect(() => {
    if (isInitialising) return
    let cancelled = false

    async function load() {
      await loadDaily()
      if (!cancelled) setIsLoading(false)
    }

    void load()
    return () => {
      cancelled = true
    }
  }, [isInitialising, loadDaily])

  const handleEvaluate = useCallback(async () => {
    setNotice(null)
    setError(null)
    setIsRefreshing(true)
    try {
      const before = overview?.challenges.filter((c) => c.completed).length ?? 0
      const updated = await authorizedRequest((token) => dailyService.evaluate(token))
      const after = updated.challenges.filter((c) => c.completed).length
      setOverview(updated)
      setNotice(
        after > before
          ? `Progress recorded: ${after - before} objective${after - before === 1 ? '' : 's'} completed.`
          : 'Checked. No new objectives completed yet.',
      )
    } catch (evalError) {
      setError(evalError instanceof ApiError ? evalError.message : 'Unable to refresh right now.')
    } finally {
      setIsRefreshing(false)
    }
  }, [authorizedRequest, overview])

  if (isLoading) return <FullPageLoader />
  if (error && !overview) {
    return <div className='py-8'><Alert>{error}</Alert></div>
  }

  if (!overview) {
    return <div className='py-8'><Alert>No daily data available.</Alert></div>
  }

  const totalCompleted = overview.challenges.filter((c) => c.completed).length
  const total = overview.challenges.length

  return (
    <div className='space-y-8'>
      <section>
        <div className='flex flex-wrap items-center justify-between gap-4'>
          <div>
            <h2 className='text-2xl font-bold text-slate-100'>Daily</h2>
            <p className='mt-1 text-sm text-slate-400'>
              Business date: {overview.date} &middot; {totalCompleted} of {total} completed
            </p>
          </div>
          <div className='flex items-center gap-2'>
            <span className='inline-flex items-center gap-1 px-3 py-1.5 rounded bg-neon/10 text-xs font-semibold text-neon'>
              <span aria-hidden='true'>&#128293;</span> {overview.streak.current} day
              {overview.streak.current === 1 ? ' streak' : ' streaks'}
            </span>
            <span className='text-sm text-slate-400'>Longest: {overview.streak.longest}</span>
          </div>
        </div>
      </section>

      {notice && <Alert variant='success'>{notice}</Alert>}

      {error && <div className='py-2'><Alert>{error}</Alert></div>}

      <section className='panel'>
        <div className='flex items-center justify-between mb-4'>
          <h3 className='text-sm font-bold uppercase tracking-wider text-slate-500'>
            Today's objectives
          </h3>
          <Link to='/achievements' className='text-sm text-neon hover:underline'>
            View achievements
          </Link>
        </div>

        <div className='space-y-4'>
          {overview.challenges.map((challenge) => (
            <div key={`${challenge.code}-${challenge.prestigeLevel ?? 0}`} className='flex items-start gap-4'>
              <div className={'inline-flex items-center justify-center w-8 h-8 rounded-full text-sm font-bold ' + (challenge.completed ? 'bg-emerald-400/20 text-emerald-400' : 'bg-slate-700/50 text-slate-400')}>
                {challenge.completed ? <span aria-hidden='true'>&#10003;</span> : challenge.progress}
              </div>
              <div className='flex-1 min-w-0'>
                <div className='flex flex-wrap items-center justify-between gap-2 mb-1'>
                  <h4 className={'font-semibold text-slate-100 ' + (challenge.completed ? 'text-emerald-400' : '')}>
                    {challenge.title}
                  </h4>
                  {(challenge.prestigeLevel ?? 0) > 0 && (
                    <span className='text-xs font-semibold text-amber-300'>
                      PRESTIGE {challenge.prestigeLevel}
                    </span>
                  )}
                  {challenge.completed && (
                    <span className='text-xs font-semibold text-emerald-400'>
                      COMPLETED
                    </span>
                  )}
                </div>
                <p className='text-sm text-slate-400'>{challenge.description}</p>
                <div className='mt-2'>
                  <ProgressBar
                    value={challenge.progress}
                    max={challenge.requirement}
                    label={`${challenge.progress} / ${challenge.requirement}`}
                  />
                </div>
                {(challenge.reward.experience > 0 || challenge.reward.coins > 0) && (
                  <p className='mt-2 text-xs text-slate-500'>
                    {challenge.reward.experience > 0 && (
                      <span className='font-semibold'>+{challenge.reward.experience} XP</span>
                    )}
                    {challenge.reward.experience > 0 && challenge.reward.coins > 0 && (
                      <span className='mx-1'>&middot;</span>
                    )}
                    {challenge.reward.coins > 0 && (
                      <span className='font-semibold'>+{challenge.reward.coins} coins</span>
                    )}
                  </p>
                )}
              </div>
            </div>
          ))}
        </div>
      </section>

      <section className='panel'>
        <h3 className='text-sm font-bold uppercase tracking-wider text-slate-500 mb-4'>
          Streak
        </h3>
        <div className='grid gap-4 sm:grid-cols-2'>
          <div className='text-center p-4 rounded border border-slate-700/40 bg-slate-800/30'>
            <p className='text-3xl font-bold text-neon'>{overview.streak.current}</p>
            <p className='text-xs text-slate-500 mt-1'>Current streak</p>
          </div>
          <div className='text-center p-4 rounded border border-slate-700/40 bg-slate-800/30'>
            <p className='text-3xl font-bold text-slate-100'>{overview.streak.longest}</p>
            <p className='text-xs text-slate-500 mt-1'>Longest streak</p>
          </div>
        </div>
        {overview.streak.milestones.length > 0 && (
          <div className='mt-4 flex flex-wrap gap-3'>
            {overview.streak.milestones.map((milestone) => (
              <span
                key={milestone.days}
                className={'inline-flex items-center gap-2 px-3 py-1.5 rounded border text-xs font-semibold ' + (milestone.claimed ? 'border-emerald-400/30 bg-emerald-400/10 text-emerald-400' : 'border-slate-700/40 bg-slate-800/30 text-slate-400')}
              >
                {milestone.days}-day
                <span className='text-slate-500'>
                  +{milestone.reward.experience} XP
                  {milestone.reward.coins > 0 ? ` / +${milestone.reward.coins} coins` : ''}
                </span>
                {milestone.claimed ? <span aria-hidden='true'>&#10003;</span> : null}
              </span>
            ))}
          </div>
        )}
      </section>

      <div className='flex justify-center'>
        <button
          onClick={() => void handleEvaluate()}
          disabled={isRefreshing}
          className='inline-flex items-center gap-2 px-5 py-3 rounded border border-neon/30 bg-neon/5 text-sm font-semibold text-neon transition-colors hover:bg-neon/10 disabled:cursor-not-allowed disabled:opacity-50'
        >
          {isRefreshing ? 'Refreshing…' : 'Refresh progress'}
        </button>
      </div>
    </div>
  )
}
