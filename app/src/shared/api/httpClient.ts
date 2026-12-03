import { useAppStore } from '../store/useAppStore'
import type {
  AuthResponse,
  FieldValidationError,
  ProblemDetailPayload,
} from '../types/auth.types'

const API_BASE_URL = '/api/v1'

export interface HttpRequestOptions extends RequestInit {
  skipAuthRefresh?: boolean
  skipAuthHeader?: boolean
}

export class ApiError extends Error {
  readonly status: number
  readonly detail: string
  readonly errors: FieldValidationError[]
  readonly correlationId?: string

  constructor(
    status: number,
    detail: string,
    errors: FieldValidationError[] = [],
    correlationId?: string,
  ) {
    super(detail)
    this.name = 'ApiError'
    this.status = status
    this.detail = detail
    this.errors = errors
    this.correlationId = correlationId
  }
}

let inFlightRefreshPromise: Promise<string | null> | null = null

/**
 * Executa renovação de Access Token com trava single-flight para impedir múltiplas
 * rotações simultâneas e falsos positivos de detecção de reuso de Refresh Token.
 */
export async function refreshAccessTokenSingleFlight(): Promise<string | null> {
  if (inFlightRefreshPromise) {
    return inFlightRefreshPromise
  }

  inFlightRefreshPromise = (async () => {
    try {
      const response = await fetch(`${API_BASE_URL}/auth/refresh`, {
        method: 'POST',
        credentials: 'include',
        headers: {
          'Content-Type': 'application/json',
        },
      })

      if (!response.ok) {
        useAppStore.getState().clearSession()
        return null
      }

      const data = (await response.json()) as AuthResponse
      useAppStore.getState().setSession(data.accessToken, data.user)
      return data.accessToken
    } catch {
      useAppStore.getState().clearSession()
      return null
    } finally {
      inFlightRefreshPromise = null
    }
  })()

  return inFlightRefreshPromise
}

async function parseErrorResponse(response: Response): Promise<ApiError> {
  const fallbackMessage = `Erro na requisição (${response.status}).`
  try {
    const contentType = response.headers.get('Content-Type') ?? ''
    if (contentType.includes('json')) {
      const payload = (await response.json()) as ProblemDetailPayload
      return new ApiError(
        response.status,
        payload.detail ?? fallbackMessage,
        payload.errors ?? [],
        payload.correlationId,
      )
    }
  } catch {
    // Mantém mensagem genérica se o corpo de erro não for JSON válido
  }
  return new ApiError(response.status, fallbackMessage)
}

function buildHeaders(
  initHeaders: HeadersInit | undefined,
  body: BodyInit | null | undefined,
  token: string | null,
  skipAuthHeader: boolean,
): Headers {
  const headers = new Headers(initHeaders)
  if (!headers.has('Content-Type') && !(body instanceof FormData)) {
    headers.set('Content-Type', 'application/json')
  }
  if (!skipAuthHeader && token) {
    headers.set('Authorization', `Bearer ${token}`)
  }
  return headers
}

export async function httpClient<T>(
  path: string,
  options: HttpRequestOptions = {},
): Promise<T> {
  const { skipAuthRefresh = false, skipAuthHeader = false, ...init } = options
  const currentToken = useAppStore.getState().accessToken

  const executeFetch = (tokenOverride: string | null) =>
    fetch(`${API_BASE_URL}${path}`, {
      ...init,
      credentials: 'include',
      headers: buildHeaders(init.headers, init.body, tokenOverride, skipAuthHeader),
    })

  let response = await executeFetch(currentToken)

  if (response.status === 401 && !skipAuthRefresh) {
    const refreshedToken = await refreshAccessTokenSingleFlight()
    if (!refreshedToken) {
      throw await parseErrorResponse(response)
    }
    response = await executeFetch(refreshedToken)
  }

  if (!response.ok) {
    if (response.status === 401 && !skipAuthRefresh) {
      useAppStore.getState().clearSession()
    }
    throw await parseErrorResponse(response)
  }

  if (response.status === 204) {
    return undefined as T
  }

  return response.json() as Promise<T>
}
