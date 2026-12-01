import { create } from 'zustand'

export type LensMode = 'executive' | 'tycoon'

interface AppState {
  lensMode: LensMode
  accessToken: string | null
  setLensMode: (mode: LensMode) => void
  toggleLensMode: () => void
  setAccessToken: (token: string | null) => void
}

export const useAppStore = create<AppState>((set) => ({
  lensMode: 'executive',
  accessToken: null,
  setLensMode: (lensMode) => set({ lensMode }),
  toggleLensMode: () =>
    set((state) => ({
      lensMode: state.lensMode === 'executive' ? 'tycoon' : 'executive',
    })),
  setAccessToken: (accessToken) => set({ accessToken }),
}))
