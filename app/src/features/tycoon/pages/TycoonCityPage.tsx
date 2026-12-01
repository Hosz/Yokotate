import { useEffect, useRef } from 'react'
import { CityStage } from '../engine/CityStage'

export default function TycoonCityPage() {
  const containerRef = useRef<HTMLDivElement | null>(null)

  useEffect(() => {
    const container = containerRef.current
    if (!container) return

    const stage = new CityStage()
    void stage.mount(container)

    return () => {
      stage.destroy()
    }
  }, [])

  return (
    <section className="relative h-[calc(100vh-4rem)] w-full overflow-hidden">
      <div ref={containerRef} className="h-full w-full" />
      <div className="pointer-events-none absolute top-4 left-4 rounded-lg border border-slate-700/80 bg-slate-900/85 px-4 py-2 text-xs text-slate-200 backdrop-blur">
        Modo Tycoon · Distrito Tóquio (PixiJS WebGL)
      </div>
    </section>
  )
}
