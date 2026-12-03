import { Suspense, lazy, useEffect, useState } from 'react'
import { useQueryClient } from '@tanstack/react-query'
import { LogOut } from 'lucide-react'
import { AuthPage } from '../features/auth/components/AuthPage'
import { OAuth2CallbackView } from '../features/auth/components/OAuth2CallbackView'
import {
  bootstrapSession,
  exchangeOAuth2Code,
  logoutSession,
} from '../features/auth/api/authApi'
import { ExecutiveDashboardPage } from '../features/executive/pages/ExecutiveDashboardPage'
import { ApiError } from '../shared/api/httpClient'
import { DualLensToggle } from '../shared/components/DualLensToggle'
import { useAppStore } from '../shared/store/useAppStore'

// RNF07: Modo Tycoon (PixiJS + WebGL + sprites) carregado apenas sob demanda
const TycoonCityPage = lazy(() => import('../features/tycoon/pages/TycoonCityPage'))

function mapOAuthErrorCode(errorCode: string): string {
  if (errorCode === 'account_conflict') {
    return 'Já existe uma conta cadastrada com este e-mail. Entre com suas credenciais originais.'
  }
  return 'Não foi possível concluir o login com Google. Tente novamente.'
}

interface InitialOAuthParams {
  oauthCode: string | null
  oauthError: string | null
}

function readInitialOAuthParams(): InitialOAuthParams {
  const params = new URLSearchParams(window.location.search)
  return {
    oauthCode: params.get('oauth_code'),
    oauthError: params.get('oauth_error'),
  }
}

export function App() {
  const queryClient = useQueryClient()
  const lensMode = useAppStore((state) => state.lensMode)
  const authStatus = useAppStore((state) => state.authStatus)
  const user = useAppStore((state) => state.user)
  const clearSession = useAppStore((state) => state.clearSession)

  const [initialOAuth] = useState<InitialOAuthParams>(readInitialOAuthParams)
  const [oauthErrorMessage, setOauthErrorMessage] = useState<string | null>(() =>
    initialOAuth.oauthError ? mapOAuthErrorCode(initialOAuth.oauthError) : null,
  )
  const [exchangingOAuth, setExchangingOAuth] = useState<boolean>(
    () => initialOAuth.oauthCode !== null && initialOAuth.oauthError === null,
  )

  useEffect(() => {
    if (initialOAuth.oauthError) {
      clearSession()
      window.history.replaceState({}, '', '/')
      return
    }

    if (initialOAuth.oauthCode) {
      exchangeOAuth2Code(initialOAuth.oauthCode)
        .catch((error) => {
          const message =
            error instanceof ApiError
              ? error.detail
              : 'Falha ao validar código temporário OAuth2.'
          setOauthErrorMessage(message)
          clearSession()
        })
        .finally(() => {
          setExchangingOAuth(false)
          window.history.replaceState({}, '', '/')
        })
      return
    }

    void bootstrapSession()
  }, [clearSession, initialOAuth])

  const handleLogout = async () => {
    await logoutSession()
    queryClient.clear()
  }

  if (exchangingOAuth) {
    return <OAuth2CallbackView />
  }

  if (authStatus === 'initializing') {
    return (
      <div className="flex min-h-screen items-center justify-center bg-slate-950 text-sm text-slate-400">
        Verificando sessão segura...
      </div>
    )
  }

  if (authStatus === 'unauthenticated') {
    return (
      <AuthPage
        initialError={oauthErrorMessage}
        onClearInitialError={() => setOauthErrorMessage(null)}
      />
    )
  }

  return (
    <div className="min-h-screen bg-slate-950 text-slate-100">
      <header className="flex h-16 items-center justify-between border-b border-slate-800 px-6">
        <div className="flex items-center gap-3">
          <span className="text-lg font-bold tracking-tight text-white">LootFlow</span>
          <span className="rounded bg-slate-800 px-2 py-0.5 text-xs text-slate-300">
            Yokotate
          </span>
          {user && (
            <span className="hidden text-xs text-slate-400 sm:inline">
              · {user.displayName}
            </span>
          )}
        </div>
        <div className="flex items-center gap-3">
          <DualLensToggle />
          <button
            type="button"
            onClick={handleLogout}
            title="Sair"
            className="inline-flex items-center gap-1.5 rounded-lg border border-slate-800 bg-slate-900 px-3 py-1.5 text-xs font-medium text-slate-300 transition hover:border-slate-700 hover:text-white"
          >
            <LogOut className="h-3.5 w-3.5" />
            Sair
          </button>
        </div>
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
