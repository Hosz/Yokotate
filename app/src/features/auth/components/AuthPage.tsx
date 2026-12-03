import { useEffect, useState } from 'react'
import { AlertCircle, Lock, Mail, ShieldCheck, UserRound } from 'lucide-react'
import { ApiError } from '../../../shared/api/httpClient'
import {
  getOAuth2Providers,
  loginWithPassword,
  registerAccount,
} from '../api/authApi'

type AuthMode = 'login' | 'register'

interface AuthPageProps {
  initialError?: string | null
  onClearInitialError?: () => void
}

export function AuthPage({ initialError = null, onClearInitialError }: AuthPageProps) {
  const [mode, setMode] = useState<AuthMode>('login')
  const [email, setEmail] = useState('')
  const [password, setPassword] = useState('')
  const [displayName, setDisplayName] = useState('')
  const [errorMessage, setErrorMessage] = useState<string | null>(null)
  const [fieldErrors, setFieldErrors] = useState<Record<string, string>>({})
  const [submitting, setSubmitting] = useState(false)
  const [googleEnabled, setGoogleEnabled] = useState(false)

  useEffect(() => {
    let active = true
    getOAuth2Providers()
      .then((res) => {
        if (active) {
          setGoogleEnabled(res.googleEnabled)
        }
      })
      .catch(() => {
        if (active) {
          setGoogleEnabled(false)
        }
      })
    return () => {
      active = false
    }
  }, [])

  const displayedError = errorMessage ?? initialError

  const handleModeChange = (nextMode: AuthMode) => {
    setMode(nextMode)
    setErrorMessage(null)
    onClearInitialError?.()
    setFieldErrors({})
  }

  const handleSubmit = async (event: React.FormEvent<HTMLFormElement>) => {
    event.preventDefault()
    setErrorMessage(null)
    onClearInitialError?.()
    setFieldErrors({})
    setSubmitting(true)

    try {
      if (mode === 'login') {
        await loginWithPassword({ email, password })
      } else {
        const timezone = Intl.DateTimeFormat().resolvedOptions().timeZone || 'America/Sao_Paulo'
        await registerAccount({
          email,
          password,
          displayName,
          timezone,
          baseCurrency: 'BRL',
        })
      }
    } catch (error) {
      if (error instanceof ApiError) {
        setErrorMessage(error.detail)
        const nextFieldErrors: Record<string, string> = {}
        for (const fieldErr of error.errors) {
          nextFieldErrors[fieldErr.field] = fieldErr.message
        }
        setFieldErrors(nextFieldErrors)
      } else {
        setErrorMessage('Não foi possível conectar ao servidor. Tente novamente.')
      }
    } finally {
      setSubmitting(false)
    }
  }

  const handleGoogleLogin = () => {
    window.location.assign('/oauth2/authorization/google')
  }

  return (
    <div className="flex min-h-screen items-center justify-center bg-slate-950 px-4 py-12 text-slate-100">
      <div className="w-full max-w-md rounded-2xl border border-slate-800 bg-slate-900/90 p-8 shadow-2xl">
        <div className="mb-6 flex items-center justify-between">
          <div>
            <div className="flex items-center gap-2">
              <span className="text-2xl font-bold tracking-tight text-white">LootFlow</span>
              <span className="rounded bg-emerald-500/15 px-2 py-0.5 text-xs font-medium text-emerald-300">
                Yokotate
              </span>
            </div>
            <p className="mt-1 text-sm text-slate-400">
              Orçamento Base Zero e Cidade Financeira para Casais
            </p>
          </div>
          <ShieldCheck className="h-6 w-6 text-emerald-400" />
        </div>

        <div
          role="tablist"
          aria-label="Modo de autenticação"
          className="mb-6 grid grid-cols-2 rounded-lg border border-slate-800 bg-slate-950 p-1"
        >
          <button
            type="button"
            role="tab"
            aria-selected={mode === 'login'}
            onClick={() => handleModeChange('login')}
            className={`rounded-md py-2 text-sm font-medium transition ${
              mode === 'login'
                ? 'bg-emerald-500 text-slate-950'
                : 'text-slate-300 hover:text-white'
            }`}
          >
            Entrar
          </button>
          <button
            type="button"
            role="tab"
            aria-selected={mode === 'register'}
            onClick={() => handleModeChange('register')}
            className={`rounded-md py-2 text-sm font-medium transition ${
              mode === 'register'
                ? 'bg-emerald-500 text-slate-950'
                : 'text-slate-300 hover:text-white'
            }`}
          >
            Criar Conta
          </button>
        </div>

        {displayedError && (
          <div
            role="alert"
            className="mb-5 flex items-start gap-2.5 rounded-lg border border-rose-500/40 bg-rose-950/50 p-3 text-sm text-rose-200"
          >
            <AlertCircle className="mt-0.5 h-4 w-4 shrink-0 text-rose-400" />
            <span>{displayedError}</span>
          </div>
        )}

        <form onSubmit={handleSubmit} className="space-y-4" noValidate>
          {mode === 'register' && (
            <div>
              <label htmlFor="auth-display-name" className="mb-1.5 block text-xs font-medium text-slate-300">
                Nome de exibição
              </label>
              <div className="relative">
                <UserRound className="pointer-events-none absolute top-2.5 left-3 h-4 w-4 text-slate-500" />
                <input
                  id="auth-display-name"
                  type="text"
                  autoComplete="name"
                  required
                  value={displayName}
                  onChange={(e) => setDisplayName(e.target.value)}
                  placeholder="Como você aparece no cofre"
                  className="w-full rounded-lg border border-slate-700 bg-slate-950 py-2 pr-3 pl-9 text-sm text-white placeholder-slate-500 focus:border-emerald-500 focus:outline-none"
                />
              </div>
              {fieldErrors.displayName && (
                <p className="mt-1 text-xs text-rose-400">{fieldErrors.displayName}</p>
              )}
            </div>
          )}

          <div>
            <label htmlFor="auth-email" className="mb-1.5 block text-xs font-medium text-slate-300">
              E-mail
            </label>
            <div className="relative">
              <Mail className="pointer-events-none absolute top-2.5 left-3 h-4 w-4 text-slate-500" />
              <input
                id="auth-email"
                type="email"
                autoComplete="email"
                required
                value={email}
                onChange={(e) => setEmail(e.target.value)}
                placeholder="voce@exemplo.com"
                className="w-full rounded-lg border border-slate-700 bg-slate-950 py-2 pr-3 pl-9 text-sm text-white placeholder-slate-500 focus:border-emerald-500 focus:outline-none"
              />
            </div>
            {fieldErrors.email && (
              <p className="mt-1 text-xs text-rose-400">{fieldErrors.email}</p>
            )}
          </div>

          <div>
            <label htmlFor="auth-password" className="mb-1.5 block text-xs font-medium text-slate-300">
              Senha
            </label>
            <div className="relative">
              <Lock className="pointer-events-none absolute top-2.5 left-3 h-4 w-4 text-slate-500" />
              <input
                id="auth-password"
                type="password"
                autoComplete={mode === 'login' ? 'current-password' : 'new-password'}
                required
                value={password}
                onChange={(e) => setPassword(e.target.value)}
                placeholder="••••••••••••"
                className="w-full rounded-lg border border-slate-700 bg-slate-950 py-2 pr-3 pl-9 text-sm text-white placeholder-slate-500 focus:border-emerald-500 focus:outline-none"
              />
            </div>
            {fieldErrors.password && (
              <p className="mt-1 text-xs text-rose-400">{fieldErrors.password}</p>
            )}
            {mode === 'register' && (
              <p className="mt-1.5 text-xs text-slate-400">
                Mínimo de 12 caracteres, com maiúscula, minúscula, número e símbolo especial.
              </p>
            )}
          </div>

          <button
            type="submit"
            disabled={submitting}
            className="w-full rounded-lg bg-emerald-500 py-2.5 text-sm font-semibold text-slate-950 transition hover:bg-emerald-400 disabled:cursor-not-allowed disabled:opacity-60"
          >
            {submitting
              ? 'Processando...'
              : mode === 'login'
                ? 'Entrar no Cockpit'
                : 'Criar Conta Segura'}
          </button>
        </form>

        {googleEnabled && (
          <div className="mt-6">
            <div className="relative flex items-center py-2">
              <div className="grow border-t border-slate-800" />
              <span className="mx-3 shrink text-xs text-slate-500 uppercase">ou</span>
              <div className="grow border-t border-slate-800" />
            </div>
            <button
              type="button"
              onClick={handleGoogleLogin}
              className="mt-2 flex w-full items-center justify-center gap-2 rounded-lg border border-slate-700 bg-slate-950 py-2.5 text-sm font-medium text-slate-200 transition hover:border-slate-500 hover:bg-slate-800"
            >
              Continuar com Google
            </button>
          </div>
        )}
      </div>
    </div>
  )
}
