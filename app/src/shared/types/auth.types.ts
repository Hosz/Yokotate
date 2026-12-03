export type CycleMode = 'CALENDAR_MONTH' | 'PAYOUT_TRIGGERED'

export interface AuthUser {
  id: string
  email: string
  displayName: string
  baseCurrency: string
  preferredCycleMode: CycleMode
  expectedMonthlyIncomeCents: number
  autoApproveEnabled: boolean
  timezone: string
  createdAt: string
}

export interface AuthResponse {
  accessToken: string
  tokenType: string
  expiresInSeconds: number
  user: AuthUser
}

export interface LoginPayload {
  email: string
  password: string
}

export interface RegisterPayload {
  email: string
  password: string
  displayName: string
  timezone?: string
  baseCurrency?: string
}

export interface OAuth2ProvidersResponse {
  googleEnabled: boolean
}

export interface FieldValidationError {
  field: string
  message: string
}

export interface ProblemDetailPayload {
  title?: string
  status?: number
  detail?: string
  errors?: FieldValidationError[]
  correlationId?: string
}
