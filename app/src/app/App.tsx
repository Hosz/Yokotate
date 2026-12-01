import { Suspense, lazy } from 'react'
import { ExecutiveDashboardPage } from '../features/executive/pages/ExecutiveDashboardPage'
import { DualLensToggle } from '../shared/components/DualLensToggle'
import { useAppStore } from '../shared/store/useAppStore'

// RNF07: Modo Tycoon (PixiJS + WebGL + sprites) carregado apenas sob demanda
const TycoonCityPage = lazy(() => import('../features/tycoon/pages/TycoonCityPage'))

export function App() {
  const lensMode = useAppStore((state) => state.lensMode)

  return (
    <div className="min-h-screen bg-slate-950 text-slate-100">
      <header className="flex h-16 items-center justify-between border-b border-slate-800 px-6">
        <div className="flex items-center gap-3">
          <span className="text-lg font-bold tracking-tight text-white">LootFlow</span>
          <span className="rounded bg-slate-800 px-2 py-0.5 text-xs text-slate-300">
            Yokotate
          </span>
        </div>
        <DualLensToggle />
      </header>

      <main>
        {lensMode === 'executive' ? (
          <ExecutiveDashboardPage />
        ) : (
          <Suspense
            fallback={
              <div className="flex h-[calc(100vh-4rem)] items-center justify-center text-sm text-slate-400">
                Carregando Distrito Tóquio...
              </div>
            }
          >
            <TycoonCityPage />
          </Suspense>
        )}
      </main>
    </div>
  )
}
