import { create } from 'zustand'
import type { AuthUser } from '../types/auth.types'

export type LensMode = 'executive' | 'tycoon'
export type AuthStatus = 'initializing' | 'authenticated' | 'unauthenticated'

interface AppState {
  lensMode: LensMode
  accessToken: string | null
  user: AuthUser | null
  authStatus: AuthStatus
  setLensMode: (mode: LensMode) => void
  toggleLensMode: () => void
  setAccessToken: (token: string | null) => void
  setSession: (token: string, user: AuthUser) => void
  clearSession: () => void
  setAuthStatus: (status: AuthStatus) => void
}

export const useAppStore = create<AppState>((set) => ({
  lensMode: 'executive',
  accessToken: null,
  user: null,
  authStatus: 'initializing',
  setLensMode: (lensMode) => set({ lensMode }),
  toggleLensMode: () =>
    set((state) => ({
      lensMode: state.lensMode === 'executive' ? 'tycoon' : 'executive',
    })),
  setAccessToken: (accessToken) => set({ accessToken }),
  setSession: (accessToken, user) =>
    set({
      accessToken,
      user,
      authStatus: 'authenticated',
    }),
  clearSession: () =>
    set({
      accessToken: null,
      user: null,
      authStatus: 'unauthenticated',
    }),
  setAuthStatus: (authStatus) => set({ authStatus }),
}))
