import { createContext, useContext } from 'react'
import type { AuthUser, LoginPayload, RegisterPayload } from '@/types'

export interface AuthContextValue {
  user: AuthUser | null
  isAuthenticated: boolean
  /** True while the stored session is being validated on first load. */
  isInitialising: boolean
  login: (payload: LoginPayload) => Promise<void>
  register: (payload: RegisterPayload) => Promise<void>
  logout: () => Promise<void>
  /**
   * Sends a request with a valid access token, transparently refreshing it
   * once if it has expired.
   */
  authorizedRequest: <T>(operation: (token: string) => Promise<T>) => Promise<T>
}

export const AuthContext = createContext<AuthContextValue | undefined>(undefined)

/** Access the auth state from any component below the `AuthProvider` in AuthContext.tsx. */
export function useAuth(): AuthContextValue {
  const context = useContext(AuthContext)
  if (!context) throw new Error('useAuth must be used within an AuthProvider')
  return context
}
