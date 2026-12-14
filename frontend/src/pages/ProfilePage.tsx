import { useCallback, useEffect, useState } from 'react'
import { useNavigate } from 'react-router-dom'
import { Alert, Button, FullPageLoader, TextField } from '@/components/ui'
import { useAuth } from '@/context/auth'
import { ApiError } from '@/services/apiClient'
import { playerService, tournamentService } from '@/services'
import type { FlairView, PlayerProfile, TournamentHistoryEntry } from '@/types'

/**
 * The signed-in account, exactly as the backend returns it — plus the flair
 * picker (Phase 16): titles earned through achievements and a chosen avatar,
 * and the caller's tournament season history (Phase 22).
 *
 * <p>Ownership and validity are server-derived: the picker renders what the
 * flair endpoint reports (locked titles included, greyed with their earning
 * condition), and equipping re-reads the whole state from the mutation
 * response rather than trusting a local toggle.
 */
export function ProfilePage() {
  const { authorizedRequest, isInitialising, user, logout } = useAuth()
  const navigate = useNavigate()

  const [profile, setProfile] = useState<PlayerProfile | null>(null)
  const [flair, setFlair] = useState<FlairView | null>(null)
  const [history, setHistory] = useState<TournamentHistoryEntry[] | null>(null)
  const [isLoading, setIsLoading] = useState(true)
  const [error, setError] = useState<string | null>(null)
  const [notice, setNotice] = useState<string | null>(null)
  const [working, setWorking] = useState<string | null>(null)
  const [deletePassword, setDeletePassword] = useState('')
  const [deleteArmed, setDeleteArmed] = useState(false)

  const load = useCallback(async () => {
    try {
      setError(null)
      const [profileData, flairData, historyData] = await Promise.all([
        authorizedRequest((token) => playerService.profile(token)),
        authorizedRequest((token) => playerService.flair(token)),
        authorizedRequest((token) => tournamentService.history(token)),
      ])
      setProfile(profileData)
      setFlair(flairData)
      setHistory(historyData)
    } catch (loadError) {
      setError(
        loadError instanceof ApiError ? loadError.message : 'Unable to load your profile right now.',
      )
    } finally {
      setIsLoading(false)
    }
  }, [authorizedRequest])

  useEffect(() => {
    if (isInitialising) return
    let cancelled = false

    async function fetchProfile() {
      await load()
      if (!cancelled) setIsLoading(false)
    }

    void fetchProfile()
    return () => {
      cancelled = true
    }
  }, [isInitialising, load])

  async function act(workingKey: string, action: () => Promise<FlairView>, failure: string) {
    setWorking(workingKey)
    setError(null)
    setNotice(null)
    try {
      const result = await action()
      setFlair(result)
      const refreshed = await authorizedRequest((token) => playerService.profile(token))
      setProfile(refreshed)
    } catch (actionError) {
      setError(actionError instanceof ApiError ? actionError.message : failure)
    } finally {
      setWorking(null)
    }
  }

  function handleEquipTitle(code: string, name: string) {
    void act(
      code,
      async () => {
        const result = await authorizedRequest((token) => playerService.equipTitle(token, code))
        setNotice(`Now wearing: ${name}.`)
        return result
      },
      'That title could not be equipped.',
    )
  }

  function handleClearTitle() {
    void act(
      'clear-title',
      async () => {
        const result = await authorizedRequest((token) => playerService.clearTitle(token))
        setNotice('Title cleared.')
        return result
      },
      'That title could not be cleared.',
    )
  }

  function handleSetAvatar(emoji: string) {
    void act(
      `avatar:${emoji}`,
      async () => {
        const result = await authorizedRequest((token) => playerService.setAvatar(token, emoji))
        setNotice('Avatar updated.')
        return result
      },
      'That avatar could not be set.',
    )
  }

  function handleClearAvatar() {
    void act(
      'clear-avatar',
      async () => {
        const result = await authorizedRequest((token) => playerService.clearAvatar(token))
        setNotice('Avatar cleared.')
        return result
      },
      'That avatar could not be cleared.',
    )
  }

  /** Permanent account deletion (Phase 129): arm first, then password-confirm. */
  async function handleDeleteAccount() {
    if (!deleteArmed) {
      setDeleteArmed(true)
      return
    }
    setWorking('delete-account')
    setError(null)
    try {
      await authorizedRequest((token) => playerService.deleteAccount(token, deletePassword))
      await logout()
      navigate('/register', { replace: true })
    } catch (deleteError) {
      setError(deleteError instanceof ApiError ? deleteError.message : 'That account could not be deleted.')
      setWorking(null)
      setDeleteArmed(false)
    }
  }

  if (isInitialising || isLoading) return <FullPageLoader />
  if (!user) return <Alert>You are not signed in.</Alert>

  return (
    <div className="space-y-6">
      <h2 className="text-2xl font-bold text-slate-100">Profile</h2>

      {error && <Alert>{error}</Alert>}
      {notice && <Alert variant="success">{notice}</Alert>}

      <dl className="panel divide-y divide-slate-700/60">
        {[
          { label: 'Alias', value: user.username },
          { label: 'Email', value: user.email },
          { label: 'Role', value: user.role },
          ...(profile?.titleName
            ? [{ label: 'Title', value: `${profile.avatarEmoji ?? ''} ${profile.titleName}`.trim() }]
            : []),
          ...(profile?.avatarEmoji
            ? [{ label: 'Avatar', value: profile.avatarEmoji }]
            : []),
          { label: 'User ID', value: user.id },
        ].map((row) => (
          <div key={row.label} className="flex items-center justify-between px-5 py-3.5">
            <dt className="text-xs uppercase tracking-widest text-slate-500">{row.label}</dt>
            <dd className="break-all text-sm text-slate-200">{row.value}</dd>
          </div>
        ))}
      </dl>

      {flair && (
        <>
          <section className="space-y-3" aria-label="Titles">
            <div className="flex items-center gap-3">
              <h3 className="text-xs uppercase tracking-[0.3em] text-slate-500">
                Titles ({flair.titles.filter((title) => title.owned).length} earned)
              </h3>
              {flair.currentTitleCode && (
                <Button variant="secondary" onClick={handleClearTitle} isLoading={working === 'clear-title'}>
                  Clear title
                </Button>
              )}
            </div>
            {flair.titles.map((title) => (
              <article
                key={title.code}
                className="panel flex items-center justify-between gap-3 p-4"
                aria-label={title.name}
              >
                <div>
                  <p className={`text-sm font-semibold ${title.owned ? 'text-slate-100' : 'text-slate-500'}`}>
                    {title.name}
                    {title.equipped && (
                      <span className="ml-2 rounded border border-lime-400/40 bg-lime-400/10 px-1.5 py-0.5 text-[0.6rem] font-semibold uppercase tracking-widest text-lime-300">
                        Worn
                      </span>
                    )}
                  </p>
                  <p className="text-xs text-slate-400">{title.description}</p>
                </div>
                {title.owned && !title.equipped && (
                  <Button
                    variant="secondary"
                    onClick={() => handleEquipTitle(title.code, title.name)}
                    isLoading={working === title.code}
                  >
                    Equip
                  </Button>
                )}
                {!title.owned && (
                  <span className="shrink-0 text-xs uppercase tracking-widest text-slate-500">Locked</span>
                )}
              </article>
            ))}
          </section>

          <section className="space-y-3" aria-label="Avatar">
            <div className="flex items-center gap-3">
              <h3 className="text-xs uppercase tracking-[0.3em] text-slate-500">Avatar</h3>
              {flair.currentAvatarEmoji && (
                <Button variant="secondary" onClick={handleClearAvatar} isLoading={working === 'clear-avatar'}>
                  Clear avatar
                </Button>
              )}
            </div>
            <div className="flex flex-wrap gap-2">
              {flair.avatarOptions.map((emoji) => (
                <button
                  key={emoji}
                  type="button"
                  aria-label={`Avatar ${emoji}`}
                  aria-pressed={flair.currentAvatarEmoji === emoji}
                  disabled={working !== null}
                  onClick={() => handleSetAvatar(emoji)}
                  className={`rounded-lg border px-3 py-2 text-xl transition-colors ${
                    flair.currentAvatarEmoji === emoji
                      ? 'border-neon bg-neon/15'
                      : 'border-slate-700 bg-slate-800/60 hover:border-cyan-500/50'
                  }`}
                >
                  {emoji}
                </button>
              ))}
            </div>
          </section>
        </>
      )}

      {history !== null && (
        <section className="space-y-3" aria-label="Tournament history">
          <h3 className="text-xs uppercase tracking-[0.3em] text-slate-500">
            Tournament history ({history.length})
          </h3>
          {history.length === 0 ? (
            <p className="text-sm text-slate-500">
              No tournament seasons yet — win a duel to enter the circuit.
            </p>
          ) : (
            history.map((entry) => (
              <article
                key={entry.seasonStart}
                className="panel flex items-center justify-between gap-3 p-4"
                aria-label={`Week of ${entry.seasonStart}`}
              >
                <div>
                  <p className="text-sm font-semibold text-slate-100">
                    Week of {formatSeasonDate(entry.seasonStart)}{' '}
                    <span className="text-neon">#{entry.rank}</span>
                  </p>
                  <p className="text-xs text-slate-400">
                    {entry.points} pts ({entry.wins}W–{entry.losses}L–{entry.draws}D) ·{' '}
                    {entry.played} played
                  </p>
                </div>
                <p className="shrink-0 text-sm text-slate-300">
                  {entry.prizeCoinsAwarded !== undefined
                    ? `+${entry.prizeCoinsAwarded.toLocaleString()} coins · +${(entry.prizeExperienceAwarded ?? 0).toLocaleString()} XP`
                    : entry.status === 'LIVE' && entry.prizeRank > 0
                      ? `In line for prize #${entry.prizeRank}`
                      : entry.status === 'LIVE'
                        ? 'Live'
                        : '—'}
                </p>
              </article>
            ))
          )}
        </section>
      )}

      <section className="panel space-y-3 border-red-500/30 p-5" aria-label="Delete account">
        <h3 className="text-xs uppercase tracking-[0.3em] text-red-400">Delete account</h3>
        <p className="text-sm text-slate-400">
          Permanently deletes your account, progress, inventory and achievements. This cannot be
          undone, and you will be signed out everywhere.
        </p>
        {deleteArmed ? (
          <>
            <TextField
              label="Confirm your password"
              type="password"
              name="delete-password"
              autoComplete="current-password"
              value={deletePassword}
              onChange={(event) => setDeletePassword(event.target.value)}
              placeholder="Your password"
            />
            <div className="flex flex-wrap gap-2">
              <Button
                onClick={() => void handleDeleteAccount()}
                isLoading={working === 'delete-account'}
                disabled={deletePassword.length === 0}
              >
                Permanently delete my account
              </Button>
              <Button
                variant="secondary"
                onClick={() => {
                  setDeleteArmed(false)
                  setDeletePassword('')
                }}
              >
                Keep my account
              </Button>
            </div>
          </>
        ) : (
          <Button variant="secondary" onClick={() => void handleDeleteAccount()}>
            Delete account…
          </Button>
        )}
      </section>

      <p className="text-xs text-slate-600">
        Session details such as password hashes and tokens are never sent to the browser.
      </p>
    </div>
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
