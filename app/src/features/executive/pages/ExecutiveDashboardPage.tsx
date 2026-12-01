/**
 * RNF07: Modo Executivo (Cockpit Financeiro).
 * Renderizado exclusivamente com elementos HTML/DOM nativos, sem instâncias de Canvas, WebGL ou tilesets.
 */
export function ExecutiveDashboardPage() {
  return (
    <section className="mx-auto max-w-6xl space-y-6 p-6">
      <div className="grid gap-4 md:grid-cols-3">
        <article className="rounded-xl border border-slate-800 bg-slate-900 p-5">
          <h2 className="text-xs font-semibold tracking-wider text-slate-400 uppercase">
            Presente · Poder de Compra Diário
          </h2>
          <p className="mt-2 text-3xl font-bold text-emerald-400">R$ 0,00</p>
          <p className="mt-1 text-sm text-slate-400">
            Cálculo dinâmico por dias úteis restantes no ciclo
          </p>
        </article>

        <article className="rounded-xl border border-slate-800 bg-slate-900 p-5">
          <h2 className="text-xs font-semibold tracking-wider text-slate-400 uppercase">
            Futuro · Radar de Vencimentos
          </h2>
          <p className="mt-2 text-3xl font-bold text-slate-100">15 / 30 / 60 dias</p>
          <p className="mt-1 text-sm text-slate-400">
            Parcelas futuras e projeção de fechamento
          </p>
        </article>

        <article className="rounded-xl border border-slate-800 bg-slate-900 p-5">
          <h2 className="text-xs font-semibold tracking-wider text-slate-400 uppercase">
            Passado · Realizado vs. Orçado
          </h2>
          <p className="mt-2 text-3xl font-bold text-slate-100">Auditoria</p>
          <p className="mt-1 text-sm text-slate-400">
            Extrato consolidado e variação de despesas
          </p>
        </article>
      </div>
    </section>
  )
}
