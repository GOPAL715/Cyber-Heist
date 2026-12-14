import { useCallback, useEffect, useRef, useState } from 'react'
import { Link } from 'react-router-dom'
import { Alert, FullPageLoader } from '@/components/ui'
import { ProgressBar, StatCard } from '@/components/game'
import { EnergyMeter } from '@/components/puzzle'
import { MissionBoard } from '@/components/MissionBoard'
import { LoadoutPanel } from '@/components/equipment'
import { DifficultyBadge } from '@/components/bosses'
import { availabilityLabel } from '@/components/bossConstants'
import { useAuth } from '@/context/auth'
import { ApiError } from '@/services/apiClient'
import { bossService, equipmentService, playerService, achievementService, dailyService } from '@/services'
import { registerPushNotifications, scheduleStreakReminder } from '@/services/native'
import type { Boss, EquipmentLoadout, MasteryOverview, PlayerProfile } from '@/types'
import type { Achievement, DailyOverview } from '@/types/phase7'

export function DashboardPage() {
  const { user, authorizedRequest, isInitialising } = useAuth()

  const [profile, setProfile] = useState<PlayerProfile | null>(null)
  const [loadout, setLoadout] = useState<EquipmentLoadout | null>(null)
  const [nextBoss, setNextBoss] = useState<Boss | null>(null)
  const [achievements, setAchievements] = useState<Achievement[]>([])
  const [daily, setDaily] = useState<DailyOverview | null>(null)
  const [mastery, setMastery] = useState<MasteryOverview | null>(null)
  const pushRegistered = useRef(false)
  const [isLoading, setIsLoading] = useState(true)
  const [error, setError] = useState<string | null>(null)

  const loadPlayer = useCallback(async () => {
    try {
      const [profileData, loadoutData, bossList, achievementsData, dailyData] = await Promise.all([
        authorizedRequest((token) => playerService.profile(token)),
        authorizedRequest((token) => equipmentService.loadout(token)),
        authorizedRequest((token) => bossService.list(token)),
        authorizedRequest((token) => achievementService.list(token)),
        authorizedRequest((token) => dailyService.today(token)),
      ])
      setProfile(profileData)
      setLoadout(loadoutData)
      setNextBoss(bossList.find((boss) => boss.canStart) ?? null)
      setAchievements(achievementsData)
      setDaily(dailyData)
    } catch (loadError) {
      setError(loadError instanceof ApiError ? loadError.message : 'Unable to load your profile.')
    }
  }, [authorizedRequest])

  useEffect(() => {
    if (isInitialising) return
    let cancelled = false
    async function load() {
      await loadPlayer()
      if (!cancelled) setIsLoading(false)
    }
    void load()
    return () => {
      cancelled = true
    }
  }, [isInitialising, loadPlayer])

  // Mastery is advisory, not load-bearing: fetch it separately so a failure
  // there can never blank the dashboard (Phase 123).
  useEffect(() => {
    if (isInitialising) return
    let cancelled = false
    authorizedRequest((token) => playerService.mastery(token))
      .then((data) => {
        if (!cancelled) setMastery(data)
      })
      .catch(() => {
        if (!cancelled) setMastery(null)
      })
    return () => {
      cancelled = true
    }
  }, [isInitialising, authorizedRequest])

  // Push registration + streak reminder (Phase 128): native-only helpers
  // that no-op on web; registration is attempted once per dashboard mount
  // after the profile exists, and failures are silent by design.
  useEffect(() => {
    if (!profile || pushRegistered.current) return
    pushRegistered.current = true
    void registerPushNotifications(async (deviceToken, platform) => {
      await authorizedRequest((token) => playerService.registerDevice(token, deviceToken, platform))
    })
  }, [profile, authorizedRequest])

  useEffect(() => {
    if (daily) void scheduleStreakReminder(daily.streak.current)
  }, [daily])

  if (isLoading) return <FullPageLoader />
  if (error || !profile) {
    return <div className='py-8'><Alert>{error ?? 'Profile unavailable.'}</Alert></div>
  }

  const unlockedAchievements = achievements.filter((a) => a.unlocked)

  return (
    <div className='space-y-8'>
      <section>
        <h2 className='text-2xl font-bold text-slate-100'>
          Welcome back, <span className='neon-text'>{profile.displayName}</span>
        </h2>
        <p className='mt-1 text-sm text-slate-400'>
          Signed in as {user?.email} as {user?.role}
        </p>
      </section>

      <section className='panel p-6' aria-label='Player progress'>
        <div className='mb-6 flex flex-wrap items-center gap-6'>
          <div>
            <p className='text-xs uppercase tracking-widest text-slate-400'>Level</p>
            <p className='neon-text text-4xl font-bold'>{profile.level}</p>
          </div>

          <div className='min-w-[220px] flex-1'>
            <ProgressBar
              value={profile.xpIntoLevel}
              max={profile.xpForNextLevel}
              label='XP'
            />
          </div>

          <StatCard
            label='Coins'
            value={profile.coins}
            accent='neon'
            icon='\uD83D\uDCB0'
          />

          <StatCard
            label='Skill Points'
            value={profile.skillPoints}
            accent='neon'
            icon='\u2728'
          />

          <EnergyMeter
            energy={profile.energy}
            maximum={profile.energyMaximum}
            regenerationEnabled={profile.energyRegenerationEnabled}
            regenerationAmount={profile.energyRegenerationAmount}
            regenerationIntervalSeconds={profile.energyRegenerationIntervalSeconds}
            nextRegenerationAt={profile.nextEnergyAt}
          />
        </div>
      </section>

      <MissionBoard onPlayerUpdated={loadPlayer} />

      {loadout && <LoadoutPanel loadout={loadout} compact />}

      <section className='space-y-4'>
        <h3 className='text-xs uppercase tracking-[0.3em] text-slate-500'>Progression</h3>
        <div className='grid gap-4 sm:grid-cols-3'>
          <Link to='/shop' className='panel p-4 transition-colors hover:border-neon/40'>
            <p className='text-sm font-bold uppercase tracking-wider text-neon'>Visit the shop</p>
            <p className='mt-1 text-xs text-slate-400'>
              Spend coins on devices, processors and security suites.
            </p>
          </Link>

          <Link to='/inventory' className='panel p-4 transition-colors hover:border-neon/40'>
            <p className='text-sm font-bold uppercase tracking-wider text-neon'>
              Open your inventory
            </p>
            <p className='mt-1 text-xs text-slate-400'>
              Equip what you own and manage your loadout.
            </p>
          </Link>

          <Link to='/skills' className='panel p-4 transition-colors hover:border-neon/40'>
            <p className='text-sm font-bold uppercase tracking-wider text-neon'>
              Spend your skill points
            </p>
            <p className='mt-1 text-xs text-slate-400'>
              You have {profile.skillPoints} point{profile.skillPoints === 1 ? '' : 's'} to
              invest in the tree.
            </p>
          </Link>
        </div>
      </section>

      <section className='space-y-4'>
        <h3 className='text-xs uppercase tracking-[0.3em] text-slate-500'>Next boss</h3>
        {nextBoss ? (
          <Link to='/bosses' className='panel block p-4 transition-colors hover:border-magenta/40'>
            <div className='flex flex-wrap items-center justify-between gap-3'>
              <div className='flex items-center gap-3'>
                <DifficultyBadge difficulty={nextBoss.difficulty} />
                <span className='text-sm font-bold uppercase tracking-wider text-slate-100'>
                  {nextBoss.name}
                </span>
              </div>
              <span className='text-xs uppercase tracking-widest text-slate-500'>
                {availabilityLabel(nextBoss.availability)}
              </span>
            </div>
            <p className='mt-1 text-xs text-slate-400'>
              {nextBoss.stageCount} stages &middot; entry {nextBoss.energyCost} energy &middot; requires level{' '}
              {nextBoss.requiredLevel}
            </p>
          </Link>
        ) : (
          <Link to='/bosses' className='panel block p-4 transition-colors hover:border-magenta/40'>
            <p className='text-sm font-bold uppercase tracking-wider text-magenta'>View bosses</p>
            <p className='mt-1 text-xs text-slate-400'>
              Five targets are waiting on the network.
            </p>
          </Link>
        )}
      </section>

      <section className='panel p-6' aria-label='Daily challenges'>
        <div className='flex flex-wrap items-center justify-between gap-4 mb-4'>
          <h3 className='text-sm font-bold uppercase tracking-wider text-slate-500'>
            Daily challenges
          </h3>
          <Link to='/daily' className='text-sm font-semibold text-neon hover:underline'>
            View all
          </Link>
        </div>
        <div className='flex items-center justify-between mb-3'>
          <p className='text-sm text-slate-400'>
            {daily
              ? `${daily.challenges.filter((c) => c.completed).length} of ${daily.challenges.length} completed today`
              : 'Visit the daily page to see today\u2019s challenges.'}
          </p>
          {daily && (
            <p className='text-sm text-slate-400'>
              <span aria-hidden='true'>&#128293;</span> {daily.streak.current} day
              {daily.streak.current === 1 ? ' streak' : ' streaks'}
            </p>
          )}
        </div>
        {daily && (
          <div className='space-y-2'>
            {daily.challenges.map((challenge) => (
              <div key={`${challenge.code}-${challenge.prestigeLevel ?? 0}`} className='flex items-center justify-between gap-3'>
                <span className={'text-sm ' + (challenge.completed ? 'text-emerald-400' : 'text-slate-300')}>
                  {challenge.completed ? '\u2713 ' : ''}
                  {challenge.title}
                </span>
                <span className='text-xs text-slate-500'>
                  {challenge.progress} / {challenge.requirement}
                </span>
              </div>
            ))}
          </div>
        )}
      </section>

      {mastery && (
        <section className='panel p-6' aria-label='Mastery'>
          <div className='flex flex-wrap items-center justify-between mb-4'>
            <h3 className='text-sm font-bold uppercase tracking-wider text-slate-500'>
              Mastery
            </h3>
            <span className='text-sm text-slate-400'>
              Overall <span className='font-bold text-neon'>{mastery.overallMastery}%</span>
            </span>
          </div>
          {mastery.attemptedFamilies === 0 ? (
            <p className='text-sm text-slate-400'>
              Play missions to build your mastery map — your weakest families surface here first.
            </p>
          ) : (
            <div className='space-y-3'>
              {mastery.families
                .filter((family) => family.attempts > 0)
                .slice(0, 5)
                .map((family) => (
                  <div key={family.type} className='flex flex-wrap items-center gap-3'>
                    <span className='w-36 shrink-0 text-sm text-slate-200'>{family.label}</span>
                    <div className='min-w-[140px] flex-1'>
                      <ProgressBar value={family.mastery} max={100} label={`${family.mastery}%`} />
                    </div>
                    <span className='text-xs text-slate-500'>{family.recommendedDifficulty}</span>
                    <Link className='text-xs font-semibold text-neon hover:underline' to='/missions'>
                      Practice
                    </Link>
                  </div>
                ))}
            </div>
          )}
        </section>
      )}

      <section className='panel p-6' aria-label='Achievements'>
        <div className='flex flex-wrap items-center justify-between gap-4 mb-4'>
          <h3 className='text-sm font-bold uppercase tracking-wider text-slate-500'>
            Achievements
          </h3>
          <Link to='/achievements' className='text-sm font-semibold text-neon hover:underline'>
            View all
          </Link>
        </div>
        <div className='flex items-center justify-between mb-3'>
          <p className='text-sm text-slate-400'>
            {unlockedAchievements.length} of {achievements.length} milestones earned
          </p>
        </div>
        {/* 2x2 on phones, four-across on desktop: a plain flex row cannot
            shrink its cards below content and widened the page (Phase 126). */}
        <div className='grid grid-cols-2 gap-2 lg:grid-cols-4'>
          {achievements.slice(0, 4).map((achievement) => (
            <div key={achievement.code} className='flex items-center gap-2 p-2 rounded border border-slate-700/40 bg-slate-800/30'>
              <span className='text-lg' aria-hidden='true'>
                {achievement.icon}
              </span>
              <div className='flex-1 min-w-0'>
                <p className='text-xs font-semibold text-slate-100 truncate'>
                  {achievement.name}
                </p>
                <p className={'text-xs ' + (achievement.unlocked ? 'text-emerald-400' : 'text-slate-500')}>
                  {achievement.unlocked ? '\u2713 Unlocked' : '\uD83D\uDD12 Locked'}
                </p>
              </div>
            </div>
          ))}
        </div>
      </section>
    </div>
  )
}
