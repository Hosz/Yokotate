import { Building2, LineChart } from 'lucide-react'
import { useAppStore } from '../store/useAppStore'

export function DualLensToggle() {
  const { lensMode, setLensMode } = useAppStore()

  return (
    <div
      role="group"
      aria-label="Alternador de Interface Dual-Lens"
      className="inline-flex rounded-lg border border-slate-800 bg-slate-900 p-1"
    >
      <button
        type="button"
        onClick={() => setLensMode('executive')}
        className={`inline-flex items-center gap-2 rounded-md px-3 py-1.5 text-sm font-medium transition ${
          lensMode === 'executive'
            ? 'bg-emerald-500 text-slate-950'
            : 'text-slate-300 hover:text-white'
        }`}
      >
        <LineChart className="h-4 w-4" />
        Modo Executivo
      </button>
      <button
        type="button"
        onClick={() => setLensMode('tycoon')}
        className={`inline-flex items-center gap-2 rounded-md px-3 py-1.5 text-sm font-medium transition ${
          lensMode === 'tycoon'
            ? 'bg-amber-400 text-slate-950'
            : 'text-slate-300 hover:text-white'
        }`}
      >
        <Building2 className="h-4 w-4" />
        Modo Tycoon
      </button>
    </div>
  )
}
