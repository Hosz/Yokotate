export function OAuth2CallbackView() {
  return (
    <div className="flex min-h-screen items-center justify-center bg-slate-950 px-4 text-slate-200">
      <div className="rounded-xl border border-slate-800 bg-slate-900 px-8 py-6 text-center shadow-xl">
        <p className="text-sm font-medium text-emerald-400">Validando sessão Google OAuth2...</p>
        <p className="mt-1 text-xs text-slate-400">
          Trocando código temporário de uso único com segurança.
        </p>
      </div>
    </div>
  )
}
