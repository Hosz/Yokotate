export type EnvelopeType = 'FIXED_COSTS' | 'EMERGENCY_RESERVE' | 'DISCRETIONARY_LEISURE'

export type TransactionStatus = 'PENDING_REVIEW' | 'CONFIRMED' | 'IGNORED'

export interface EnvelopeSummary {
  id: string
  type: EnvelopeType
  allocatedAmount: number
  spentAmount: number
  remainingAmount: number
}

export interface TriageItem {
  id: string
  description: string
  amount: number
  occurredAt: string
  status: TransactionStatus
  suggestedCategory?: string
}
