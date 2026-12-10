import type { AuthState } from '@/types'

const STORAGE_KEY = 'cyber-heist.auth'

/**
 * Persisted session, so a page refresh does not sign the player out.
 *
 * <p>Only the short-lived access token is stored here. The refresh token —
 * the credential that actually matters — lives exclusively in an HttpOnly
 * cookie set by the server: JavaScript cannot read it (so an XSS flaw cannot
 * exfiltrate a stealable long-lived token), the browser presents it
 * automatically on refresh/logout, and the server revokes it on logout. The
 * backend enforces all real authorization, so the stored access token is a
 * convenience, not a security boundary.
 */
export function loadSession(): AuthState | null {
  try {
    const raw = window.localStorage.getItem(STORAGE_KEY)
    if (!raw) return null

    const parsed = JSON.parse(raw) as AuthState
    if (!parsed?.accessToken || !parsed?.user?.id) {
      return null
    }
    return parsed
  } catch {
    // Corrupt or unavailable storage must not break the app.
    return null
  }
}

export function saveSession(state: AuthState): void {
  try {
    window.localStorage.setItem(STORAGE_KEY, JSON.stringify(state))
  } catch {
    // Storage may be disabled; the session then lasts until reload.
  }
}

export function clearSession(): void {
  try {
    window.localStorage.removeItem(STORAGE_KEY)
  } catch {
    // Nothing to do.
  }
}