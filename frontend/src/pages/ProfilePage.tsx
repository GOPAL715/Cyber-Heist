import { useCallback, useEffect, useState } from 'react'
import { Alert, Button, FullPageLoader } from '@/components/ui'
import { useAuth } from '@/context/auth'
import { ApiError } from '@/services/apiClient'
import { playerService } from '@/services'
import type { FlairView, PlayerProfile } from '@/types'

/**
 * The signed-in account, exactly as the backend returns it — plus the flair
 * picker (Phase 16): titles earned through achievements and a chosen avatar.
 *
 * <p>Ownership and validity are server-derived: the picker renders what the
 * flair endpoint reports (locked titles included, greyed with their earning
 * condition), and equipping re-reads the whole state from the mutation
 * response rather than trusting a local toggle.
 */
export function ProfilePage() {
  const { authorizedRequest, isInitialising, user } = useAuth()

  const [profile, setProfile] = useState<PlayerProfile | null>(null)
  const [flair, setFlair] = useState<FlairView | null>(null)
  const [isLoading, setIsLoading] = useState(true)
  const [error, setError] = useState<string | null>(null)
  const [notice, setNotice] = useState<string | null>(null)
  const [working, setWorking] = useState<string | null>(null)

  const load = useCallback(async () => {
    try {
      setError(null)
      const [profileData, flairData] = await Promise.all([
        authorizedRequest((token) => playerService.profile(token)),
        authorizedRequest((token) => playerService.flair(token)),
      ])
      setProfile(profileData)
      setFlair(flairData)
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

      <p className="text-xs text-slate-600">
        Session details such as password hashes and tokens are never sent to the browser.
      </p>
    </div>
  )
}
