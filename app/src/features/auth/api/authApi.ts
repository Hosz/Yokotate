import { httpClient, refreshAccessTokenSingleFlight } from '../../../shared/api/httpClient'
import { useAppStore } from '../../../shared/store/useAppStore'
import type {
  AuthResponse,
  AuthUser,
  LoginPayload,
  OAuth2ProvidersResponse,
  RegisterPayload,
} from '../../../shared/types/auth.types'

const inFlightOAuth2Exchanges = new Map<string, Promise<AuthResponse>>()

export async function loginWithPassword(payload: LoginPayload): Promise<AuthResponse> {
  const response = await httpClient<AuthResponse>('/auth/login', {
    method: 'POST',
    body: JSON.stringify(payload),
    skipAuthRefresh: true,
    skipAuthHeader: true,
  })
  useAppStore.getState().setSession(response.accessToken, response.user)
  return response
}

export async function registerAccount(payload: RegisterPayload): Promise<AuthResponse> {
  const response = await httpClient<AuthResponse>('/auth/register', {
    method: 'POST',
    body: JSON.stringify(payload),
    skipAuthRefresh: true,
    skipAuthHeader: true,
  })
  useAppStore.getState().setSession(response.accessToken, response.user)
  return response
}

export async function logoutSession(): Promise<void> {
  try {
    await httpClient<void>('/auth/logout', {
      method: 'POST',
      skipAuthRefresh: true,
    })
  } finally {
    useAppStore.getState().clearSession()
  }
}

export async function getOAuth2Providers(): Promise<OAuth2ProvidersResponse> {
  return httpClient<OAuth2ProvidersResponse>('/auth/oauth2/providers', {
    method: 'GET',
    skipAuthRefresh: true,
    skipAuthHeader: true,
  })
}

export async function exchangeOAuth2Code(code: string): Promise<AuthResponse> {
  const existing = inFlightOAuth2Exchanges.get(code)
  if (existing) {
    return existing
  }

  const requestPromise = httpClient<AuthResponse>('/auth/oauth2/exchange', {
    method: 'POST',
    body: JSON.stringify({ code }),
    skipAuthRefresh: true,
    skipAuthHeader: true,
  })
    .then((response) => {
      useAppStore.getState().setSession(response.accessToken, response.user)
      return response
    })
    .finally(() => {
      inFlightOAuth2Exchanges.delete(code)
    })

  inFlightOAuth2Exchanges.set(code, requestPromise)
  return requestPromise
}

export async function bootstrapSession(): Promise<boolean> {
  const token = await refreshAccessTokenSingleFlight()
  return token !== null
}

export async function fetchCurrentUserProfile(): Promise<AuthUser> {
  return httpClient<AuthUser>('/users/me', {
    method: 'GET',
  })
}
